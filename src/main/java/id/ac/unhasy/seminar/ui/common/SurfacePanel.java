package id.ac.unhasy.seminar.ui.common;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

public class SurfacePanel extends JPanel {
    private final Color surfaceColor;
    private final int cornerRadius;

    public SurfacePanel(LayoutManager layout) {
        this(layout, Theme.WHITE, 16);
    }

    public SurfacePanel(LayoutManager layout, Color surfaceColor, int cornerRadius) {
        super(layout);
        this.surfaceColor = surfaceColor;
        this.cornerRadius = cornerRadius;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int width = Math.max(0, getWidth() - 5);
        int height = Math.max(0, getHeight() - 7);
        g2.setColor(new Color(Theme.NAVY_DARK.getRed(), Theme.NAVY_DARK.getGreen(),
                Theme.NAVY_DARK.getBlue(), 10));
        g2.fillRoundRect(2, 5, width, height, cornerRadius, cornerRadius);
        g2.setColor(new Color(Theme.NAVY_DARK.getRed(), Theme.NAVY_DARK.getGreen(),
                Theme.NAVY_DARK.getBlue(), 7));
        g2.fillRoundRect(1, 3, width, height, cornerRadius, cornerRadius);
        g2.setColor(surfaceColor);
        g2.fillRoundRect(0, 0, width, height, cornerRadius, cornerRadius);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(0, 0, width, height, cornerRadius, cornerRadius);
        g2.dispose();
        super.paintComponent(graphics);
    }
}
