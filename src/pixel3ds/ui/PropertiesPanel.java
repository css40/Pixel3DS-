package pixel3ds.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JColorChooser;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

import pixel3ds.model.Shape3D;

/** Panel derecho: edita posición, rotación, escala y color de la figura seleccionada. */
public class PropertiesPanel extends JPanel implements Scrollable {

    // Los tamaños usan una escala logarítmica: 0.05x a 20x con el mismo "paso" de arrastre en todo el rango
    private static final double S_MIN = Shape3D.MIN_SCALE, S_MAX = Shape3D.MAX_SCALE;
    private static final double S_RANGE = Math.log(S_MAX / S_MIN);
    private static final int S_STEPS = 1000;

    private static int toStep(double s) {
        double c = Math.max(S_MIN, Math.min(S_MAX, s));
        return (int) Math.round(Math.log(c / S_MIN) / S_RANGE * S_STEPS);
    }

    private static double fromStep(int v) { return S_MIN * Math.exp(v / (double) S_STEPS * S_RANGE); }

    private static double mean(Shape3D s) { return Math.cbrt(s.sx * s.sy * s.sz); }

    private static final Color AXIS_X = new Color(0xE5484D), AXIS_Y = new Color(0x46A758), AXIS_Z = new Color(0x5B7CFF);

    private final Runnable onChange;
    private Shape3D shape;
    private boolean updating;

    private final JLabel title = new JLabel("Sin selección");
    private final JLabel subtitle = new JLabel("Haz clic en una figura para editarla");
    private final ModernButton colorButton = new ModernButton("Color");
    private final SwitchCheckBox wireframe = new SwitchCheckBox("Modo alambre");
    private final ModernButton duplicateButton = new ModernButton("Duplicar");
    private final ModernButton deleteButton = new ModernButton("Eliminar", ModernButton.Kind.DANGER);
    private final List<Runnable> syncers = new ArrayList<>();
    private final List<JComponent> controls = new ArrayList<>();
    private int scaleFrom, scaleTo;                       // filas de "estirar por eje" dentro de syncers
    private final JSlider sizeSlider = new JSlider(0, S_STEPS, S_STEPS / 2);
    private final JLabel sizeValue = new JLabel("1.00", SwingConstants.RIGHT);

    /** @param onChange se llama en cada cambio de un slider; conviene que sea {@code viewport::touch}. */
    public PropertiesPanel(Runnable onChange, Runnable onDuplicate, Runnable onDelete) {
        this.onChange = onChange;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Theme.PANEL);
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        title.setFont(Theme.FONT_BOLD.deriveFont(17f));
        title.setForeground(Theme.TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);
        subtitle.setFont(Theme.FONT_SMALL);
        subtitle.setForeground(Theme.MUTED);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);
        add(title);
        add(Box.createVerticalStrut(2));
        add(subtitle);
        add(Box.createVerticalStrut(18));

        section("TAMAÑO");
        addSizeRow();

        add(Box.createVerticalStrut(14));
        section("POSICIÓN");
        addRow("X", AXIS_X, -100, 100, s -> (int) Math.round(s.px * 10), (s, v) -> s.px = v / 10.0, v -> fmt(v / 10.0));
        addRow("Y", AXIS_Y, -100, 100, s -> (int) Math.round(s.py * 10), (s, v) -> s.py = v / 10.0, v -> fmt(v / 10.0));
        addRow("Z", AXIS_Z, -100, 100, s -> (int) Math.round(s.pz * 10), (s, v) -> s.pz = v / 10.0, v -> fmt(v / 10.0));

        add(Box.createVerticalStrut(14));
        section("ROTACIÓN");
        addRow("X", AXIS_X, -180, 180, s -> (int) Math.round(s.rx), (s, v) -> s.rx = v, v -> v + "°");
        addRow("Y", AXIS_Y, -180, 180, s -> (int) Math.round(s.ry), (s, v) -> s.ry = v, v -> v + "°");
        addRow("Z", AXIS_Z, -180, 180, s -> (int) Math.round(s.rz), (s, v) -> s.rz = v, v -> v + "°");

        add(Box.createVerticalStrut(14));
        section("ESTIRAR POR EJE");
        scaleFrom = syncers.size();
        addRow("X", AXIS_X, 0, S_STEPS, s -> toStep(s.sx), (s, v) -> s.sx = fromStep(v), v -> fmt(fromStep(v)));
        addRow("Y", AXIS_Y, 0, S_STEPS, s -> toStep(s.sy), (s, v) -> s.sy = fromStep(v), v -> fmt(fromStep(v)));
        addRow("Z", AXIS_Z, 0, S_STEPS, s -> toStep(s.sz), (s, v) -> s.sz = fromStep(v), v -> fmt(fromStep(v)));
        scaleTo = syncers.size();

        add(Box.createVerticalStrut(14));
        section("APARIENCIA");

        colorButton.setHorizontalAlignment(SwingConstants.LEFT);
        colorButton.setIconTextGap(10);
        colorButton.setAlignmentX(LEFT_ALIGNMENT);
        colorButton.addActionListener(e -> {
            if (shape == null) return;
            Color c = JColorChooser.showDialog(this, "Elegir color", shape.getColor());
            if (c != null) {
                shape.setColor(c);
                showColor(c);
                onChange.run();
            }
        });
        add(colorButton);
        controls.add(colorButton);

        add(Box.createVerticalStrut(6));
        wireframe.setAlignmentX(LEFT_ALIGNMENT);
        wireframe.addActionListener(e -> {
            if (!updating && shape != null) {
                shape.wireframe = wireframe.isSelected();
                onChange.run();
            }
        });
        add(wireframe);
        controls.add(wireframe);

        add(Box.createVerticalStrut(18));
        JPanel actions = new JPanel(new GridLayout(1, 2, 8, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(LEFT_ALIGNMENT);
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        duplicateButton.addActionListener(e -> onDuplicate.run());
        deleteButton.addActionListener(e -> onDelete.run());
        actions.add(duplicateButton);
        actions.add(deleteButton);
        add(actions);
        controls.add(duplicateButton);
        controls.add(deleteButton);

        add(Box.createVerticalGlue());
        setShape(null);
    }

    /** Tamaño general: un solo control que agranda o achica la figura entera sin deformarla. */
    private void addSizeRow() {
        ModernButton minus = new ModernButton("−").arc(8);
        ModernButton plus = new ModernButton("+").arc(8);
        for (ModernButton b : new ModernButton[] { minus, plus }) {
            b.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
            b.setHorizontalAlignment(SwingConstants.CENTER);
            b.setPreferredSize(new Dimension(30, 26));
            b.setMaximumSize(new Dimension(30, 26));
            b.setFont(Theme.FONT_BOLD.deriveFont(15f));
            b.setToolTipText(b == plus ? "Agrandar (tecla +)" : "Achicar (tecla −)");
            controls.add(b);
        }
        minus.addActionListener(e -> resize(1 / 1.25));
        plus.addActionListener(e -> resize(1.25));

        sizeSlider.setOpaque(false);
        sizeSlider.setFocusable(false);
        sizeSlider.setToolTipText("Agranda o achica la figura completa");
        sizeValue.setFont(Theme.FONT_SMALL);
        sizeValue.setForeground(Theme.TEXT);
        sizeValue.setPreferredSize(new Dimension(48, 20));
        sizeValue.setMaximumSize(new Dimension(48, 20));
        sizeSlider.addChangeListener(e -> {
            if (updating || shape == null) return;
            double now = mean(shape);
            if (now > 0) shape.scaleBy(fromStep(sizeSlider.getValue()) / now);
            syncScaleRows();
            sizeValue.setText(fmt(mean(shape)));
            onChange.run();
        });

        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        row.add(minus);
        row.add(Box.createHorizontalStrut(6));
        row.add(sizeSlider);
        row.add(Box.createHorizontalStrut(6));
        row.add(plus);
        row.add(Box.createHorizontalStrut(6));
        row.add(sizeValue);
        add(row);
        controls.add(sizeSlider);
    }

    /** Agranda o achica la figura seleccionada y refresca todos los controles. */
    private void resize(double k) {
        if (shape == null) return;
        shape.scaleBy(k);
        setShape(shape);
        onChange.run();
    }

    /** Si se estiró un eje, el tamaño general cambia: lo mantiene al día sin disparar su propio evento. */
    private void refreshSize() {
        boolean was = updating;
        updating = true;
        sizeSlider.setValue(toStep(mean(shape)));
        sizeValue.setText(fmt(mean(shape)));
        updating = was;
    }

    /** Pone los tres sliders de "estirar por eje" al día sin tocar el de tamaño general (que se está arrastrando). */
    private void syncScaleRows() {
        boolean was = updating;
        updating = true;
        for (int i = scaleFrom; i < scaleTo; i++) syncers.get(i).run();
        updating = was;
    }

    // Scrollable: el panel siempre se ajusta al ancho disponible (solo crece hacia abajo)
    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) { return 16; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) { return 100; }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() { return false; }

    private static String fmt(double v) {
        return String.format(Locale.US, "%.2f", v);
    }

    private void section(String text) {
        add(Theme.sectionHeader(text));
        add(Box.createVerticalStrut(6));
    }

    private void addRow(String name, Color axis, int min, int max, ToIntFunction<Shape3D> getter,
                        BiConsumer<Shape3D, Integer> setter, IntFunction<String> format) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        JLabel label = new JLabel(name, SwingConstants.CENTER);
        label.setFont(Theme.FONT_BOLD.deriveFont(12f));
        label.setForeground(axis);
        label.setPreferredSize(new Dimension(14, 20));

        int initial = Math.max(min, Math.min(max, 0));
        JSlider slider = new JSlider(min, max, initial);
        slider.setOpaque(false);
        slider.setFocusable(false);

        JLabel value = new JLabel("0", SwingConstants.RIGHT);
        value.setFont(Theme.FONT_SMALL);
        value.setForeground(Theme.TEXT);
        value.setPreferredSize(new Dimension(48, 20));

        slider.addChangeListener(e -> {
            if (updating || shape == null) return;
            setter.accept(shape, slider.getValue());
            value.setText(format.apply(slider.getValue()));
            refreshSize();
            onChange.run();
        });

        row.add(label, BorderLayout.WEST);
        row.add(slider, BorderLayout.CENTER);
        row.add(value, BorderLayout.EAST);
        add(row);

        controls.add(slider);
        syncers.add(() -> {
            int v = getter.applyAsInt(shape);
            slider.setValue(v);
            value.setText(format.apply(v));
        });
    }

    private void showColor(Color c) {
        colorButton.setIcon(new Swatch(c));
        colorButton.setText(String.format("#%06X", c.getRGB() & 0xFFFFFF));
    }

    /** Muestra las propiedades de la figura indicada (o desactiva el panel si es null). */
    public void setShape(Shape3D s) {
        shape = s;
        updating = true;
        boolean enabled = s != null;
        for (JComponent c : controls) c.setEnabled(enabled);
        if (enabled) {
            title.setText(s.getName());
            subtitle.setText("Figura seleccionada");
            syncers.forEach(Runnable::run);
            sizeSlider.setValue(toStep(mean(s)));
            sizeValue.setText(fmt(mean(s)));
            showColor(s.getColor());
            wireframe.setSelected(s.wireframe);
        } else {
            title.setText("Sin selección");
            subtitle.setText("Haz clic en una figura para editarla");
            sizeValue.setText("1.00");
            colorButton.setIcon(null);
            colorButton.setText("Color");
            wireframe.setSelected(false);
        }
        updating = false;
    }

    private record Swatch(Color color) implements Icon {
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
    }
}
