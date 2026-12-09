package pixel3ds.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JColorChooser;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import pixel3ds.model.CustomShape;
import pixel3ds.model.Scene;
import pixel3ds.model.Shape3D;

/**
 * Diseñador de figuras: a la izquierda se dibuja el contorno visto desde arriba, a la derecha
 * se ve cómo queda en 3D mientras se dibuja.
 *
 * <ul>
 *   <li>Clic en un espacio vacío: agrega un punto (si está sobre un lado, se mete en ese lado).</li>
 *   <li>Arrastrar un punto: lo mueve (se pega a la cuadrícula).</li>
 *   <li>Clic derecho en un punto: lo borra.</li>
 * </ul>
 */
public class ShapeDesignerDialog extends JDialog {

    private static final int GRID = 8;                  // casillas por unidad: el lienzo mide 2 x 2 → 16 casillas
    private static final double PREVIEW_SCALE = 3.0;

    private CustomShape result;
    private final List<double[]> pts = new ArrayList<>();
    private Color color = new Color(0xFFD166);

    private final Editor editor = new Editor();
    private final Scene previewScene = new Scene();
    private final ViewportPanel preview = new ViewportPanel(previewScene);
    private final JTextField nameField = new JTextField("Mi figura");
    private final JSlider heightSlider = new JSlider(10, 300, 100);
    private final JSlider topSlider = new JSlider(0, 200, 100);
    private final JLabel heightValue = valueLabel();
    private final JLabel topValue = valueLabel();
    private final JLabel message = new JLabel(" ");
    private final ModernButton colorButton = new ModernButton("Color");
    private final ModernButton saveButton;

    /**
     * Abre el diseñador (modal).
     *
     * @param initial figura a editar, o null para empezar con el lienzo vacío
     * @return la figura terminada, o null si se canceló
     */
    public static CustomShape show(Component parent, CustomShape initial) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        if (owner == null && parent instanceof Window w) owner = w;
        ShapeDesignerDialog d = new ShapeDesignerDialog(owner, initial);
        d.setVisible(true);
        return d.result;
    }

    private ShapeDesignerDialog(Window owner, CustomShape initial) {
        super(owner, initial == null ? "Diseñar una figura" : "Editar figura", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getContentPane().setBackground(Theme.BG);
        setLayout(new BorderLayout());

        saveButton = new ModernButton(initial == null ? "Guardar y agregar" : "Guardar cambios", ModernButton.Kind.PRIMARY);
        ModernButton cancel = new ModernButton("Cancelar");

        // ---- encabezado ----
        JPanel head = new JPanel();
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setBackground(Theme.PANEL);
        head.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(14, 20, 14, 20)));
        JLabel t = new JLabel("Diseñador de figuras");
        t.setFont(Theme.FONT_BOLD.deriveFont(17f));
        t.setForeground(Theme.TEXT);
        t.setAlignmentX(LEFT_ALIGNMENT);
        JLabel s = new JLabel("Dibuja el contorno visto desde arriba y se levanta en 3D. Empieza con una forma base o pon tus propios puntos.");
        s.setFont(Theme.FONT_SMALL);
        s.setForeground(Theme.MUTED);
        s.setAlignmentX(LEFT_ALIGNMENT);
        head.add(t);
        head.add(Box.createVerticalStrut(3));
        head.add(s);
        add(head, BorderLayout.NORTH);

        // ---- lienzo ----
        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.setOpaque(false);
        left.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 10));
        left.add(editor, BorderLayout.CENTER);
        JLabel help = new JLabel("Clic: agregar punto   ·   Arrastrar: mover   ·   Clic derecho: borrar punto");
        help.setFont(Theme.FONT_SMALL);
        help.setForeground(Theme.MUTED);
        left.add(help, BorderLayout.SOUTH);
        add(left, BorderLayout.CENTER);

        // ---- panel derecho ----
        JPanel right = new JPanel();
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.setBackground(Theme.BG);
        right.setBorder(BorderFactory.createEmptyBorder(16, 10, 16, 20));
        right.setPreferredSize(new Dimension(360, 0));

        preview.setSelectable(false);
        preview.setShowGrid(true);
        preview.setCameraDistance(9.5);
        preview.setPreferredSize(new Dimension(320, 230));
        preview.setMinimumSize(new Dimension(100, 100));
        preview.setMaximumSize(new Dimension(Integer.MAX_VALUE, 230));
        preview.setAlignmentX(LEFT_ALIGNMENT);
        preview.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        right.add(preview);
        right.add(Box.createVerticalStrut(14));

        right.add(Theme.sectionHeader("NOMBRE"));
        right.add(Box.createVerticalStrut(6));
        nameField.setFont(Theme.FONT);
        nameField.setBackground(Theme.PANEL_LIGHT);
        nameField.setForeground(Theme.TEXT);
        nameField.setCaretColor(Theme.TEXT);
        nameField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        nameField.setAlignmentX(LEFT_ALIGNMENT);
        nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        right.add(nameField);
        right.add(Box.createVerticalStrut(14));

        right.add(Theme.sectionHeader("FORMAS BASE"));
        right.add(Box.createVerticalStrut(6));
        JPanel presets = new JPanel(new GridLayout(2, 4, 6, 6));
        presets.setOpaque(false);
        presets.setAlignmentX(LEFT_ALIGNMENT);
        presets.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        addPreset(presets, "Triángulo", () -> CustomShape.regular(3, 0.9));
        addPreset(presets, "Cuadrado", CustomShape::square);
        addPreset(presets, "Hexágono", () -> CustomShape.regular(6, 0.85));
        addPreset(presets, "Círculo", () -> CustomShape.regular(24, 0.85));
        addPreset(presets, "Estrella", CustomShape::star);
        addPreset(presets, "Flecha", CustomShape::arrow);
        addPreset(presets, "Cruz", CustomShape::plus);
        addPreset(presets, "Letra L", CustomShape::ell);
        right.add(presets);
        right.add(Box.createVerticalStrut(6));
        ModernButton clear = new ModernButton("Borrar todos los puntos", ModernButton.Kind.GHOST).arc(8);
        clear.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        clear.setAlignmentX(LEFT_ALIGNMENT);
        clear.addActionListener(e -> { pts.clear(); changed(); });
        right.add(clear);
        right.add(Box.createVerticalStrut(14));

        right.add(Theme.sectionHeader("FORMA 3D"));
        right.add(Box.createVerticalStrut(6));
        right.add(sliderRow("Altura", heightSlider, heightValue, v -> String.format(Locale.US, "%.2f", v / 100.0)));
        right.add(Box.createVerticalStrut(4));
        right.add(sliderRow("Cima", topSlider, topValue, v -> v == 0 ? "punta" : v + "%"));
        right.add(Box.createVerticalStrut(8));

        colorButton.setHorizontalAlignment(ModernButton.LEFT);
        colorButton.setIconTextGap(10);
        colorButton.setAlignmentX(LEFT_ALIGNMENT);
        colorButton.addActionListener(e -> {
            Color c = JColorChooser.showDialog(this, "Elegir color", color);
            if (c != null) { color = c; showColor(); changed(); }
        });
        right.add(colorButton);
        right.add(Box.createVerticalGlue());

        message.setFont(Theme.FONT_SMALL);
        message.setAlignmentX(LEFT_ALIGNMENT);
        right.add(message);
        right.add(Box.createVerticalStrut(10));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(LEFT_ALIGNMENT);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        buttons.add(cancel);
        buttons.add(saveButton);
        right.add(buttons);
        add(right, BorderLayout.EAST);

        // ---- acciones ----
        heightSlider.addChangeListener(e -> changed());
        topSlider.addChangeListener(e -> changed());
        nameField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { changed(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { changed(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { changed(); }
        });
        cancel.addActionListener(e -> dispose());
        saveButton.addActionListener(e -> {
            result = build();
            if (result != null) dispose();
        });
        getRootPane().setDefaultButton(null);

        if (initial != null) {
            pts.addAll(initial.getPoints());
            color = initial.getColor();
            nameField.setText(initial.getName());
            heightSlider.setValue((int) Math.round(initial.getHeight() * 100));
            topSlider.setValue((int) Math.round(initial.getTopScale() * 100));
        }
        showColor();
        changed();

        setMinimumSize(new Dimension(900, 640));
        pack();
        setSize(Math.max(getWidth(), 940), Math.max(getHeight(), 660));
        setLocationRelativeTo(owner);
    }

    // ---------- Construcción de piezas ----------

    private static JLabel valueLabel() {
        JLabel l = new JLabel("", JLabel.RIGHT);
        l.setFont(Theme.FONT_SMALL);
        l.setForeground(Theme.TEXT);
        l.setPreferredSize(new Dimension(48, 20));
        return l;
    }

    private JPanel sliderRow(String name, JSlider slider, JLabel value, IntFunction<String> fmt) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        JLabel l = new JLabel(name);
        l.setFont(Theme.FONT_BOLD.deriveFont(12f));
        l.setForeground(Theme.MUTED);
        l.setPreferredSize(new Dimension(48, 20));
        slider.setOpaque(false);
        slider.setFocusable(false);
        slider.addChangeListener(e -> value.setText(fmt.apply(slider.getValue())));
        value.setText(fmt.apply(slider.getValue()));
        row.add(l, BorderLayout.WEST);
        row.add(slider, BorderLayout.CENTER);
        row.add(value, BorderLayout.EAST);
        return row;
    }

    private void addPreset(JPanel parent, String label, Supplier<List<double[]>> shape) {
        ModernButton b = new ModernButton(label).arc(8);
        b.setBorder(BorderFactory.createEmptyBorder(6, 2, 6, 2));
        b.setHorizontalAlignment(ModernButton.CENTER);
        b.setFont(Theme.FONT_SMALL);
        b.addActionListener(e -> {
            pts.clear();
            pts.addAll(shape.get());
            if (nameField.getText().isBlank() || nameField.getText().equals("Mi figura")) nameField.setText(label);
            changed();
        });
        parent.add(b);
    }

    private void showColor() {
        colorButton.setIcon(new Icon() {
            @Override public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(color);
                g.fillRoundRect(x, y, 18, 18, 8, 8);
                g.setColor(Theme.alpha(Color.WHITE, 90));
                g.drawRoundRect(x, y, 17, 17, 8, 8);
                g.dispose();
            }
            @Override public int getIconWidth() { return 18; }
            @Override public int getIconHeight() { return 18; }
        });
        colorButton.setText("Color  " + String.format("#%06X", color.getRGB() & 0xFFFFFF));
    }

    // ---------- Estado ----------

    /** Figura con lo que hay ahora en pantalla (aunque el contorno no sea válido todavía). */
    private CustomShape current() {
        String n = nameField.getText().trim();
        return new CustomShape(n.isEmpty() ? "Mi figura" : n, color, pts,
                heightSlider.getValue() / 100.0, topSlider.getValue() / 100.0);
    }

    private CustomShape build() {
        CustomShape c = current();
        return c.problem() == null ? c : null;
    }

    /** Se llama en cualquier cambio: revalida, actualiza la vista previa en 3D y el botón de guardar. */
    private void changed() {
        CustomShape c = current();
        String problem = c.problem();
        previewScene.clear();
        if (problem == null) {
            Shape3D s = c.create();
            double k = Math.min(PREVIEW_SCALE, 3.2 / c.getHeight());   // las figuras muy altas se achican para que quepan
            s.sx = s.sy = s.sz = k;
            s.py *= k;
            previewScene.add(s);
            message.setForeground(new Color(0x5AD1A6));
            message.setText("Lista: se ve así en 3D. Puedes seguir ajustándola.");
        } else {
            message.setForeground(pts.size() < 3 ? Theme.MUTED : new Color(0xFF8A8E));
            message.setText(problem);
        }
        saveButton.setEnabled(problem == null);
        preview.touch();
        editor.repaint();
    }

    // ---------- Lienzo 2D ----------

    private final class Editor extends JPanel {
        private static final int MARGIN = 26, HIT = 11;
        private int drag = -1, hover = -1;

        Editor() {
            setOpaque(true);
            setBackground(new Color(0x171A24));
            setPreferredSize(new Dimension(500, 500));
            setMinimumSize(new Dimension(300, 300));
            setBorder(BorderFactory.createLineBorder(Theme.BORDER));

            MouseAdapter m = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    int hit = pointAt(e.getX(), e.getY());
                    if (SwingUtilities.isRightMouseButton(e)) {
                        if (hit >= 0) { pts.remove(hit); hover = -1; changed(); }
                        return;
                    }
                    if (!SwingUtilities.isLeftMouseButton(e)) return;
                    if (hit >= 0) { drag = hit; return; }
                    double[] p = snap(e.getX(), e.getY());
                    for (double[] q : pts) if (q[0] == p[0] && q[1] == p[1]) return;   // ya hay un punto ahí
                    int at = edgeAt(e.getX(), e.getY());
                    if (at >= 0) { pts.add(at + 1, p); drag = at + 1; }
                    else { pts.add(p); drag = pts.size() - 1; }
                    changed();
                }

                @Override public void mouseDragged(MouseEvent e) {
                    if (drag < 0 || drag >= pts.size()) return;
                    pts.set(drag, snap(e.getX(), e.getY()));
                    changed();
                }

                @Override public void mouseReleased(MouseEvent e) { drag = -1; }

                @Override public void mouseMoved(MouseEvent e) {
                    int h = pointAt(e.getX(), e.getY());
                    if (h != hover) {
                        hover = h;
                        setCursor(Cursor.getPredefinedCursor(h >= 0 ? Cursor.HAND_CURSOR : Cursor.CROSSHAIR_CURSOR));
                        repaint();
                    }
                }

                @Override public void mouseExited(MouseEvent e) { hover = -1; repaint(); }
            };
            addMouseListener(m);
            addMouseMotionListener(m);
            setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
        }

        private int side() { return Math.max(50, Math.min(getWidth(), getHeight()) - 2 * MARGIN); }
        private double ox() { return (getWidth() - side()) / 2.0; }
        private double oy() { return (getHeight() - side()) / 2.0; }
        private double sx(double u) { return ox() + (u + 1) / 2 * side(); }
        private double sy(double v) { return oy() + (v + 1) / 2 * side(); }

        private double[] snap(int mx, int my) {
            double u = (mx - ox()) / side() * 2 - 1, v = (my - oy()) / side() * 2 - 1;
            u = Math.round(u * GRID) / (double) GRID;
            v = Math.round(v * GRID) / (double) GRID;
            return new double[] { Math.max(-1, Math.min(1, u)), Math.max(-1, Math.min(1, v)) };
        }

        private int pointAt(int mx, int my) {
            int best = -1;
            double bd = HIT;
            for (int i = 0; i < pts.size(); i++) {
                double d = Math.hypot(sx(pts.get(i)[0]) - mx, sy(pts.get(i)[1]) - my);
                if (d <= bd) { bd = d; best = i; }
            }
            return best;
        }

        /** Índice del lado (de i a i+1) más cercano al clic, o -1 si ninguno está a menos de 8 px. */
        private int edgeAt(int mx, int my) {
            int n = pts.size();
            if (n < 2) return -1;
            int best = -1;
            double bd = 8;
            for (int i = 0; i < n; i++) {
                if (n == 2 && i == 1) break;
                double[] a = pts.get(i), b = pts.get((i + 1) % n);
                double ax = sx(a[0]), ay = sy(a[1]), bx = sx(b[0]), by = sy(b[1]);
                double dx = bx - ax, dy = by - ay, len2 = dx * dx + dy * dy;
                double k = len2 == 0 ? 0 : Math.max(0, Math.min(1, ((mx - ax) * dx + (my - ay) * dy) / len2));
                double d = Math.hypot(ax + k * dx - mx, ay + k * dy - my);
                if (d < bd) { bd = d; best = i; }
            }
            return best;
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // cuadrícula
            int cells = GRID * 2;
            for (int i = 0; i <= cells; i++) {
                double u = -1 + i / (double) GRID;
                boolean mid = i == GRID, major = i % 4 == 0;
                g.setColor(mid ? Theme.alpha(Color.WHITE, 60) : major ? Theme.alpha(Color.WHITE, 28) : Theme.alpha(Color.WHITE, 12));
                g.drawLine((int) sx(u), (int) sy(-1), (int) sx(u), (int) sy(1));
                g.drawLine((int) sx(-1), (int) sy(u), (int) sx(1), (int) sy(u));
            }

            int n = pts.size();
            if (n == 0) {
                g.setFont(Theme.FONT.deriveFont(14f));
                FontMetrics fm = g.getFontMetrics();
                String a = "Haz clic para poner puntos", b = "o elige una forma base →";
                g.setColor(Theme.MUTED);
                g.drawString(a, (getWidth() - fm.stringWidth(a)) / 2, getHeight() / 2 - 4);
                g.drawString(b, (getWidth() - fm.stringWidth(b)) / 2, getHeight() / 2 + 18);
            }

            if (n >= 2) {
                Path2D.Double path = new Path2D.Double();
                for (int i = 0; i < n; i++) {
                    double x = sx(pts.get(i)[0]), y = sy(pts.get(i)[1]);
                    if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
                }
                if (n >= 3) {
                    path.closePath();
                    g.setColor(Theme.alpha(color, 70));
                    g.fill(path);
                }
                boolean bad = CustomShape.problem(pts) != null && n >= 3;
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(bad ? new Color(0xFF6B70) : Theme.mix(color, Color.WHITE, 0.25));
                g.draw(path);
                g.setStroke(new BasicStroke(1f));
            }

            g.setFont(Theme.FONT_SMALL.deriveFont(java.awt.Font.BOLD, 10f));
            FontMetrics fm = g.getFontMetrics();
            for (int i = 0; i < n; i++) {
                double x = sx(pts.get(i)[0]), y = sy(pts.get(i)[1]);
                boolean hot = i == hover || i == drag;
                double r = hot ? 10 : 8.5;
                g.setColor(hot ? Theme.ACCENT : Theme.PANEL_HI);
                g.fillOval((int) (x - r), (int) (y - r), (int) (2 * r), (int) (2 * r));
                g.setColor(i == 0 ? Color.WHITE : Theme.alpha(Color.WHITE, 140));
                g.drawOval((int) (x - r), (int) (y - r), (int) (2 * r), (int) (2 * r));
                String num = String.valueOf(i + 1);
                g.setColor(Theme.TEXT);
                g.drawString(num, (float) (x - fm.stringWidth(num) / 2.0), (float) (y + (fm.getAscent() - fm.getDescent()) / 2.0));
            }
            g.dispose();
        }
    }
}
