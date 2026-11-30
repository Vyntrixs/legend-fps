package com.legendfps;

import com.dosse.upnp.UPnP;
import io.github.satxm.mcwifipnp.Config;
import io.github.satxm.mcwifipnp.network.UPnPModule;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.HttpUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetAddress;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * LEGEND FPS world invites backed by LAN World Plug-n-Play's UPnP port mapping.
 *
 * This intentionally sends an invite only after the router confirms that the
 * Minecraft TCP port is mapped and an external address is available. A public
 * IP by itself is not treated as proof that the host is reachable.
 */
public final class WorldInviteService {
    private static final Logger LOGGER = LoggerFactory.getLogger("LEGEND FPS");
    private static final long MAPPING_WAIT_LIMIT_MS = 45_000L;

    private static volatile String publicAddress = "";
    private static volatile String status = "";
    private static final Set<String> QUEUED = ConcurrentHashMap.newKeySet();
    private static volatile long mappingStarted;
    private static volatile boolean mappingPending;

    private WorldInviteService() {}

    public static boolean lanWorldPlugNPlayPresent() {
        return FabricLoader.getInstance().isModLoaded("mcwifipnp");
    }

    /** Called when the host invites a friend from an open singleplayer world. */
    public static void inviteFriend(String friend) {
        Minecraft mc = Minecraft.getInstance();
        IntegratedServer server = mc.getSingleplayerServer();

        if (server == null || mc.player == null) {
            status = "Open your singleplayer world first";
            return;
        }
        if (!lanWorldPlugNPlayPresent()) {
            status = "LAN World Plug-n-Play is not loaded";
            return;
        }
        if (!SocialService.isConnected()) {
            status = "Not connected to the relay";
            return;
        }
        if (!SocialService.isFriend(friend)) {
            status = friend + " is not your friend yet";
            return;
        }

        if (!publicAddress.isBlank() && server.isPublished() && isPortMapped(server)) {
            SocialService.sendInvite(friend, publicAddress);
            status = SocialService.status();
            return;
        }

        QUEUED.add(friend);
        if (!mappingPending) {
            if (!publishAndRequestPortMapping(server)) {
                QUEUED.clear();
                return;
            }
        }
        status = "Opening LAN and waiting for router port mapping…";
    }

    /**
     * Uses the same public configuration and UPnP module as LAN World Plug-n-Play.
     * No guessed address is sent if the router cannot create the mapping.
     */
    private static boolean publishAndRequestPortMapping(IntegratedServer server) {
        try {
            Config cfg = Config.read(server);

            if (server.isPublished()) {
                cfg.readFromRunningServer(server);
            } else {
                if (cfg.usingDefaults || !HttpUtil.isPortAvailable(cfg.port)) {
                    cfg.port = HttpUtil.getAvailablePort();
                }
                if (cfg.usingDefaults) {
                    cfg.allowHostCommands = server.getWorldData().isAllowCommands();
                }

                boolean published = server.publishServer(cfg.gameType, cfg.allowHostCommands, cfg.port);
                if (!published) {
                    status = "Minecraft could not open this world to LAN";
                    return false;
                }
            }

            cfg.applyTo(server);
            cfg.save(server);

            if (!cfg.useUPnP) {
                status = "UPnP is disabled in LAN World Plug-n-Play settings";
                return false;
            }

            if (!UPnPModule.has(server)) {
                UPnPModule.startIfEnabled(server, cfg);
            }

            mappingStarted = System.currentTimeMillis();
            mappingPending = true;
            tryResolveMappedAddress(server);
            return true;
        } catch (Throwable error) {
            mappingPending = false;
            status = "Could not start LAN sharing: " + error.getClass().getSimpleName();
            LOGGER.error("Could not start LAN World Plug-n-Play hosting", error);
            return false;
        }
    }

    private static boolean isPortMapped(IntegratedServer server) {
        try {
            return UPnPModule.has(server) && UPnP.isMappedTCP(server.getPort());
        } catch (Throwable error) {
            LOGGER.warn("Could not verify the UPnP port mapping", error);
            return false;
        }
    }

    private static void tryResolveMappedAddress(IntegratedServer server) {
        if (!server.isPublished() || !isPortMapped(server)) return;

        try {
            String externalIp = UPnP.getExternalIP();
            if (externalIp == null || externalIp.isBlank()) return;

            InetAddress parsed = InetAddress.getByName(externalIp);
            if (parsed.isAnyLocalAddress() || parsed.isLoopbackAddress()
                    || parsed.isLinkLocalAddress() || parsed.isSiteLocalAddress()
                    || isCarrierGradeNat(externalIp)) {
                status = "Router returned a non-public address; no invite was sent";
                return;
            }

            String host = externalIp.contains(":") ? "[" + externalIp + "]" : externalIp;
            onAddress(host + ":" + server.getPort());
        } catch (Exception error) {
            LOGGER.warn("Could not resolve the external UPnP address", error);
        }
    }

    private static boolean isCarrierGradeNat(String ip) {
        String[] parts = ip.split("\\.");
        if (parts.length != 4) return false;
        try {
            int first = Integer.parseInt(parts[0]);
            int second = Integer.parseInt(parts[1]);
            return first == 100 && second >= 64 && second <= 127;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    private static void onAddress(String address) {
        publicAddress = address;
        mappingPending = false;
        LOGGER.info("LAN World Plug-n-Play mapped the world port; sending queued invites");
        for (String friend : QUEUED) {
            SocialService.sendInvite(friend, address);
        }
        if (!QUEUED.isEmpty()) status = "World invite sent";
        QUEUED.clear();
    }

    /** Polls the UPnP mapping without blocking the client thread. */
    public static void tick(Minecraft mc) {
        if (!mappingPending) return;

        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null) {
            mappingPending = false;
            QUEUED.clear();
            status = "World closed before the router mapping completed";
            return;
        }

        tryResolveMappedAddress(server);
        if (mappingPending && System.currentTimeMillis() - mappingStarted > MAPPING_WAIT_LIMIT_MS) {
            mappingPending = false;
            QUEUED.clear();
            status = "UPnP port mapping failed or timed out; check router UPnP and ISP NAT support";
            LOGGER.warn("LAN World Plug-n-Play did not map TCP port {} within {} ms",
                    server.getPort(), MAPPING_WAIT_LIMIT_MS);
        }
    }

    /** The old address is invalid once the integrated world closes. */
    public static void reset() {
        publicAddress = "";
        mappingPending = false;
        mappingStarted = 0L;
        QUEUED.clear();
    }

    /** Guest accepted an invite: leave any current world, then connect to the host address. */
    public static void join(String address) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            try {
                McCompat.leaveCurrentWorld(mc);
                ServerAddress target = ServerAddress.parseString(address);
                ServerData data = new ServerData("LEGEND FPS Invite", address, ServerData.Type.OTHER);
                ConnectScreen.startConnecting(new TitleScreen(), mc, target, data, false, null);
                status = "Joining " + address + "…";
            } catch (Exception error) {
                status = "Auto-join failed (" + error.getClass().getSimpleName() + ")";
                LOGGER.error("Could not join world invite", error);
            }
        });
    }

    public static String status() { return status; }
    public static String publicAddress() { return publicAddress; }
}
