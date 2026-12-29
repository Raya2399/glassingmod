package com.example.examplemod.client.glass;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;

/**
 * Mendaftarkan shader liquid_glass (client only).
 *
 * File resource yang dibutuhkan (ganti <modid>):
 *   assets/<modid>/shaders/core/liquid_glass.json
 *   assets/<modid>/shaders/core/liquid_glass.vsh
 *   assets/<modid>/shaders/core/liquid_glass.fsh
 *
 * Jangan lupa ganti "yourmod" di liquid_glass.json (field vertex & fragment) dengan MOD_ID kamu.
 */
@Mod.EventBusSubscriber(modid = LiquidGlassShaders.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class LiquidGlassShaders {

    /** GANTI dengan MOD_ID mod kamu. */
    public static final String MODID = "examplemod";

    private static ShaderInstance liquidGlass;

    private LiquidGlassShaders() {}

    /** null kalau shader belum/gagal dimuat. */
    public static ShaderInstance get() {
        return liquidGlass;
    }

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(
                new ShaderInstance(
                        event.getResourceProvider(),
                        new ResourceLocation(MODID, "liquid_glass"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> liquidGlass = shader);
    }
}
