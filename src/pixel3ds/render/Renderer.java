package pixel3ds.render;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;

import pixel3ds.model.Mesh;
import pixel3ds.model.Scene;
import pixel3ds.model.Shape3D;

/**
 * Renderizador 3D por software, pensado para gastar poco:
 * <ul>
 *   <li>Rasterizador propio con z-buffer: las figuras que se cruzan se ven bien y el costo
 *       depende de los píxeles, no de ordenar caras.</li>
 *   <li>Cero objetos nuevos por frame: todo vive en arreglos que se reutilizan.</li>
 *   <li>Se descartan las caras traseras (mallas cerradas) y lo que queda fuera de pantalla.</li>
 *   <li>Sombreado suave (Gouraud) con brillo: una esfera de pocas caras se ve redonda.</li>
 *   <li>Escala de render variable: baja mientras orbitas (fluido) y 2x con reducción
 *       (antialiasing real) cuando sueltas el mouse.</li>
 * </ul>
 */
public class Renderer {

    public boolean showGrid = true;

    // ---- estadísticas del último frame ----
    public double lastMs;
    public int lastTris;
    public int lastShapes;

    // ---- luz fija a la cámara (espacio de vista: x derecha, y arriba, z hacia adentro) ----
    private static final double LX, LY, LZ, HX, HY, HZ;
    static {
        double l = Math.sqrt(0.40 * 0.40 + 0.62 * 0.62 + 0.67 * 0.67);
        LX = -0.40 / l; LY = 0.62 / l; LZ = -0.67 / l;
        // vector medio entre la luz y el ojo (0,0,-1)
        double hx = LX, hy = LY, hz = LZ - 1;
        double h = Math.sqrt(hx * hx + hy * hy + hz * hz);
        HX = hx / h; HY = hy / h; HZ = hz / h;
    }

    private static final Color ACCENT = new Color(0x6C8CFF);
    private static final int BG_TOP = 0x262A3F, BG_BOTTOM = 0x10121A;

    /** Búferes de un tamaño concreto (se guardan varios para no reasignar al cambiar de calidad). */
    private static final class Target {
        final int w, h;
        final BufferedImage img;
        final int[] px;
        final float[] z;
        final short[] ids;
        Target(int w, int h) {
            this.w = w; this.h = h;
            img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            px = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();
            z = new float[w * h];
            ids = new short[w * h];
        }
    }

    private final Target[] cache = new Target[3];
    private int cacheNext;
    private Target t;                 // destino del frame actual
    private double renderScale = 1;
    private BufferedImage outImg;     // resultado reducido (antialiasing)
    private Shape3D[] frame = new Shape3D[0];

    // ---- matrices y vértices de la figura en proceso (reutilizados) ----
    private final double[] cm = new double[9];       // cámara
    private final double[] rot = new double[9], rx = new double[9], ry = new double[9], rz = new double[9];
    private final double[] tmp = new double[9], mr = new double[9];
    private final double[] a = new double[9];        // vértice -> vista
    private final double[] nm = new double[9];       // normal -> vista
    private double tx, ty, tz;
    private double[] vx = new double[64], vy = new double[64], vz = new double[64];
    private double focal, hcx, hcy;

    // ---- polígono en proceso ----
    private double[] gx = new double[64], gy = new double[64], gz = new double[64], gd = new double[64], gs = new double[64];
    private double[] cx = new double[66], cy = new double[66], cz = new double[66], cd = new double[66], cs = new double[66];
    private double[] sx = new double[66], sy = new double[66], sz = new double[66];
    private int cr, cg, cb;
    private int curId;
    private boolean idOnly;
    private byte[] vis = new byte[64];

    private final Path2D.Float path = new Path2D.Float();

    // ======================================================================
    //  API
    // ======================================================================

    /**
     * Dibuja la escena en {@code g}.
     *
     * @param scale escala de render: 2 = antialiasing por supersampling (calidad máxima en reposo),
     *              1 = normal, 0.5 = ahorro para escenas pesadas mientras se mueve.
     */
    public void render(Graphics2D g, Scene scene, Camera cam, Shape3D selected, int w, int h, double scale) {
        long t0 = System.nanoTime();
        w = Math.max(1, w);
        h = Math.max(1, h);
        selectTarget(w, h, scale);
        renderScale = (double) t.w / w;

        cam.matrix(cm);
        focal = cam.focal(t.w, t.h);
        hcx = t.w / 2.0;
        hcy = t.h / 2.0;

        // fondo degradado (una fila = un color) y limpieza de búferes
        for (int y = 0; y < t.h; y++) {
            double k = y / (double) Math.max(1, t.h - 1);
            int r = lerp(BG_TOP >> 16 & 255, BG_BOTTOM >> 16 & 255, k);
            int gg = lerp(BG_TOP >> 8 & 255, BG_BOTTOM >> 8 & 255, k);
            int b = lerp(BG_TOP & 255, BG_BOTTOM & 255, k);
            Arrays.fill(t.px, y * t.w, (y + 1) * t.w, (r << 16) | (gg << 8) | b);
        }
        Arrays.fill(t.z, 0f);
        Arrays.fill(t.ids, (short) 0);

        Graphics2D gr = t.img.createGraphics();
        gr.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        gr.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        if (showGrid) drawGrid(gr, cam);

        int n = scene.size();
        if (frame.length != n) frame = new Shape3D[n];
        frame = scene.getShapes().toArray(frame);

        lastTris = 0;
        lastShapes = n;
        for (int i = 0; i < n; i++)
            if (!frame[i].wireframe) drawSolid(frame[i], i + 1, false, cam);
        for (int i = 0; i < n; i++)
            if (frame[i].wireframe) {
                drawSolid(frame[i], i + 1, true, cam);   // solo para poder seleccionarla con clic
                drawWire(gr, frame[i], cam);
            }
        if (selected != null) drawSelection(gr, selected, cam);
        gr.dispose();

        present(g, w, h);
        lastMs = (System.nanoTime() - t0) / 1e6;
    }

    /** Devuelve la figura que está más cerca en el píxel (x, y) de la vista, o null. */
    public Shape3D pick(int x, int y) {
        if (t == null) return null;
        // un pequeño radio hace más fácil acertarle a figuras delgadas
        int r = (int) Math.ceil(renderScale * 1.5);
        int px = (int) Math.round(x * renderScale), py = (int) Math.round(y * renderScale);
        for (int d = 0; d <= r; d += Math.max(1, r)) {
            for (int yy = py - d; yy <= py + d; yy++)
                for (int xx = px - d; xx <= px + d; xx++) {
                    if (xx < 0 || yy < 0 || xx >= t.w || yy >= t.h) continue;
                    int id = t.ids[yy * t.w + xx] & 0x7fff;
                    if (id > 0 && id <= frame.length) return frame[id - 1];
                }
        }
        return null;
    }

    // ======================================================================
    //  Búferes y salida
    // ======================================================================

    private void selectTarget(int w, int h, double scale) {
        int tw = Math.max(1, (int) Math.round(w * scale)), th = Math.max(1, (int) Math.round(h * scale));
        for (Target c : cache)
            if (c != null && c.w == tw && c.h == th) { t = c; return; }
        t = new Target(tw, th);
        cache[cacheNext] = t;
        cacheNext = (cacheNext + 1) % cache.length;
    }

    private void present(Graphics2D g, int w, int h) {
        if (t.w == w && t.h == h) {
            g.drawImage(t.img, 0, 0, null);
        } else if (t.w == 2 * w && t.h == 2 * h) {
            if (outImg == null || outImg.getWidth() != w || outImg.getHeight() != h)
                outImg = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            int[] out = ((DataBufferInt) outImg.getRaster().getDataBuffer()).getData();
            int[] in = t.px;
            int iw = t.w;
            for (int y = 0; y < h; y++) {
                int r0 = 2 * y * iw, o = y * w;
                for (int x = 0; x < w; x++) {
                    int i = r0 + 2 * x;
                    int p0 = in[i], p1 = in[i + 1], p2 = in[i + iw], p3 = in[i + iw + 1];
                    int r = ((p0 >> 16 & 255) + (p1 >> 16 & 255) + (p2 >> 16 & 255) + (p3 >> 16 & 255) + 2) >> 2;
                    int gg = ((p0 >> 8 & 255) + (p1 >> 8 & 255) + (p2 >> 8 & 255) + (p3 >> 8 & 255) + 2) >> 2;
                    int b = ((p0 & 255) + (p1 & 255) + (p2 & 255) + (p3 & 255) + 2) >> 2;
                    out[o + x] = (r << 16) | (gg << 8) | b;
                }
            }
            g.drawImage(outImg, 0, 0, null);
        } else {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(t.img, 0, 0, w, h, null);
        }
    }

    // ======================================================================
    //  Preparación de una figura
    // ======================================================================

    /** Calcula las matrices de la figura y lleva todos sus vértices al espacio de la cámara. */
    private void setup(Shape3D s, Camera cam) {
        Mesh m = s.getMesh();
        double[] v = m.vertexArray();
        int nv = v.length / 3;
        if (vx.length < nv) { vx = new double[nv]; vy = new double[nv]; vz = new double[nv]; }

        // R = Rz · Ry · Rx   (mismo orden que Shape3D.worldVertices)
        double ca = Math.cos(Math.toRadians(s.rx)), sa = Math.sin(Math.toRadians(s.rx));
        double cb2 = Math.cos(Math.toRadians(s.ry)), sb = Math.sin(Math.toRadians(s.ry));
        double cc = Math.cos(Math.toRadians(s.rz)), sc = Math.sin(Math.toRadians(s.rz));
        set(rx, 1, 0, 0, 0, ca, -sa, 0, sa, ca);
        set(ry, cb2, 0, sb, 0, 1, 0, -sb, 0, cb2);
        set(rz, cc, -sc, 0, sc, cc, 0, 0, 0, 1);
        mul(rz, ry, tmp);
        mul(tmp, rx, rot);
        mul(cm, rot, mr);                       // cámara · rotación

        double isx = 1 / nonZero(s.sx), isy = 1 / nonZero(s.sy), isz = 1 / nonZero(s.sz);
        for (int r = 0; r < 3; r++) {
            a[r * 3] = mr[r * 3] * s.sx;  a[r * 3 + 1] = mr[r * 3 + 1] * s.sy;  a[r * 3 + 2] = mr[r * 3 + 2] * s.sz;
            nm[r * 3] = mr[r * 3] * isx;  nm[r * 3 + 1] = mr[r * 3 + 1] * isy;  nm[r * 3 + 2] = mr[r * 3 + 2] * isz;
        }
        tx = cm[0] * s.px + cm[1] * s.py + cm[2] * s.pz;
        ty = cm[3] * s.px + cm[4] * s.py + cm[5] * s.pz;
        tz = cm[6] * s.px + cm[7] * s.py + cm[8] * s.pz + cam.distance;

        for (int i = 0; i < nv; i++) {
            double x = v[3 * i], y = v[3 * i + 1], z = v[3 * i + 2];
            vx[i] = a[0] * x + a[1] * y + a[2] * z + tx;
            vy[i] = a[3] * x + a[4] * y + a[5] * z + ty;
            vz[i] = a[6] * x + a[7] * y + a[8] * z + tz;
        }
    }

    // ======================================================================
    //  Figuras sólidas
    // ======================================================================

    private void drawSolid(Shape3D s, int id, boolean idOnlyMode, Camera cam) {
        Mesh m = s.getMesh();
        setup(s, cam);
        int[][] faces = m.faceArray();
        float[] fn = m.faceNormals();
        float[][] cn = m.cornerNormals();
        boolean closed = m.isClosed();

        Color base = s.getColor();
        cr = base.getRed(); cg = base.getGreen(); cb = base.getBlue();
        curId = id & 0x7fff;
        idOnly = idOnlyMode;

        // dirección "arriba" en el espacio de la cámara (para luz ambiente de cielo/suelo)
        double upx = cm[1], upy = cm[4], upz = cm[7];

        for (int fi = 0; fi < faces.length; fi++) {
            int[] f = faces[fi];
            int n = f.length;

            // ¿mira hacia la cámara?
            double nx = nm[0] * fn[3 * fi] + nm[1] * fn[3 * fi + 1] + nm[2] * fn[3 * fi + 2];
            double ny = nm[3] * fn[3 * fi] + nm[4] * fn[3 * fi + 1] + nm[5] * fn[3 * fi + 2];
            double nz = nm[6] * fn[3 * fi] + nm[7] * fn[3 * fi + 1] + nm[8] * fn[3 * fi + 2];
            int p = f[0];
            boolean flip = false;
            if (nx * vx[p] + ny * vy[p] + nz * vz[p] >= 0) {
                if (closed) continue;      // cara trasera: no se dibuja
                flip = true;               // plano visto por detrás
            }

            if (n + 2 > gx.length) growPoly(n + 2);
            boolean clip = false, any = false;
            for (int k = 0; k < n; k++) {
                int i = f[k];
                gx[k] = vx[i]; gy[k] = vy[i]; gz[k] = vz[i];
                if (gz[k] < Camera.NEAR) clip = true; else any = true;
            }
            if (!any) continue;

            if (!idOnly) {
                float[] c = cn[fi];
                for (int k = 0; k < n; k++) {
                    double lx = nm[0] * c[3 * k] + nm[1] * c[3 * k + 1] + nm[2] * c[3 * k + 2];
                    double ly = nm[3] * c[3 * k] + nm[4] * c[3 * k + 1] + nm[5] * c[3 * k + 2];
                    double lz = nm[6] * c[3 * k] + nm[7] * c[3 * k + 1] + nm[8] * c[3 * k + 2];
                    double len = Math.sqrt(lx * lx + ly * ly + lz * lz);
                    if (len > 1e-9) {
                        double inv = flip ? -1 / len : 1 / len;
                        lx *= inv; ly *= inv; lz *= inv;
                    }
                    double ndl = lx * LX + ly * LY + lz * LZ;
                    gd[k] = 0.30 + 0.14 * (lx * upx + ly * upy + lz * upz) + (ndl > 0 ? 0.62 * ndl : 0);
                    double ndh = lx * HX + ly * HY + lz * HZ;
                    if (ndh > 0) {
                        double q = ndh * ndh;   // ^2
                        q *= q;                 // ^4
                        q *= q;                 // ^8
                        q *= q;                 // ^16
                        q *= q;                 // ^32
                        gs[k] = q * 0.20 * 255;
                    } else {
                        gs[k] = 0;
                    }
                }
            }

            int cnt;
            if (clip) {
                cnt = clipNear(n);
            } else {
                for (int k = 0; k < n; k++) { cx[k] = gx[k]; cy[k] = gy[k]; cz[k] = gz[k]; cd[k] = gd[k]; cs[k] = gs[k]; }
                cnt = n;
            }
            for (int k = 0; k < cnt; k++) {
                double iz = 1 / cz[k];
                sx[k] = hcx + cx[k] * focal * iz;
                sy[k] = hcy - cy[k] * focal * iz;
                sz[k] = iz;
            }
            for (int k = 1; k + 1 < cnt; k++)
                tri(sx[0], sy[0], sz[0], cd[0], cs[0],
                    sx[k], sy[k], sz[k], cd[k], cs[k],
                    sx[k + 1], sy[k + 1], sz[k + 1], cd[k + 1], cs[k + 1]);
        }
    }

    /** Recorta el polígono (gx..) contra el plano cercano; deja el resultado en cx.. y devuelve cuántos vértices. */
    private int clipNear(int n) {
        int out = 0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            boolean inI = gz[i] >= Camera.NEAR, inJ = gz[j] >= Camera.NEAR;
            if (inI) {
                cx[out] = gx[i]; cy[out] = gy[i]; cz[out] = gz[i]; cd[out] = gd[i]; cs[out] = gs[i];
                out++;
            }
            if (inI != inJ) {
                double k = (Camera.NEAR - gz[i]) / (gz[j] - gz[i]);
                cx[out] = gx[i] + (gx[j] - gx[i]) * k;
                cy[out] = gy[i] + (gy[j] - gy[i]) * k;
                cz[out] = Camera.NEAR;
                cd[out] = gd[i] + (gd[j] - gd[i]) * k;
                cs[out] = gs[i] + (gs[j] - gs[i]) * k;
                out++;
            }
        }
        return out;
    }

    /**
     * Rasteriza un triángulo con z-buffer. Los atributos (1/z, difuso, brillo) se interpolan con
     * un plano calculado una sola vez, así el bucle de píxeles solo suma.
     */
    private void tri(double x0, double y0, double z0, double d0, double s0,
                     double x1, double y1, double z1, double d1, double s1,
                     double x2, double y2, double z2, double d2, double s2) {
        double area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0);
        if (!(Math.abs(area) >= 1e-4)) return;

        double minY = Math.min(y0, Math.min(y1, y2)), maxY = Math.max(y0, Math.max(y1, y2));
        int ys = Math.max(0, (int) Math.ceil(minY - 0.5));
        int ye = Math.min(t.h - 1, (int) Math.ceil(maxY - 0.5) - 1);
        if (ys > ye) return;
        double minX = Math.min(x0, Math.min(x1, x2)), maxX = Math.max(x0, Math.max(x1, x2));
        if (maxX < 0 || minX > t.w) return;
        lastTris++;

        double inv = 1 / area;
        double zx = ((z1 - z0) * (y2 - y0) - (z2 - z0) * (y1 - y0)) * inv;
        double zy = ((z2 - z0) * (x1 - x0) - (z1 - z0) * (x2 - x0)) * inv;
        double dx = ((d1 - d0) * (y2 - y0) - (d2 - d0) * (y1 - y0)) * inv;
        double dy = ((d2 - d0) * (x1 - x0) - (d1 - d0) * (x2 - x0)) * inv;
        double sxg = ((s1 - s0) * (y2 - y0) - (s2 - s0) * (y1 - y0)) * inv;
        double syg = ((s2 - s0) * (x1 - x0) - (s1 - s0) * (x2 - x0)) * inv;

        // ordenar por Y: (ax,ay) arriba, (bx,by) en medio, (ex,ey) abajo
        double ax = x0, ay = y0, bx = x1, by = y1, ex = x2, ey = y2, tt;
        if (ay > by) { tt = ax; ax = bx; bx = tt; tt = ay; ay = by; by = tt; }
        if (by > ey) { tt = bx; bx = ex; ex = tt; tt = by; by = ey; ey = tt; }
        if (ay > by) { tt = ax; ax = bx; bx = tt; tt = ay; ay = by; by = tt; }

        final int W = t.w;
        final int[] px = t.px;
        final float[] zb = t.z;
        final short[] ids = t.ids;
        final boolean only = idOnly;
        final short id = (short) curId;
        final double rr = cr, gg = cg, bb = cb;
        final double longK = (ex - ax) / (ey - ay);

        for (int y = ys; y <= ye; y++) {
            double yc = y + 0.5;
            double xa = ax + (yc - ay) * longK;
            double xb = yc < by ? ax + (bx - ax) * (yc - ay) / (by - ay)
                                : bx + (ex - bx) * (yc - by) / (ey - by);
            double xl = Math.min(xa, xb), xr = Math.max(xa, xb);
            int xs = Math.max(0, (int) Math.ceil(xl - 0.5));
            int xe = Math.min(W - 1, (int) Math.ceil(xr - 0.5) - 1);
            if (xs > xe) continue;

            double ox = xs + 0.5 - x0, oy = yc - y0;
            double z = z0 + zx * ox + zy * oy;
            double d = d0 + dx * ox + dy * oy;
            double sp = s0 + sxg * ox + syg * oy;
            int idx = y * W + xs;
            for (int x = xs; x <= xe; x++, idx++, z += zx, d += dx, sp += sxg) {
                float zf = (float) z;
                if (zf <= zb[idx]) continue;
                ids[idx] = id;
                if (only) continue;
                zb[idx] = zf;
                int r = (int) (rr * d + sp), g = (int) (gg * d + sp), b = (int) (bb * d + sp);
                if (r > 255) r = 255; else if (r < 0) r = 0;
                if (g > 255) g = 255; else if (g < 0) g = 0;
                if (b > 255) b = 255; else if (b < 0) b = 0;
                px[idx] = (r << 16) | (g << 8) | b;
            }
        }
    }

    // ======================================================================
    //  Líneas: alambre, selección y cuadrícula (Java2D, pocas líneas)
    // ======================================================================

    private void drawWire(Graphics2D gr, Shape3D s, Camera cam) {
        Mesh m = s.getMesh();
        setup(s, cam);
        int[] ea = m.edgeA(), eb = m.edgeB();
        path.reset();
        for (int e = 0; e < ea.length; e++) {
            int p = ea[e], q = eb[e];
            seg(path, vx[p], vy[p], vz[p], vx[q], vy[q], vz[q]);
        }
        gr.setColor(s.getColor());
        gr.setStroke(new BasicStroke((float) Math.max(1.0, renderScale)));
        gr.draw(path);
    }

    /** Contorno de la figura seleccionada: silueta y aristas duras (limpio aunque la malla sea densa). */
    private void drawSelection(Graphics2D gr, Shape3D s, Camera cam) {
        Mesh m = s.getMesh();
        setup(s, cam);
        int[][] faces = m.faceArray();
        float[] fn = m.faceNormals();
        boolean closed = m.isClosed();
        if (vis.length < faces.length) vis = new byte[faces.length];
        for (int fi = 0; fi < faces.length; fi++) {
            int p = faces[fi][0];
            double nx = nm[0] * fn[3 * fi] + nm[1] * fn[3 * fi + 1] + nm[2] * fn[3 * fi + 2];
            double ny = nm[3] * fn[3 * fi] + nm[4] * fn[3 * fi + 1] + nm[5] * fn[3 * fi + 2];
            double nz = nm[6] * fn[3 * fi] + nm[7] * fn[3 * fi + 1] + nm[8] * fn[3 * fi + 2];
            vis[fi] = (byte) (!closed || nx * vx[p] + ny * vy[p] + nz * vz[p] < 0 ? 1 : 0);
        }
        int[] ea = m.edgeA(), eb = m.edgeB(), f0 = m.edgeFace0(), f1 = m.edgeFace1();
        boolean[] hard = m.edgeHard();
        path.reset();
        for (int e = 0; e < ea.length; e++) {
            boolean v0 = vis[f0[e]] != 0, v1 = f1[e] >= 0 && vis[f1[e]] != 0;
            if (v0 != v1 || (v0 && hard[e])) {
                int p = ea[e], q = eb[e];
                seg(path, vx[p], vy[p], vz[p], vx[q], vy[q], vz[q]);
            }
        }
        double k = Math.max(1.0, renderScale);
        gr.setColor(new Color(ACCENT.getRed(), ACCENT.getGreen(), ACCENT.getBlue(), 70));
        gr.setStroke(new BasicStroke((float) (5 * k), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        gr.draw(path);
        gr.setColor(ACCENT);
        gr.setStroke(new BasicStroke((float) (1.8 * k), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        gr.draw(path);
    }

    private void drawGrid(Graphics2D gr, Camera cam) {
        double k = Math.max(1.0, renderScale);
        path.reset();
        for (int i = -8; i <= 8; i++) {
            gseg(path, i, 0, -8, i, 0, 8, cam);
            gseg(path, -8, 0, i, 8, 0, i, cam);
        }
        gr.setStroke(new BasicStroke((float) k));
        gr.setColor(new Color(255, 255, 255, 26));
        gr.draw(path);

        gr.setStroke(new BasicStroke((float) (2.2 * k), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        axis(gr, cam, new Color(0xE5484D), 2, 0, 0);
        axis(gr, cam, new Color(0x46A758), 0, 2, 0);
        axis(gr, cam, new Color(0x3E63DD), 0, 0, 2);
    }

    private void axis(Graphics2D gr, Camera cam, Color c, double x, double y, double z) {
        path.reset();
        gseg(path, 0, 0, 0, x, y, z, cam);
        gr.setColor(c);
        gr.draw(path);
    }

    /** Segmento en coordenadas del mundo. */
    private void gseg(Path2D.Float p, double ax, double ay, double az, double bx, double by, double bz, Camera cam) {
        seg(p,
            cm[0] * ax + cm[1] * ay + cm[2] * az, cm[3] * ax + cm[4] * ay + cm[5] * az, cm[6] * ax + cm[7] * ay + cm[8] * az + cam.distance,
            cm[0] * bx + cm[1] * by + cm[2] * bz, cm[3] * bx + cm[4] * by + cm[5] * bz, cm[6] * bx + cm[7] * by + cm[8] * bz + cam.distance);
    }

    /** Segmento en espacio de cámara, recortado contra el plano cercano y proyectado. */
    private void seg(Path2D.Float p, double ax, double ay, double az, double bx, double by, double bz) {
        if (az < Camera.NEAR && bz < Camera.NEAR) return;
        if (az < Camera.NEAR) {
            double k = (Camera.NEAR - az) / (bz - az);
            ax += (bx - ax) * k; ay += (by - ay) * k; az = Camera.NEAR;
        } else if (bz < Camera.NEAR) {
            double k = (Camera.NEAR - bz) / (az - bz);
            bx += (ax - bx) * k; by += (ay - by) * k; bz = Camera.NEAR;
        }
        p.moveTo((float) (hcx + ax * focal / az), (float) (hcy - ay * focal / az));
        p.lineTo((float) (hcx + bx * focal / bz), (float) (hcy - by * focal / bz));
    }

    // ======================================================================
    //  Utilidades
    // ======================================================================

    private void growPoly(int n) {
        int len = Math.max(n, gx.length * 2);
        gx = new double[len]; gy = new double[len]; gz = new double[len]; gd = new double[len]; gs = new double[len];
        cx = new double[len + 2]; cy = new double[len + 2]; cz = new double[len + 2]; cd = new double[len + 2]; cs = new double[len + 2];
        sx = new double[len + 2]; sy = new double[len + 2]; sz = new double[len + 2];
    }

    private static int lerp(int a, int b, double k) { return (int) Math.round(a + (b - a) * k); }

    private static double nonZero(double v) { return Math.abs(v) < 1e-6 ? 1e-6 : v; }

    private static void set(double[] m, double... v) { System.arraycopy(v, 0, m, 0, 9); }

    private static void mul(double[] p, double[] q, double[] out) {
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 3; c++)
                out[r * 3 + c] = p[r * 3] * q[c] + p[r * 3 + 1] * q[3 + c] + p[r * 3 + 2] * q[6 + c];
    }
}
