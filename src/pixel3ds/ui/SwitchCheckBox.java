package pixel3ds.ui;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JCheckBox;

/** Casilla con aspecto de interruptor: texto a la izquierda y pastilla a la derecha. */
public class SwitchCheckBox extends JCheckBox {

    private static final int SW = 36, SH = 20;

    public SwitchCheckBox(String text) {
        super(text);
        setOpaque(false);
        setFocusPainted(false);
        setFont(Theme.FONT);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(fm.stringWidth(getText()) + SW + 16, Math.max(SH + 8, fm.getHeight() + 8));
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        boolean on = isEnabled(), sel = isSelected();
        int w = getWidth(), h = getHeight();

        g.setFont(getFont());
        g.setColor(on ? Theme.TEXT : Theme.MUTED);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(getText(), 0, (h - fm.getHeight()) / 2 + fm.getAscent());

        int x = w - SW, y = (h - SH) / 2;
        g.setColor(!on ? Theme.PANEL_LIGHT : sel ? Theme.ACCENT : Theme.PANEL_HI);
        g.fillRoundRect(x, y, SW, SH, SH, SH);
        int d = SH - 6;
        int kx = sel ? x + SW - d - 3 : x + 3;
        g.setColor(on ? Theme.TEXT : Theme.MUTED);
        g.fillOval(kx, y + 3, d, d);
        g.dispose();
    }
}
