package com.example.examplemod.client.glass;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LockIconButton;
import net.minecraft.util.Mth;

/**
 * Menggambar tombol kunci difficulty (LockIconButton) sebagai lingkaran kaca dengan ikon gembok
 * yang digambar sendiri (pixel art). Dipanggil dari LockIconButtonMixin.
 */
public final class GlassLockRenderer {

    private static final GlassStyle STYLE = new GlassStyle();

    private GlassLockRenderer() {}

    /**
     * @param hover nilai animasi hover sebelumnya (0..1)
     * @return nilai animasi hover yang baru
     */
    public static float render(LockIconButton button, GuiGraphics g, float hover) {
        float target = button.isHoveredOrFocused() ? 1f : 0f;
        hover += (target - hover) * Mth.clamp(Minecraft.getInstance().getDeltaFrameTime() * 0.4f, 0f, 1f);

        int x = button.getX();
        int y = button.getY();
        int w = button.getWidth();
        int h = button.getHeight();

        STYLE.cornerRadius = Math.min(w, h) * 0.5f;
        STYLE.bevel = h * 0.38f;
        STYLE.refraction = h * 0.35f;
        STYLE.blurRadius = 4f;
        STYLE.tintStrength = 0.08f + 0.14f * hover;
        STYLE.rimStrength = 0.8f + 0.5f * hover;
        STYLE.opacity = button.active ? 1f : 0.55f;

        LiquidGlass.captureRegion(g, x, y, w, h, STYLE);
        LiquidGlass.draw(g, x, y, w, h, STYLE);

        int cx = x + w / 2;
        int cy = y + h / 2;
        int color = button.active ? 0xFFFFFFFF : 0xFFA0A0A0;
        drawLock(g, cx + 1, cy + 1, button.isLocked(), 0x66000000); // bayangan
        drawLock(g, cx, cy, button.isLocked(), color);
        return hover;
    }

    /** Gembok 10 px lebar, tengahnya di (cx, cy). */
    private static void drawLock(GuiGraphics g, int cx, int cy, boolean locked, int color) {
        // badan gembok
        g.fill(cx - 5, cy - 1, cx + 5, cy + 6, color);
        if (locked) {
            // gagang tertutup: dua tiang + palang atas
            g.fill(cx - 3, cy - 6, cx - 1, cy - 1, color);
            g.fill(cx + 1, cy - 6, cx + 3, cy - 1, color);
            g.fill(cx - 3, cy - 7, cx + 3, cy - 5, color);
        } else {
            // gagang terbuka: terangkat, tiang kanan menggantung dan tidak menyentuh badan
            g.fill(cx - 3, cy - 9, cx - 1, cy - 1, color);
            g.fill(cx + 1, cy - 9, cx + 3, cy - 5, color);
            g.fill(cx - 3, cy - 10, cx + 3, cy - 8, color);
        }
        // lubang kunci (hanya untuk lapisan utama, bukan bayangan)
        if ((color >>> 24) == 0xFF) {
            g.fill(cx - 1, cy + 1, cx + 1, cy + 4, 0xFF1C2433);
        }
    }
}
