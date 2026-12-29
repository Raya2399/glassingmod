package com.finn.glassing.client.glass;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/** Menyimpan salinan framebuffer utama ke sebuah texture (dipakai sebagai input shader). */
final class FrameCapture {

    private TextureTarget target;

    /** Pastikan texture ada dan seukuran framebuffer utama. */
    private RenderTarget prepare() {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (target == null || target.width != main.width || target.height != main.height) {
            if (target != null) {
                target.destroyBuffers();
            }
            target = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
            target.setFilterMode(GL11.GL_LINEAR);
        }
        return main;
    }

    /**
     * Salin hanya sebagian frame: kotak (GUI pixel) diperluas margin (GUI pixel). Jauh lebih ringan
     * daripada grab() untuk widget kecil. Area di luar yang disalin berisi data lama dan tidak boleh dipakai.
     */
    void grabRegion(GuiGraphics g, float x, float y, float w, float h, float marginGui) {
        g.flush();

        RenderTarget main = prepare();
        float scale = (float) Minecraft.getInstance().getWindow().getGuiScale();
        float margin = marginGui * scale;

        int x0 = Math.max(0, (int) Math.floor(x * scale - margin));
        int x1 = Math.min(main.width, (int) Math.ceil((x + w) * scale + margin));
        // koordinat GUI y ke bawah, framebuffer y ke atas
        int fromTop0 = (int) Math.floor(y * scale - margin);
        int fromTop1 = (int) Math.ceil((y + h) * scale + margin);
        int gy0 = Math.max(0, main.height - fromTop1);
        int gy1 = Math.min(main.height, main.height - fromTop0);
        if (x1 <= x0 || gy1 <= gy0) {
            return;
        }

        int previous = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, target.frameBufferId);
        GL30.glBlitFramebuffer(x0, gy0, x1, gy1, x0, gy0, x1, gy1, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, previous);
    }

    /** Salin frame saat ini ke texture. */
    void grab(GuiGraphics g) {
        g.flush(); // pastikan draw call yang di-batch sudah masuk framebuffer

        RenderTarget main = prepare();

        int previous = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, target.frameBufferId);
        GL30.glBlitFramebuffer(
                0, 0, main.width, main.height,
                0, 0, target.width, target.height,
                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, previous);
    }

    /** Tempel salinan ini kembali ke framebuffer utama (menimpa apa pun yang sudah tergambar, mis. dim vanilla). */
    void restore(GuiGraphics g) {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (target == null || target.width != main.width || target.height != main.height) {
            return;
        }
        g.flush(); // gradient dim vanilla harus sudah masuk framebuffer sebelum ditimpa

        int previous = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, target.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, main.frameBufferId);
        GL30.glBlitFramebuffer(
                0, 0, target.width, target.height,
                0, 0, main.width, main.height,
                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, previous);
    }

    boolean ready() {
        return target != null;
    }

    int textureId() {
        return target.getColorTextureId();
    }

    int width() {
        return target.width;
    }

    int height() {
        return target.height;
    }
}