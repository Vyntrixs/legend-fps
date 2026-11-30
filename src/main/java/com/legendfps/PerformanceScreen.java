package com.legendfps;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Safe performance presets. Render distance is intentionally never reduced:
 * users can keep 16 chunks while reducing simulation and secondary visual load.
 */
public class PerformanceScreen extends RedScreen {
    private static final int RED = 0xFFE13A48;

    public PerformanceScreen(Screen parent) {
        super("Performance", parent);
    }

    @Override
    protected void init() {
        int x = this.width / 2 - 112;
        int y = Math.max(64, this.height / 2 - 72);
        add("Balanced", x, y, 224, b -> applyPreset(0));
        y += 28;
        add("FPS Boost", x, y, 224, b -> applyPreset(1));
        y += 28;
        add("Maximum FPS", x, y, 224, b -> applyPreset(2));
        y += 38;
        add(particleLabel(), x, y, 224, b -> {
            Options o = Minecraft.getInstance().options;
            ParticleStatus[] all = ParticleStatus.values();
            o.particles().set(all[(o.particles().get().ordinal() + 1) % all.length]);
            o.save();
            b.setMessage(Component.literal(particleLabel()));
        });
        y += 28;
        add(cloudLabel(), x, y, 224, b -> {
            Options o = Minecraft.getInstance().options;
            o.cloudStatus().set(o.cloudStatus().get() == CloudStatus.OFF ? CloudStatus.FAST : CloudStatus.OFF);
            o.save();
            b.setMessage(Component.literal(cloudLabel()));
        });
        y += 34;
        add("Back", x, y, 224, b -> onClose());
    }

    private void applyPreset(int level) {
        Options o = Minecraft.getInstance().options;
        // Keep the user's render distance (e.g. 16 chunks) unchanged.
        switch (level) {
            case 0 -> {
                o.simulationDistance().set(8);
                o.particles().set(ParticleStatus.DECREASED);
                o.cloudStatus().set(CloudStatus.FAST);
                o.entityDistanceScaling().set(0.85);
                o.biomeBlendRadius().set(2);
            }
            case 1 -> {
                o.simulationDistance().set(6);
                o.particles().set(ParticleStatus.MINIMAL);
                o.cloudStatus().set(CloudStatus.OFF);
                o.entityDistanceScaling().set(0.65);
                o.biomeBlendRadius().set(1);
            }
            default -> {
                o.simulationDistance().set(4);
                o.particles().set(ParticleStatus.MINIMAL);
                o.cloudStatus().set(CloudStatus.OFF);
                o.entityDistanceScaling().set(0.5);
                o.biomeBlendRadius().set(0);
            }
        }
        o.save();
        status = "Preset applied. Render distance kept at " + o.renderDistance().get() + " chunks.";
    }

    private static String particleLabel() {
        return "Particles: " + Minecraft.getInstance().options.particles().get().name();
    }

    private static String cloudLabel() {
        return "Clouds: " + Minecraft.getInstance().options.cloudStatus().get().name();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        Options o = Minecraft.getInstance().options;
        g.drawCenteredString(this.font,
                Component.literal("Render distance stays at " + o.renderDistance().get()
                        + " chunks  |  Simulation " + o.simulationDistance().get()
                        + "  |  Entity scale " + o.entityDistanceScaling().get()),
                this.width / 2, 26, RED);
        g.drawCenteredString(this.font,
                Component.literal("Presets reduce simulation and visual load; they do not make 16 chunks cost exactly 2."),
                this.width / 2, this.height - 16, GRAY);
    }
}
