package com.example.examplemod.client.glass;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Wallpaper hitam menggantikan latar tanah (dirt) di semua menu yang tidak ada dunianya
 * (Options, Select World, Video Settings, dst.). Menu utama tidak diubah (tetap panorama bawaan).
 *
 * Gambarnya ditampilkan "cover": memenuhi layar, bagian lebih dipotong, tidak melar.
 */
@Mod.EventBusSubscriber(modid = LiquidGlassShaders.MODID, value = Dist.CLIENT)
public final class GlassWallpaper {

    private static final ResourceLocation WALLPAPER =
            new ResourceLocation(LiquidGlassShaders.MODID, "textures/gui/wallpaper.png");

    /** Ukuran asli wallpaper.png. */
    private static final int TEX_W = 1920;
    private static final int TEX_H = 1080;

    private GlassWallpaper() {}

    public static void draw(GuiGraphics g, int screenW, int screenH) {
        if (screenW <= 0 || screenH <= 0) {
            return;
        }
        float screenAspect = (float) screenW / (float) screenH;
        float texAspect = (float) TEX_W / (float) TEX_H;

        int u;
        int v;
        int uWidth;
        int vHeight;
        if (screenAspect >= texAspect) {
            // layar lebih lebar: pakai seluruh lebar gambar, potong atas-bawah
            uWidth = TEX_W;
            vHeight = Math.round(TEX_W / screenAspect);
            u = 0;
            v = (TEX_H - vHeight) / 2;
        } else {
            // layar lebih sempit: pakai seluruh tinggi gambar, potong kiri-kanan
            vHeight = TEX_H;
            uWidth = Math.round(TEX_H * screenAspect);
            v = 0;
            u = (TEX_W - uWidth) / 2;
        }
        g.blit(WALLPAPER, 0, 0, screenW, screenH, (float) u, (float) v, uWidth, vHeight, TEX_W, TEX_H);
    }

    /**
     * Wallpaper digambar di AWAL setiap frame layar menu (sebelum layar dan daftarnya menggambar apa pun).
     * Latar tanah (dirt) sudah dibuat transparan, jadi wallpaper terlihat di semua menu, termasuk layar daftar
     * seperti Select World yang tidak memanggil renderBackground. Karena selalu ada dasar yang opaque, sisa
     * gambar dari frame sebelumnya tidak mungkin muncul.
     */
    @SubscribeEvent
    public static void onScreenRenderPre(ScreenEvent.Render.Pre event) {
        Screen screen = event.getScreen();
        if (screen instanceof TitleScreen) {
            return; // menu utama: tetap panorama bawaan
        }
        // layar yang memakai latar tanah walau dunianya sudah ada (memuat/menyimpan dunia)
        boolean dirtScreen = screen instanceof ReceivingLevelScreen
                || screen instanceof ProgressScreen
                || screen instanceof GenericDirtMessageScreen;
        if (Minecraft.getInstance().level != null && !dirtScreen) {
            return; // di dalam dunia: biarkan latar bawaan (gradien gelap di atas dunia)
        }
        draw(event.getGuiGraphics(), screen.width, screen.height);
    }
}