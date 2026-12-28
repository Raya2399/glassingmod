package com.example.examplemod.client.glass;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Tombol bentuk pil dengan efek liquid glass + animasi hover. */
public class GlassButton extends Button {

    private final GlassStyle style = new GlassStyle();
    private float hover;

    public GlassButton(int x, int y, int w, int h, Component label, OnPress onPress) {
        super(x, y, w, h, label, onPress, DEFAULT_NARRATION);
        style.cornerRadius = h * 0.5f;
        style.bevel = h * 0.38f;
        style.refraction = h * 0.35f;
        style.blurRadius = 4f;
    }

    @Override
    public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float target = isHoveredOrFocused() ? 1f : 0f;
        hover += (target - hover) * Mth.clamp(Minecraft.getInstance().getDeltaFrameTime() * 0.4f, 0f, 1f);

        style.tintStrength = 0.08f + 0.14f * hover;
        style.rimStrength = 0.8f + 0.5f * hover;
        style.opacity = active ? 1f : 0.55f;

        // capture ulang supaya tombol "melihat" panel glass di belakangnya
        LiquidGlass.captureBackground(g);
        LiquidGlass.draw(g, getX(), getY(), getWidth(), getHeight(), style);

        g.drawCenteredString(
                Minecraft.getInstance().font,
                getMessage(),
                getX() + getWidth() / 2,
                getY() + (getHeight() - 8) / 2,
                active ? 0xFFFFFFFF : 0xFFA0A0A0);
    }
}
