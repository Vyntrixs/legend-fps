package com.legendfps;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Custom LEGEND FPS dashboard. Visual design is original and uses the mod's black/red identity. */
public class LegendMenuScreen extends RedScreen {
    private static final int BG = 0xFF090A0F;
    private static final int PANEL = 0xF014151D;
    private static final int PANEL_HOVER = 0xFF24212B;
    private static final int RED = 0xFFE13A48;
    private static final int MUTED = 0xFF9696A4;
    private static final int WHITE = 0xFFF5F5F8;
    private static final String[] NAV = {"Home", "Friends", "World Invites", "Cosmetics", "Performance", "Account", "Redeem Code"};

    public LegendMenuScreen(Screen parent) {
        super("LEGEND FPS", parent);
    }

    private int shellX() { return 12; }
    private int shellY() { return 12; }
    private int shellW() { return Math.max(180, this.width - 24); }
    private int shellH() { return Math.max(160, this.height - 24); }
    private int sidebarW() { return Math.max(112, Math.min(158, this.width / 4)); }
    private int contentX() { return shellX() + sidebarW() + 18; }
    private int contentW() { return Math.max(100, shellW() - sidebarW() - 30); }
    private int navY(int index) { return shellY() + 76 + index * 29; }

    @Override
    protected void init() {
        // The dashboard uses custom-drawn hit targets rather than vanilla grey buttons.
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, BG);
        g.fill(0, 0, width, 2, RED);
        g.fill(shellX(), shellY(), shellX() + shellW(), shellY() + shellH(), PANEL);
        g.fill(shellX(), shellY(), shellX() + sidebarW(), shellY() + shellH(), 0xFF101118);
        g.fill(shellX() + sidebarW(), shellY() + 1, shellX() + sidebarW() + 1, shellY() + shellH() - 1, 0xFF30303B);
        g.fill(shellX(), shellY(), shellX() + 3, shellY() + shellH(), RED);
        g.fill(shellX() + 3, shellY() + 54, shellX() + shellW(), shellY() + 55, 0xFF30303B);

        for (int i = 0; i < NAV.length; i++) {
            int x = shellX() + 9;
            int y = navY(i);
            boolean hover = mouseX >= x && mouseX <= x + sidebarW() - 18 && mouseY >= y && mouseY <= y + 24;
            boolean selected = i == 0;
            if (hover || selected) {
                g.fill(x, y, x + sidebarW() - 18, y + 24, selected ? 0xFF3A1820 : PANEL_HOVER);
                g.fill(x, y + 3, x + 2, y + 21, RED);
            }
            g.drawString(font, NAV[i], x + 10, y + 8, selected ? WHITE : MUTED, false);
        }

        int cx = contentX();
        int cw = contentW();
        int gap = 10;
        int col = Math.max(90, (cw - gap) / 2);
        int cardY = shellY() + 104;
        drawCard(g, cx, cardY, col, 72, "SOCIAL", "Friends and player requests", mouseX, mouseY);
        drawCard(g, cx + col + gap, cardY, col, 72, "WORLD PLAY", "Invite friends to your world", mouseX, mouseY);
        drawCard(g, cx, cardY + 84, col, 72, "COSMETICS", "Customize your look", mouseX, mouseY);
        drawCard(g, cx + col + gap, cardY + 84, col, 72, "PERFORMANCE", "Tune settings for smoother play", mouseX, mouseY);
    }

    private void drawCard(GuiGraphics g, int x, int y, int w, int h, String title, String subtitle, int mx, int my) {
        boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
        g.fill(x, y, x + w, y + h, hover ? PANEL_HOVER : 0xFF191A23);
        g.fill(x, y, x + 3, y + h, RED);
        g.drawString(font, title, x + 12, y + 14, WHITE, false);
        g.drawString(font, subtitle, x + 12, y + 35, MUTED, false);
        g.drawString(font, "OPEN  ›", x + 12, y + h - 16, RED, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int x = contentX();
        g.drawString(font, "LEGEND FPS", x, shellY() + 17, WHITE, false);
        g.drawString(font, "SOCIAL  /  PLAY  /  PERFORMANCE", x, shellY() + 34, MUTED, false);
        Minecraft mc = Minecraft.getInstance();
        String account = AccountService.isAuthenticated() ? AccountService.username() : "Not signed in";
        g.drawString(font, "ACCOUNT  " + account, x, shellY() + 69, WHITE, false);
        int fps = mc.getFps();
        int chunks = mc.options.renderDistance().get();
        g.drawString(font, "FPS  " + fps, x, shellY() + shellH() - 24, RED, false);
        g.drawString(font, "RENDER DISTANCE  " + chunks + " CHUNKS", x + 92, shellY() + shellH() - 24, MUTED, false);
        g.drawString(font, "v2.3.1", shellX() + 12, shellY() + shellH() - 18, MUTED, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);
        for (int i = 0; i < NAV.length; i++) {
            int x = shellX() + 9;
            int y = navY(i);
            if (mouseX >= x && mouseX <= x + sidebarW() - 18 && mouseY >= y && mouseY <= y + 24) {
                openSection(i);
                return true;
            }
        }
        int cx = contentX();
        int cw = contentW();
        int gap = 10;
        int col = Math.max(90, (cw - gap) / 2);
        int y = shellY() + 104;
        if (inside(mouseX, mouseY, cx, y, col, 72)) { openSection(1); return true; }
        if (inside(mouseX, mouseY, cx + col + gap, y, col, 72)) { openSection(2); return true; }
        if (inside(mouseX, mouseY, cx, y + 84, col, 72)) { openSection(3); return true; }
        if (inside(mouseX, mouseY, cx + col + gap, y + 84, col, 72)) { openSection(4); return true; }
        return super.mouseClicked(event, doubleClick);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private void openSection(int index) {
        switch (index) {
            case 1 -> Minecraft.getInstance().setScreen(new FriendsScreen(this));
            case 2 -> Minecraft.getInstance().setScreen(new FriendsScreen(this, true));
            case 3 -> Minecraft.getInstance().setScreen(new CosmeticsScreen(this));
            case 4 -> Minecraft.getInstance().setScreen(new PerformanceScreen(this));
            case 5 -> Minecraft.getInstance().setScreen(new AccountManagerScreen(this));
            case 6 -> Minecraft.getInstance().setScreen(new RedeemScreen(this));
            default -> { }
        }
    }
}
