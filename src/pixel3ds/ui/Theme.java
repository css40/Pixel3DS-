package pixel3ds.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.border.Border;

/** Colores, fuentes y estilos compartidos (tema oscuro). */
public final class Theme {

    public static final Color BG = new Color(0x14161E);
    public static final Color PANEL = new Color(0x1C1F2A);
    public static final Color PANEL_LIGHT = new Color(0x2A2E3E);
    public static final Color PANEL_HI = new Color(0x373C52);
    public static final Color BORDER = new Color(0x2C3043);
    public static final Color ACCENT = new Color(0x6C8CFF);
    public static final Color ACCENT_DARK = new Color(0x4C68D6);
    public static final Color DANGER = new Color(0xE5484D);
    public static final Color TEXT = new Color(0xE8EAF2);
    public static final Color MUTED = new Color(0x8C93AA);

    public static final Font FONT = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_BOLD = FONT.deriveFont(Font.BOLD);
    public static final Font FONT_SMALL = FONT.deriveFont(11.5f);

    private Theme() { }

    /** Mezcla dos colores (k = 0 → a, k = 1 → b). */
    public static Color mix(Color a, Color b, double k) {
        return new Color(
            (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * k),
            (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * k),
            (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * k));
    }

    public static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    /** Llamar una vez antes de crear ventanas: cambia los valores por defecto de Swing. */
    public static void apply() {
        // Controles propios
        UIManager.put("SliderUI", ModernSliderUI.class.getName());
        UIManager.put("ScrollBarUI", ModernScrollBarUI.class.getName());

        // Fondos y textos generales
        for (String k : new String[] { "Panel.background", "Slider.background", "CheckBox.background",
                "OptionPane.background", "ScrollPane.background", "Viewport.background",
                "ColorChooser.background", "TabbedPane.background", "FileChooser.background" })
            UIManager.put(k, PANEL);
        for (String k : new String[] { "Label.foreground", "CheckBox.foreground", "OptionPane.messageForeground",
                "Slider.foreground", "ColorChooser.foreground", "TabbedPane.foreground", "Button.foreground",
                "TextField.foreground", "ToolTip.foreground" })
            UIManager.put(k, TEXT);
        UIManager.put("Button.background", PANEL_LIGHT);
        UIManager.put("Button.disabledText", new Color(0x5C6279));
        UIManager.put("TextField.background", PANEL_LIGHT);
        UIManager.put("TextField.caretForeground", TEXT);

        // Menús
        for (String k : new String[] { "MenuBar.background", "Menu.background", "MenuItem.background",
                "CheckBoxMenuItem.background", "PopupMenu.background" })
            UIManager.put(k, PANEL);
        for (String k : new String[] { "Menu.foreground", "MenuItem.foreground", "CheckBoxMenuItem.foreground" })
            UIManager.put(k, TEXT);
        for (String k : new String[] { "Menu.selectionBackground", "MenuItem.selectionBackground",
                "CheckBoxMenuItem.selectionBackground" })
            UIManager.put(k, ACCENT_DARK);
        for (String k : new String[] { "Menu.selectionForeground", "MenuItem.selectionForeground",
                "CheckBoxMenuItem.selectionForeground", "MenuItem.acceleratorSelectionForeground" })
            UIManager.put(k, Color.WHITE);
        UIManager.put("MenuItem.acceleratorForeground", MUTED);
        UIManager.put("Menu.disabledForeground", MUTED);
        UIManager.put("MenuItem.disabledForeground", MUTED);
        UIManager.put("MenuBar.gradient", null);
        UIManager.put("MenuBar.border", BorderFactory.createEmptyBorder());
        Border itemPad = BorderFactory.createEmptyBorder(6, 12, 6, 12);
        UIManager.put("MenuItem.border", itemPad);
        UIManager.put("CheckBoxMenuItem.border", itemPad);
        UIManager.put("Menu.border", BorderFactory.createEmptyBorder(6, 10, 6, 10));
        UIManager.put("PopupMenu.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(4, 4, 4, 4)));
        UIManager.put("Separator.foreground", BORDER);
        UIManager.put("Separator.background", PANEL);

        // Tooltips
        UIManager.put("ToolTip.background", PANEL_HI);
        UIManager.put("ToolTip.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));

        // Fuentes
        for (String k : new String[] { "Label.font", "CheckBox.font", "Button.font", "Menu.font", "MenuItem.font",
                "CheckBoxMenuItem.font", "ToolTip.font", "OptionPane.messageFont", "OptionPane.buttonFont",
                "TextField.font", "ToggleButton.font" })
            UIManager.put(k, FONT);
    }

    /** Título pequeño en mayúsculas para separar grupos de controles. */
    public static JLabel sectionLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(FONT_BOLD.deriveFont(11f));
        l.setForeground(MUTED);
        l.setAlignmentX(0f);
        return l;
    }

    /** Título de sección con una línea fina que ocupa el resto del ancho. */
    public static JComponent sectionHeader(String text) {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.setAlignmentX(0f);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        JLabel l = sectionLabel(text);
        p.add(l, BorderLayout.WEST);
        p.add(new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(BORDER);
                g.fillRect(0, getHeight() / 2, getWidth(), 1);
            }
        }, BorderLayout.CENTER);
        return p;
    }

    public static Insets insets(int v, int h) { return new Insets(v, h, v, h); }
}
