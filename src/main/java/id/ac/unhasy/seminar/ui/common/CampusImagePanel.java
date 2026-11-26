package id.ac.unhasy.seminar.ui.common;

import javax.swing.ImageIcon;
import javax.swing.JPanel;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;

public class CampusImagePanel extends JPanel {
    private final ImageIcon image;
    private final Color overlayStartColor;
    private final Color overlayEndColor;
    private final float overlayStartAlpha;
    private final float overlayEndAlpha;
    private final float imageAlpha;

    public CampusImagePanel(String resourcePath, float overlayAlpha) {
        this(resourcePath, Theme.PALE_BLUE, overlayAlpha, Theme.CREAM, overlayAlpha * 205 / 255f);
    }

    public CampusImagePanel(String resourcePath, Color overlayStartColor, float overlayStartAlpha,
                            Color overlayEndColor, float overlayEndAlpha) {
        this(resourcePath, overlayStartColor, overlayStartAlpha, overlayEndColor, overlayEndAlpha, 1f);
    }

    public CampusImagePanel(String resourcePath, Color overlayStartColor, float overlayStartAlpha,
                            Color overlayEndColor, float overlayEndAlpha, float imageAlpha) {
        URL imageUrl = CampusImagePanel.class.getResource(resourcePath);
        image = imageUrl == null ? null : new ImageIcon(imageUrl);
        this.overlayStartColor = overlayStartColor;
        this.overlayEndColor = overlayEndColor;
        this.overlayStartAlpha = overlayStartAlpha;
        this.overlayEndAlpha = overlayEndAlpha;
        this.imageAlpha = imageAlpha;
        setOpaque(true);
        setBackground(Theme.CREAM);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (image == null || image.getIconWidth() <= 0 || image.getIconHeight() <= 0) {
            return;
        }

        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int imageWidth = getWidth() - 5;
        int imageHeight = getHeight() - 7;
        g2.setColor(new Color(250, 245, 235, 150));
        g2.fillRoundRect(2, 3, imageWidth, imageHeight, 18, 18);

        double scale = Math.max(
                (double) imageWidth / image.getIconWidth(),
                (double) imageHeight / image.getIconHeight());
        int width = (int) Math.ceil(image.getIconWidth() * scale);
        int height = (int) Math.ceil(image.getIconHeight() * scale);
        int x = (imageWidth - width) / 2;
        int y = (int) ((imageHeight - height) * 0.4);
        RoundRectangle2D imageBounds = new RoundRectangle2D.Float(
                0, 0, imageWidth, imageHeight, 16, 16);
        g2.clip(imageBounds);
        g2.setComposite(AlphaComposite.SrcOver.derive(imageAlpha));
        g2.drawImage(image.getImage(), x, y, width, height, this);

        g2.setComposite(AlphaComposite.SrcOver);
        Color strongerWash = withAlpha(overlayStartColor, overlayStartAlpha);
        Color lighterWash = withAlpha(overlayEndColor, overlayEndAlpha);
        g2.setPaint(new GradientPaint(0, 0, strongerWash, imageWidth / 2f, 0, lighterWash));
        g2.fillRect(0, 0, imageWidth, imageHeight);
        g2.setComposite(AlphaComposite.SrcOver);
        g2.setClip(null);
        g2.setStroke(new java.awt.BasicStroke(1.2f));
        g2.setColor(new Color(255, 252, 244, 235));
        g2.draw(imageBounds);
        g2.dispose();
    }

    private Color withAlpha(Color color, float alpha) {
        int boundedAlpha = Math.max(0, Math.min(255, Math.round(alpha * 255)));
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), boundedAlpha);
    }
}
