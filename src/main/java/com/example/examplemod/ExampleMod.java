package com.example.examplemod;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Class utama mod, versi minimal.
 *
 * Semua item/blok contoh bawaan template Forge (example_block, example_item, "Example Mod Tab")
 * sudah dihapus. Itulah yang tampil sebagai item ungu-hitam "error", karena memang tidak punya tekstur.
 *
 * Fitur liquid glass tidak perlu didaftarkan di sini: semuanya terdaftar sendiri lewat
 * @Mod.EventBusSubscriber di package client.glass.
 */
@Mod(ExampleMod.MODID)
public class ExampleMod {

    public static final String MODID = "examplemod";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ExampleMod() {
    }
}