package com.danilo.client.render;

import com.danilo.client.module.Module;
import com.danilo.client.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Marcas que ficam grudadas no corpo de quem voce acerta (so visual, so na sua tela). */
public class HitMarks {
    private static final int MAX = 80;

    private static class Mark {
        LivingEntity who;
        double x, y, z;       // posicao no referencial do corpo (x = lado, z = frente)
        boolean side;         // true = marca na lateral
        double angle;
        long born;
    }

    private static final List<Mark> LIST = new ArrayList<>();

    public static void add(MinecraftClient mc, LivingEntity le) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        Vec3d p = mc.crosshairTarget instanceof EntityHitResult ehr && ehr.getEntity() == le
                ? ehr.getPos() : le.getPos().add(0, le.getHeight() * 0.6, 0);
        double yaw = Math.toRadians(le.bodyYaw);
        double dx = p.x - le.getX(), dz = p.z - le.getZ();
        double lx = dx * Math.cos(yaw) + dz * Math.sin(yaw);
        double lz = -dx * Math.sin(yaw) + dz * Math.cos(yaw);
        double ly = p.y - le.getY();
        double k = le.getWidth() / 0.6;                 // mobs maiores, marcas mais espalhadas
        double h = le.getHeight();
        boolean side = Math.abs(lx) > Math.abs(lz) * 1.6;
        int n = Modules.MARKS.i("qtd");
        for (int i = 0; i < n; i++) {
            Mark m = new Mark();
            m.who = le;
            m.side = side;
            m.y = MathHelper.clamp(ly + (r.nextDouble() - 0.5) * 0.55, h * 0.15, h * 0.93);
            boolean head = m.y > h * 0.78;
            if (side) {
                m.x = Math.signum(lx) * (head ? 0.27 : 0.49) * k;
                m.z = (r.nextDouble() - 0.5) * 0.2 * k;
            } else {
                m.x = MathHelper.clamp(lx + (r.nextDouble() - 0.5) * 0.4, -0.23 * k, 0.23 * k);
                m.z = (lz >= 0 ? 1 : -1) * (head ? 0.27 : 0.145) * k;
            }
            m.angle = r.nextDouble() * Math.PI;
            m.born = System.currentTimeMillis();
            LIST.add(m);
        }
        while (LIST.size() > MAX) LIST.remove(0);
    }

    public static void render(MinecraftClient mc, MatrixStack ms, Vec3d cam, float td) {
        if (LIST.isEmpty()) return;
        Module mod = Modules.MARKS;
        long now = System.currentTimeMillis(), life = (long) (mod.f("duracao") * 1000);
        for (Iterator<Mark> it = LIST.iterator(); it.hasNext(); ) {
            Mark m = it.next();
            if (!mod.enabled || now - m.born > life || m.who.isRemoved() || !m.who.isAlive()
                    || m.who.getWorld() != mc.world) it.remove();
        }
        if (LIST.isEmpty()) return;

        Matrix4f mat = ms.peek().getPositionMatrix();
        int type = mod.i("tipo"), cr = mod.i("r"), cg = mod.i("g"), cb = mod.i("b");
        float size = mod.f("tamanho");
        WorldRender.begin3d(true);
        BufferBuilder bb = Tessellator.getInstance().getBuffer();
        bb.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        for (Mark m : LIST) {
            LivingEntity e = m.who;
            if (e.isInvisible()) continue;
            float left = 1f - (now - m.born) / (float) life;
            int a = (int) (240 * Math.min(1f, left * 3f));
            double yaw = Math.toRadians(MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw));
            double cos = Math.cos(yaw), sin = Math.sin(yaw);
            double y = m.y * (e.isSneaking() ? 0.85 : 1.0);
            double ox = WorldRender.lerp(td, e.prevX, e.getX()) - cam.x;
            double oy = WorldRender.lerp(td, e.prevY, e.getY()) - cam.y;
            double oz = WorldRender.lerp(td, e.prevZ, e.getZ()) - cam.z;
            if (type == 2) {
                stroke(bb, mat, ox, oy + y, oz, cos, sin, m, 0, 0.022 * size, 0.022f * size, cr, cg, cb, a);
            } else {
                stroke(bb, mat, ox, oy + y, oz, cos, sin, m, m.angle, 0.085 * size, 0.011f * size, cr, cg, cb, a);
                if (type == 1) stroke(bb, mat, ox, oy + y, oz, cos, sin, m, m.angle + Math.PI / 2,
                        0.085 * size, 0.011f * size, cr, cg, cb, a);
            }
        }
        BufferRenderer.drawWithGlobalProgram(bb.end());
        WorldRender.end3d();
    }

    /** Um risco deitado na face do corpo. */
    private static void stroke(BufferBuilder bb, Matrix4f mat, double ox, double oy, double oz, double cos, double sin,
                               Mark m, double angle, double half, float th, int r, int g, int b, int a) {
        double du = Math.cos(angle) * half, dv = Math.sin(angle) * half;
        double ax = m.x + (m.side ? 0 : -du), az = m.z + (m.side ? -du : 0);
        double bx = m.x + (m.side ? 0 : du), bz = m.z + (m.side ? du : 0);
        WorldRender.line(bb, mat,
                ox + ax * cos - az * sin, oy - dv, oz + ax * sin + az * cos,
                ox + bx * cos - bz * sin, oy + dv, oz + bx * sin + bz * cos,
                th, r, g, b, a);
    }
}
