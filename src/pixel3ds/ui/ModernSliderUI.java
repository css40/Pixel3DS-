package pixel3ds.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JComponent;
import javax.swing.JSlider;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicSliderUI;

/** Slider delgado: riel redondeado con relleno de color y perilla circular. Los rangos con cero se rellenan desde el centro. */
public class ModernSliderUI extends BasicSliderUI {

    public ModernSliderUI(JSlider slider) {
        super(slider);
    }

    public static ComponentUI createUI(JComponent c) {
        return new ModernSliderUI((JSlider) c);
    }

    @Override protected Dimension getThumbSize() { return new Dimension(16, 16); }

    @Override public void paintFocus(Graphics g) { }

    @Override
    public void paintTrack(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int th = 4;
        int cy = thumbRect.y + thumbRect.height / 2;
        int x1 = trackRect.x, x2 = trackRect.x + trackRect.width;
        boolean on = slider.isEnabled();

        g.setColor(on ? Theme.PANEL_HI : Theme.PANEL_LIGHT);
        g.fillRoundRect(x1, cy - th / 2, x2 - x1, th, th, th);

        int tx = thumbRect.x + thumbRect.width / 2;
        boolean bipolar = slider.getMinimum() < 0 && slider.getMaximum() > 0;
        int from = bipolar ? xPositionForValue(0) : x1;
        int a = Math.min(from, tx), b = Math.max(from, tx);
        if (b > a) {
            g.setColor(on ? Theme.ACCENT : Theme.PANEL_HI);
            g.fillRoundRect(a, cy - th / 2, b - a, th, th, th);
        }
        if (bipolar) {   // marca del cero
            g.setColor(on ? Theme.MUTED : Theme.PANEL_HI);
            g.fillRect(from, cy - 5, 1, 10);
        }
        g.dispose();
    }

    @Override
    public void paintThumb(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        boolean on = slider.isEnabled();
        boolean drag = slider.getValueIsAdjusting();
        int d = 14;
        int x = thumbRect.x + (thumbRect.width - d) / 2, y = thumbRect.y + (thumbRect.height - d) / 2;

        if (on && drag) {   // halo mientras se arrastra
            g.setColor(Theme.alpha(Theme.ACCENT, 60));
            g.fillOval(x - 4, y - 4, d + 8, d + 8);
        }
        g.setColor(new Color(0, 0, 0, 80));
        g.fillOval(x, y + 1, d, d);
        g.setColor(on ? Theme.TEXT : Theme.MUTED);
        g.fillOval(x, y, d, d);
        g.setColor(on ? Theme.ACCENT : Theme.PANEL_HI);
        g.fillOval(x + 4, y + 4, d - 8, d - 8);
        g.dispose();
    }
}
