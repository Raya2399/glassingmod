package com.finn.glassing.client.glass;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.io.IOException;
import java.util.List;

/**
 * Versi 10: GUI container (inventory, crafting table, furnace, chest, ...) jadi kaca melengkung.
 * Tab, tombol filter, petak resep, tombol buku, dan kolom pencarian ikut jadi kaca; sel kacanya
 * digambar DI BAWAH ikon (lewat shader), jadi ikon tetap tajam.
 *
 * Urutan tiap frame saat GUI container terbuka:
 *   1. ScreenEvent.Render.Pre                  -> simpan dunia bersih ("WORLD"), mulai pencatatan widget.
 *   2. ScreenEvent.BackgroundRendered          -> (opsional) hapus dim gelap vanilla.
 *   3. ContainerScreenEvent.Render.Background  -> panel vanilla baru selesai digambar:
 *        a. simpan frame ini ("PANEL_FRAME"),
 *        b. recipe book: panelnya diganti kaca melengkung,
 *        c. panel utama diganti kaca melengkung,
 *        d. kotak slot vanilla dibersihkan,
 *        e. widget khusus yang sudah tergambar (tab, petak resep, ...) dibersihkan,
 *        f. sel kaca melengkung digambar untuk tiap slot dan widget.
 *   4. Widget khusus yang tergambar SESUDAH langkah 3 (mis. tombol buku di crafting table)
 *      diproses begitu selesai digambar (lihat processLate).
 *
 * Tidak perlu didaftarkan manual.
 */
@Mod.EventBusSubscriber(modid = LiquidGlassShaders.MODID, value = Dist.CLIENT)
public final class GlassContainerScreens {

    /** true = hapus dim gelap vanilla di belakang GUI (seperti referensi). false = tetap redup. */
    private static final boolean REMOVE_VANILLA_DIM = true;

    /** Lebar pita tepi panel (GUI pixel) tempat garis vanilla dihapus. */
    private static final float BORDER_BAND = 4f;

    /** Lebar bingkai recipe book (GUI pixel). */
    private static final float RECIPE_BAND = 8f;

    /** Lebar pita tepi widget (tombol) tempat garis vanilla dihapus (GUI pixel). */
    private static final float WIDGET_BAND = 3f;

    /** Petak resep: garis putih/merah vanilla menjorok sampai ~3 px; item baru mulai ~5,5 px dari tepi. */
    private static final float TILE_BAND = 5f;

    /** Tab bulat: lebar cincin di dalam tepi lingkaran tempat garis vanilla masih dihapus (GUI pixel). */
    private static final float TAB_RING = 3.5f;

    /** Tombol ikon di layar non-container (menu utama dst.): lebar pita tepi tempat garis vanilla dihapus. */
    private static final float STANDALONE_BAND = 2.5f;

    /** Teks kuning di pojok kiri-atas untuk diagnosis. Ubah jadi false kalau sudah tidak perlu. */
    private static final boolean DEBUG_OVERLAY = false;

    private static final GlassStyle PANEL = new GlassStyle();
    private static final GlassStyle SLOT = new GlassStyle();
    private static final GlassStyle TAB = new GlassStyle();
    private static final GlassStyle TAB_SELECTED = new GlassStyle();
    private static final GlassStyle TILE = new GlassStyle();
    private static final GlassStyle ICON_BUTTON = new GlassStyle();
    private static final GlassStyle FIELD = new GlassStyle();
    private static final GlassStyle SCROLL_TRACK = new GlassStyle();
    private static final GlassStyle SCROLL_HANDLE = new GlassStyle();

    static {
        // panel besar
        PANEL.cornerRadius = 9f;
        PANEL.blurRadius = 5f;
        PANEL.bevel = 8f;
        PANEL.refraction = 8f;
        PANEL.dispersion = 0.2f;
        PANEL.saturation = 1.1f;
        PANEL.tintR = 0.92f;
        PANEL.tintG = 0.95f;
        PANEL.tintB = 1.0f;
        PANEL.tintStrength = 0.14f;   // makin kecil makin bening; naikkan kalau teks label gelap sulit dibaca
        PANEL.rimStrength = 0.7f;
        PANEL.rimWidth = 2.5f;

        // sel slot kecil
        SLOT.cornerRadius = 5f;
        SLOT.blurRadius = 1.5f;
        SLOT.bevel = 4f;
        SLOT.refraction = 3f;
        SLOT.dispersion = 0.1f;
        SLOT.saturation = 1.05f;
        SLOT.tintStrength = 0.12f;
        SLOT.rimStrength = 0.5f;
        SLOT.rimWidth = 1.5f;

        // tab recipe book (tidak terpilih / terpilih)
        TAB.cornerRadius = 7f;
        TAB.blurRadius = 1.5f;
        TAB.bevel = 4f;
        TAB.refraction = 3f;
        TAB.dispersion = 0.1f;
        TAB.tintStrength = 0.12f;
        TAB.rimStrength = 0.5f;
        TAB.rimWidth = 1.5f;

        TAB_SELECTED.cornerRadius = 7f;
        TAB_SELECTED.blurRadius = 1.5f;
        TAB_SELECTED.bevel = 5f;
        TAB_SELECTED.refraction = 4f;
        TAB_SELECTED.dispersion = 0.15f;
        TAB_SELECTED.tintStrength = 0.32f;
        TAB_SELECTED.rimStrength = 0.9f;
        TAB_SELECTED.rimWidth = 2f;

        // petak resep dan tombol buku
        TILE.cornerRadius = 5f;
        TILE.blurRadius = 1.5f;
        TILE.bevel = 4f;
        TILE.refraction = 3f;
        TILE.dispersion = 0.1f;
        TILE.tintStrength = 0.14f;
        TILE.rimStrength = 0.5f;
        TILE.rimWidth = 1.5f;

        ICON_BUTTON.cornerRadius = 6f;
        ICON_BUTTON.blurRadius = 1.5f;
        ICON_BUTTON.bevel = 4f;
        ICON_BUTTON.refraction = 3f;
        ICON_BUTTON.dispersion = 0.12f;
        ICON_BUTTON.tintStrength = 0.18f;
        ICON_BUTTON.rimStrength = 0.65f;
        ICON_BUTTON.rimWidth = 1.5f;

        // kolom pencarian: pil gelap tipis (seperti lekukan di kaca)
        FIELD.cornerRadius = 99f;     // dibatasi otomatis ke setengah tinggi => bentuk pil
        FIELD.tintR = 0.10f;
        FIELD.tintG = 0.12f;
        FIELD.tintB = 0.18f;
        FIELD.tintStrength = 0.30f;
        FIELD.rimStrength = 0.5f;
        FIELD.rimWidth = 1.5f;

        // scrollbar creative: alur gelap tipis + gagang terang
        SCROLL_TRACK.cornerRadius = 7f;
        SCROLL_TRACK.tintR = 0.10f;
        SCROLL_TRACK.tintG = 0.12f;
        SCROLL_TRACK.tintB = 0.18f;
        SCROLL_TRACK.tintStrength = 0.28f;
        SCROLL_TRACK.rimStrength = 0.4f;
        SCROLL_TRACK.rimWidth = 1.5f;

        SCROLL_HANDLE.cornerRadius = 5f;
        SCROLL_HANDLE.tintStrength = 0.30f;
        SCROLL_HANDLE.rimStrength = 0.9f;
        SCROLL_HANDLE.rimWidth = 1.5f;
    }

    private static final FrameCapture WORLD = new FrameCapture();
    private static final FrameCapture PANEL_FRAME = new FrameCapture();

    private static ShaderInstance panelShader;

    /** Tangkapan yang dipakai helper gambar. Normalnya WORLD/PANEL_FRAME; ditukar sementara oleh processStandalone. */
    private static FrameCapture worldRef = WORLD;
    private static FrameCapture panelRef = PANEL_FRAME;

    /** Kotak panel utama dan recipe book frame ini (GUI pixel): {x, y, w, h}. null = tidak ada. */
    private static int[] mainRect;
    private static int[] recipeRect;

    private GlassContainerScreens() {}

    @SubscribeEvent
    public static void onScreenRenderPre(ScreenEvent.Render.Pre event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> && GlassPolicy.supports(event.getScreen())) {
            WORLD.grab(event.getGuiGraphics());
            mainRect = null;
            recipeRect = null;
            WidgetRegistry.begin();
        }
    }

    @SubscribeEvent
    public static void onScreenRenderPost(ScreenEvent.Render.Post event) {
        WidgetRegistry.end();
    }

    @SubscribeEvent
    public static void onBackgroundRendered(ScreenEvent.BackgroundRendered event) {
        if (REMOVE_VANILLA_DIM && event.getScreen() instanceof AbstractContainerScreen<?>
                && GlassPolicy.supports(event.getScreen())) {
            WORLD.restore(event.getGuiGraphics());
        }
    }

    @SubscribeEvent
    public static void onContainerBackground(ContainerScreenEvent.Render.Background event) {
        if (event.getContainerScreen() instanceof GlassBeaconScreen
                || !GlassPolicy.supports(event.getContainerScreen())) {
            return; // beacon menggambar kacanya sendiri; layar mod lain dibiarkan
        }
        if (DEBUG_OVERLAY) {
            drawDebug(event.getGuiGraphics(), event.getContainerScreen());
        }

        ShaderInstance shader = panelShader;
        if (shader == null || !WORLD.ready()) {
            return; // shader gagal dimuat: tampil vanilla biasa
        }

        GuiGraphics g = event.getGuiGraphics();
        AbstractContainerScreen<?> screen = event.getContainerScreen();

        int left = screen.getGuiLeft();
        int top = screen.getGuiTop();
        int w = screen.getXSize();
        int h = screen.getYSize();
        mainRect = new int[]{left, top, w, h};

        // a) simpan frame yang sudah berisi panel vanilla (dan recipe book kalau terbuka)
        PANEL_FRAME.grab(g);

        // b) recipe book: ganti panelnya jadi kaca (hanya mode lebar; di mode sempit ia menimpa inventory)
        recipeRect = null;
        if (screen instanceof RecipeUpdateListener listener
                && listener.getRecipeBookComponent().isVisible()
                && screen.width >= 379) {
            int rx = (screen.width - 147) / 2 - 86;
            int ry = (screen.height - 166) / 2;
            recipeRect = new int[]{rx, ry, 147, 166};
            setupPanelShader(shader, rx, ry, 147, 166, RECIPE_BAND);
            drawPass(g, shader, rx, ry, 147, 166, 3f);
        }

        // c) panel utama: ganti isi abu-abu + garis tepi dengan kaca melengkung
        setupPanelShader(shader, left, top, w, h, BORDER_BAND);
        drawPass(g, shader, left, top, w, h, 0f);

        // d) bersihkan kotak slot vanilla (garis, bayangan, isi gelap)
        for (Slot slot : screen.getMenu().slots) {
            if (!slot.isActive()) continue;
            float[] r = slotRect(left, top, slot);
            drawPass(g, shader, r[0], r[1], r[2], r[3], 1f);
        }
        if (screen instanceof InventoryScreen) {
            // kotak tempat model player di inventory survival (perkiraan posisi vanilla)
            drawPass(g, shader, left + 25, top + 7, 51, 72, 1f);
        }
        if (screen instanceof CreativeModeInventoryScreen) {
            // kotak hitam model player di tab inventory creative (34x45, terukur dari screenshot).
            // Hanya dihapus kalau piksel probe di dalamnya hitam, jadi tab item biasa tidak terpengaruh.
            setProbe(shader, left + 75, top + 8);
            drawPass(g, shader, left + 71, top + 4, 36, 47, 2f);
        }

        // e) widget khusus (tab, tombol filter, petak resep) yang sudah tergambar sebelum event ini
        List<WidgetRegistry.Entry> early = WidgetRegistry.drain();
        for (WidgetRegistry.Entry e : early) {
            eraseWidget(g, shader, e);
        }

        // f) sel slot kaca melengkung. Capture ulang supaya sel "melihat" panel kaca di belakangnya.
        //    (sel widget sudah dibuat di eraseWidget, di bawah ikonnya)
        LiquidGlass.captureBackground(g);
        for (Slot slot : screen.getMenu().slots) {
            if (!slot.isActive()) continue;
            float[] r = slotRect(left, top, slot);
            LiquidGlass.draw(g, r[0], r[1], r[2], r[3], SLOT);
        }

        // widget yang tergambar sesudah ini diproses lewat processLate
        WidgetRegistry.markBackgroundDone();

        // search bar creative dan rename bar anvil
        GlassTextFields.draw(g, screen);
    }

    static boolean shaderReady() {
        return panelShader != null;
    }

    /** Mengganti apa pun di dalam kotak ini (di atas panel utama) dengan pil kaca. */
    static void drawPill(GuiGraphics g, int x, int y, int w, int h, GlassStyle cell) {
        ShaderInstance shader = panelShader;
        if (shader == null || mainRect == null || !WORLD.ready()) {
            return;
        }
        g.flush();
        float scale = guiScale();
        setupPanelShader(shader, mainRect[0], mainRect[1], mainRect[2], mainRect[3], 0f);
        setBandRect(shader, x, y, w, h);
        setCellRect(shader, x, y, w, h);
        setCell(shader, cell, h * 0.5f * scale, scale);
        drawPass(g, shader, x, y, w, h, 7f);
        resetCell(shader);
    }

    /**
     * Dipakai GenericWidgetGlass untuk widget di layar NON-container (menu utama, daftar dunia, dst.).
     * "before" = frame sebelum widget digambar (latar untuk kaca), "after" = frame sesudahnya
     * (berisi tampilan vanilla widget). field = true untuk kolom teks, false untuk tombol ikon.
     */
    static void processStandalone(GuiGraphics g, FrameCapture before, FrameCapture after,
                                  int x, int y, int w, int h, GlassStyle cell, boolean field) {
        ShaderInstance shader = panelShader;
        if (shader == null || !before.ready() || !after.ready()) {
            return;
        }
        FrameCapture prevWorld = worldRef;
        FrameCapture prevPanel = panelRef;
        worldRef = before;
        panelRef = after;
        try {
            // area: widget + margin 1 px (garis vanilla kadang keluar 1 px)
            int ex = x - 1;
            int ey = y - 1;
            int ew = w + 2;
            int eh = h + 2;
            float scale = guiScale();
            float radiusGui = Math.min(cell.cornerRadius, Math.min(ew, eh) * 0.5f);

            // di luar panel: bentuk dasar kaca = bentuk sel, supaya tidak ada tepi ganda
            setupPanelShader(shader, ex, ey, ew, eh, STANDALONE_BAND, radiusGui);
            setBandRect(shader, ex, ey, ew, eh);
            setCellRect(shader, ex, ey, ew, eh);
            setCell(shader, cell, radiusGui * scale, scale);
            if (!field) {
                setFillProbe(shader, x + 3, y + 3);
            }
            drawPass(g, shader, ex, ey, ew, eh, field ? 4f : 6f);
            resetCell(shader);
        } finally {
            worldRef = prevWorld;
            panelRef = prevPanel;
        }
    }

    /** Memproses satu widget khusus yang tergambar SESUDAH panel kaca (mis. tombol buku di crafting table). */
    public static void processLate(GuiGraphics g, WidgetRegistry.Entry e) {
        ShaderInstance shader = panelShader;
        if (shader == null || !WORLD.ready()) {
            return;
        }
        PANEL_FRAME.grab(g); // frame saat ini, sudah berisi widget ini
        eraseWidget(g, shader, e);
    }

    /**
     * Ganti tampilan vanilla sebuah elemen GUI dengan kaca. Shader hanya menyentuh piksel abu-abu
     * vanilla (isi + garis tepi); ikon, X merah, dan tepi merah dibiarkan sehingga tetap tajam.
     */
    private static void eraseWidget(GuiGraphics g, ShaderInstance shader, WidgetRegistry.Entry e) {
        switch (e.kind()) {
            case RECIPE_TAB, CREATIVE_TAB_TOP, CREATIVE_TAB_BOTTOM -> eraseCircleTab(g, shader, e);
            case SCROLL_HANDLE -> eraseScroller(g, shader, e);
            default -> eraseRectWidget(g, shader, e);
        }
    }

    /** Petak resep, tombol, dan kolom pencarian: sel persegi membulat. */
    private static void eraseRectWidget(GuiGraphics g, ShaderInstance shader, WidgetRegistry.Entry e) {
        // Kotak area: widget + margin 1 px (garis vanilla kadang keluar 1 px).
        int x = e.x() - 1;
        int y = e.y() - 1;
        int w = e.w() + 2;
        int h = e.h() + 2;

        GlassStyle cell = cellStyle(e);
        float scale = guiScale();
        float cellRadiusGui = Math.min(cell.cornerRadius, Math.min(w, h) * 0.5f);

        int[] p = parentRect(x, y, w, h);
        boolean standalone = p[0] == x && p[1] == y && p[2] == w && p[3] == h;
        // widget di luar panel: bentuk dasarnya sama dengan sel supaya tidak ada tepi ganda
        float band = e.kind() == WidgetRegistry.Kind.TILE ? TILE_BAND : WIDGET_BAND;
        setupPanelShader(shader, p[0], p[1], p[2], p[3], band, standalone ? cellRadiusGui : -1f);
        setBandRect(shader, x, y, w, h);
        setCellRect(shader, x, y, w, h);
        setCell(shader, cell, cellRadiusGui * scale, scale);
        if (e.kind() == WidgetRegistry.Kind.TILE) {
            // titik isi petak (di sisi kiri, di luar ikon): abu-abu 106 = resep belum bisa dibuat
            setTileProbe(shader, e.x() + 3, e.y() + 12);
        }
        float mode = 3f;
        if (e.kind() == WidgetRegistry.Kind.FIELD) {
            mode = 4f;
        } else if (e.kind() == WidgetRegistry.Kind.BEACON_BUTTON) {
            mode = 6f; // warna isi tombol beacon bervariasi per keadaan: dibaca dari titik isi
            setFillProbe(shader, e.x() + 3, e.y() + 3);
        }
        drawPass(g, shader, x, y, w, h, mode);

        resetCell(shader);
    }

    /**
     * Tab (recipe book dan creative inventory): sel berbentuk LINGKARAN di belakang ikon.
     * Bagian tab yang menumpuk panel diganti kaca panel (supaya tepi panel tidak berlubang),
     * sisanya menjadi lingkaran kaca; sudut persegi vanilla di luar lingkaran dikembalikan jadi dunia.
     */
    private static void eraseCircleTab(GuiGraphics g, ShaderInstance shader, WidgetRegistry.Entry e) {
        // T = kotak area tab (+ margin), C = lingkaran (kotak pembatas), semua dalam GUI pixel
        int tx = 0;
        int ty = 0;
        int tw = 0;
        int th = 0;
        int cx = 0;
        int cy = 0;
        int cd = 0;
        switch (e.kind()) {
            case RECIPE_TAB -> {
                // 35x27, ikon di sisi kiri. Tab terpilih digambar vanilla 2 px lebih ke kiri, tapi lingkaran
                // sengaja TIDAK digeser supaya semua tab sejajar (ikonnya dikoreksi di RecipeBookTabButtonMixin)
                tx = e.x() - 3;
                ty = e.y() - 1;
                tw = e.w() + 4;
                th = e.h() + 2;
                cd = e.h();
                cx = e.x() + 3;
                cy = e.y();
            }
            case CREATIVE_TAB_TOP -> {
                // 26x32, bagian bawah 4 px tersembunyi di belakang panel
                tx = e.x() - 1;
                ty = e.y() - 1;
                tw = e.w() + 2;
                th = e.h() + 2;
                cd = 26;
                cx = e.x();
                cy = e.y() + 2;
            }
            default -> {
                // CREATIVE_TAB_BOTTOM: 26x32, bagian atas 4 px tersembunyi di belakang panel
                tx = e.x() - 1;
                ty = e.y() - 1;
                tw = e.w() + 2;
                th = e.h() + 2;
                cd = 26;
                cx = e.x();
                cy = e.y() + 4;
            }
        }

        GlassStyle cell = e.selected() ? TAB_SELECTED : TAB;
        float scale = guiScale();
        float radiusGui = cd * 0.5f;

        int[] panel = overlappingPanel(tx, ty, tw, th);
        if (panel != null) {
            // A) bagian yang menumpuk panel -> kaca panel
            int[] inter = intersect(tx, ty, tw, th, panel);
            setupPanelShader(shader, panel[0], panel[1], panel[2], panel[3], WIDGET_BAND, -1f);
            setBandRect(shader, tx, ty, tw, th);
            drawPass(g, shader, inter[0], inter[1], inter[2], inter[3], 3f);
        }

        // B) sisanya -> lingkaran kaca (area panel dilewati supaya tidak menimpa pass A)
        setupPanelShader(shader, cx, cy, cd, cd, TAB_RING, radiusGui);
        setBandRect(shader, tx, ty, tw, th);
        setCellRect(shader, cx, cy, cd, cd);
        setCell(shader, cell, radiusGui * scale, scale);
        if (panel != null) {
            setExclude(shader, panel);
        }
        drawPass(g, shader, tx, ty, tw, th, 5f);

        resetCell(shader);
    }

    /**
     * Scrollbar creative: alur (track) di panel utama dan gagang (handle). Alur dibersihkan dulu dengan
     * gagang dikecualikan, lalu gagang dibersihkan sendiri. Garis genggam di tengah gagang dibiarkan.
     */
    private static void eraseScroller(GuiGraphics g, ShaderInstance shader, WidgetRegistry.Entry e) {
        if (mainRect == null) {
            return;
        }
        float scale = guiScale();

        // 1) alur: x ikut gagang (gagang menjorok ~1 px ke dalam alur), y mengikuti panel (vanilla: top + 18)
        int trackX = e.x() - 1;
        int trackY = mainRect[1] + 18;
        int trackW = 14;
        int trackH = 113;
        int ex = trackX - 2;
        int ey = trackY - 2;
        int ew = trackW + 4;
        int eh = trackH + 4;
        setupPanelShader(shader, mainRect[0], mainRect[1], mainRect[2], mainRect[3], WIDGET_BAND, -1f);
        setBandRect(shader, ex, ey, ew, eh);
        setCellRect(shader, trackX, trackY, trackW, trackH);
        setCell(shader, SCROLL_TRACK, Math.min(SCROLL_TRACK.cornerRadius, trackW * 0.5f) * scale, scale);
        setExclude(shader, new int[]{e.x(), e.y(), e.w(), e.h()}); // gagang diproses terpisah
        drawPass(g, shader, ex, ey, ew, eh, 1f);
        resetCell(shader);

        // 2) gagang
        int x = e.x() - 1;
        int y = e.y() - 1;
        int w = e.w() + 2;
        int h = e.h() + 2;
        float r = Math.min(SCROLL_HANDLE.cornerRadius, Math.min(w, h) * 0.5f);
        setupPanelShader(shader, mainRect[0], mainRect[1], mainRect[2], mainRect[3], WIDGET_BAND, -1f);
        setBandRect(shader, x, y, w, h);
        setCellRect(shader, x, y, w, h);
        setCell(shader, SCROLL_HANDLE, r * scale, scale);
        // aktif: hanya isi + tepi (garis genggam tetap). Nonaktif: ikut hapus abu-abu tengah.
        drawPass(g, shader, x, y, w, h, e.selected() ? 0f : 3f);
        resetCell(shader);
    }

    private static GlassStyle cellStyle(WidgetRegistry.Entry e) {
        return switch (e.kind()) {
            case TILE -> TILE;
            case ICON_BUTTON -> ICON_BUTTON;
            case FIELD -> FIELD;
            case SCROLL_HANDLE -> SCROLL_HANDLE;
            case BEACON_BUTTON -> ICON_BUTTON;
            default -> e.selected() ? TAB_SELECTED : TAB; // tombol filter (TOGGLE) dan tab
        };
    }

    private static void setCell(ShaderInstance shader, GlassStyle c, float radiusPx, float scale) {
        shader.safeGetUniform("CellTint").set(c.tintR, c.tintG, c.tintB, c.tintStrength);
        shader.safeGetUniform("CellStyle").set(radiusPx, c.rimStrength, c.rimWidth * scale);
    }

    private static void resetCell(ShaderInstance shader) {
        shader.safeGetUniform("CellStyle").set(0f, 0f, 0f); // jangan bocor ke pass berikutnya
        shader.safeGetUniform("ExcludeRect").set(0f, 0f, 0f, 0f);
        shader.safeGetUniform("TileProbe").set(0f, 0f);
        shader.safeGetUniform("FillProbe").set(0f, 0f);
    }

    private static void setCellRect(ShaderInstance shader, int x, int y, int w, int h) {
        float scale = guiScale();
        float fbH = (float) worldRef.height();
        shader.safeGetUniform("CellRect").set(x * scale, fbH - (y + h) * scale, w * scale, h * scale);
    }

    private static void setExclude(ShaderInstance shader, int[] r) {
        float scale = guiScale();
        float fbH = (float) worldRef.height();
        shader.safeGetUniform("ExcludeRect").set(r[0] * scale, fbH - (r[1] + r[3]) * scale, r[2] * scale, r[3] * scale);
    }

    private static float guiScale() {
        return (float) Minecraft.getInstance().getWindow().getGuiScale();
    }

    /**
     * Panel induk widget. Widget di dalam panel memakai bentuk panel itu supaya warna kacanya
     * menyatu. Widget di luar panel memakai bentuk dirinya sendiri.
     */
    private static int[] parentRect(int x, int y, int w, int h) {
        int cx = x + w / 2;
        int cy = y + h / 2;
        if (recipeRect != null && contains(recipeRect, cx, cy)) {
            return recipeRect;
        }
        if (mainRect != null && contains(mainRect, cx, cy)) {
            return mainRect;
        }
        return new int[]{x, y, w, h};
    }

    /** Panel (recipe book atau utama) yang tumpang tindih dengan kotak ini, atau null. */
    private static int[] overlappingPanel(int x, int y, int w, int h) {
        if (recipeRect != null && intersects(recipeRect, x, y, w, h)) {
            return recipeRect;
        }
        if (mainRect != null && intersects(mainRect, x, y, w, h)) {
            return mainRect;
        }
        return null;
    }

    private static boolean intersects(int[] r, int x, int y, int w, int h) {
        return x < r[0] + r[2] && x + w > r[0] && y < r[1] + r[3] && y + h > r[1];
    }

    private static int[] intersect(int x, int y, int w, int h, int[] r) {
        int x0 = Math.max(x, r[0]);
        int y0 = Math.max(y, r[1]);
        int x1 = Math.min(x + w, r[0] + r[2]);
        int y1 = Math.min(y + h, r[1] + r[3]);
        return new int[]{x0, y0, x1 - x0, y1 - y0};
    }

    private static boolean contains(int[] r, int x, int y) {
        return x >= r[0] && x < r[0] + r[2] && y >= r[1] && y < r[1] + r[3];
    }

    private static void drawDebug(GuiGraphics g, AbstractContainerScreen<?> screen) {
        boolean recipe = screen instanceof RecipeUpdateListener l && l.getRecipeBookComponent().isVisible();
        String text = "LiquidGlass v10 | " + screen.getClass().getSimpleName()
                + " | shader=" + (panelShader != null ? "OK" : "NULL")
                + " | recipeBook=" + recipe
                + " | creative=" + (screen instanceof CreativeModeInventoryScreen)
                + " | elemen=" + WidgetRegistry.pendingCount();
        g.drawString(Minecraft.getInstance().font, text, 4, 4, 0xFFFFFF55);
    }

    /** Kotak sel slot dalam GUI pixel: {x, y, w, h}. Slot hasil (crafting/furnace) lebih besar di vanilla. */
    private static float[] slotRect(int left, int top, Slot slot) {
        float x = left + slot.x - 1;
        float y = top + slot.y - 1;
        if (slot instanceof ResultSlot || slot instanceof FurnaceResultSlot) {
            return new float[]{x - 4, y - 4, 26, 26};
        }
        return new float[]{x, y, 18, 18};
    }

    private static void setupPanelShader(ShaderInstance shader, int left, int top, int w, int h, float bandGui) {
        setupPanelShader(shader, left, top, w, h, bandGui, -1f);
    }

    /**
     * Mengatur uniform shader. Bentuk kaca = (left, top, w, h); BandRect diset sama (ubah dengan setBandRect).
     * cornerGui < 0 = pakai radius sudut PANEL.
     */
    private static void setupPanelShader(ShaderInstance shader, int left, int top, int w, int h, float bandGui, float cornerGui) {
        float scale = (float) Minecraft.getInstance().getWindow().getGuiScale();
        float fbH = (float) worldRef.height();
        float pw = w * scale;
        float ph = h * scale;
        float x0 = left * scale;
        float y0 = fbH - (top + h) * scale;   // origin kiri-bawah seperti gl_FragCoord
        float maxR = Math.min(pw, ph) * 0.5f;

        shader.safeGetUniform("ScreenSize").set((float) worldRef.width(), (float) worldRef.height());
        shader.safeGetUniform("PanelRect").set(x0, y0, pw, ph);
        shader.safeGetUniform("BandRect").set(x0, y0, pw, ph);
        float cornerPx = (cornerGui >= 0f ? cornerGui : PANEL.cornerRadius) * scale;
        shader.safeGetUniform("CornerRadius").set(Math.min(cornerPx, maxR));
        shader.safeGetUniform("BlurRadius").set(PANEL.blurRadius * scale);
        shader.safeGetUniform("Bevel").set(Math.max(1f, Math.min(PANEL.bevel * scale, maxR)));
        shader.safeGetUniform("Refraction").set(PANEL.refraction * scale);
        shader.safeGetUniform("Dispersion").set(PANEL.dispersion);
        shader.safeGetUniform("Saturation").set(PANEL.saturation);
        shader.safeGetUniform("Tint").set(PANEL.tintR, PANEL.tintG, PANEL.tintB, PANEL.tintStrength);
        shader.safeGetUniform("RimStrength").set(PANEL.rimStrength);
        shader.safeGetUniform("RimWidth").set(PANEL.rimWidth * scale);
        shader.safeGetUniform("SpecPower").set(PANEL.specPower);
        shader.safeGetUniform("LightDir").set(Mth.cos(PANEL.lightAngle), Mth.sin(PANEL.lightAngle));
        shader.safeGetUniform("BorderBand").set(bandGui * scale);
        shader.safeGetUniform("CellStyle").set(0f, 0f, 0f); // tanpa sel (diaktifkan khusus oleh eraseWidget)
        shader.safeGetUniform("ExcludeRect").set(0f, 0f, 0f, 0f);
        shader.safeGetUniform("TileProbe").set(0f, 0f);
        shader.safeGetUniform("FillProbe").set(0f, 0f);
    }

    /** Kotak tempat pita tepi dihitung (kotak widget). */
    private static void setBandRect(ShaderInstance shader, int x, int y, int w, int h) {
        float scale = (float) Minecraft.getInstance().getWindow().getGuiScale();
        float fbH = (float) worldRef.height();
        shader.safeGetUniform("BandRect").set(x * scale, fbH - (y + h) * scale, w * scale, h * scale);
    }

    /** Titik isi latar tombol (GUI pixel) yang warnanya dibaca shader pada Mode 6. */
    private static void setFillProbe(ShaderInstance shader, int gx, int gy) {
        float scale = guiScale();
        float fbH = (float) worldRef.height();
        shader.safeGetUniform("FillProbe").set((gx + 0.5f) * scale, fbH - (gy + 0.5f) * scale);
    }

    /** Titik isi petak resep (GUI pixel) yang dicek shader untuk mengetahui apakah resep bisa dibuat. */
    private static void setTileProbe(ShaderInstance shader, int gx, int gy) {
        float scale = guiScale();
        float fbH = (float) worldRef.height();
        shader.safeGetUniform("TileProbe").set((gx + 0.5f) * scale, fbH - (gy + 0.5f) * scale);
    }

    /** Menentukan piksel GUI (gx, gy) yang dicek shader pada Mode 2. */
    private static void setProbe(ShaderInstance shader, int gx, int gy) {
        float scale = (float) Minecraft.getInstance().getWindow().getGuiScale();
        float fbH = (float) worldRef.height();
        shader.safeGetUniform("Probe").set((gx + 0.5f) * scale, fbH - (gy + 0.5f) * scale);
    }

    /** Menggambar satu quad shader di area (GUI pixel). mode 0 = panel, 1 = slot, 2 = slot bersyarat, 3 = recipe book/widget, 4 = kolom teks, 5 = tab bulat. */
    private static void drawPass(GuiGraphics g, ShaderInstance shader, float x, float y, float w, float h, float mode) {
        shader.safeGetUniform("Mode").set(mode);

        Matrix4f m = g.pose().last().pose();

        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, worldRef.textureId());
        RenderSystem.setShaderTexture(1, panelRef.textureId());

        BufferBuilder buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        buf.vertex(m, x,     y,     0f).uv(0f, 0f).color(255, 255, 255, 255).endVertex();
        buf.vertex(m, x,     y + h, 0f).uv(0f, 1f).color(255, 255, 255, 255).endVertex();
        buf.vertex(m, x + w, y + h, 0f).uv(1f, 1f).color(255, 255, 255, 255).endVertex();
        buf.vertex(m, x + w, y,     0f).uv(1f, 0f).color(255, 255, 255, 255).endVertex();
        BufferUploader.drawWithShader(buf.end());

        RenderSystem.enableDepthTest();
    }

    /** Mendaftarkan shader liquid_panel (event ini ada di MOD event bus). */
    @Mod.EventBusSubscriber(modid = LiquidGlassShaders.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ShaderRegistration {
        private ShaderRegistration() {}

        @SubscribeEvent
        public static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(
                    new ShaderInstance(
                            event.getResourceProvider(),
                            new ResourceLocation(LiquidGlassShaders.MODID, "liquid_panel"),
                            DefaultVertexFormat.POSITION_TEX_COLOR),
                    shader -> panelShader = shader);
        }
    }
}
