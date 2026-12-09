package pixel3ds.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

import javax.swing.Icon;

import java.util.List;

import pixel3ds.model.CustomShape;
import pixel3ds.model.ShapeType;

/** Iconos vectoriales pequeños (dibujados con Java2D) de cada figura de la paleta. */
public final class ShapeIcons {

    private static final int SIZE = 22;

    private ShapeIcons() { }

    public static Icon of(ShapeType type) {
        Color base = type.create().getColor();
        return new Icon() {
            @Override public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.translate(x, y);
                draw(g, type, base);
                g.dispose();
            }
            @Override public int getIconWidth() { return SIZE; }
            @Override public int getIconHeight() { return SIZE; }
        };
    }

    /** Icono de una figura propia: su contorno visto en perspectiva, con el lado en sombra. */
    public static Icon ofProfile(CustomShape shape) {
        Color base = shape.getColor();
        List<double[]> pts = shape.getPoints();
        double minX = 1e9, maxX = -1e9, minY = 1e9, maxY = -1e9;
        for (double[] p : pts) {
            minX = Math.min(minX, p[0]); maxX = Math.max(maxX, p[0]);
            minY = Math.min(minY, p[1]); maxY = Math.max(maxY, p[1]);
        }
        double ext = Math.max(Math.max(maxX - minX, maxY - minY), 1e-6);
        double k = 18 / ext, cx = (minX + maxX) / 2, cy = (minY + maxY) / 2;
        Path2D.Double top = new Path2D.Double();
        for (int i = 0; i < pts.size(); i++) {
            double x = 11 + (pts.get(i)[0] - cx) * k, y = 8.5 + (pts.get(i)[1] - cy) * k * 0.5;
            if (i == 0) top.moveTo(x, y); else top.lineTo(x, y);
        }
        top.closePath();
        return new Icon() {
            @Override public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.translate(x, y);
                g.setColor(dark(base));
                g.fill(top);
                g.translate(0, 5);
                g.setColor(dark(base));
                g.fill(top);
                g.translate(0, -2.5);
                g.setColor(base);
                g.fill(top);
                g.translate(0, -2.5);
                g.setColor(light(base));
                g.fill(top);
                g.dispose();
            }
            @Override public int getIconWidth() { return SIZE; }
            @Override public int getIconHeight() { return SIZE; }
        };
    }

    private static Color light(Color c) { return Theme.mix(c, Color.WHITE, 0.35); }
    private static Color dark(Color c) { return Theme.mix(c, Color.BLACK, 0.38); }

    private static void poly(Graphics2D g, Color c, double... p) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(p[0], p[1]);
        for (int i = 2; i < p.length; i += 2) path.lineTo(p[i], p[i + 1]);
        path.closePath();
        g.setColor(c);
        g.fill(path);
    }

    private static void draw(Graphics2D g, ShapeType type, Color c) {
        switch (type) {
            case CUBO -> {
                poly(g, light(c), 11, 2, 19, 6.5, 11, 11, 3, 6.5);
                poly(g, c, 3, 6.5, 11, 11, 11, 20.5, 3, 16);
                poly(g, dark(c), 11, 11, 19, 6.5, 19, 16, 11, 20.5);
            }
            case PIRAMIDE -> {
                poly(g, c, 11, 2, 2.5, 16, 10, 20, 11, 2);
                poly(g, dark(c), 11, 2, 10, 20, 19.5, 15.5);
            }
            case CILINDRO -> {
                g.setColor(c);
                g.fillRect(4, 6, 14, 10);
                g.fill(new Ellipse2D.Double(4, 13, 14, 7));
                g.setColor(light(c));
                g.fill(new Ellipse2D.Double(4, 2.5, 14, 7));
            }
            case CONO -> {
                g.setColor(c);
                g.fill(new Ellipse2D.Double(3, 14, 16, 6.5));
                poly(g, c, 11, 2, 3, 17, 19, 17);
                poly(g, dark(c), 11, 2, 19, 17, 11, 17);
            }
            case ESFERA -> {
                g.setPaint(new RadialGradientPaint(8f, 7f, 14f, new float[] { 0f, 0.55f, 1f },
                        new Color[] { Theme.mix(c, Color.WHITE, 0.6), c, dark(c) }));
                g.fill(new Ellipse2D.Double(2, 2, 18, 18));
            }
            case TORO -> {
                g.setStroke(new BasicStroke(5.5f));
                g.setColor(c);
                g.draw(new Ellipse2D.Double(4, 5, 14, 12));
                g.setStroke(new BasicStroke(1.6f));
                g.setColor(light(c));
                g.draw(new Ellipse2D.Double(4, 4, 14, 12));
            }
            case PRISMA -> {
                poly(g, light(c), 6, 4, 16, 4, 20, 8, 16, 12, 6, 12, 2, 8);
                poly(g, dark(c), 2, 8, 6, 12, 6, 19, 2, 15);
                poly(g, c, 6, 12, 16, 12, 16, 19, 6, 19);
                poly(g, dark(c), 16, 12, 20, 8, 20, 15, 16, 19);
            }
            case PLANO -> {
                poly(g, dark(c), 1, 13, 11, 18.5, 11, 21, 1, 15.5);
                poly(g, Theme.mix(c, Color.BLACK, 0.2), 11, 18.5, 21, 13, 21, 15.5, 11, 21);
                poly(g, c, 11, 6, 21, 11.5, 11, 18, 1, 11.5);
            }
            default -> { }
        }
    }
}
