package com.example.examplemod.client.glass;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Menggambar tombol vanilla (AbstractButton) sebagai pil liquid glass. Dipanggil dari AbstractButtonMixin. */
public final class GlassButtonRenderer {

    /** Teks diperkecil paling banyak sampai skala ini; kalau masih terlalu lebar, dipotong di tepi pil. */
    private static final float MIN_TEXT_SCALE = 0.6f;

    private static final GlassStyle STYLE = new GlassStyle();

    private GlassButtonRenderer() {}

    /**
     * @param hover nilai animasi hover sebelumnya (0..1)
     * @return nilai animasi hover yang baru
     */
    public static float render(AbstractButton button, GuiGraphics g, float hover) {
        float target = button.isHoveredOrFocused() ? 1f : 0f;
        hover += (target - hover) * Mth.clamp(Minecraft.getInstance().getDeltaFrameTime() * 0.4f, 0f, 1f);

        int x = button.getX();
        int y = button.getY();
        int w = button.getWidth();
        int h = button.getHeight();

        STYLE.cornerRadius = h * 0.5f;
        STYLE.bevel = h * 0.38f;
        STYLE.refraction = h * 0.35f;
        STYLE.blurRadius = 4f;
        STYLE.tintStrength = 0.08f + 0.14f * hover;
        STYLE.rimStrength = 0.8f + 0.5f * hover;
        STYLE.opacity = button.active ? 1f : 0.55f;

        // salin hanya area di sekitar tombol (jauh lebih ringan daripada seluruh layar)
        LiquidGlass.captureRegion(g, x, y, w, h, STYLE);
        LiquidGlass.draw(g, x, y, w, h, STYLE);

        // padding kiri-kanan = tinggi tombol, supaya teks tidak menyentuh ujung pil yang membulat
        drawFittedCentered(g, button.getMessage(), x + w / 2, y, h, w - h,
                button.active ? 0xFFFFFFFF : 0xFFA0A0A0);

        return hover;
    }

    /**
     * Menggambar teks di tengah (centerX) dan di tengah vertikal kotak (top .. top+height).
     * Kalau teks lebih lebar dari maxWidth, diperkecil agar muat; bila masih tidak muat, dipotong.
     */
    public static void drawFittedCentered(GuiGraphics g, Component text, int centerX, int top, int height,
                                          int maxWidth, int color) {
        Font font = Minecraft.getInstance().font;
        int textWidth = font.width(text);
        float scale = textWidth > maxWidth ? Math.max(MIN_TEXT_SCALE, (float) maxWidth / (float) textWidth) : 1f;
        boolean clip = textWidth * scale > maxWidth + 0.5f;

        if (clip) {
            g.enableScissor(centerX - maxWidth / 2, top, centerX + (maxWidth + 1) / 2, top + height);
        }
        g.pose().pushPose();
        g.pose().translate((float) centerX, top + height / 2f, 0f);
        g.pose().scale(scale, scale, 1f);
        g.drawString(font, text, -textWidth / 2, -4, color);
        g.pose().popPose();
        if (clip) {
            g.disableScissor();
        }
    }
}