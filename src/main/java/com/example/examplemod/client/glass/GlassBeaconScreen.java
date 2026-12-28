package com.example.examplemod.client.glass;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSetBeaconPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Layar beacon sesuai desain: panel kaca dua kolom (Primary | Secondary) di atas,
 * dan panel kaca kedua untuk bayaran, konfirmasi/batal, serta inventory.
 * Logikanya sama dengan vanilla; posisi slot tidak berubah (ditentukan BeaconMenu).
 */
public class GlassBeaconScreen extends AbstractContainerScreen<BeaconMenu> {

    private static final int TOP_H = 103;
    private static final int BOTTOM_Y = 105;
    private static final int BOTTOM_H = 114;

    private static final ResourceLocation RING = gui("glow_ring");
    private static final ResourceLocation CHECK = gui("icon_check");
    private static final ResourceLocation CROSS = gui("icon_cross");
    private static final ResourceLocation TITLE_FONT = new ResourceLocation(LiquidGlassShaders.MODID, "ui_title");

    private static final GlassStyle PANEL = style(9f, 6f, 8f, 8f, 0.45f, 0.7f);
    private static final GlassStyle SLOT = style(4f, 1.5f, 4f, 3f, 0.10f, 0.5f);
    private static final GlassStyle BUTTON = style(5f, 1.5f, 4f, 3f, 0.12f, 0.8f);

    static {
        // panel abu-abu gelap supaya teks putih tetap terbaca di dunia yang terang
        PANEL.tintR = 0.24f;
        PANEL.tintG = 0.26f;
        PANEL.tintB = 0.30f;
    }

    private final List<PowerButton> powers = new ArrayList<>();
    private ActionButton confirm;
    private MobEffect primary;
    private MobEffect secondary;
    /** true setelah pemain memilih sendiri; sebelum itu ikut data dari server. */
    private boolean picked;

    public GlassBeaconScreen(BeaconMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 230;
        this.imageHeight = 219;
    }

    private static ResourceLocation gui(String name) {
        return new ResourceLocation(LiquidGlassShaders.MODID, "textures/gui/" + name + ".png");
    }

    private static GlassStyle style(float radius, float blur, float bevel, float refraction, float tint, float rim) {
        GlassStyle s = new GlassStyle();
        s.cornerRadius = radius;
        s.blurRadius = blur;
        s.bevel = bevel;
        s.refraction = refraction;
        s.dispersion = 0.12f;
        s.saturation = 1.1f;
        s.tintStrength = tint;
        s.rimStrength = rim;
        s.rimWidth = 1.5f;
        return s;
    }

    @Override
    protected void init() {
        super.init();
        powers.clear();
        // tingkat 0..2 = primary, tingkat 3 = secondary
        addPower(MobEffects.MOVEMENT_SPEED, 0, false, 48, 22);
        addPower(MobEffects.DIG_SPEED, 0, false, 75, 22);
        addPower(MobEffects.DAMAGE_RESISTANCE, 1, false, 48, 49);
        addPower(MobEffects.JUMP, 1, false, 75, 49);
        addPower(MobEffects.DAMAGE_BOOST, 2, false, 62, 76);
        addPower(MobEffects.REGENERATION, 3, false, 148, 49);
        addPower(null, 3, true, 175, 49); // tingkat II dari efek primary

        confirm = addRenderableWidget(new ActionButton(leftPos + 164, topPos + 108, CHECK,
                CommonComponents.GUI_DONE, this::confirm));
        addRenderableWidget(new ActionButton(leftPos + 190, topPos + 108, CROSS,
                CommonComponents.GUI_CANCEL, () -> minecraft.player.closeContainer()));
        refresh();
    }

    private void addPower(MobEffect effect, int tier, boolean upgrade, int x, int y) {
        powers.add(addRenderableWidget(new PowerButton(leftPos + x, topPos + y, effect, tier, upgrade)));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
    }

    private void refresh() {
        if (!picked) {
            primary = menu.getPrimaryEffect();
            secondary = menu.getSecondaryEffect();
        }
        int levels = menu.getLevels();
        for (PowerButton b : powers) {
            if (b.upgrade) {
                b.effect = primary;
                b.visible = primary != null;
            }
            b.active = b.tier < levels;
            b.selected = b.effect != null && b.effect == (b.tier < 3 ? primary : secondary);
            b.updateTooltip();
        }
        confirm.active = menu.hasPayment() && primary != null;
    }

    private void confirm() {
        minecraft.getConnection().send(new ServerboundSetBeaconPacket(
                Optional.ofNullable(primary), Optional.ofNullable(secondary)));
        minecraft.player.closeContainer();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        LiquidGlass.captureBackground(g);
        LiquidGlass.draw(g, x, y, imageWidth, TOP_H, PANEL);
        LiquidGlass.draw(g, x, y + BOTTOM_Y, imageWidth, BOTTOM_H, PANEL);

        // capture ulang: slot dan tombol "melihat" panel di belakangnya
        LiquidGlass.captureBackground(g);
        for (Slot slot : menu.slots) {
            LiquidGlass.draw(g, x + slot.x - 1, y + slot.y - 1, 18, 18, SLOT);
        }

        g.fill(x + 115, y + 8, x + 116, y + 96, 0x40FFFFFF);
        drawPyramid(g, x + 22, y + 33, 1);
        drawPyramid(g, x + 22, y + 60, 2);
        drawPyramid(g, x + 22, y + 87, 3);
        drawPyramid(g, x + 172, y + 33, 4);

        // petunjuk item bayaran, sama seperti vanilla
        g.renderItem(new ItemStack(Items.NETHERITE_INGOT), x + 20, y + 110);
        g.renderItem(new ItemStack(Items.EMERALD), x + 41, y + 110);
        g.renderItem(new ItemStack(Items.DIAMOND), x + 63, y + 110);
        g.renderItem(new ItemStack(Items.GOLD_INGOT), x + 86, y + 110);
        g.renderItem(new ItemStack(Items.IRON_INGOT), x + 108, y + 110);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        drawTitle(g, "block.minecraft.beacon.primary", 57);
        drawTitle(g, "block.minecraft.beacon.secondary", 172);
    }

    private void drawTitle(GuiGraphics g, String key, int centerX) {
        Component text = Component.translatable(key).withStyle(s -> s.withFont(TITLE_FONT));
        g.drawString(font, text, centerX - font.width(text) / 2, 7, 0xFFFFFFFF, false);
    }

    /** Ikon piramida + beacon, digambar di grid 40x40 lalu diperkecil setengah. lit = jumlah lapis menyala. */
    private static void drawPyramid(GuiGraphics g, int centerX, int centerY, int lit) {
        g.pose().pushPose();
        g.pose().translate(centerX - 10, centerY - 10, 0);
        g.pose().scale(0.5f, 0.5f, 1f);

        g.fill(18, 0, 22, 14, 0x607FE9E0);   // sinar
        g.fill(19, 0, 21, 14, 0xFFB8FFF8);
        g.fill(16, 13, 24, 20, 0xFFE8FFFF);  // blok beacon
        g.fill(18, 15, 22, 18, 0xFF5FDCE6);

        for (int tier = 0; tier < 4; tier++) {
            int width = 16 + tier * 8;
            int x0 = 20 - width / 2;
            int y0 = 20 + tier * 5;
            boolean on = tier < lit;
            for (int dx = 0; dx < width; dx += 2) {
                for (int dy = 0; dy < 5; dy++) {
                    boolean bright = ((dx + (dy / 2) * 2) / 4) % 2 == 0;
                    int color = on ? (bright ? 0xFF7CF5A8 : 0xFF17B255) : (bright ? 0xFF35573F : 0xFF22382A);
                    g.fill(x0 + dx, y0 + dy, x0 + dx + 2, y0 + dy + 1, color);
                }
            }
        }
        g.pose().popPose();
    }

    private class PowerButton extends AbstractButton {
        private final int tier;
        private final boolean upgrade;
        private MobEffect effect;
        private MobEffect tooltipEffect;
        private boolean selected;

        PowerButton(int x, int y, MobEffect effect, int tier, boolean upgrade) {
            super(x, y, 22, 22, CommonComponents.EMPTY);
            this.effect = effect;
            this.tier = tier;
            this.upgrade = upgrade;
        }

        void updateTooltip() {
            if (effect == null || effect == tooltipEffect) {
                return;
            }
            tooltipEffect = effect;
            Component name = upgrade
                    ? Component.empty().append(effect.getDisplayName()).append(" II")
                    : effect.getDisplayName();
            setMessage(name);
            setTooltip(Tooltip.create(name));
        }

        @Override
        public void onPress() {
            if (selected) {
                return;
            }
            if (tier < 3) {
                primary = effect;
            } else {
                secondary = effect;
            }
            picked = true;
            refresh();
        }

        @Override
        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            BUTTON.tintStrength = selected ? 0.22f : (active && isHoveredOrFocused() ? 0.26f : 0.12f);
            BUTTON.opacity = active ? 1f : 0.45f;
            LiquidGlass.draw(g, getX(), getY(), getWidth(), getHeight(), BUTTON);

            RenderSystem.enableBlend();
            if (selected) {
                g.blit(RING, getX() - 3, getY() - 3, 28, 28, 0f, 0f, 112, 112, 112, 112);
            }
            if (effect == null) {
                return;
            }
            TextureAtlasSprite icon = Minecraft.getInstance().getMobEffectTextures().get(effect);
            g.setColor(1f, 1f, 1f, active ? 1f : 0.35f);
            g.blit(getX() + 2, getY() + 2, 0, 18, 18, icon);
            g.setColor(1f, 1f, 1f, 1f);
            if (upgrade) {
                g.drawString(Minecraft.getInstance().font, "II", getX() + 15, getY() + 13, 0xFFFFFFFF);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private static class ActionButton extends AbstractButton {
        private final ResourceLocation icon;
        private final Runnable action;

        ActionButton(int x, int y, ResourceLocation icon, Component label, Runnable action) {
            super(x, y, 22, 22, label);
            this.icon = icon;
            this.action = action;
            setTooltip(Tooltip.create(label));
        }

        @Override
        public void onPress() {
            action.run();
        }

        @Override
        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            BUTTON.tintStrength = active && isHoveredOrFocused() ? 0.26f : 0.12f;
            BUTTON.opacity = active ? 1f : 0.45f;
            LiquidGlass.draw(g, getX(), getY(), getWidth(), getHeight(), BUTTON);
            RenderSystem.enableBlend();
            g.setColor(1f, 1f, 1f, active ? 1f : 0.35f);
            g.blit(icon, getX() + 5, getY() + 5, 12, 12, 0f, 0f, 64, 64, 64, 64);
            g.setColor(1f, 1f, 1f, 1f);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
