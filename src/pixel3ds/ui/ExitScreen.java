package pixel3ds.ui;

import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Dimension;

import javax.swing.JPanel;
import javax.swing.Timer;

import pixel3ds.model.Mesh;
import pixel3ds.model.Primitives;

/**
 * Pantalla de salida en dos pasos: primero pregunta "¿Salir?" (con opción de seguir trabajando)
 * y, si se confirma, muestra una despedida breve y cierra la aplicación.
 */
public class ExitScreen extends JPanel {

    private static final int FAREWELL_MS = 1500;

    private final Runnable onStay, onQuit;
    private final Mesh cube = Primitives.cube();
    private final Timer timer;
    private final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
    private long startTime, quitTime;
    private boolean leaving;

    public ExitScreen(Runnable onStay, Runnable onQuit) {
        this.onStay = onStay;
        this.onQuit = onQuit;
        setOpaque(true);
        setBackground(Theme.BG);
        setLayout(null);                                   // los botones se colocan a mano en doLayout

        timer = new Timer(16, e -> {
            if (leaving && System.currentTimeMillis() - quitTime >= FAREWELL_MS) {
                ((Timer) e.getSource()).stop();
                onQuit.run();
            }
            repaint();
        });

        ModernButton stay = new ModernButton("Seguir trabajando", ModernButton.Kind.PRIMARY);
        ModernButton quit = new ModernButton("Salir");
        stay.addActionListener(e -> { timer.stop(); onStay.run(); });
        quit.addActionListener(e -> beginFarewell());
        buttons.setOpaque(false);
        buttons.add(stay);
        buttons.add(quit);
        add(buttons);
    }

    /** Muestra la pregunta de confirmación (llamar cuando la pantalla se hace visible). */
    public void start() {
        leaving = false;
        buttons.setVisible(true);
        startTime = System.currentTimeMillis();
        timer.start();
    }

    private void beginFarewell() {
        leaving = true;
        quitTime = System.currentTimeMillis();
        buttons.setVisible(false);
    }

    @Override
    public void doLayout() {
        Dimension d = buttons.getPreferredSize();
        buttons.setBounds((getWidth() - d.width) / 2, (int) (getHeight() * 0.40) - 70 + (int) (Math.min(getWidth(), getHeight()) * 0.18) + 40 + 56, d.width, d.height);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        double t = (System.currentTimeMillis() - startTime) / 1000.0;

        g.setPaint(new GradientPaint(0, 0, new Color(0x1B1E2B), 0, h, Theme.BG));
        g.fillRect(0, 0, w, h);

        int cx = w / 2, cy = (int) (h * 0.40) - 70;
        float glow = Math.max(80, Math.min(w, h) * 0.34f);
        g.setPaint(new RadialGradientPaint(cx, cy, glow, new float[] { 0f, 1f },
                new Color[] { Theme.alpha(Theme.ACCENT, 55), Theme.alpha(Theme.ACCENT, 0) }));
        g.fillOval((int) (cx - glow), (int) (cy - glow), (int) (glow * 2), (int) (glow * 2));
        StartScreen.drawCube(g, cube, cx, cy, Math.min(w, h) * 0.09, t * 0.8);

        String title = leaving ? "¡Hasta pronto!" : "¿Salir de Pixel3DS?";
        String sub = leaving ? "Gracias por crear con Pixel3DS. Tus figuras propias quedan guardadas."
                             : "Si sales, la escena actual se pierde (Archivo → Exportar a OBJ la guarda).";
        int ty = cy + (int) (Math.min(w, h) * 0.18) + 40;
        g.setFont(Theme.FONT_BOLD.deriveFont(Font.BOLD, 34f));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(Theme.TEXT);
        g.drawString(title, cx - fm.stringWidth(title) / 2, ty);
        g.setFont(Theme.FONT.deriveFont(14f));
        fm = g.getFontMetrics();
        g.setColor(Theme.MUTED);
        g.drawString(sub, cx - fm.stringWidth(sub) / 2, ty + 30);

        if (leaving) {
            double p = Math.min(1, (System.currentTimeMillis() - quitTime) / (double) FAREWELL_MS);
            int bw = 220, bh = 6, bx = cx - bw / 2, by = ty + 62;
            g.setColor(Theme.PANEL_HI);
            g.fillRoundRect(bx, by, bw, bh, bh, bh);
            g.setColor(Theme.ACCENT);
            g.fillRoundRect(bx, by, Math.max(bh, (int) (bw * (1 - p))), bh, bh, bh);   // se vacía hasta cerrar
        }
        g.dispose();
    }
}
