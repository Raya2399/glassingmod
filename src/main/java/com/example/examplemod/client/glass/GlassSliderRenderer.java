package com.example.examplemod.client.glass;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.util.Mth;

/**
 * Menggambar slider vanilla (AbstractSliderButton) sebagai alur kaca gelap tipis dengan gagang kaca terang.
 * Dipanggil dari AbstractSliderButtonMixin.
 */
public final class GlassSliderRenderer {

    /** Lebar gagang. Harus sama dengan vanilla (8) supaya posisi klik mouse tetap tepat. */
    private static final int HANDLE_WIDTH = 8;

    private static final GlassStyle TRACK = new GlassStyle();
    private static final GlassStyle HANDLE = new GlassStyle();

    static {
        TRACK.blurRadius = 4f;
        TRACK.dispersion = 0.1f;
        TRACK.tintR = 0.10f;
        TRACK.tintG = 0.12f;
        TRACK.tintB = 0.18f;
        TRACK.tintStrength = 0.26f;
        TRACK.rimStrength = 0.55f;
        TRACK.rimWidth = 2f;

        HANDLE.blurRadius = 2f;
        HANDLE.dispersion = 0.2f;
        HANDLE.tintStrength = 0.24f;
        HANDLE.rimStrength = 1.0f;
        HANDLE.rimWidth = 2f;
    }

    private GlassSliderRenderer() {}

    /**
     * @param value nilai slider 0..1 (field protected AbstractSliderButton.value)
     * @param hover nilai animasi hover sebelumnya (0..1)
     * @return nilai animasi hover yang baru
     */
    public static float render(AbstractSliderButton slider, double value, GuiGraphics g, float hover) {
        float target = slider.isHoveredOrFocused() ? 1f : 0f;
        hover += (target - hover) * Mth.clamp(Minecraft.getInstance().getDeltaFrameTime() * 0.4f, 0f, 1f);

        int x = slider.getX();
        int y = slider.getY();
        int w = slider.getWidth();
        int h = slider.getHeight();
        float opacity = slider.active ? 1f : 0.55f;

        // alur
        TRACK.cornerRadius = h * 0.5f;
        TRACK.bevel = h * 0.38f;
        TRACK.refraction = h * 0.25f;
        TRACK.tintStrength = 0.22f + 0.08f * hover;
        TRACK.opacity = opacity;
        LiquidGlass.captureRegion(g, x, y, w, h, TRACK);
        LiquidGlass.draw(g, x, y, w, h, TRACK);

        // gagang: posisi dan lebar sama persis dengan vanilla
        float hx = x + (int) (value * (double) (w - HANDLE_WIDTH));
        HANDLE.cornerRadius = HANDLE_WIDTH * 0.5f;
        HANDLE.bevel = HANDLE_WIDTH * 0.5f;
        HANDLE.refraction = h * 0.3f;
        HANDLE.rimStrength = 0.9f + 0.4f * hover;
        HANDLE.opacity = opacity;
        LiquidGlass.captureRegion(g, hx, y, HANDLE_WIDTH, h, HANDLE);
        LiquidGlass.draw(g, hx, y, HANDLE_WIDTH, h, HANDLE);

        // teks di atas gagang, muat otomatis (tidak lagi terpotong di sisi kiri)
        GlassButtonRenderer.drawFittedCentered(g, slider.getMessage(), x + w / 2, y, h, w - h,
                slider.active ? 0xFFFFFFFF : 0xFFA0A0A0);

        return hover;
    }
}
