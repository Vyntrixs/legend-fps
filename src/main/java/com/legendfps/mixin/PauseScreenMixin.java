package com.legendfps.mixin;

import com.legendfps.CosmeticsScreen;
import com.legendfps.FriendsScreen;
import com.legendfps.InviteDialogScreen;
import com.legendfps.InviteDialogScreen;
import com.legendfps.LegendMenuScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin extends Screen {
    protected PauseScreenMixin(Component title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void legendfps$addSidebar(CallbackInfo ci) {
        int x = 8;
        int y = 42;
        int w = 112;
        this.addRenderableWidget(Button.builder(Component.literal("Social"), button ->
                this.minecraft.setScreen(new FriendsScreen(this)))
            .bounds(x, y, w, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Invite Friend"), button ->
                this.minecraft.setScreen(new FriendsScreen(this, true)))
            .bounds(x, y + 25, w, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Wardrobe"), button ->
                this.minecraft.setScreen(new CosmeticsScreen(this)))
            .bounds(x, y + 50, w, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("LEGEND FPS"), button ->
                this.minecraft.setScreen(new LegendMenuScreen(this)))
            .bounds(x, y + 75, w, 20).build());
    }
}
