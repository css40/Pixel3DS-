package pixel3ds.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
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
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import pixel3ds.io.CustomShapeStore;
import pixel3ds.io.ObjExporter;
import pixel3ds.model.CustomShape;
import pixel3ds.model.Scene;
import pixel3ds.model.Shape3D;
import pixel3ds.model.ShapeType;
import pixel3ds.templates.Templates;

/**
 * Ventana principal con tres pantallas que se turnan: inicio (logo), bienvenida (cómo empezar)
 * y trabajo (paleta, vista 3D y propiedades).
 */
public class MainWindow extends JFrame {

    private static final String CARD_START = "inicio", CARD_WELCOME = "bienvenida", CARD_WORK = "trabajo", CARD_EXIT = "salida";

    private final Scene scene = new Scene();
    private final ViewportPanel viewport = new ViewportPanel(scene);
    private final PropertiesPanel properties;
    private final JLabel status = new JLabel();
    private final JLabel stats = new JLabel();
    private int counter = 0;

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final StartScreen startScreen;
    private final WelcomeScreen welcomeScreen;
    private final ExitScreen exitScreen;
    private String currentCard = CARD_START;
    private final JMenuBar menuBar;
    private boolean workStarted;
    private String returnCard = CARD_WORK;

    /** "Mis figuras": las que dibujó el usuario, guardadas en disco entre sesiones. */
    private final List<CustomShape> myShapes = new ArrayList<>(CustomShapeStore.load());
    private final JPanel myShapesList = new JPanel();

    public MainWindow() {
        super("Pixel3DS · Editor de figuras 3D");
        properties = new PropertiesPanel(viewport::touch, this::duplicateSelected, this::deleteSelected);
        viewport.setOnSelect(s -> {
            properties.setShape(s);
            updateStatus();
        });

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);     // al cerrar, primero se pasa por la pantalla de salida
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) { showExit(); }
        });
        getContentPane().setBackground(Theme.BG);
        root.setBackground(Theme.BG);

        startScreen = new StartScreen(this::showWelcome);
        welcomeScreen = new WelcomeScreen(new WelcomeScreen.Listener() {
            @Override public void blank() { newScene(); showWork(); }
            @Override public void design() { newScene(); showWork(); SwingUtilities.invokeLater(() -> openDesigner(null)); }
            @Override public void template(Consumer<Scene> t) { loadTemplate(t); showWork(); }
            @Override public void resume() { showWork(); }
        });
        exitScreen = new ExitScreen(() -> {
            // "Seguir trabajando": vuelve a la pantalla donde estaba el usuario
            if (CARD_WORK.equals(returnCard)) showWork();
            else if (CARD_WELCOME.equals(returnCard)) showWelcome();
            else showWelcome();
        }, () -> System.exit(0));
        root.add(exitScreen, CARD_EXIT);
        root.add(startScreen, CARD_START);
        root.add(welcomeScreen, CARD_WELCOME);
        root.add(buildWorkspace(), CARD_WORK);
        getContentPane().add(root, BorderLayout.CENTER);

        menuBar = buildMenuBar();
        bindShortcuts();

        loadTemplate(Templates::casa);

        // la barra de estado se actualiza 3 veces por segundo (no en cada frame)
        Timer t = new Timer(350, e -> stats.setText(viewport.getStatsText()));
        t.start();

        setSize(1360, 840);
        setMinimumSize(new Dimension(1040, 660));
        setLocationRelativeTo(null);
        showStart();
    }

    // ---------- Pantallas ----------

    private void show(String card, boolean withMenu) {
        currentCard = card;
        cards.show(root, card);
        setJMenuBar(withMenu ? menuBar : null);
        getRootPane().revalidate();
        getRootPane().repaint();
    }

    /** Pantalla de salida: pregunta si de verdad se quiere salir y se despide. */
    private void showExit() {
        if (CARD_EXIT.equals(currentCard)) return;
        if (CARD_START.equals(currentCard)) startScreen.stop();
        returnCard = CARD_START.equals(currentCard) ? CARD_WELCOME : currentCard;
        show(CARD_EXIT, false);
        exitScreen.start();
    }

    private void showStart() {
        show(CARD_START, false);
        startScreen.start();
    }

    private void showWelcome() {
        startScreen.stop();
        welcomeScreen.setCanResume(workStarted);
        show(CARD_WELCOME, false);
    }

    private void showWork() {
        workStarted = true;
        show(CARD_WORK, true);
    }

    // ---------- Construcción de la interfaz ----------

    private JPanel buildWorkspace() {
        JPanel workspace = new JPanel(new BorderLayout());
        workspace.setBackground(Theme.BG);

        JScrollPane left = new JScrollPane(buildPalette());
        left.setBorder(null);
        left.getViewport().setBackground(Theme.PANEL);
        left.getVerticalScrollBar().setUnitIncrement(16);
        left.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        left.setPreferredSize(new Dimension(226, 0));
        workspace.add(wrapSide(left, true), BorderLayout.WEST);

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(Theme.BG);
        center.add(buildViewBar(), BorderLayout.NORTH);
        center.add(viewport, BorderLayout.CENTER);
        workspace.add(center, BorderLayout.CENTER);

        JScrollPane right = new JScrollPane(properties);
        right.setBorder(null);
        right.getViewport().setBackground(Theme.PANEL);
        right.getVerticalScrollBar().setUnitIncrement(16);
        right.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        right.setPreferredSize(new Dimension(320, 0));
        workspace.add(wrapSide(right, false), BorderLayout.EAST);

        workspace.add(buildStatusBar(), BorderLayout.SOUTH);
        return workspace;
    }

    /** Panel lateral con una línea fina que lo separa de la vista 3D. */
    private JPanel wrapSide(JComponent content, boolean leftSide) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Theme.PANEL);
        p.setBorder(BorderFactory.createMatteBorder(0, leftSide ? 0 : 1, 0, leftSide ? 1 : 0, Theme.BORDER));
        p.add(content, BorderLayout.CENTER);
        return p;
    }

    /** Columna que siempre ocupa el ancho disponible y crece hacia abajo (para ponerla dentro de un JScrollPane). */
    private static final class Column extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 100; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private JPanel buildPalette() {
        JPanel p = new Column();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Theme.PANEL);
        p.setBorder(BorderFactory.createEmptyBorder(18, 16, 16, 16));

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
        p.add(Theme.sectionHeader("MIS FIGURAS"));
        p.add(Box.createVerticalStrut(8));
        ModernButton create = new ModernButton("+  Crear mi figura", ModernButton.Kind.PRIMARY);
        create.setHorizontalAlignment(SwingConstants.LEFT);
        create.setToolTipText("Dibuja tu propia figura (Ctrl+D)");
        addButton(p, create, () -> openDesigner(null));
        myShapesList.setLayout(new BoxLayout(myShapesList, BoxLayout.Y_AXIS));
        myShapesList.setOpaque(false);
        myShapesList.setAlignmentX(LEFT_ALIGNMENT);
        p.add(myShapesList);
        refreshMyShapes();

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

    /** Reconstruye la lista de "Mis figuras" de la paleta (tras crear, editar o borrar una). */
    private void refreshMyShapes() {
        myShapesList.removeAll();
        if (myShapes.isEmpty()) {
            JLabel empty = new JLabel("<html><div style='width:150px'>Aquí aparecerán las figuras que dibujes.</div></html>");
            empty.setFont(Theme.FONT_SMALL);
            empty.setForeground(Theme.MUTED);
            empty.setAlignmentX(LEFT_ALIGNMENT);
            myShapesList.add(empty);
            myShapesList.add(Box.createVerticalStrut(5));
        }
        for (CustomShape c : myShapes) {
            ModernButton b = new ModernButton(c.getName()).withIcon(ShapeIcons.ofProfile(c));
            b.setToolTipText("Clic: agregar  ·  Clic derecho: editar o borrar");
            b.setAlignmentX(LEFT_ALIGNMENT);
            b.addActionListener(e -> addCustom(c));
            b.addMouseListener(new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { popup(e); }
                @Override public void mouseReleased(MouseEvent e) { popup(e); }
                private void popup(MouseEvent e) {
                    if (!e.isPopupTrigger()) return;
                    JPopupMenu menu = new JPopupMenu();
                    menu.add(menuItem("Editar…", () -> openDesigner(c)));
                    menu.add(menuItem("Borrar de mis figuras", () -> deleteMyShape(c)));
                    menu.show(b, e.getX(), e.getY());
                }
            });
            myShapesList.add(b);
            myShapesList.add(Box.createVerticalStrut(5));
        }
        myShapesList.revalidate();
        myShapesList.repaint();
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
        file.add(menuItem("Pantalla de bienvenida", this::showWelcome));
        file.addSeparator();
        file.add(menuItem("Nueva escena", this::newScene));
        file.add(menuItem("Exportar a OBJ…", this::exportObj));
        file.addSeparator();
        file.add(menuItem("Salir", this::showExit));

        JMenu shapes = new JMenu("Figuras");
        JMenuItem design = menuItem("Diseñar figura nueva…", () -> openDesigner(null));
        design.setAccelerator(KeyStroke.getKeyStroke("control D"));
        shapes.add(design);
        shapes.add(menuItem("Agrandar la seleccionada", () -> viewport.scaleSelected(1.25)));
        shapes.add(menuItem("Achicar la seleccionada", () -> viewport.scaleSelected(1 / 1.25)));
        shapes.add(menuItem("Duplicar la seleccionada", this::duplicateSelected));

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
        bar.add(shapes);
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
        bind("DELETE", "borrar", this::deleteSelected);
        // teclas de carácter (no de posición): así "+" y "-" funcionan igual en cualquier teclado, incluido el numérico
        for (char c : new char[] { '+', '=' }) bindChar(c, "agrandar" + c, () -> viewport.scaleSelected(1.15));
        bindChar('-', "achicar", () -> viewport.scaleSelected(1 / 1.15));
    }

    private void bindChar(char key, String name, Runnable action) {
        bind(KeyStroke.getKeyStroke(key), name, action);
    }

    private void bind(String key, String name, Runnable action) { bind(KeyStroke.getKeyStroke(key), name, action); }

    private void bind(KeyStroke key, String name, Runnable action) {
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(key, name);
        getRootPane().getActionMap().put(name, new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { action.run(); }
        });
    }

    // ---------- Acciones ----------

    private void newScene() {
        scene.clear();
        counter = 0;
        viewport.resetCamera();
        viewport.select(null);
    }

    private void addShape(ShapeType type) {
        Shape3D s = type.create();
        s.setName(type.getLabel() + " " + (++counter));
        scene.add(s);
        viewport.select(s);
    }

    private void addCustom(CustomShape c) {
        Shape3D s = c.create();
        s.setName(c.getName() + " " + (++counter));
        scene.add(s);
        viewport.select(s);
    }

    /** Abre el diseñador; con {@code editing} != null modifica esa figura de "Mis figuras". */
    private void openDesigner(CustomShape editing) {
        CustomShape made = ShapeDesignerDialog.show(this, editing);
        if (made == null) return;
        int i = editing == null ? -1 : myShapes.indexOf(editing);
        if (i >= 0) myShapes.set(i, made);
        else myShapes.add(made);
        saveMyShapes();
        refreshMyShapes();
        if (editing == null) addCustom(made);
        else status.setText("Figura \"" + made.getName() + "\" actualizada. Las copias que ya están en la escena no cambian.");
    }

    private void deleteMyShape(CustomShape c) {
        int ok = JOptionPane.showConfirmDialog(this, "¿Borrar \"" + c.getName() + "\" de Mis figuras?\n"
                + "Las copias que ya están en la escena se quedan.", "Borrar figura",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) return;
        myShapes.remove(c);
        saveMyShapes();
        refreshMyShapes();
    }

    private void saveMyShapes() {
        try {
            CustomShapeStore.save(myShapes);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudieron guardar tus figuras en el disco:\n" + ex.getMessage()
                    + "\nSe mantienen mientras la aplicación siga abierta.", "Aviso", JOptionPane.WARNING_MESSAGE);
        }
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
