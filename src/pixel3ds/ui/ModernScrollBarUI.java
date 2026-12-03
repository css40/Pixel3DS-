package pixel3ds.ui;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicScrollBarUI;

/** Barra de desplazamiento fina, sin flechas: solo una pastilla que se ilumina al pasar el mouse. */
public class ModernScrollBarUI extends BasicScrollBarUI {

    public static ComponentUI createUI(JComponent c) {
        return new ModernScrollBarUI();
    }

    @Override
    protected void installDefaults() {
        super.installDefaults();
        scrollBarWidth = 10;
    }

    @Override protected JButton createDecreaseButton(int orientation) { return empty(); }
    @Override protected JButton createIncreaseButton(int orientation) { return empty(); }

    private static JButton empty() {
        JButton b = new JButton();
        Dimension zero = new Dimension(0, 0);
        b.setPreferredSize(zero);
        b.setMinimumSize(zero);
        b.setMaximumSize(zero);
        b.setFocusable(false);
        return b;
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
        g.setColor(c.getParent() != null ? c.getParent().getBackground() : Theme.PANEL);
        g.fillRect(r.x, r.y, r.width, r.height);
    }

    @Override
    protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
        if (r.isEmpty() || !scrollbar.isEnabled()) return;
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        boolean hot = isThumbRollover() || isDragging;
        g.setColor(hot ? Theme.MUTED : Theme.PANEL_HI);
        int pad = 2;
        g.fillRoundRect(r.x + pad, r.y + pad, r.width - 2 * pad, r.height - 2 * pad, 8, 8);
        g.dispose();
    }
}
