package pixel3ds.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.util.Arrays;
import java.util.List;

import javax.swing.JPanel;
import javax.swing.Timer;

import pixel3ds.math.Vec3;
import pixel3ds.model.Mesh;
import pixel3ds.model.Primitives;

/**
 * Pantalla de inicio: logo con un cubo girando y una barra de carga.
 * Pasa sola a la bienvenida cuando termina, o antes si se hace clic o se pulsa una tecla.
 */
public class StartScreen extends JPanel {

    private static final int DURATION_MS = 2200;

    private final Runnable onDone;
    private final Timer timer;
    private final Mesh cube = Primitives.cube();
    private long startTime;
    private boolean finished;

    public StartScreen(Runnable onDone) {
        this.onDone = onDone;
        setOpaque(true);
        setBackground(Theme.BG);
        setFocusable(true);
        timer = new Timer(16, e -> {
            if (System.currentTimeMillis() - startTime >= DURATION_MS) finish();
            repaint();
        });
        MouseAdapter click = new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { finish(); }
        };
        addMouseListener(click);
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) { finish(); }
        });
    }

    /** Empieza la animación (llamar cuando la pantalla se hace visible). */
    public void start() {
        finished = false;
        startTime = System.currentTimeMillis();
        timer.start();
        requestFocusInWindow();
    }

    public void stop() { timer.stop(); }

    private void finish() {
        if (finished) return;
        finished = true;
        timer.stop();
        onDone.run();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        double t = Math.max(0, System.currentTimeMillis() - startTime);
        double progress = Math.min(1, t / DURATION_MS);

        g.setPaint(new GradientPaint(0, 0, new Color(0x1B1E2B), 0, h, Theme.BG));
        g.fillRect(0, 0, w, h);

        int cx = w / 2, cy = (int) (h * 0.40);
        float glow = Math.max(80, Math.min(w, h) * 0.38f);
        g.setPaint(new RadialGradientPaint(cx, cy, glow, new float[] { 0f, 1f },
                new Color[] { Theme.alpha(Theme.ACCENT, 70), Theme.alpha(Theme.ACCENT, 0) }));
        g.fillOval((int) (cx - glow), (int) (cy - glow), (int) (glow * 2), (int) (glow * 2));

        drawCube(g, cube, cx, cy, Math.min(w, h) * 0.13, t / 1000.0);

        int ty = cy + (int) (Math.min(w, h) * 0.24);
        g.setFont(Theme.FONT_BOLD.deriveFont(Font.BOLD, 46f));
        FontMetrics fm = g.getFontMetrics();
        String title = "Pixel3DS";
        g.setColor(Theme.TEXT);
        g.drawString(title, cx - fm.stringWidth(title) / 2, ty);

        g.setFont(Theme.FONT.deriveFont(16f));
        fm = g.getFontMetrics();
        String sub = "Editor de figuras 3D";
        g.setColor(Theme.MUTED);
        g.drawString(sub, cx - fm.stringWidth(sub) / 2, ty + 30);

        int bw = 260, bh = 6, bx = cx - bw / 2, by = ty + 62;
        g.setColor(Theme.PANEL_HI);
        g.fillRoundRect(bx, by, bw, bh, bh, bh);
        g.setPaint(new GradientPaint(bx, 0, Theme.ACCENT, bx + bw, 0, Theme.mix(Theme.ACCENT, Color.WHITE, 0.45)));
        double eased = 1 - Math.pow(1 - progress, 2);
        g.fillRoundRect(bx, by, Math.max(bh, (int) (bw * eased)), bh, bh, bh);

        g.setFont(Theme.FONT_SMALL);
        fm = g.getFontMetrics();
        String msg = progress < 1 ? "Preparando el espacio de trabajo…" : "Listo";
        g.setColor(Theme.MUTED);
        g.drawString(msg, cx - fm.stringWidth(msg) / 2, by + 28);

        String skip = "Haz clic para continuar";
        g.setColor(Theme.alpha(Theme.MUTED, 150));
        g.drawString(skip, cx - fm.stringWidth(skip) / 2, h - 28);
        g.dispose();
    }

    /** Cubo sólido girando: ordena las caras de lejos a cerca y las sombrea según la luz. */
    static void drawCube(Graphics2D g, Mesh cube, double cx, double cy, double size, double time) {
        List<Vec3> src = cube.getVertices();
        Vec3[] v = new Vec3[src.size()];
        for (int i = 0; i < v.length; i++) v[i] = src.get(i).rotY(time * 1.1).rotX(0.5).rotZ(0.15 + 0.1 * Math.sin(time));

        List<int[]> faces = cube.getFaces();
        Integer[] order = new Integer[faces.size()];
        double[] depth = new double[order.length];
        Vec3[] normal = new Vec3[order.length];
        for (int i = 0; i < order.length; i++) {
            order[i] = i;
            int[] f = faces.get(i);
            Vec3 a = v[f[0]], b = v[f[1]], c = v[f[2]];
            Vec3 n = b.sub(a), m = c.sub(b);
            n = new Vec3(n.y() * m.z() - n.z() * m.y(), n.z() * m.x() - n.x() * m.z(), n.x() * m.y() - n.y() * m.x()).normalized();
            Vec3 center = new Vec3(0, 0, 0);
            for (int idx : f) center = center.add(v[idx]);
            center = center.mul(1.0 / f.length);
            if (n.dot(center) < 0) n = n.mul(-1);       // que apunte hacia fuera
            normal[i] = n;
            depth[i] = center.z();
        }
        Arrays.sort(order, (p, q) -> Double.compare(depth[q], depth[p]));   // primero las más lejanas

        Vec3 light = new Vec3(-0.45, 0.8, -0.5).normalized();
        for (int i : order) {
            double lit = Math.max(0, normal[i].dot(light));
            Color c = Theme.mix(Theme.mix(Theme.ACCENT, Color.BLACK, 0.62), Theme.mix(Theme.ACCENT, Color.WHITE, 0.30), lit);
            Path2D.Double p = new Path2D.Double();
            int[] f = faces.get(i);
            for (int k = 0; k < f.length; k++) {
                double x = cx + v[f[k]].x() * size * 2, y = cy - v[f[k]].y() * size * 2;
                if (k == 0) p.moveTo(x, y); else p.lineTo(x, y);
            }
            p.closePath();
            g.setColor(c);
            g.fill(p);
            g.setColor(Theme.alpha(Color.WHITE, 40));
            g.draw(p);
        }
    }
}
