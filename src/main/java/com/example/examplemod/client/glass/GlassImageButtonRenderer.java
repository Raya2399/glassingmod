package com.example.examplemod.client.glass;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Tombol ikon 20x20 di menu utama (bahasa di kiri, aksesibilitas di kanan) sebagai lingkaran kaca
 * dengan ikon putih buatan sendiri. Sprite vanilla-nya bertekstur noise dan latar-ikonnya menyatu,
 * jadi tidak bisa dibersihkan dengan pencocokan warna.
 */
public final class GlassImageButtonRenderer {

    private static final ResourceLocation ICON_LANGUAGE =
            new ResourceLocation(LiquidGlassShaders.MODID, "textures/gui/icon_language.png");
    private static final ResourceLocation ICON_ACCESSIBILITY =
            new ResourceLocation(LiquidGlassShaders.MODID, "textures/gui/icon_accessibility.png");

    /** Ukuran asli file ikon. */
    private static final int ICON_TEX = 64;
    /** Ukuran ikon di layar (GUI pixel). */
    private static final int ICON_SIZE = 12;

    private static final GlassStyle STYLE = new GlassStyle();

    static {
        STYLE.cornerRadius = 10f;
        STYLE.blurRadius = 3f;
        STYLE.bevel = 6f;
        STYLE.refraction = 6f;
        STYLE.dispersion = 0.15f;
        STYLE.tintStrength = 0.14f;
        STYLE.rimStrength = 0.8f;
        STYLE.rimWidth = 2f;
    }

    private GlassImageButtonRenderer() {}

    /** Hanya tombol ikon 20x20 di menu utama. Tombol ikon lain tetap lewat GenericWidgetGlass. */
    public static boolean appliesTo(AbstractWidget w) {
        return GlassPolicy.TITLE_SCREEN_GLASS
                && w instanceof ImageButton
                && Minecraft.getInstance().screen instanceof TitleScreen
                && w.getWidth() == 20 && w.getHeight() == 20;
    }

    /** @return nilai animasi hover yang baru */
    public static float render(ImageButton button, GuiGraphics g, float hover) {
        float target = button.isHoveredOrFocused() ? 1f : 0f;
        hover += (target - hover) * Mth.clamp(Minecraft.getInstance().getDeltaFrameTime() * 0.4f, 0f, 1f);

        int x = button.getX();
        int y = button.getY();
        int w = button.getWidth();
        int h = button.getHeight();

        STYLE.tintStrength = 0.12f + 0.14f * hover;
        STYLE.rimStrength = 0.8f + 0.5f * hover;
        STYLE.opacity = button.active ? 1f : 0.55f;

        LiquidGlass.captureRegion(g, x, y, w, h, STYLE);
        LiquidGlass.draw(g, x, y, w, h, STYLE);

        // kiri layar = bahasa, kanan = aksesibilitas
        int cx = x + w / 2;
        int cy = y + h / 2;
        boolean left = cx < Minecraft.getInstance().screen.width / 2;
        ResourceLocation icon = left ? ICON_LANGUAGE : ICON_ACCESSIBILITY;

        int ix = cx - ICON_SIZE / 2;
        int iy = cy - ICON_SIZE / 2;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(0f, 0f, 0f, 0.35f); // bayangan tipis
        g.blit(icon, ix + 1, iy + 1, ICON_SIZE, ICON_SIZE, 0f, 0f, ICON_TEX, ICON_TEX, ICON_TEX, ICON_TEX);
        g.setColor(1f, 1f, 1f, button.active ? 1f : 0.6f);
        g.blit(icon, ix, iy, ICON_SIZE, ICON_SIZE, 0f, 0f, ICON_TEX, ICON_TEX, ICON_TEX, ICON_TEX);
        g.setColor(1f, 1f, 1f, 1f);

        return hover;
    }
}