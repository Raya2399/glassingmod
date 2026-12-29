package com.finn.glassing.client.glass;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Mengganti hotbar bawaan dengan hotbar liquid glass.
 *
 * - Hotbar vanilla dibatalkan lewat RenderGuiOverlayEvent.Pre.
 * - Digambar: pil kaca (9 slot) -> gelembung kaca di slot terpilih -> item.
 * - Mode spectator tetap memakai hotbar bawaan.
 *
 * Tidak perlu didaftarkan manual, cukup taruh file ini di package glass.
 */
@Mod.EventBusSubscriber(modid = LiquidGlassShaders.MODID, value = Dist.CLIENT)
public final class GlassHotbar {

    /** Hotbar diangkat sekian GUI-pixel dari tepi bawah layar. Jangan kurang dari 2. */
    private static final int LIFT = 3;

    private static final GlassStyle PILL = new GlassStyle();
    private static final GlassStyle BUBBLE = new GlassStyle();

    /** Posisi slot yang sedang ditampilkan gelembung (dianimasikan menuju slot terpilih). */
    private static float shownSlot = -1f;

    static {
        PILL.cornerRadius = 12f;
        PILL.blurRadius = 6f;
        PILL.bevel = 8f;
        PILL.refraction = 7f;
        PILL.dispersion = 0.18f;
        PILL.tintStrength = 0.07f;
        PILL.rimStrength = 0.7f;
        PILL.rimWidth = 2.5f;

        BUBBLE.cornerRadius = 10f;
        BUBBLE.blurRadius = 2f;
        BUBBLE.bevel = 9f;
        BUBBLE.refraction = 11f;
        BUBBLE.dispersion = 0.3f;
        BUBBLE.saturation = 1.5f;
        BUBBLE.tintStrength = 0.16f;
        BUBBLE.rimStrength = 1.1f;
        BUBBLE.rimWidth = 3f;
    }

    private GlassHotbar() {}

    @SubscribeEvent(priority = EventPriority.LOWEST) // mod yang mengganti hotbar tetap menang
    public static void onRenderOverlay(RenderGuiOverlayEvent.Pre event) {
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.gameMode == null || mc.gameMode.getPlayerMode() == GameType.SPECTATOR) {
            return; // spectator: biarkan hotbar bawaan
        }
        if (!(mc.getCameraEntity() instanceof Player player)) {
            return;
        }

        event.setCanceled(true); // matikan hotbar vanilla

        GuiGraphics g = event.getGuiGraphics();
        float partialTick = event.getPartialTick();

        int cx = mc.getWindow().getGuiScaledWidth() / 2;
        int sh = mc.getWindow().getGuiScaledHeight();

        int slotsLeft = cx - 90;       // tepi kiri slot pertama (sama seperti vanilla)
        int cellTop = sh - 21 - LIFT;  // sisi atas sel slot (tinggi sel 20)

        // 1) pil kaca utama
        LiquidGlass.captureBackground(g);
        LiquidGlass.draw(g, cx - 93, cellTop - 2, 186, 24, PILL);

        // 2) slot tangan kiri/kanan (offhand), kalau ada isinya
        ItemStack offhand = player.getOffhandItem();
        boolean offhandLeft = player.getMainArm().getOpposite() == HumanoidArm.LEFT;
        int offX = offhandLeft ? cx - 93 - 4 - 24 : cx + 93 + 4;
        if (!offhand.isEmpty()) {
            LiquidGlass.draw(g, offX, cellTop - 2, 24, 24, PILL);
        }

        // 3) gelembung kaca di slot terpilih, meluncur halus dan sedikit melar saat bergerak
        float target = player.getInventory().selected;
        if (shownSlot < 0f) {
            shownSlot = target;
        }
        shownSlot += (target - shownSlot) * Mth.clamp(mc.getDeltaFrameTime() * 0.5f, 0f, 1f);
        float stretch = Math.min(14f, Math.abs(target - shownSlot) * 4f);
        float bubbleW = 22f + stretch;
        float bubbleX = slotsLeft + 20f * shownSlot - 1f - stretch / 2f;

        LiquidGlass.captureBackground(g); // capture ulang: gelembung "melihat" pil di belakangnya
        LiquidGlass.draw(g, bubbleX, cellTop, bubbleW, 20, BUBBLE);

        // 4) item (digambar paling akhir supaya tetap tajam di atas kaca)
        for (int i = 0; i < 9; i++) {
            renderSlot(g, mc, slotsLeft + i * 20 + 2, cellTop + 2, partialTick, player,
                    player.getInventory().items.get(i), i + 1);
        }
        if (!offhand.isEmpty()) {
            renderSlot(g, mc, offX + 4, cellTop + 2, partialTick, player, offhand, 10);
        }
    }

    /** Salinan dari Gui#renderSlot (private di vanilla): item + animasi "pop" saat item baru diambil. */
    private static void renderSlot(GuiGraphics g, Minecraft mc, int x, int y, float partialTick,
                                   Player player, ItemStack stack, int seed) {
        if (stack.isEmpty()) {
            return;
        }
        float pop = (float) stack.getPopTime() - partialTick;
        if (pop > 0f) {
            float f = 1f + pop / 5f;
            g.pose().pushPose();
            g.pose().translate((float) (x + 8), (float) (y + 12), 0f);
            g.pose().scale(1f / f, (f + 1f) / 2f, 1f);
            g.pose().translate((float) (-(x + 8)), (float) (-(y + 12)), 0f);
        }
        g.renderItem(player, stack, x, y, seed);
        if (pop > 0f) {
            g.pose().popPose();
        }
        g.renderItemDecorations(mc.font, stack, x, y);
    }
}
