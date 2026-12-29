package com.finn.glassing.client.glass;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Scrollbar daftar (Video Settings, Controls, daftar dunia, dst.) jadi alur + gagang kaca berbentuk pil. */
public final class GlassScrollbar {

    // warna fill() scrollbar vanilla di AbstractSelectionList.render, dipakai untuk mengenali bagiannya
    private static final int VANILLA_TRACK = 0xFF000000;
    private static final int VANILLA_THUMB = 0xFF808080;
    private static final int VANILLA_THUMB_LIGHT = 0xFFC0C0C0;

    private static final GlassStyle TRACK = style(0.16f, 0.16f, 0.17f, 0.70f, 0.25f);
    private static final GlassStyle THUMB = style(1f, 1f, 1f, 0.18f, 0.40f);

    private GlassScrollbar() {}

    private static GlassStyle style(float r, float g, float b, float tint, float rim) {
        GlassStyle s = new GlassStyle();
        s.cornerRadius = 99f; // dibatasi otomatis ke setengah lebar => bentuk pil
        s.blurRadius = 3f;
        s.bevel = 2.5f;
        s.refraction = 2f;
        s.dispersion = 0.1f;
        s.saturation = 1.05f;
        s.tintR = r;
        s.tintG = g;
        s.tintB = b;
        s.tintStrength = tint;
        s.rimStrength = rim;
        s.rimWidth = 0.75f;
        return s;
    }

    /** false = bukan bagian scrollbar (atau shader tidak ada), biarkan vanilla yang menggambar. */
    public static boolean replace(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        if (LiquidGlassShaders.get() == null || !GlassPolicy.supports(Minecraft.getInstance().screen)) {
            return false;
        }
        switch (color) {
            // vanilla selebar 6 px; alur 8 px dan gagang 5 px, keduanya di tengah yang sama
            case VANILLA_TRACK -> glass(g, x1 - 1f, y1, 8f, y2 - y1, TRACK);
            case VANILLA_THUMB -> glass(g, x1 + 0.5f, y1 + 1.5f, 5f, y2 - y1 - 3f, THUMB);
            case VANILLA_THUMB_LIGHT -> {
                // garis terang vanilla tidak diperlukan
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private static void glass(GuiGraphics g, float x, float y, float w, float h, GlassStyle s) {
        LiquidGlass.captureRegion(g, x, y, w, h, s);
        LiquidGlass.draw(g, x, y, w, h, s);
    }
}
