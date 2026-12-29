package com.finn.glassing.client.glass;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Search bar creative dan rename bar anvil berbentuk pil kaca sesuai desain.
 * EditBox vanilla tetap menangani ketikan; hanya gambarnya yang diganti (lihat AbstractWidgetMixin).
 */
@Mod.EventBusSubscriber(modid = LiquidGlassShaders.MODID, value = Dist.CLIENT)
public final class GlassTextFields {

    private static final int CURSOR = 0xFF5BD0F5;
    private static final int SELECTION = 0x665BD0F5;

    private static final GlassStyle PILL = new GlassStyle();

    static {
        PILL.tintR = 0.16f;
        PILL.tintG = 0.18f;
        PILL.tintB = 0.22f;
        PILL.tintStrength = 0.45f;
        PILL.rimStrength = 0.9f;
        PILL.rimWidth = 1.5f;
    }

    /** Geseran teks (GUI px) kalau isinya lebih panjang dari pil. */
    private static final Map<EditBox, Integer> SCROLL = new WeakHashMap<>();

    private GlassTextFields() {}

    /** true kalau EditBox ini digambar oleh kelas ini, bukan oleh vanilla. */
    public static boolean handles(EditBox box) {
        Screen screen = Minecraft.getInstance().screen;
        return (screen instanceof AnvilScreen || screen instanceof CreativeModeInventoryScreen)
                && GlassPolicy.supports(screen)
                && GlassContainerScreens.shaderReady()
                && screen.children().contains(box);
    }

    /** true kalau judul tab creative harus disembunyikan karena tertutup search bar. */
    public static boolean hidesTitle(Screen screen) {
        for (GuiEventListener child : screen.children()) {
            if (child instanceof EditBox box && box.visible && handles(box)) {
                return true;
            }
        }
        return false;
    }

    static void draw(GuiGraphics g, AbstractContainerScreen<?> screen) {
        for (GuiEventListener child : screen.children()) {
            if (!(child instanceof EditBox box) || !box.visible || !handles(box)) {
                continue;
            }
            int left = screen.getGuiLeft();
            int top = screen.getGuiTop();
            if (screen instanceof AnvilScreen anvil) {
                boolean editable = anvil.getMenu().getSlot(0).hasItem();
                // posisi sama dengan kolom nama vanilla: (59, 20), 110x16
                field(g, box, left + 59, top + 20, 110, 16, 7, 15, "Item name...", editable);
                icon(g, GlassIcons.PENCIL, left + 156, top + 24);
            } else {
                // selebar panel, sekaligus menutupi kotak pencarian vanilla (80..170)
                field(g, box, left + 8, top + 3, 179, 14, 17, 8, "Search items...", true);
                icon(g, GlassIcons.SEARCH, left + 13, top + 6);
            }
        }
    }

    private static void icon(GuiGraphics g, GlassIcons icon, int x, int y) {
        g.setColor(0.72f, 0.74f, 0.77f, 1f);
        icon.draw(g, x, y, 8);
        g.setColor(1f, 1f, 1f, 1f);
    }

    private static void field(GuiGraphics g, EditBox box, int x, int y, int w, int h,
                              int padLeft, int padRight, String placeholder, boolean editable) {
        GlassContainerScreens.drawPill(g, x, y, w, h, PILL);

        int textX = x + padLeft;
        int areaW = w - padLeft - padRight;
        int textY = y + (h - 8) / 2;

        // samakan area klik EditBox dengan area teks (creative mengubah posisinya saat ganti tab)
        box.setX(textX);
        box.setY(y + (h - box.getHeight()) / 2);
        box.setWidth(areaW);

        String value = box.getValue();
        int cursor = Mth.clamp(box.getCursorPosition(), 0, value.length());
        int cursorX = width(value.substring(0, cursor));
        int scroll = SCROLL.getOrDefault(box, 0);
        scroll = Math.max(Math.min(scroll, cursorX), cursorX - areaW + 1);
        scroll = Mth.clamp(scroll, 0, Math.max(0, width(value) - areaW + 1));
        SCROLL.put(box, scroll);

        g.enableScissor(textX, y, textX + areaW, y + h);
        String selected = box.getHighlighted();
        if (!selected.isEmpty()) {
            int start = value.startsWith(selected, cursor) ? cursor : Math.max(0, cursor - selected.length());
            int end = Math.min(value.length(), start + selected.length());
            g.fill(textX - scroll + width(value.substring(0, start)), textY - 1,
                    textX - scroll + width(value.substring(0, end)), textY + 9, SELECTION);
        }
        if (value.isEmpty()) {
            g.drawString(Minecraft.getInstance().font, placeholder, textX + 1, textY, 0xFFA7ABB3, true);
        } else {
            g.drawString(Minecraft.getInstance().font, value, textX - scroll, textY, 0xFFFFFFFF, true);
        }
        if (editable && box.isFocused() && Util.getMillis() / 500L % 2L == 0L) {
            int cx = textX - scroll + cursorX;
            g.fill(cx, textY - 1, cx + 1, textY + 9, CURSOR);
        }
        g.disableScissor();
    }

    /** Klik di teks: posisi kursor dihitung ulang memakai geseran teks milik pil. */
    @SubscribeEvent
    public static void onClick(ScreenEvent.MouseButtonPressed.Post event) {
        if (event.getButton() != 0) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        for (GuiEventListener child : event.getScreen().children()) {
            if (child instanceof EditBox box && box.visible && handles(box)
                    && box.isMouseOver(event.getMouseX(), event.getMouseY())) {
                int target = (int) event.getMouseX() - box.getX() + SCROLL.getOrDefault(box, 0);
                box.moveCursorTo(font.plainSubstrByWidth(box.getValue(), target).length());
            }
        }
    }

    private static int width(String text) {
        return Minecraft.getInstance().font.width(text);
    }
}
