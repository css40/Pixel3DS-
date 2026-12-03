package pixel3ds.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;

/** Botón plano con esquinas redondeadas, estados (hover, presionado, activo) y varios estilos. */
public class ModernButton extends JButton {

    public enum Kind { NORMAL, PRIMARY, DANGER, GHOST }

    private final Kind kind;
    private int arc = 10;

    public ModernButton(String text) { this(text, Kind.NORMAL); }

    public ModernButton(String text, Kind kind) {
        super(text);
        this.kind = kind;
        setFont(Theme.FONT);
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setForeground(Theme.TEXT);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
    }

    /** Botón que se queda "encendido" al hacer clic. */
    public static ModernButton toggle(String text, boolean selected, Consumer<Boolean> onChange) {
        ModernButton b = new ModernButton(text, Kind.GHOST);
        b.setSelected(selected);
        b.addActionListener(e -> {
            b.setSelected(!b.isSelected());
            onChange.accept(b.isSelected());
        });
        return b;
    }

    public ModernButton arc(int arc) {
        this.arc = arc;
        return this;
    }

    /** Botón de la paleta: icono a la izquierda y texto alineado a la izquierda. */
    public ModernButton withIcon(Icon icon) {
        setIcon(icon);
        setIconTextGap(10);
        setHorizontalAlignment(LEFT);
        return this;
    }

    @Override
    public Dimension getMaximumSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(Integer.MAX_VALUE, d.height);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        boolean on = isEnabled();
        boolean hover = on && getModel().isRollover();
        boolean press = on && getModel().isArmed() && getModel().isPressed();
        boolean active = isSelected();
        int w = getWidth(), h = getHeight();

        Color fill, border = null, text = Theme.TEXT;
        switch (kind) {
            case PRIMARY -> {
                fill = press ? Theme.ACCENT_DARK : hover ? Theme.mix(Theme.ACCENT, Color.WHITE, 0.12) : Theme.ACCENT;
                text = Color.WHITE;
            }
            case DANGER -> {
                fill = press ? Theme.mix(Theme.DANGER, Color.BLACK, 0.2)
                        : hover ? Theme.DANGER : Theme.alpha(Theme.DANGER, 36);
                border = Theme.alpha(Theme.DANGER, hover ? 0 : 120);
                text = hover || press ? Color.WHITE : new Color(0xFF8A8E);
            }
            case GHOST -> {
                if (active) {
                    fill = Theme.alpha(Theme.ACCENT, press ? 90 : 60);
                    border = Theme.alpha(Theme.ACCENT, 140);
                    text = Color.WHITE;
                } else {
                    fill = press ? Theme.PANEL_HI : hover ? Theme.PANEL_LIGHT : Theme.alpha(Theme.PANEL_LIGHT, 0);
                    text = hover ? Theme.TEXT : new Color(0xC3C8D8);
                }
            }
            default -> {
                fill = press ? Theme.PANEL_HI : hover ? Theme.mix(Theme.PANEL_LIGHT, Theme.PANEL_HI, 0.7) : Theme.PANEL_LIGHT;
                border = hover ? Theme.alpha(Theme.ACCENT, 150) : Theme.BORDER;
            }
        }
        if (!on) {
            fill = Theme.alpha(fill, Math.min(fill.getAlpha(), 110));
            text = new Color(0x5C6279);
            border = null;
        }

        g.setColor(fill);
        g.fillRoundRect(0, 0, w, h, arc, arc);
        if (border != null && border.getAlpha() > 0) {
            g.setColor(border);
            g.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
        }
        g.dispose();

        setForeground(text);
        super.paintComponent(g0);
    }
}
