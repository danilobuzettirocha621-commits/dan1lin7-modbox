package com.danilo.client.render;

import com.danilo.client.module.Module;
import com.danilo.client.module.Modules;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public class WorldRender {

    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        MatrixStack ms = ctx.matrixStack();
        if (ms == null) return;
        Vec3d cam = ctx.camera().getPos();
        float td = ctx.tickDelta();

        CosmeticRender.render(mc, ms, cam, td);
        HitMarks.render(mc, ms, cam, td);
        Combat.renderTexts(mc, ms, cam, td);
    }

    // ---------- estado de render ----------
    static void begin3d(boolean depth) {
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        if (depth) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest();
    }

    static void end3d() {
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    static double lerp(float td, double prev, double cur) {
        return MathHelper.lerp((double) td, prev, cur);
    }

    /** Linha grossa: um retangulo virado para a camera (as coordenadas ja sao relativas a camera). */
    static void line(BufferBuilder bb, Matrix4f m, double ax, double ay, double az,
                             double bx, double by, double bz, float th, int r, int g, int bl, int a) {
        double dx = bx - ax, dy = by - ay, dz = bz - az;
        double mx = (ax + bx) / 2, my = (ay + by) / 2, mz = (az + bz) / 2;
        double sx = dy * mz - dz * my, sy = dz * mx - dx * mz, sz = dx * my - dy * mx;
        double len = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (len < 1e-9) return;
        double k = th / 2.0 / len;
        sx *= k; sy *= k; sz *= k;
        bb.vertex(m, (float) (ax - sx), (float) (ay - sy), (float) (az - sz)).color(r, g, bl, a).next();
        bb.vertex(m, (float) (ax + sx), (float) (ay + sy), (float) (az + sz)).color(r, g, bl, a).next();
        bb.vertex(m, (float) (bx + sx), (float) (by + sy), (float) (bz + sz)).color(r, g, bl, a).next();
        bb.vertex(m, (float) (bx - sx), (float) (by - sy), (float) (bz - sz)).color(r, g, bl, a).next();
    }

    // ---------- barra de vida ----------
    private static final Identifier ICONS = new Identifier("textures/gui/icons.png");

    /** Desenha um coracao (9x9) da textura de icones do jogo. */
    private static void sprite(Matrix4f m, float x, float y, float size, int u, int v) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        RenderSystem.setShaderTexture(0, ICONS);
        BufferBuilder bb = Tessellator.getInstance().getBuffer();
        bb.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        float u0 = u / 256f, v0 = v / 256f, u1 = (u + 9) / 256f, v1 = (v + 9) / 256f;
        bb.vertex(m, x, y + size, 0).texture(u0, v1).color(255, 255, 255, 255).next();
        bb.vertex(m, x + size, y + size, 0).texture(u1, v1).color(255, 255, 255, 255).next();
        bb.vertex(m, x + size, y, 0).texture(u1, v0).color(255, 255, 255, 255).next();
        bb.vertex(m, x, y, 0).texture(u0, v0).color(255, 255, 255, 255).next();
        BufferRenderer.drawWithGlobalProgram(bb.end());
    }

    private static void quad(BufferBuilder bb, Matrix4f m, float x1, float y1, float x2, float y2,
                             int r, int g, int b, int a) {
        bb.vertex(m, x1, y2, 0).color(r, g, b, a).next();
        bb.vertex(m, x2, y2, 0).color(r, g, b, a).next();
        bb.vertex(m, x2, y1, 0).color(r, g, b, a).next();
        bb.vertex(m, x1, y1, 0).color(r, g, b, a).next();
    }

    /** Retangulo com cantos cortados. */
    private static void rquad(BufferBuilder bb, Matrix4f m, float x1, float y1, float x2, float y2,
                              int r, int g, int b, int a) {
        if (x2 - x1 < 3) { quad(bb, m, x1, y1, x2, y2, r, g, b, a); return; }
        quad(bb, m, x1 + 1, y1, x2 - 1, y2, r, g, b, a);
        quad(bb, m, x1, y1 + 1, x1 + 1, y2 - 1, r, g, b, a);
        quad(bb, m, x2 - 1, y1 + 1, x2, y2 - 1, r, g, b, a);
    }

    /** Retangulo com degrade vertical (cima -> baixo). */
    private static void vquad(BufferBuilder bb, Matrix4f m, float x1, float y1, float x2, float y2,
                              int tr, int tg, int tb, int br, int bg, int bbl, int a) {
        bb.vertex(m, x1, y2, 0).color(br, bg, bbl, a).next();
        bb.vertex(m, x2, y2, 0).color(br, bg, bbl, a).next();
        bb.vertex(m, x2, y1, 0).color(tr, tg, tb, a).next();
        bb.vertex(m, x1, y1, 0).color(tr, tg, tb, a).next();
    }

    /** Degrade vertical com cantos cortados. */
    private static void vrquad(BufferBuilder bb, Matrix4f m, float x1, float y1, float x2, float y2,
                               int tr, int tg, int tb, int br, int bg, int bbl, int a) {
        if (x2 - x1 < 3) { vquad(bb, m, x1, y1, x2, y2, tr, tg, tb, br, bg, bbl, a); return; }
        vquad(bb, m, x1 + 1, y1, x2 - 1, y2, tr, tg, tb, br, bg, bbl, a);
        int mr = (tr + br) / 2, mg = (tg + bg) / 2, mb = (tb + bbl) / 2;
        quad(bb, m, x1, y1 + 1, x1 + 1, y2 - 1, mr, mg, mb, a);
        quad(bb, m, x2 - 1, y1 + 1, x2, y2 - 1, mr, mg, mb, a);
    }
}
