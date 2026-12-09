package pixel3ds.ui;

import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.util.function.Consumer;

import javax.swing.JPanel;
import javax.swing.Timer;

import pixel3ds.model.Scene;
import pixel3ds.model.Shape3D;
import pixel3ds.render.Camera;
import pixel3ds.render.Renderer;

/**
 * Vista 3D: dibuja la escena y gestiona el mouse (orbitar, zoom, seleccionar).
 *
 * <p>Para que no se trabe: mientras algo se mueve (orbitar, zoom, sliders, redimensionar) se
 * dibuja en calidad rápida; cuando pasan ~160 ms sin cambios se redibuja una sola vez en
 * calidad alta (antialiasing por supersampling). Si el modo rápido tarda demasiado, baja solo
 * la resolución de render.</p>
 */
public class ViewportPanel extends JPanel {

    private static final int SETTLE_MS = 160;
    private static final long MAX_SUPERSAMPLE_PIXELS = 6_000_000L;

    private final Scene scene;
    private final Camera camera = new Camera();
    private final Renderer renderer = new Renderer();
    private Shape3D selected;
    private Point lastPoint, pressPoint;
    private Consumer<Shape3D> onSelect = s -> { };

    private boolean selectable = true;       // false en vistas previas: el clic no selecciona
    private boolean highQuality = true;      // preferencia del usuario (suavizado al reposo)
    private boolean settled = true;          // true = ya pasó el movimiento, toca dibujar en calidad alta
    private double fastScale = 1.0;          // escala de render mientras hay movimiento
    private final Timer settleTimer;

    public ViewportPanel(Scene scene) {
        this.scene = scene;
        setPreferredSize(new Dimension(800, 600));
        setOpaque(true);
        setBackground(Theme.BG);

        settleTimer = new Timer(SETTLE_MS, e -> {
            settled = true;
            repaint();
        });
        settleTimer.setRepeats(false);

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                lastPoint = e.getPoint();
                pressPoint = e.getPoint();
            }

            @Override public void mouseDragged(MouseEvent e) {
                int dx = e.getX() - lastPoint.x, dy = e.getY() - lastPoint.y;
                camera.yaw += dx * 0.01;
                camera.pitch = Math.max(-1.5, Math.min(1.5, camera.pitch + dy * 0.01));
                lastPoint = e.getPoint();
                touch();
            }

            @Override public void mouseReleased(MouseEvent e) {
                if (selectable && pressPoint != null && pressPoint.distance(e.getPoint()) < 4)
                    select(renderer.pick(e.getX(), e.getY()));
            }

            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                if (e.isControlDown() && selected != null) {     // Ctrl + rueda: agrandar / achicar la figura
                    scaleSelected(Math.pow(1.1, -e.getPreciseWheelRotation()));
                    return;
                }
                camera.distance = Math.max(2.5, Math.min(40, camera.distance * Math.pow(1.1, e.getPreciseWheelRotation())));
                touch();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);

        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { touch(); }
        });
    }

    public void setOnSelect(Consumer<Shape3D> onSelect) { this.onSelect = onSelect; }
    public Shape3D getSelected() { return selected; }

    public void select(Shape3D s) {
        selected = s;
        onSelect.accept(s);
        repaint();
    }

    /** Agranda (k &gt; 1) o achica (k &lt; 1) la figura seleccionada y avisa para que el panel se actualice. */
    public void scaleSelected(double k) {
        if (selected == null) return;
        selected.scaleBy(k);
        onSelect.accept(selected);
        touch();
    }

    public void setSelectable(boolean selectable) { this.selectable = selectable; }

    public void setCameraDistance(double distance) {
        camera.distance = distance;
        touch();
    }

    public void resetCamera() {
        camera.reset();
        touch();
    }

    public void setShowGrid(boolean show) {
        renderer.showGrid = show;
        repaint();
    }

    /** Activa o desactiva el suavizado de alta calidad al quedar en reposo (desactivarlo ahorra CPU). */
    public void setHighQuality(boolean on) {
        highQuality = on;
        repaint();
    }

    /**
     * Pide un redibujado "rápido" y programa el de calidad alta para cuando pare el movimiento.
     * Úsalo para cualquier cambio continuo (arrastrar, sliders, zoom...).
     */
    public void touch() {
        settled = false;
        settleTimer.restart();
        repaint();
    }

    /** Texto con lo que costó el último frame, para la barra de estado. */
    public String getStatsText() {
        return String.format("Render %.1f ms  ·  %d triángulos  ·  %s", renderer.lastMs, renderer.lastTris,
                settled && highQuality ? "calidad alta" : "calidad rápida");
    }

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        Graphics2D g2 = (Graphics2D) g.create();

        double scale;
        if (settled) scale = highQuality && (long) w * h * 4 <= MAX_SUPERSAMPLE_PIXELS ? 2.0 : 1.0;
        else scale = fastScale;

        renderer.render(g2, scene, camera, selected, w, h, scale);

        if (!settled) {   // ajusta la resolución de render según lo que cueste: fluidez primero
            if (renderer.lastMs > 24 && fastScale > 0.5) fastScale = Math.max(0.5, fastScale * 0.8);
            else if (renderer.lastMs < 7 && fastScale < 1.0) fastScale = Math.min(1.0, fastScale * 1.15);
        }

        drawHint(g2, w, h);
        g2.dispose();
    }

    private void drawHint(Graphics2D g, int w, int h) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(Theme.FONT_SMALL);
        String text = "Arrastrar: orbitar   ·   Rueda: zoom   ·   Clic: seleccionar   ·   Ctrl+rueda o + / −: agrandar   ·   Supr: eliminar";
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(text), padX = 14, bh = 26;
        int bw = tw + padX * 2, bx = (w - bw) / 2, by = h - bh - 14;
        if (bw > w - 20) return;
        g.setColor(Theme.alpha(Theme.BG, 190));
        g.fillRoundRect(bx, by, bw, bh, bh, bh);
        g.setColor(Theme.alpha(Theme.BORDER, 220));
        g.drawRoundRect(bx, by, bw - 1, bh - 1, bh, bh);
        g.setColor(Theme.MUTED);
        g.drawString(text, bx + padX, by + (bh - fm.getHeight()) / 2 + fm.getAscent());
    }
}
