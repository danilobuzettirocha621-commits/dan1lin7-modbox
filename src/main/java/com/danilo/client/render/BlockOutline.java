package com.danilo.client.render;

import com.danilo.client.module.Module;
import com.danilo.client.module.Modules;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.ShapeContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import org.joml.Matrix4f;

/** Contorno do bloco em que voce esta mirando: cor, grossura e preenchimento ajustaveis. */
public class BlockOutline {
    /** Devolve false para esconder o contorno normal do jogo. */
    public static boolean on(WorldRenderContext wrc, WorldRenderContext.BlockOutlineContext boc) {
        if (!Modules.OUTLINE.enabled) return true;
        MinecraftClient mc = MinecraftClient.getInstance();
        MatrixStack ms = wrc.matrixStack();
        if (mc.world == null || ms == null) return true;

        Module m = Modules.OUTLINE;
        Vec3d cam = wrc.camera().getPos();
        BlockPos pos = boc.blockPos();
        VoxelShape shape = boc.blockState().getOutlineShape(mc.world, pos, ShapeContext.of(boc.entity()));
        if (shape.isEmpty()) return true;

        int r = m.i("r"), g = m.i("g"), b = m.i("b"), a = m.i("a");
        if (m.b("arco")) {
            int c = MathHelper.hsvToRgb((System.currentTimeMillis() % 4000L) / 4000f, 0.75f, 1f);
            r = (c >> 16) & 255; g = (c >> 8) & 255; b = c & 255;
        }
        final int fr = r, fg = g, fb = b, fa = a;
        final float th = m.f("grossura") * 0.005f;
        final double ox = pos.getX() - cam.x, oy = pos.getY() - cam.y, oz = pos.getZ() - cam.z;
        Matrix4f mat = ms.peek().getPositionMatrix();

        WorldRender.begin3d(true);
        BufferBuilder bb = Tessellator.getInstance().getBuffer();
        bb.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        int fill = m.i("fundo");
        if (fill > 0) {
            Box bx = shape.getBoundingBox().offset(ox, oy, oz).expand(0.002);
            face(bb, mat, bx, fr, fg, fb, fill);
        }
        shape.forEachEdge((x1, y1, z1, x2, y2, z2) ->
                WorldRender.line(bb, mat, x1 + ox, y1 + oy, z1 + oz, x2 + ox, y2 + oy, z2 + oz, th, fr, fg, fb, fa));
        BufferRenderer.drawWithGlobalProgram(bb.end());
        WorldRender.end3d();
        return false;
    }

    private static void v(BufferBuilder bb, Matrix4f m, double x, double y, double z, int r, int g, int b, int a) {
        bb.vertex(m, (float) x, (float) y, (float) z).color(r, g, b, a).next();
    }

    private static void face(BufferBuilder bb, Matrix4f m, Box b, int r, int g, int bl, int a) {
        double x1 = b.minX, y1 = b.minY, z1 = b.minZ, x2 = b.maxX, y2 = b.maxY, z2 = b.maxZ;
        // baixo e cima
        v(bb, m, x1, y1, z1, r, g, bl, a); v(bb, m, x2, y1, z1, r, g, bl, a); v(bb, m, x2, y1, z2, r, g, bl, a); v(bb, m, x1, y1, z2, r, g, bl, a);
        v(bb, m, x1, y2, z1, r, g, bl, a); v(bb, m, x1, y2, z2, r, g, bl, a); v(bb, m, x2, y2, z2, r, g, bl, a); v(bb, m, x2, y2, z1, r, g, bl, a);
        // norte e sul
        v(bb, m, x1, y1, z1, r, g, bl, a); v(bb, m, x1, y2, z1, r, g, bl, a); v(bb, m, x2, y2, z1, r, g, bl, a); v(bb, m, x2, y1, z1, r, g, bl, a);
        v(bb, m, x1, y1, z2, r, g, bl, a); v(bb, m, x2, y1, z2, r, g, bl, a); v(bb, m, x2, y2, z2, r, g, bl, a); v(bb, m, x1, y2, z2, r, g, bl, a);
        // oeste e leste
        v(bb, m, x1, y1, z1, r, g, bl, a); v(bb, m, x1, y1, z2, r, g, bl, a); v(bb, m, x1, y2, z2, r, g, bl, a); v(bb, m, x1, y2, z1, r, g, bl, a);
        v(bb, m, x2, y1, z1, r, g, bl, a); v(bb, m, x2, y2, z1, r, g, bl, a); v(bb, m, x2, y2, z2, r, g, bl, a); v(bb, m, x2, y1, z2, r, g, bl, a);
    }
}
