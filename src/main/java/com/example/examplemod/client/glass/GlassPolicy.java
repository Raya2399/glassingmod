package com.example.examplemod.client.glass;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;

/** Aturan di layar mana tampilan kaca dipakai. */
public final class GlassPolicy {

    /**
     * false = menu utama sepenuhnya bawaan (panorama, tombol vanilla, ikon bahasa/aksesibilitas vanilla).
     * true  = tombol-tombol menu utama jadi kaca (panorama tetap bawaan).
     */
    public static final boolean TITLE_SCREEN_GLASS = true;

    private GlassPolicy() {}

    /** true kalau layar yang sedang tampil harus memakai gambar vanilla. */
    public static boolean isVanillaScreen() {
        return !TITLE_SCREEN_GLASS && Minecraft.getInstance().screen instanceof TitleScreen;
    }
}
