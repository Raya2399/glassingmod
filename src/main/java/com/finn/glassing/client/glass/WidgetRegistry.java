package com.finn.glassing.client.glass;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.StateSwitchingButton;
import net.minecraft.client.gui.screens.recipebook.RecipeBookTabButton;
import net.minecraft.client.gui.screens.recipebook.RecipeButton;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * Mencatat elemen GUI khusus yang digambar di layar container tiap frame:
 *  - tab recipe book (jadi lingkaran), tombol filter, petak resep, tombol buku, kolom pencarian
 *    (widget, dicatat lewat AbstractWidgetMixin)
 *  - tab creative inventory di atas dan bawah panel (bukan widget; dicatat lewat GuiGraphicsMixin
 *    saat tekstur tab digambar)
 *
 * Elemen yang sudah tergambar sebelum panel kaca dibuat ("early") diproses sekaligus oleh
 * GlassContainerScreens. Elemen yang tergambar sesudahnya ("late") diproses begitu selesai digambar.
 */
public final class WidgetRegistry {

    public enum Kind { RECIPE_TAB, CREATIVE_TAB_TOP, CREATIVE_TAB_BOTTOM, TOGGLE, TILE, ICON_BUTTON, FIELD, SCROLL_HANDLE, BEACON_BUTTON }

    public record Entry(Kind kind, int x, int y, int w, int h, boolean selected) {}

    private static final ResourceLocation CREATIVE_TABS =
            new ResourceLocation("textures/gui/container/creative_inventory/tabs.png");

    private static final List<Entry> PENDING = new ArrayList<>();
    private static boolean active;
    private static boolean backgroundDone;

    private WidgetRegistry() {}

    /** Mulai frame baru GUI container. */
    public static void begin() {
        PENDING.clear();
        active = true;
        backgroundDone = false;
    }

    /** Frame GUI selesai. */
    public static void end() {
        PENDING.clear();
        active = false;
        backgroundDone = false;
    }

    /** Dipanggil setelah panel kaca utama selesai digambar. Elemen berikutnya dianggap "late". */
    public static void markBackgroundDone() {
        backgroundDone = true;
    }

    /** true selama layar container sedang digambar (pipeline container aktif). */
    public static boolean isActive() {
        return active;
    }

    /** Jumlah elemen yang menunggu diproses (untuk teks diagnosis). */
    public static int pendingCount() {
        return PENDING.size();
    }

    /** Ambil semua entri yang belum diproses lalu kosongkan daftar. */
    public static List<Entry> drain() {
        List<Entry> copy = new ArrayList<>(PENDING);
        PENDING.clear();
        return copy;
    }

    /** Dipanggil di awal AbstractWidget.render. */
    public static void record(AbstractWidget w) {
        if (!active || !w.visible || !GlassPolicy.supports(w)) {
            return;
        }
        Kind kind;
        boolean selected = false;
        if (w instanceof RecipeBookTabButton t) {
            kind = Kind.RECIPE_TAB;
            selected = t.isStateTriggered();
        } else if (w instanceof StateSwitchingButton s) {
            kind = Kind.TOGGLE; // tombol filter "hanya yang bisa dibuat"
            selected = s.isStateTriggered();
        } else if (w instanceof RecipeButton) {
            kind = Kind.TILE;
        } else if (w instanceof ImageButton && w.getWidth() == 20 && w.getHeight() == 18) {
            kind = Kind.ICON_BUTTON; // tombol buku resep
        } else if (w instanceof EditBox) {
            kind = Kind.FIELD; // kolom pencarian
        } else if (w instanceof AbstractButton && w.getClass().getName().contains("inventory.BeaconScreen")) {
            kind = Kind.BEACON_BUTTON; // tombol beacon (centang, X, ikon efek): class privat di BeaconScreen
        } else {
            return;
        }
        PENDING.add(new Entry(kind, w.getX(), w.getY(), w.getWidth(), w.getHeight(), selected));
    }

    /**
     * Dipanggil dari GuiGraphicsMixin setiap kali sebuah tekstur digambar (blit 7 argumen).
     * Mengenali dua elemen creative inventory dari tabs.png:
     *  - tab: sprite 26x32. Baris atas v=0 (biasa) / v=32 (terpilih); baris bawah v=64 / v=96.
     *  - gagang scrollbar: sprite 12x15 di u=232 (aktif) atau u=244 (nonaktif), v=0.
     */
    public static void recordBlit(ResourceLocation atlas, int x, int y, int u, int v, int w, int h) {
        if (!active) {
            return;
        }
        boolean tab = w == 26 && h == 32;
        boolean scroller = w == 12 && h == 15 && v == 0 && (u == 232 || u == 244);
        if ((!tab && !scroller) || !CREATIVE_TABS.equals(atlas)) {
            return;
        }
        if (tab) {
            boolean selected = (v % 64) >= 32;
            Kind kind = v >= 64 ? Kind.CREATIVE_TAB_BOTTOM : Kind.CREATIVE_TAB_TOP;
            PENDING.add(new Entry(kind, x, y, w, h, selected));
        } else {
            PENDING.add(new Entry(Kind.SCROLL_HANDLE, x, y, w, h, u == 232)); // selected = aktif
        }
    }

    /** Dipanggil di akhir AbstractWidget.render. Memproses widget "late" langsung setelah digambar. */
    public static void afterRender(AbstractWidget w, GuiGraphics g) {
        if (!active || !backgroundDone || PENDING.isEmpty()) {
            return;
        }
        int last = PENDING.size() - 1;
        Entry e = PENDING.get(last);
        if (e.x() == w.getX() && e.y() == w.getY() && e.w() == w.getWidth() && e.h() == w.getHeight()) {
            PENDING.remove(last);
            GlassContainerScreens.processLate(g, e);
        }
    }
}
