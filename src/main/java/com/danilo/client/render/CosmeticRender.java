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
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** Cosmeticos desenhados no mundo: aureola, asas, coroa, aura, orbes e fita. */
public class CosmeticRender {
    private static int quads;

    public static void render(MinecraftClient mc, MatrixStack ms, Vec3d cam, float td) {
        boolean any = Modules.HALO.enabled || Modules.WINGS.enabled || Modules.CROWN.enabled
                || Modules.AURA.enabled || Modules.ORBS.enabled || Modules.RIBBON.enabled
                || Modules.HORNS.enabled || Modules.EARS.enabled || Modules.ANGEL.enabled;
        if (!any) return;

        boolean third = !mc.options.getPerspective().isFirstPerson();
        float time = (System.currentTimeMillis() % 100000L) / 1000f;
        Matrix4f mat = ms.peek().getPositionMatrix();

        WorldRender.begin3d(true);
        BufferBuilder bb = Tessellator.getInstance().getBuffer();
        bb.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        quads = 0;

        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof PlayerEntity p) || p.isInvisible()) continue;
            boolean self = e == mc.player;
            if (!self && e.squaredDistanceTo(mc.player) > 48 * 48) continue;

            double cx = WorldRender.lerp(td, e.prevX, e.getX()) - cam.x;
            double cy = WorldRender.lerp(td, e.prevY, e.getY()) - cam.y;
            double cz = WorldRender.lerp(td, e.prevZ, e.getZ()) - cam.z;
            float yaw = MathHelper.lerp(td, p.prevBodyYaw, p.bodyYaw);
            float height = p.getHeight() * (p.isSneaking() ? 0.9f : 1f);

            if (Modules.HALO.enabled && show(Modules.HALO, self, true, third))
                halo(bb, mat, cx, cy, cz, height, Modules.HALO);
            if (Modules.CROWN.enabled && show(Modules.CROWN, self, true, third))
                crown(bb, mat, cx, cy, cz, height, Modules.CROWN);
            float headYaw = MathHelper.lerp(td, p.prevHeadYaw, p.headYaw);
            if (Modules.HORNS.enabled && show(Modules.HORNS, self, true, third))
                horns(bb, mat, cx, cy, cz, headYaw, height, Modules.HORNS);
            if (Modules.EARS.enabled && show(Modules.EARS, self, true, third))
                ears(bb, mat, cx, cy, cz, headYaw, height, Modules.EARS);
            if (Modules.WINGS.enabled && show(Modules.WINGS, self, true, third))
                wings(bb, mat, cx, cy, cz, yaw, height, Modules.WINGS, time);
            if (Modules.ANGEL.enabled && show(Modules.ANGEL, self, true, third))
                angel(bb, mat, cx, cy, cz, yaw, height, Modules.ANGEL, time);
            if (Modules.AURA.enabled && show(Modules.AURA, self, false, third))
                aura(bb, mat, cx, cy, cz, Modules.AURA, time);
            if (Modules.ORBS.enabled && show(Modules.ORBS, self, false, third))
                orbs(bb, mat, cx, cy, cz, height, Modules.ORBS, time);
        }

        if (Modules.RIBBON.enabled) ribbon(bb, mat, mc, cam, td);

        // buffer vazio (ex.: so aureola ligada em 1a pessoa) pode dar erro no end(): garante 1 quad invisivel
        if (quads == 0) {
            for (int i = 0; i < 4; i++) bb.vertex(mat, 0, 0, 0).color(0, 0, 0, 0).next();
        }
        BufferRenderer.drawWithGlobalProgram(bb.end());
        WorldRender.end3d();
    }

    /** Eu vejo sempre (ou so em 3a pessoa); os outros jogadores so se a opcao estiver ligada. */
    private static boolean show(Module m, boolean self, boolean needThird, boolean third) {
        if (self) return !needThird || third;
        return m.b("outros");
    }

    private static int[] rgb(Module m, float offset) {
        if (m.b("arco")) {
            int c = MathHelper.hsvToRgb(((System.currentTimeMillis() % 6000L) / 6000f + offset) % 1f, 0.75f, 1f);
            return new int[]{(c >> 16) & 255, (c >> 8) & 255, c & 255};
        }
        return new int[]{m.i("r"), m.i("g"), m.i("b")};
    }

    private static void v(BufferBuilder bb, Matrix4f m, double x, double y, double z, int[] c, int a) {
        bb.vertex(m, (float) x, (float) y, (float) z).color(c[0], c[1], c[2], a).next();
    }

    private static void line(BufferBuilder bb, Matrix4f m, double ax, double ay, double az,
                             double bx, double by, double bz, float th, int[] c, int a) {
        WorldRender.line(bb, m, ax, ay, az, bx, by, bz, th, c[0], c[1], c[2], a);
        quads++;
    }

    // ---------- chifres ----------
    private static void horns(BufferBuilder bb, Matrix4f m, double cx, double cy, double cz, float yawDeg,
                              float height, Module h) {
        float size = h.f("tamanho");
        double yaw = Math.toRadians(yawDeg);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        int segs = 7;
        for (int side = -1; side <= 1; side += 2) {
            double px = 0, py = 0, pz = 0;
            for (int i = 0; i <= segs; i++) {
                double t = i / (double) segs;
                double lat = side * (0.16 + 0.22 * size * Math.sin(t * 1.35));
                double up = 0.42 * size * t;
                double fw = 0.04 + 0.05 * size * t;
                double x = cx + rx * lat + fx * fw, y = cy + height - 0.03 + up, z = cz + rz * lat + fz * fw;
                if (i > 0) {
                    int[] c = rgb(h, (float) t * 0.3f + (side > 0 ? 0f : 0.5f));
                    line(bb, m, px, py, pz, x, y, z, 0.075f * size * (1f - (float) t * 0.8f), c, 245);
                }
                px = x; py = y; pz = z;
            }
        }
    }

    // ---------- orelhas de gato ----------
    private static void ears(BufferBuilder bb, Matrix4f m, double cx, double cy, double cz, float yawDeg,
                             float height, Module e) {
        float size = e.f("tamanho");
        double yaw = Math.toRadians(yawDeg);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double y0 = cy + height - 0.02;
        for (int side = -1; side <= 1; side += 2) {
            double[][] pt = {{0.06, 0.0, 0.0}, {0.27, 0.0, 0.0}, {0.19, 0.3 * size, -0.03}};   // lateral, altura, frente
            double[][] w = new double[3][3];
            for (int i = 0; i < 3; i++) {
                double lat = side * pt[i][0] * (i == 2 ? 1 : size * 0.6 + 0.4);
                w[i][0] = cx + rx * lat + fx * pt[i][2];
                w[i][1] = y0 + pt[i][1];
                w[i][2] = cz + rz * lat + fz * pt[i][2];
            }
            int[] c = rgb(e, side > 0 ? 0f : 0.5f);
            int[] inner = {Math.min(255, c[0] + 70), Math.min(255, c[1] + 70), Math.min(255, c[2] + 70)};
            v(bb, m, w[0][0], w[0][1], w[0][2], c, 215);
            v(bb, m, w[1][0], w[1][1], w[1][2], c, 215);
            v(bb, m, w[2][0], w[2][1], w[2][2], c, 215);
            v(bb, m, w[2][0], w[2][1], w[2][2], c, 215);
            quads++;
            double mx = (w[0][0] + w[1][0]) / 2, mz = (w[0][2] + w[1][2]) / 2;
            v(bb, m, (w[0][0] * 3 + w[1][0]) / 4, y0 + 0.01, (w[0][2] * 3 + w[1][2]) / 4, inner, 230);
            v(bb, m, (w[0][0] + w[1][0] * 3) / 4, y0 + 0.01, (w[0][2] + w[1][2] * 3) / 4, inner, 230);
            v(bb, m, (mx + w[2][0]) / 2, y0 + 0.17 * size, (mz + w[2][2]) / 2, inner, 230);
            v(bb, m, (mx + w[2][0]) / 2, y0 + 0.17 * size, (mz + w[2][2]) / 2, inner, 230);
            quads++;
            for (int i = 0; i < 3; i++) {
                int j = (i + 1) % 3;
                line(bb, m, w[i][0], w[i][1], w[i][2], w[j][0], w[j][1], w[j][2], 0.03f, c, 245);
            }
        }
    }

    // ---------- aureola ----------
    private static void halo(BufferBuilder bb, Matrix4f m, double cx, double cy, double cz, float height, Module h) {
        double r = h.f("raio"), y = cy + height + h.f("altura");
        int seg = 36;
        for (int i = 0; i < seg; i++) {
            double a1 = Math.PI * 2 * i / seg, a2 = Math.PI * 2 * (i + 1) / seg;
            int[] c = rgb(h, i / (float) seg);
            line(bb, m, cx + Math.cos(a1) * r, y, cz + Math.sin(a1) * r,
                    cx + Math.cos(a2) * r, y, cz + Math.sin(a2) * r, 0.035f, c, 235);
            line(bb, m, cx + Math.cos(a1) * r * 1.07, y, cz + Math.sin(a1) * r * 1.07,
                    cx + Math.cos(a2) * r * 1.07, y, cz + Math.sin(a2) * r * 1.07, 0.08f, c, 55);   // brilho
        }
    }

    // ---------- coroa ----------
    private static void crown(BufferBuilder bb, Matrix4f m, double cx, double cy, double cz, float height, Module cr) {
        float sz = cr.f("tamanho");
        double r = 0.27 * sz, y0 = cy + height + 0.03;
        int spikes = 5;
        for (int k = 0; k < spikes; k++) {
            double aP = Math.PI * 2 * k / spikes, aV = Math.PI * 2 * (k + 0.5) / spikes, aN = Math.PI * 2 * (k + 1) / spikes;
            int[] c = rgb(cr, k / (float) spikes);
            double px = cx + Math.cos(aP) * r, pz = cz + Math.sin(aP) * r, py = y0 + 0.2 * sz;
            double vx = cx + Math.cos(aV) * r, vz = cz + Math.sin(aV) * r, vy = y0 + 0.06 * sz;
            double nx = cx + Math.cos(aN) * r, nz = cz + Math.sin(aN) * r, ny = y0 + 0.2 * sz;
            line(bb, m, px, py, pz, vx, vy, vz, 0.035f, c, 240);
            line(bb, m, vx, vy, vz, nx, ny, nz, 0.035f, c, 240);
            // base
            double bx = cx + Math.cos(aP) * r, bz = cz + Math.sin(aP) * r;
            double b2x = cx + Math.cos(aV) * r, b2z = cz + Math.sin(aV) * r;
            line(bb, m, bx, y0, bz, b2x, y0, b2z, 0.045f, c, 240);
            double b3x = cx + Math.cos(aN) * r, b3z = cz + Math.sin(aN) * r;
            line(bb, m, b2x, y0, b2z, b3x, y0, b3z, 0.045f, c, 240);
            // pontinha brilhante
            line(bb, m, px, py, pz, px, py + 0.04, pz, 0.06f, new int[]{255, 255, 255}, 220);
        }
    }

    // ---------- asas ----------
    private static void wings(BufferBuilder bb, Matrix4f m, double cx, double cy, double cz, float yawDeg,
                              float height, Module w, float time) {
        float size = w.f("tamanho");
        double yaw = Math.toRadians(yawDeg);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);        // frente
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);       // direita
        double bx = -fx, bz = -fz;                              // tras
        double baseY = cy + height * 0.72;
        double ox = cx + bx * 0.2, oz = cz + bz * 0.2;
        double flap = Math.sin(time * w.f("batida") * 2.0) * 0.35;
        int n = 7;

        for (int side = -1; side <= 1; side += 2) {
            double[][] tip = new double[n][3];
            for (int i = 0; i < n; i++) {
                double a = Math.toRadians(-15 + i * (110.0 / (n - 1))) + flap;
                double len = size * (0.55 + 0.7 * Math.sin(Math.PI * (i + 0.5) / n));
                double back = 0.45 - 0.25 * Math.sin(a);
                double norm = Math.sqrt(1 + back * back);
                double lat = Math.cos(a) * side, up = Math.sin(a);
                tip[i][0] = ox + (lat * rx + back * bx) / norm * len;
                tip[i][1] = baseY + up / norm * len;
                tip[i][2] = oz + (lat * rz + back * bz) / norm * len;
            }
            for (int i = 0; i < n - 1; i++) {
                int[] c = rgb(w, (i + (side > 0 ? 0 : n)) / (float) (2 * n));
                // membrana (triangulo origem, ponta i, ponta i+1)
                v(bb, m, ox, baseY, oz, c, 200);
                v(bb, m, tip[i][0], tip[i][1], tip[i][2], c, 90);
                v(bb, m, tip[i + 1][0], tip[i + 1][1], tip[i + 1][2], c, 90);
                v(bb, m, tip[i + 1][0], tip[i + 1][1], tip[i + 1][2], c, 90);
                quads++;
            }
            for (int i = 0; i < n; i++) {
                int[] c = rgb(w, (i + (side > 0 ? 0 : n)) / (float) (2 * n));
                int[] dark = {c[0] * 6 / 10, c[1] * 6 / 10, c[2] * 6 / 10};
                line(bb, m, ox, baseY, oz, tip[i][0], tip[i][1], tip[i][2], 0.028f, dark, 230);
            }
        }
    }


    // ---------- asas de anjo (3 camadas de penas + brilho + osso dourado) ----------
    private static class AW {
        Matrix4f m; double ox, oy, oz, rx, rz, bx, bz, phi, size; int side;
    }

    private static double[] armPt(double t, double size) {
        return new double[]{size * Math.pow(t, 1.05), size * (0.95 * Math.sin(t * Math.PI * 0.75) + 0.03)};
    }

    /** Ponto (L = para o lado, U = para cima, relativos ao ombro) no mundo, ja com a batida e a inclinacao para tras. */
    private static double[] awPt(AW k, double L, double U, double z) {
        double c = Math.cos(k.phi), s = Math.sin(k.phi);
        double lr = L * c - U * s, ur = L * s + U * c;
        double back = z + 0.22 * lr;
        return new double[]{k.ox + k.rx * k.side * lr + k.bx * back, k.oy + ur, k.oz + k.rz * k.side * lr + k.bz * back};
    }

    private static int[] shade(int[] c, float f) {
        return new int[]{Math.min(255, (int) (c[0] * f)), Math.min(255, (int) (c[1] * f)), Math.min(255, (int) (c[2] * f))};
    }

    private static void angelRow(BufferBuilder bb, AW k, Module w, int n, double t0, double t1, double a0, double a1,
                                 double lenBase, double lenGain, double lenPow, double wid, double z,
                                 float shadeF, int alpha, boolean glow, boolean sparkle, float hueOff) {
        for (int i = 0; i < n; i++) {
            double f = n == 1 ? 0 : i / (double) (n - 1);
            double t = t0 + (t1 - t0) * f, a = a0 + (a1 - a0) * f;
            double[] arm = armPt(t, k.size);
            double ln = (lenBase + lenGain * Math.pow(t, lenPow)) * k.size * (glow ? 1.08 : 1.0);
            double wd = wid * k.size * (1 - 0.25 * f) * (glow ? 1.8 : 1.0);
            double dl = Math.sin(a), du = -Math.cos(a), pl = du, pu = -dl;
            double tl = arm[0] + dl * ln, tu = arm[1] + du * ln;
            double ml = arm[0] + dl * ln * 0.45, mu = arm[1] + du * ln * 0.45;
            double[] pB = awPt(k, arm[0], arm[1], z);
            double[] pL = awPt(k, ml - pl * wd, mu - pu * wd, z);
            double[] pT = awPt(k, tl, tu, z);
            double[] pR = awPt(k, ml + pl * wd, mu + pu * wd, z);
            int[] base = rgb(w, hueOff + (float) f * 0.25f);
            int[] c0 = shade(base, shadeF);
            int[] tip = sparkle ? new int[]{(int) (c0[0] * 0.6 + 190 * 0.4), (int) (c0[1] * 0.6 + 215 * 0.4),
                    (int) (c0[2] * 0.6 + 255 * 0.4)} : c0;
            int aMid = glow ? alpha : alpha, aTip = glow ? 0 : (int) (alpha * 0.6);
            v(bb, k.m, pB[0], pB[1], pB[2], c0, alpha);
            v(bb, k.m, pL[0], pL[1], pL[2], shade(c0, 0.86f), aMid);
            v(bb, k.m, pT[0], pT[1], pT[2], tip, aTip);
            v(bb, k.m, pR[0], pR[1], pR[2], c0, aMid);
            quads++;
        }
    }

    private static void angel(BufferBuilder bb, Matrix4f m, double cx, double cy, double cz, float yawDeg,
                              float height, Module w, float time) {
        AW k = new AW();
        double yaw = Math.toRadians(yawDeg);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        k.m = m; k.rx = -Math.cos(yaw); k.rz = -Math.sin(yaw); k.bx = -fx; k.bz = -fz;
        k.ox = cx + k.bx * 0.17; k.oz = cz + k.bz * 0.17; k.oy = cy + height * 0.70;
        k.size = w.f("tamanho");
        k.phi = Math.sin(time * w.f("batida") * 2.0) * 0.14 * (w.f("batida") > 0 ? 1 : 0);
        boolean sparkle = w.b("brilho"), edge = w.b("borda");
        for (int side = -1; side <= 1; side += 2) {
            k.side = side;
            float ho = side > 0 ? 0f : 0.5f;
            // brilho suave atras (sem ele a pena some em fundo claro)
            angelRow(bb, k, w, 9, 0.10, 1.0, 0.05, 0.95, 0.55, 0.62, 0.7, 0.115, -0.012, 1f, 40, true, false, ho);
            // camadas: grandes (fundo) -> medias -> pequenas (frente)
            angelRow(bb, k, w, 9, 0.10, 1.0, 0.05, 0.95, 0.55, 0.62, 0.7, 0.115, 0.0, 0.93f, 240, false, sparkle, ho);
            angelRow(bb, k, w, 8, 0.06, 0.90, 0.02, 0.80, 0.38, 0.32, 0.7, 0.12, 0.012, 1.0f, 245, false, sparkle, ho);
            angelRow(bb, k, w, 8, 0.04, 0.80, 0.0, 0.65, 0.18, 0.16, 1.0, 0.12, 0.024, 1.0f, 250, false, false, ho);
            if (edge) {
                int[] gold = {255, 205, 80};
                int segs = 14;
                double[] prev = null;
                for (int i = 0; i <= segs; i++) {
                    double t = 0.02 + 0.98 * i / segs;
                    double[] a = armPt(t, k.size);
                    double[] p = awPt(k, a[0], a[1], 0.036);
                    if (prev != null)
                        line(bb, m, prev[0], prev[1], prev[2], p[0], p[1], p[2], 0.03f * (float) k.size + 0.012f, gold, 255);
                    prev = p;
                }
            }
        }
    }

    // ---------- aura no chao ----------
    private static void aura(BufferBuilder bb, Matrix4f m, double cx, double cy, double cz, Module a, float time) {
        int rings = a.i("aneis");
        double base = a.f("raio");
        float vel = a.f("vel");
        for (int k = 0; k < rings; k++) {
            double rr = base * (0.55 + 0.45 * (k + 1) / rings) * (1 + 0.04 * Math.sin(time * 2 + k));
            double rot = time * vel * (k % 2 == 0 ? 1 : -1) + k * 0.7;
            int dashes = 8 + k * 2;
            double step = Math.PI * 2 / dashes;
            for (int d = 0; d < dashes; d++) {
                double s = rot + d * step, e = s + step * 0.6;
                int[] c = rgb(a, d / (float) dashes + k * 0.1f);
                int parts = 4;
                for (int q = 0; q < parts; q++) {
                    double a1 = s + (e - s) * q / parts, a2 = s + (e - s) * (q + 1) / parts;
                    line(bb, m, cx + Math.cos(a1) * rr, cy + 0.03, cz + Math.sin(a1) * rr,
                            cx + Math.cos(a2) * rr, cy + 0.03, cz + Math.sin(a2) * rr, 0.05f, c, 210);
                }
            }
        }
    }

    // ---------- orbes ----------
    private static void orbs(BufferBuilder bb, Matrix4f m, double cx, double cy, double cz, float height,
                             Module o, float time) {
        int n = o.i("qtd");
        double radius = o.f("raio");
        float vel = o.f("vel");
        float sz = 0.07f * o.f("tamanho");
        for (int i = 0; i < n; i++) {
            double ang = time * vel + i * Math.PI * 2 / n;
            double ox = cx + Math.cos(ang) * radius, oz = cz + Math.sin(ang) * radius;
            double oy = cy + height * 0.55 + Math.sin(time * 2 + i * 1.3) * 0.25;
            int[] c = rgb(o, i / (float) n);
            for (int pass = 0; pass < 2; pass++) {
                double s = pass == 0 ? sz * 1.9 : sz;
                float th = pass == 0 ? 0.07f * o.f("tamanho") : 0.03f * o.f("tamanho");
                int al = pass == 0 ? 70 : 245;
                int[] cc = pass == 0 ? c : new int[]{Math.min(255, c[0] + 60), Math.min(255, c[1] + 60), Math.min(255, c[2] + 60)};
                line(bb, m, ox - s, oy, oz, ox + s, oy, oz, th, cc, al);
                line(bb, m, ox, oy - s, oz, ox, oy + s, oz, th, cc, al);
                line(bb, m, ox, oy, oz - s, ox, oy, oz + s, th, cc, al);
            }
        }
    }

    // ---------- fita arco-iris ----------
    private static void ribbon(BufferBuilder bb, Matrix4f m, MinecraftClient mc, Vec3d cam, float td) {
        Module r = Modules.RIBBON;
        List<double[]> pts = new ArrayList<>(Cosmetics.HISTORY);
        Entity p = mc.player;
        pts.add(new double[]{WorldRender.lerp(td, p.prevX, p.getX()), WorldRender.lerp(td, p.prevY, p.getY()),
                WorldRender.lerp(td, p.prevZ, p.getZ())});
        int n = pts.size();
        if (n < 2) return;
        float width = r.f("altura");
        for (int i = 0; i < n - 1; i++) {
            double[] a = pts.get(i), b = pts.get(i + 1);
            float t1 = i / (float) (n - 1), t2 = (i + 1) / (float) (n - 1);
            int[] c1 = rgb(r, t1 * 0.8f), c2 = rgb(r, t2 * 0.8f);
            int al1 = (int) (30 + 200 * t1), al2 = (int) (30 + 200 * t2);
            double h1 = width * (0.3 + 0.7 * t1), h2 = width * (0.3 + 0.7 * t2);
            double y1 = 0.15;
            v(bb, m, a[0] - cam.x, a[1] + y1 - cam.y, a[2] - cam.z, c1, al1);
            v(bb, m, b[0] - cam.x, b[1] + y1 - cam.y, b[2] - cam.z, c2, al2);
            v(bb, m, b[0] - cam.x, b[1] + y1 + h2 - cam.y, b[2] - cam.z, c2, al2);
            v(bb, m, a[0] - cam.x, a[1] + y1 + h1 - cam.y, a[2] - cam.z, c1, al1);
            quads++;
        }
    }
}
