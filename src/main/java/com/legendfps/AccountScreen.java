package com.legendfps;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** First-run account gate. The launcher profile name is detected internally and never shown as an input. */
public final class AccountScreen extends RedScreen {
    private enum Stage { CHOICE, REGISTER, LOGIN }

    private Stage stage = Stage.CHOICE;
    private EditBox password;
    private String launcherName = "";
    private boolean accountExists;
    private boolean lookupStarted;
    private boolean lookupFailed;

    public AccountScreen(Screen parent) { super("WELCOME TO LEGEND FPS", parent); }

    @Override
    protected void init() {
        launcherName = Minecraft.getInstance().getUser().getName();
        int panel = Math.min(280, this.width - 24);
        int x = (this.width - panel) / 2;
        int y = Math.max(64, this.height / 2 - 48);

        if (stage == Stage.CHOICE) {
            if (!lookupStarted) {
                lookupStarted = true;
                status = "Checking this Minecraft profile…";
                AccountService.checkAccount(launcherName, result -> {
                    if (result.ok()) {
                        accountExists = "exists".equals(result.message());
                        lookupFailed = false;
                    } else {
                        lookupFailed = true;
                        status = result.message();
                    }
                    rebuildWidgets();
                });
            }

            if (!accountExists || lookupFailed) {
                add("Register", x, y, panel, b -> {
                    if (accountExists) {
                        status = "This launcher profile already has an account. Choose Login.";
                        return;
                    }
                    stage = Stage.REGISTER;
                    rebuildWidgets();
                });
                y += 27;
            }
            add("Login", x, y, panel, b -> {
                stage = Stage.LOGIN;
                rebuildWidgets();
            });
            if (lookupFailed) {
                y += 28;
                add("Check again", x, y, panel, b -> {
                    lookupStarted = false;
                    lookupFailed = false;
                    rebuildWidgets();
                });
            }
            return;
        }

        password = new EditBox(font, x, y, panel, 20, Component.literal("LEGEND FPS password"));
        password.setMaxLength(128);
        password.setHint(Component.literal("LEGEND FPS password"));
        password.setSuggestion("Password (minimum 6 characters)");
        password.setFocused(true);
        addRenderableWidget(password);
        y += 30;
        add(stage == Stage.REGISTER ? "Create account" : "Login", x, y, panel, b -> submit());
        y += 27;
        add("Back", x, y, panel, b -> {
            stage = Stage.CHOICE;
            password = null;
            rebuildWidgets();
        });
    }

    private void submit() {
        String pass = password == null ? "" : password.getValue();
        if (pass.length() < 6) {
            status = "Password must contain at least 6 characters";
            return;
        }
        boolean register = stage == Stage.REGISTER;
        status = register ? "Creating account…" : "Signing in…";
        AccountService.login(launcherName, pass, register, result -> {
            status = result.message();
            if (result.ok()) {
                if (password != null) password.setValue("");
                minecraft.setScreen(new LegendMenuScreen(null));
            }
        });
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        if (stage == Stage.CHOICE) {
            g.drawCenteredString(font, "Your Minecraft launcher profile is detected automatically", width / 2, height - 34, GRAY);
            g.drawCenteredString(font, "Existing profile: Login  •  New profile: Register", width / 2, height - 21, GRAY);
        } else {
            g.drawCenteredString(font, stage == Stage.REGISTER ? "Create your LEGEND FPS account" : "Sign in to your LEGEND FPS account",
                    width / 2, height - 24, GRAY);
        }
    }
}
