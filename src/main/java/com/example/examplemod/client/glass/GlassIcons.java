package com.example.examplemod.client.glass;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.Locale;

/**
 * Ikon dibuat lewat kode saat pertama kali dipakai, jadi tidak bergantung pada file PNG
 * (tidak mungkin lagi muncul kotak ungu-hitam "missing texture").
 */
enum GlassIcons {
    SEARCH(64, 0xFFFFFF),
    PENCIL(64, 0xFFFFFF),
    CHECK(64, 0xFFFFFF),
    CROSS(64, 0xFFFFFF),
    RING(112, 0xBDF3FF); // cincin menyala untuk efek beacon yang dipilih

    private final int size;
    private final int rgb;
    private ResourceLocation location;

    GlassIcons(int size, int rgb) {
        this.size = size;
        this.rgb = rgb;
    }

    void draw(GuiGraphics g, int x, int y, int drawSize) {
        if (location == null) {
            create();
        }
        RenderSystem.enableBlend();
        g.blit(location, x, y, drawSize, drawSize, 0f, 0f, size, size, size, size);
    }

    private void create() {
        NativeImage image = new NativeImage(size, size, false);
        // NativeImage memakai urutan ABGR
        int bgr = ((rgb & 0xFF) << 16) | (rgb & 0xFF00) | ((rgb >> 16) & 0xFF);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int a = Math.round(clamp(alpha(x + 0.5f, y + 0.5f)) * 255f);
                image.setPixelRGBA(x, y, (a << 24) | bgr);
            }
        }
        DynamicTexture texture = new DynamicTexture(image);
        texture.setFilter(true, false); // halus saat diperkecil
        location = new ResourceLocation(LiquidGlassShaders.MODID, "dynamic/icon_" + name().toLowerCase(Locale.ROOT));
        Minecraft.getInstance().getTextureManager().register(location, texture);
    }

    /** Ketebalan piksel (0..1) dari jarak bertanda ke bentuk ikon. */
    private float alpha(float x, float y) {
        return switch (this) {
            case SEARCH -> 0.5f - Math.min(
                    Math.abs(dist(x, y, 27, 27) - 17f) - 3.5f,
                    segment(x, y, 40, 40, 54, 54) - 4f);
            case PENCIL -> 0.5f - pencil(x, y);
            case CHECK -> 0.5f - (Math.min(segment(x, y, 12, 34, 26, 48), segment(x, y, 26, 48, 52, 18)) - 4.5f);
            case CROSS -> 0.5f - (Math.min(segment(x, y, 16, 16, 48, 48), segment(x, y, 48, 16, 16, 48)) - 4.5f);
            case RING -> {
                float d = Math.abs(roundedBox(x - 56f, y - 56f, 48f, 48f, 24f));
                float core = clamp(2.2f - d + 0.5f);
                float glow = 0.55f * (float) Math.exp(-(d * d) / 24f);
                yield Math.max(core, glow);
            }
        };
    }

    /** Pensil miring 45 derajat: u sepanjang batang (dari ujung), v melintang. */
    private static float pencil(float x, float y) {
        float u = ((x - 8f) - (y - 56f)) * 0.70710677f;
        float v = ((x - 8f) + (y - 56f)) * 0.70710677f;
        float tip = Math.max(Math.max(-u, u - 15f), (Math.abs(v) - u * 0.6f) * 0.857f);
        float body = Math.max(Math.max(18f - u, u - 47f), Math.abs(v) - 9f);
        float eraser = roundedBox(u - 56.5f, v, 6f, 9f, 4f);
        return Math.min(tip, Math.min(body, eraser));
    }

    private static float roundedBox(float x, float y, float halfW, float halfH, float radius) {
        float qx = Math.abs(x) - (halfW - radius);
        float qy = Math.abs(y) - (halfH - radius);
        float ox = Math.max(qx, 0f);
        float oy = Math.max(qy, 0f);
        return (float) Math.sqrt(ox * ox + oy * oy) + Math.min(Math.max(qx, qy), 0f) - radius;
    }

    private static float segment(float x, float y, float ax, float ay, float bx, float by) {
        float dx = bx - ax;
        float dy = by - ay;
        float t = clamp(((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy));
        return dist(x, y, ax + dx * t, ay + dy * t);
    }

    private static float dist(float x, float y, float cx, float cy) {
        return (float) Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy));
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
