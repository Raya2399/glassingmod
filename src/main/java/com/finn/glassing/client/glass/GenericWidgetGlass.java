package com.finn.glassing.client.glass;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.TitleScreen;

/**
 * Kaca untuk widget di layar NON-container yang punya cara gambar sendiri:
 *  - tombol ikon (ImageButton): bahasa dan aksesibilitas di menu utama, dst.
 *  - kolom teks (EditBox): kotak pencarian daftar dunia, dst.
 *
 * Cara kerja: sebelum widget digambar, area di sekitarnya disalin ("before", jadi latar kaca).
 * Setelah digambar, area itu disalin lagi ("after"). Shader lalu mengganti piksel abu-abu/hitam latar
 * widget dengan kaca, dan membiarkan ikon berwarna serta teks. Hanya area kecil yang disalin.
 *
 * Layar container ditangani oleh WidgetRegistry/GlassContainerScreens, jadi dilewati di sini.
 */
public final class GenericWidgetGlass {

    /** Margin salinan "before": harus >= radius blur + refraksi kaca dasar (5 + 8 GUI pixel) + cadangan. */
    private static final float BEFORE_MARGIN_GUI = 18f;

    private static final FrameCapture BEFORE = new FrameCapture();
    private static final FrameCapture AFTER = new FrameCapture();

    private static final GlassStyle ICON = new GlassStyle();
    private static final GlassStyle FIELD = new GlassStyle();

    /** true kalau before() menyalin area untuk widget yang sedang digambar. */
    private static boolean pending;

    static {
        // tombol ikon: lingkaran/pil kaca
        ICON.cornerRadius = 10f;
        ICON.blurRadius = 1.5f;
        ICON.bevel = 4f;
        ICON.refraction = 3f;
        ICON.dispersion = 0.12f;
        ICON.tintStrength = 0.16f;
        ICON.rimStrength = 0.65f;
        ICON.rimWidth = 1.5f;

        // kolom teks: pil gelap tipis
        FIELD.cornerRadius = 99f; // dibatasi otomatis ke setengah tinggi => bentuk pil
        FIELD.tintR = 0.10f;
        FIELD.tintG = 0.12f;
        FIELD.tintB = 0.18f;
        FIELD.tintStrength = 0.30f;
        FIELD.rimStrength = 0.5f;
        FIELD.rimWidth = 1.5f;
    }

    private GenericWidgetGlass() {}

    private static boolean isIcon(AbstractWidget w) {
        // menu utama ditangani GlassPolicy / GlassImageButtonRenderer, bukan jalur ini
        return w instanceof ImageButton && !(Minecraft.getInstance().screen instanceof TitleScreen);
    }

    private static boolean isField(AbstractWidget w) {
        // kolom input chat tidak punya kotak sendiri, jadi dilewati
        return w instanceof EditBox && !(Minecraft.getInstance().screen instanceof ChatScreen);
    }

    /** Dipanggil di awal AbstractWidget.render. */
    public static void before(AbstractWidget w, GuiGraphics g) {
        pending = false;
        if (WidgetRegistry.isActive() || !w.visible || !GlassPolicy.supports(w)) {
            return;
        }
        if (!isIcon(w) && !isField(w)) {
            return;
        }
        BEFORE.grabRegion(g, w.getX() - 1, w.getY() - 1, w.getWidth() + 2, w.getHeight() + 2, BEFORE_MARGIN_GUI);
        pending = true;
    }

    /** Dipanggil di akhir AbstractWidget.render. */
    public static void after(AbstractWidget w, GuiGraphics g) {
        if (!pending) {
            return;
        }
        pending = false;
        AFTER.grabRegion(g, w.getX() - 2, w.getY() - 2, w.getWidth() + 4, w.getHeight() + 4, 2f);

        boolean field = isField(w);
        GlassContainerScreens.processStandalone(g, BEFORE, AFTER,
                w.getX(), w.getY(), w.getWidth(), w.getHeight(), field ? FIELD : ICON, field);
    }
}