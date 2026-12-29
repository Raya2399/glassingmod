package com.finn.glassing.client.glass;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Cara pakai di Screen#render:
 *
 *   renderBackground(g);                 // opsional
 *   LiquidGlass.captureBackground(g);    // salin frame saat ini
 *   LiquidGlass.draw(g, x, y, w, h, style);
 *
 * Kalau ada panel glass yang menumpuk di atas panel glass lain, panggil
 * captureBackground(g) lagi di antara keduanya supaya panel atas "melihat" panel bawah.
 *
 * Catatan: jangan panggil captureBackground di dalam enableScissor() karena
 * glBlitFramebuffer ikut terkena scissor.
 */
public final class LiquidGlass {

    private static TextureTarget capture;

    private LiquidGlass() {}

    /** Menyalin framebuffer utama (dunia + GUI yang sudah tergambar) ke texture capture. */
    public static void captureBackground(GuiGraphics g) {
        // GuiGraphics mem-batch draw call; flush dulu supaya semuanya sudah masuk framebuffer.
        g.flush();

        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        ensureTarget(main.width, main.height);

        int previous = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, capture.frameBufferId);
        GL30.glBlitFramebuffer(
                0, 0, main.width, main.height,
                0, 0, capture.width, capture.height,
                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);

        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, previous);
    }

    /**
     * Seperti captureBackground, tapi hanya menyalin area di sekitar panel (panel + radius blur/refraksi).
     * Jauh lebih ringan untuk banyak tombol di satu layar. Area di luar yang disalin tidak dipakai
     * shader karena sampling-nya selalu berada dalam jangkauan blur + refraksi.
     */
    public static void captureRegion(GuiGraphics g, float x, float y, float w, float h, GlassStyle s) {
        g.flush();

        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        ensureTarget(main.width, main.height);

        float scale = (float) mc.getWindow().getGuiScale();
        float margin = (s.blurRadius + Math.abs(s.refraction) + 4f) * scale;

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
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, capture.frameBufferId);
        GL30.glBlitFramebuffer(
                x0, gy0, x1, gy1,
                x0, gy0, x1, gy1,
                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, previous);
    }

    /** Menggambar satu panel liquid glass. Koordinat dalam GUI pixel (sama seperti GuiGraphics.fill). */
    public static void draw(GuiGraphics g, float x, float y, float w, float h, GlassStyle s) {
        ShaderInstance shader = LiquidGlassShaders.get();
        if (shader == null || capture == null) {
            // fallback kalau shader gagal dimuat / belum ada capture
            g.fill((int) x, (int) y, (int) (x + w), (int) (y + h), 0x55FFFFFF);
            return;
        }
        g.flush();

        float scale = (float) Minecraft.getInstance().getWindow().getGuiScale();
        float pw = w * scale;
        float ph = h * scale;
        float maxR = Math.min(pw, ph) * 0.5f;

        shader.safeGetUniform("ScreenSize").set((float) capture.width, (float) capture.height);
        shader.safeGetUniform("PanelSize").set(pw, ph);
        shader.safeGetUniform("CornerRadius").set(Math.min(s.cornerRadius * scale, maxR));
        shader.safeGetUniform("BlurRadius").set(s.blurRadius * scale);
        shader.safeGetUniform("Bevel").set(Math.max(1f, Math.min(s.bevel * scale, maxR)));
        shader.safeGetUniform("Refraction").set(s.refraction * scale);
        shader.safeGetUniform("Dispersion").set(s.dispersion);
        shader.safeGetUniform("Saturation").set(s.saturation);
        shader.safeGetUniform("Tint").set(s.tintR, s.tintG, s.tintB, s.tintStrength);
        shader.safeGetUniform("RimStrength").set(s.rimStrength);
        shader.safeGetUniform("RimWidth").set(s.rimWidth * scale);
        shader.safeGetUniform("SpecPower").set(s.specPower);
        shader.safeGetUniform("LightDir").set(Mth.cos(s.lightAngle), Mth.sin(s.lightAngle));

        Matrix4f m = g.pose().last().pose();
        int a = Mth.clamp((int) (s.opacity * 255f), 0, 255);

        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, capture.getColorTextureId());

        BufferBuilder buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        // UV 0..1 = koordinat lokal panel (kiri-atas = 0,0)
        buf.vertex(m, x,     y,     0f).uv(0f, 0f).color(255, 255, 255, a).endVertex();
        buf.vertex(m, x,     y + h, 0f).uv(0f, 1f).color(255, 255, 255, a).endVertex();
        buf.vertex(m, x + w, y + h, 0f).uv(1f, 1f).color(255, 255, 255, a).endVertex();
        buf.vertex(m, x + w, y,     0f).uv(1f, 0f).color(255, 255, 255, a).endVertex();
        BufferUploader.drawWithShader(buf.end());

        RenderSystem.enableDepthTest();
    }

    private static void ensureTarget(int w, int h) {
        if (capture != null && capture.width == w && capture.height == h) {
            return;
        }
        if (capture != null) {
            capture.destroyBuffers();
        }
        capture = new TextureTarget(w, h, false, Minecraft.ON_OSX);
        capture.setFilterMode(GL11.GL_LINEAR);
    }
}