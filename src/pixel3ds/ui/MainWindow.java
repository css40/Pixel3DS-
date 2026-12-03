package pixel3ds.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.io.File;
import java.io.IOException;
import java.util.function.Consumer;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.Timer;

import pixel3ds.io.ObjExporter;
import pixel3ds.model.Scene;
import pixel3ds.model.Shape3D;
import pixel3ds.model.ShapeType;
import pixel3ds.templates.Templates;

public class MainWindow extends JFrame {

    private final Scene scene = new Scene();
    private final ViewportPanel viewport = new ViewportPanel(scene);
    private final PropertiesPanel properties;
    private final JLabel status = new JLabel();
    private final JLabel stats = new JLabel();
    private int counter = 0;

    public MainWindow() {
        super("Pixel3DS · Editor de figuras 3D");
        properties = new PropertiesPanel(viewport::touch, this::duplicateSelected, this::deleteSelected);
        viewport.setOnSelect(s -> {
            properties.setShape(s);
            updateStatus();
        });

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(Theme.BG);
        setLayout(new BorderLayout());
        add(wrapSide(buildPalette(), true), BorderLayout.WEST);

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(Theme.BG);
        center.add(buildViewBar(), BorderLayout.NORTH);
        center.add(viewport, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        JScrollPane right = new JScrollPane(properties);
        right.setBorder(null);
        right.getViewport().setBackground(Theme.PANEL);
        right.getVerticalScrollBar().setUnitIncrement(16);
        right.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        right.setPreferredSize(new Dimension(320, 0));
        add(wrapSide(right, false), BorderLayout.EAST);

        add(buildStatusBar(), BorderLayout.SOUTH);
        setJMenuBar(buildMenuBar());
        bindShortcuts();

        loadTemplate(Templates::casa);

        // la barra de estado se actualiza 3 veces por segundo (no en cada frame)
        Timer t = new Timer(350, e -> stats.setText(viewport.getStatsText()));
        t.start();

        setSize(1360, 840);
        setMinimumSize(new Dimension(1040, 660));
        setLocationRelativeTo(null);
    }

    // ---------- Construcción de la interfaz ----------

    /** Panel lateral con una línea fina que lo separa de la vista 3D. */
    private JPanel wrapSide(JComponent content, boolean leftSide) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Theme.PANEL);
        p.setBorder(BorderFactory.createMatteBorder(0, leftSide ? 0 : 1, 0, leftSide ? 1 : 0, Theme.BORDER));
        p.add(content, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildPalette() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Theme.PANEL);
        p.setBorder(BorderFactory.createEmptyBorder(18, 16, 16, 16));
        p.setPreferredSize(new Dimension(212, 0));

        JLabel brand = new JLabel("Pixel3DS");
        brand.setFont(Theme.FONT_BOLD.deriveFont(19f));
        brand.setForeground(Theme.TEXT);
        brand.setIcon(ShapeIcons.of(ShapeType.CUBO));
        brand.setIconTextGap(10);
        brand.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = new JLabel("Editor de figuras 3D");
        sub.setFont(Theme.FONT_SMALL);
        sub.setForeground(Theme.MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        p.add(brand);
        p.add(Box.createVerticalStrut(2));
        p.add(sub);
        p.add(Box.createVerticalStrut(22));

        p.add(Theme.sectionHeader("FIGURAS"));
        p.add(Box.createVerticalStrut(8));
        for (ShapeType t : ShapeType.values()) {
            ModernButton b = new ModernButton(t.getLabel()).withIcon(ShapeIcons.of(t));
            b.setToolTipText("Agregar " + t.getLabel().toLowerCase());
            addButton(p, b, () -> addShape(t));
        }

        p.add(Box.createVerticalStrut(14));
        p.add(Theme.sectionHeader("PLANTILLAS"));
        p.add(Box.createVerticalStrut(8));
        addButton(p, new ModernButton("Casa", ModernButton.Kind.GHOST).withIcon(null), () -> loadTemplate(Templates::casa));
        addButton(p, new ModernButton("Robot", ModernButton.Kind.GHOST).withIcon(null), () -> loadTemplate(Templates::robot));
        addButton(p, new ModernButton("Castillo", ModernButton.Kind.GHOST).withIcon(null), () -> loadTemplate(Templates::castillo));
        addButton(p, new ModernButton("Planeta con anillo", ModernButton.Kind.GHOST).withIcon(null), () -> loadTemplate(Templates::planeta));

        p.add(Box.createVerticalGlue());
        return p;
    }

    private void addButton(JPanel parent, ModernButton b, Runnable action) {
        b.setAlignmentX(LEFT_ALIGNMENT);
        b.addActionListener(e -> action.run());
        parent.add(b);
        parent.add(Box.createVerticalStrut(5));
    }

    /** Barra sobre la vista 3D con los controles de cámara y calidad. */
    private JPanel buildViewBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.PANEL);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(7, 12, 7, 12)));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        left.setOpaque(false);
        ModernButton reset = new ModernButton("Reiniciar cámara", ModernButton.Kind.GHOST).arc(8);
        reset.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        reset.addActionListener(e -> viewport.resetCamera());
        ModernButton grid = ModernButton.toggle("Cuadrícula", true, viewport::setShowGrid).arc(8);
        grid.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        ModernButton smooth = ModernButton.toggle("Suavizado", true, viewport::setHighQuality).arc(8);
        smooth.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        smooth.setToolTipText("Antialiasing de alta calidad al soltar el mouse. Apágalo para gastar menos CPU.");
        left.add(reset);
        left.add(grid);
        left.add(smooth);

        stats.setFont(Theme.FONT_SMALL);
        stats.setForeground(Theme.MUTED);
        bar.add(left, BorderLayout.WEST);
        bar.add(stats, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(6, 14, 6, 14)));
        status.setFont(Theme.FONT_SMALL);
        status.setForeground(Theme.MUTED);
        bar.add(status, BorderLayout.WEST);
        return bar;
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(Theme.BG);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(Theme.BORDER);
                g.fillRect(0, getHeight() - 1, getWidth(), 1);
            }
        };
        bar.setBorder(BorderFactory.createEmptyBorder(1, 6, 2, 6));

        JMenu file = new JMenu("Archivo");
        file.add(menuItem("Nueva escena", () -> {
            scene.clear();
            counter = 0;
            viewport.select(null);
        }));
        file.add(menuItem("Exportar a OBJ…", this::exportObj));
        file.addSeparator();
        file.add(menuItem("Salir", () -> System.exit(0)));

        JMenu templates = new JMenu("Plantillas");
        templates.add(menuItem("Casa", () -> loadTemplate(Templates::casa)));
        templates.add(menuItem("Robot", () -> loadTemplate(Templates::robot)));
        templates.add(menuItem("Castillo", () -> loadTemplate(Templates::castillo)));
        templates.add(menuItem("Planeta con anillo", () -> loadTemplate(Templates::planeta)));

        JMenu view = new JMenu("Vista");
        view.add(menuItem("Reiniciar cámara", viewport::resetCamera));
        JCheckBoxMenuItem grid = new JCheckBoxMenuItem("Mostrar cuadrícula", true);
        grid.addActionListener(e -> viewport.setShowGrid(grid.isSelected()));
        view.add(grid);

        JMenu help = new JMenu("Ayuda");
        help.add(menuItem("Acerca de", () -> JOptionPane.showMessageDialog(this,
                "Pixel3DS 1.0\nEditor de figuras 3D hecho con Java 21 y Swing.",
                "Acerca de", JOptionPane.INFORMATION_MESSAGE)));

        bar.add(file);
        bar.add(templates);
        bar.add(view);
        bar.add(help);
        return bar;
    }

    private JMenuItem menuItem(String text, Runnable action) {
        JMenuItem item = new JMenuItem(text);
        item.addActionListener(e -> action.run());
        return item;
    }

    private void bindShortcuts() {
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("DELETE"), "borrar");
        getRootPane().getActionMap().put("borrar", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { deleteSelected(); }
        });
    }

    // ---------- Acciones ----------

    private void addShape(ShapeType type) {
        Shape3D s = type.create();
        s.setName(type.getLabel() + " " + (++counter));
        scene.add(s);
        viewport.select(s);
    }

    private void duplicateSelected() {
        Shape3D s = viewport.getSelected();
        if (s == null) return;
        Shape3D c = s.copy();
        c.setName(s.getName() + " copia");
        c.px += 0.5;
        c.pz += 0.5;
        scene.add(c);
        viewport.select(c);
    }

    private void deleteSelected() {
        Shape3D s = viewport.getSelected();
        if (s == null) return;
        scene.remove(s);
        viewport.select(null);
    }

    private void loadTemplate(Consumer<Scene> template) {
        template.accept(scene);
        counter = scene.size();
        viewport.resetCamera();
        viewport.select(null);
    }

    private void exportObj() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("figura.obj"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".obj")) f = new File(f.getParentFile(), f.getName() + ".obj");
        try {
            ObjExporter.export(scene, f);
            JOptionPane.showMessageDialog(this, "Exportado en:\n" + f.getAbsolutePath(),
                    "Listo", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo exportar:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateStatus() {
        Shape3D s = viewport.getSelected();
        status.setText("Figuras en la escena: " + scene.size()
                + (s != null ? "   ·   Seleccionada: " + s.getName() : ""));
    }
}
