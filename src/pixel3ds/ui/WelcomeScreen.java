package pixel3ds.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import pixel3ds.model.CustomShape;
import pixel3ds.model.Scene;
import pixel3ds.model.ShapeType;
import pixel3ds.templates.Templates;

/** Pantalla de bienvenida: elegir cómo empezar (escena en blanco, figura propia o plantilla) y ver los controles. */
public class WelcomeScreen extends JPanel {

    /** Lo que puede pedir el usuario desde esta pantalla. */
    public interface Listener {
        void blank();
        void design();
        void template(Consumer<Scene> template);
        void resume();
    }

    private static final int CONTENT_W = 860;

    private final ModernButton resumeButton = new ModernButton("Volver a mi escena  →", ModernButton.Kind.PRIMARY);

    public WelcomeScreen(Listener l) {
        setOpaque(true);
        setLayout(new BorderLayout());

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(34, 0, 34, 0));

        JLabel title = new JLabel("¡Bienvenido a Pixel3DS!");
        title.setFont(Theme.FONT_BOLD.deriveFont(30f));
        title.setForeground(Theme.TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = new JLabel("Arma escenas y diseña tus propias figuras en 3D, sin complicarte. ¿Con qué quieres empezar?");
        sub.setFont(Theme.FONT.deriveFont(14f));
        sub.setForeground(Theme.MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(6));
        content.add(sub);
        content.add(Box.createVerticalStrut(24));

        // --- empezar ---
        JPanel big = new JPanel(new GridLayout(1, 2, 16, 0));
        big.setOpaque(false);
        big.setAlignmentX(LEFT_ALIGNMENT);
        big.setMaximumSize(new Dimension(CONTENT_W, 88));
        big.setPreferredSize(new Dimension(CONTENT_W, 88));
        big.add(new Card("Escena en blanco", "Empieza desde cero y agrega las figuras que quieras.",
                ShapeIcons.of(ShapeType.CUBO), false, l::blank));
        big.add(new Card("Diseñar mi propia figura", "Dibuja un contorno, ponle altura y listo: ya es una figura 3D.",
                ShapeIcons.ofProfile(new CustomShape("", new Color(0xFFD166), CustomShape.star(), 0.5, 1)), true, l::design));
        content.add(big);
        content.add(Box.createVerticalStrut(26));

        // --- plantillas ---
        content.add(header("O PARTE DE UNA PLANTILLA"));
        content.add(Box.createVerticalStrut(12));
        JPanel tpl = new JPanel(new GridLayout(1, 4, 12, 0));
        tpl.setOpaque(false);
        tpl.setAlignmentX(LEFT_ALIGNMENT);
        tpl.setMaximumSize(new Dimension(CONTENT_W, 92));
        tpl.setPreferredSize(new Dimension(CONTENT_W, 92));
        tpl.add(new Card("Casa", "Paredes, techo<br>y un árbol.", ShapeIcons.of(ShapeType.PIRAMIDE), false, () -> l.template(Templates::casa)));
        tpl.add(new Card("Robot", "Para practicar con<br>varias piezas.", ShapeIcons.of(ShapeType.CUBO), false, () -> l.template(Templates::robot)));
        tpl.add(new Card("Castillo", "Murallas, torres<br>y portón.", ShapeIcons.of(ShapeType.CILINDRO), false, () -> l.template(Templates::castillo)));
        tpl.add(new Card("Planeta", "Esfera con anillo<br>y lunas.", ShapeIcons.of(ShapeType.ESFERA), false, () -> l.template(Templates::planeta)));
        content.add(tpl);
        content.add(Box.createVerticalStrut(26));

        // --- cómo se usa ---
        content.add(header("CÓMO SE USA"));
        content.add(Box.createVerticalStrut(12));
        JPanel tips = new JPanel(new GridLayout(1, 5, 12, 0));
        tips.setOpaque(false);
        tips.setAlignmentX(LEFT_ALIGNMENT);
        tips.setMaximumSize(new Dimension(CONTENT_W, 62));
        tips.setPreferredSize(new Dimension(CONTENT_W, 62));
        tips.add(tip("Arrastrar", "gira la cámara"));
        tips.add(tip("Rueda", "acerca y aleja"));
        tips.add(tip("Clic", "selecciona una figura"));
        tips.add(tip("Ctrl + rueda  ó  + / −", "agranda o achica"));
        tips.add(tip("Supr", "elimina la figura"));
        content.add(tips);

        resumeButton.setAlignmentX(LEFT_ALIGNMENT);
        resumeButton.addActionListener(e -> l.resume());
        resumeButton.setVisible(false);
        content.add(Box.createVerticalStrut(22));
        content.add(resumeButton);

        // centra el bloque de contenido en la pantalla
        JPanel holder = new JPanel(new GridBagLayout());
        holder.setOpaque(false);
        JPanel fixed = new JPanel(new BorderLayout());
        fixed.setOpaque(false);
        fixed.setPreferredSize(new Dimension(CONTENT_W, content.getPreferredSize().height));
        fixed.add(content, BorderLayout.CENTER);
        holder.add(fixed, new GridBagConstraints());

        JScrollPane scroll = new JScrollPane(holder);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
    }

    /** Muestra u oculta el botón para volver a la escena que ya se estaba armando. */
    public void setCanResume(boolean can) { resumeButton.setVisible(can); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setPaint(new GradientPaint(0, 0, new Color(0x1B1E2B), 0, getHeight(), Theme.BG));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.dispose();
    }

    private static JComponent header(String text) {
        JComponent h = Theme.sectionHeader(text);
        h.setMaximumSize(new Dimension(CONTENT_W, 20));
        return h;
    }

    private static JComponent tip(String key, String what) {
        JPanel p = new JPanel() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Theme.alpha(Theme.PANEL, 200));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g.setColor(Theme.BORDER);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g.dispose();
            }
        };
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JLabel k = new JLabel(key);
        k.setFont(Theme.FONT_BOLD.deriveFont(12.5f));
        k.setForeground(Theme.TEXT);
        JLabel w = new JLabel(what);
        w.setFont(Theme.FONT_SMALL);
        w.setForeground(Theme.MUTED);
        p.add(k);
        p.add(Box.createVerticalStrut(3));
        p.add(w);
        return p;
    }

    /** Tarjeta grande y clicable con icono, título y descripción. */
    private static final class Card extends JPanel {
        private final boolean accent;
        private boolean hover, press;

        Card(String title, String desc, Icon icon, boolean accent, Runnable action) {
            this.accent = accent;
            setOpaque(false);
            setLayout(new BorderLayout(14, 0));
            setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            JLabel ic = new JLabel(icon);
            ic.setVerticalAlignment(JLabel.TOP);
            JLabel t = new JLabel(title);
            t.setFont(Theme.FONT_BOLD.deriveFont(15f));
            t.setForeground(Theme.TEXT);
            JLabel d = new JLabel("<html>" + desc + "</html>");
            d.setFont(Theme.FONT_SMALL);
            d.setForeground(Theme.MUTED);
            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            text.add(t);
            text.add(Box.createVerticalStrut(4));
            text.add(d);
            add(ic, BorderLayout.WEST);
            add(text, BorderLayout.CENTER);

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; press = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { press = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) {
                    boolean fire = press && contains(e.getPoint());
                    press = false;
                    repaint();
                    if (fire) action.run();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = accent ? Theme.mix(Theme.PANEL, Theme.ACCENT, press ? 0.30 : hover ? 0.22 : 0.14)
                                : (press ? Theme.PANEL_HI : hover ? Theme.PANEL_LIGHT : Theme.PANEL);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
            g.setColor(accent ? Theme.alpha(Theme.ACCENT, hover ? 220 : 140) : hover ? Theme.alpha(Theme.ACCENT, 150) : Theme.BORDER);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g.dispose();
        }
    }
}
