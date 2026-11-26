package id.ac.unhasy.seminar.ui.admin;

import id.ac.unhasy.seminar.ui.common.Theme;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.Image;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.net.URL;
import java.util.List;
import java.util.function.Consumer;

public class AdminSidebar extends JPanel {
    private static final Color ACTIVE_BACKGROUND = Theme.CREAM;
    private static final Color HOVER_BACKGROUND = new Color(255, 255, 255, 24);
    private static final List<MenuEntry> MENU = List.of(
            new MenuEntry("dashboard", "home", "Dashboard"),
            new MenuEntry("seminar", "calendar", "Data Seminar"),
            new MenuEntry("peserta", "users", "Kelola Peserta & Kehadiran"),
            new MenuEntry("sertifikat", "award", "Kelola Sertifikat"),
            new MenuEntry("laporan", "chart", "Laporan"));

    private final Consumer<String> navigationHandler;
    private final JPanel menuPanel;
    private final JButton logoutButton;
    private final ImageIcon sidebarReferenceImage;
    private String selectedId = "dashboard";

    public AdminSidebar(Consumer<String> navigationHandler, Runnable logoutHandler) {
        this.navigationHandler = navigationHandler;
        URL referenceUrl = getClass().getResource("/images/dashboard admin.png");
        sidebarReferenceImage = referenceUrl == null ? null : new ImageIcon(referenceUrl);
        setLayout(new BorderLayout(0, 10));
        setOpaque(false);
        setMinimumSize(new Dimension(260, 0));
        setPreferredSize(new Dimension(260, 0));
        setMaximumSize(new Dimension(260, Integer.MAX_VALUE));
        setBorder(BorderFactory.createEmptyBorder(18, 16, 16, 16));

        add(createBrand(), BorderLayout.NORTH);
        menuPanel = createMenu();
        add(menuPanel, BorderLayout.CENTER);

        logoutButton = createMenuButton("logout", "Logout");
        logoutButton.setActionCommand("logout");
        logoutButton.addActionListener(event -> logoutHandler.run());
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(255, 255, 255, 55)),
                BorderFactory.createEmptyBorder(12, 0, 0, 0)));
        footer.add(logoutButton, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
        updateSelection();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setPaint(new GradientPaint(0, 0, Theme.NAVY_DARK, 0, getHeight(), Theme.NAVY));
        g2.fillRect(0, 0, getWidth(), getHeight());
        if (sidebarReferenceImage != null
                && sidebarReferenceImage.getIconWidth() > 0
                && sidebarReferenceImage.getIconHeight() > 0
                && getWidth() > 0
                && getHeight() > 0) {
            int sourceWidth = Math.round(sidebarReferenceImage.getIconWidth() * 0.196f);
            int sourceTop = Math.round(sidebarReferenceImage.getIconHeight() * 0.731f);
            int sourceHeight = sidebarReferenceImage.getIconHeight() - sourceTop;
            int imageHeight = Math.round(getWidth() * sourceHeight / (float) sourceWidth);
            int imageTop = getHeight() - imageHeight;
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(sidebarReferenceImage.getImage(),
                    0, imageTop, getWidth(), getHeight(),
                    0, sourceTop, sourceWidth, sourceTop + sourceHeight, this);
        }
        g2.dispose();
    }

    public void select(String id) {
        selectedId = id;
        updateSelection();
    }

    private JPanel createBrand() {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new javax.swing.BoxLayout(header, javax.swing.BoxLayout.Y_AXIS));

        JPanel universityRow = new JPanel(new BorderLayout(10, 0));
        universityRow.setOpaque(false);
        universityRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        URL logoUrl = getClass().getResource("/images/logo.png");
        JLabel logo = new JLabel();
        if (logoUrl != null) {
            ImageIcon source = new ImageIcon(logoUrl);
            logo.setIcon(new ImageIcon(source.getImage().getScaledInstance(64, 64, Image.SCALE_SMOOTH)));
        }
        logo.setPreferredSize(new Dimension(64, 64));
        universityRow.add(logo, BorderLayout.WEST);

        JPanel identity = new JPanel();
        identity.setOpaque(false);
        identity.setLayout(new javax.swing.BoxLayout(identity, javax.swing.BoxLayout.Y_AXIS));
        JLabel university = new JLabel("UNIVERSITAS");
        university.setForeground(Color.WHITE);
        university.setFont(new Font("Segoe UI", Font.BOLD, 12));
        JLabel name = new JLabel("HASYIM ASY'ARI");
        name.setForeground(Color.WHITE);
        name.setFont(new Font("Segoe UI", Font.BOLD, 12));
        JLabel location = new JLabel("Tebuireng Jombang");
        location.setForeground(new Color(210, 222, 233));
        location.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        identity.add(university);
        identity.add(javax.swing.Box.createVerticalStrut(2));
        identity.add(name);
        identity.add(javax.swing.Box.createVerticalStrut(2));
        identity.add(location);
        universityRow.add(identity, BorderLayout.CENTER);

        JPanel divider = new JPanel();
        divider.setBackground(Theme.GOLD);
        divider.setPreferredSize(new Dimension(228, 2));
        divider.setMaximumSize(new Dimension(228, 2));
        divider.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel systemRow = new JPanel(new BorderLayout(12, 0));
        systemRow.setOpaque(false);
        systemRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel graduationCap = new JLabel(new GraduationCapIcon());
        graduationCap.setHorizontalAlignment(JLabel.CENTER);
        graduationCap.setPreferredSize(new Dimension(52, 48));
        graduationCap.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(255, 255, 255, 95)),
                BorderFactory.createEmptyBorder(0, 0, 0, 10)));
        systemRow.add(graduationCap, BorderLayout.WEST);

        JPanel systemIdentity = new JPanel();
        systemIdentity.setOpaque(false);
        systemIdentity.setLayout(new javax.swing.BoxLayout(systemIdentity, javax.swing.BoxLayout.Y_AXIS));
        JLabel systemName = new JLabel("SistemSeminar");
        systemName.setForeground(Color.WHITE);
        systemName.setFont(new Font("Segoe UI", Font.BOLD, 16));
        JLabel adminPanel = new JLabel("Admin Panel");
        adminPanel.setForeground(new Color(230, 238, 246));
        adminPanel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        systemIdentity.add(systemName);
        systemIdentity.add(adminPanel);
        systemRow.add(systemIdentity, BorderLayout.CENTER);

        universityRow.setMaximumSize(new Dimension(228, 64));
        systemRow.setMaximumSize(new Dimension(228, 48));
        header.add(universityRow);
        header.add(javax.swing.Box.createVerticalStrut(10));
        header.add(divider);
        header.add(javax.swing.Box.createVerticalStrut(12));
        header.add(systemRow);
        return header;
    }

    private JPanel createMenu() {
        JPanel menu = new JPanel();
        menu.setOpaque(false);
        menu.setLayout(new javax.swing.BoxLayout(menu, javax.swing.BoxLayout.Y_AXIS));
        for (int index = 0; index < MENU.size(); index++) {
            MenuEntry entry = MENU.get(index);
            JButton button = createMenuButton(entry.icon(), entry.label());
            button.setActionCommand(entry.id());
            button.addActionListener(event -> {
                selectedId = entry.id();
                updateSelection();
                navigationHandler.accept(entry.id());
            });
            menu.add(button);
            if (index < MENU.size() - 1) {
                menu.add(javax.swing.Box.createVerticalStrut(8));
            }
        }
        return menu;
    }

    private JButton createMenuButton(String iconName, String label) {
        JButton button = new NavigationButton();
        button.setLayout(new BorderLayout(14, 0));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setPreferredSize(new Dimension(228, 56));
        button.setMinimumSize(new Dimension(228, 56));
        button.setMaximumSize(new Dimension(228, 56));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));

        JLabel iconLabel = new JLabel(new SidebarIcon(iconName, Color.WHITE));
        iconLabel.setPreferredSize(new Dimension(24, 24));
        String displayLabel = "Kelola Peserta & Kehadiran".equals(label)
                ? "<html>Kelola Peserta &amp;<br>Kehadiran</html>" : label;
        JLabel textLabel = new JLabel(displayLabel);
        textLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        textLabel.setForeground(Color.WHITE);
        button.add(iconLabel, BorderLayout.WEST);
        button.add(textLabel, BorderLayout.CENTER);
        button.putClientProperty("iconLabel", iconLabel);
        button.putClientProperty("textLabel", textLabel);
        button.putClientProperty("iconName", iconName);
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                button.putClientProperty("hovered", Boolean.TRUE);
                updateButtonStyle(button);
            }

            @Override
            public void mouseExited(MouseEvent event) {
                button.putClientProperty("hovered", Boolean.FALSE);
                updateButtonStyle(button);
            }
        });
        return button;
    }

    private void updateSelection() {
        if (menuPanel == null) {
            return;
        }
        for (Component component : menuPanel.getComponents()) {
            if (component instanceof JButton button) {
                updateButtonStyle(button);
            }
        }
        if (logoutButton != null) {
            updateButtonStyle(logoutButton);
        }
    }

    private void updateButtonStyle(JButton button) {
        boolean selected = button.getActionCommand().equals(selectedId);
        boolean hovered = Boolean.TRUE.equals(button.getClientProperty("hovered"));
        button.putClientProperty("selected", selected);
        button.putClientProperty("highlighted", selected || hovered);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBackground(selected ? ACTIVE_BACKGROUND
                : hovered ? HOVER_BACKGROUND : Theme.NAVY_DARK);
        button.repaint();
        JLabel icon = (JLabel) button.getClientProperty("iconLabel");
        JLabel text = (JLabel) button.getClientProperty("textLabel");
        Color foreground = selected ? Theme.NAVY : Color.WHITE;
        icon.setIcon(new SidebarIcon((String) button.getClientProperty("iconName"), foreground));
        text.setForeground(foreground);
    }

    private static final class NavigationButton extends JButton {
        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (Boolean.TRUE.equals(getClientProperty("highlighted"))) {
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            }
            if (Boolean.TRUE.equals(getClientProperty("selected"))) {
                g2.setColor(Theme.GOLD);
                g2.fillRoundRect(0, 0, 5, getHeight() - 1, 8, 8);
            }
            g2.dispose();
            super.paintComponent(graphics);
        }
    }

    private record MenuEntry(String id, String icon, String label) {
    }

    private static final class GraduationCapIcon implements Icon {
        @Override
        public int getIconWidth() {
            return 42;
        }

        @Override
        public int getIconHeight() {
            return 42;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.translate(x, y);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(248, 250, 252));
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawPolygon(new Polygon(
                    new int[]{2, 21, 40, 21},
                    new int[]{14, 4, 14, 24},
                    4));
            g2.drawArc(8, 17, 26, 15, 180, 180);
            g2.drawLine(8, 15, 8, 27);
            g2.drawLine(40, 14, 40, 27);
            g2.fillOval(38, 26, 5, 5);
            g2.dispose();
        }
    }

    private static final class SidebarIcon implements Icon {
        private final String name;
        private final Color color;

        private SidebarIcon(String name, Color color) {
            this.name = name;
            this.color = color;
        }

        private String name() {
            return name;
        }

        @Override
        public int getIconWidth() {
            return 22;
        }

        @Override
        public int getIconHeight() {
            return 22;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.translate(x, y);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            if ("home".equals(name)) {
                g2.drawLine(3, 10, 11, 3);
                g2.drawLine(11, 3, 19, 10);
                g2.drawRoundRect(5, 9, 12, 10, 2, 2);
                g2.drawRect(9, 13, 4, 6);
            } else if ("calendar".equals(name)) {
                g2.drawRoundRect(3, 5, 16, 14, 2, 2);
                g2.drawLine(3, 9, 19, 9);
                g2.drawLine(7, 3, 7, 7);
                g2.drawLine(15, 3, 15, 7);
                g2.drawLine(7, 12, 7, 12);
                g2.drawLine(11, 12, 11, 12);
                g2.drawLine(15, 12, 15, 12);
                g2.drawLine(7, 16, 7, 16);
                g2.drawLine(11, 16, 11, 16);
            } else if ("users".equals(name)) {
                g2.draw(new Ellipse2D.Float(8, 3, 6, 6));
                g2.draw(new Ellipse2D.Float(1, 6, 5, 5));
                g2.draw(new Ellipse2D.Float(16, 6, 5, 5));
                g2.drawArc(5, 10, 12, 10, 0, 180);
                g2.drawArc(0, 12, 8, 8, 10, 150);
                g2.drawArc(14, 12, 8, 8, 20, 150);
            } else if ("check".equals(name)) {
                g2.drawRoundRect(4, 3, 14, 17, 2, 2);
                g2.drawLine(8, 12, 10, 14);
                g2.drawLine(10, 14, 15, 9);
            } else if ("award".equals(name)) {
                g2.draw(new Ellipse2D.Float(5, 2, 12, 12));
                g2.drawLine(8, 13, 6, 20);
                g2.drawLine(14, 13, 16, 20);
                g2.drawLine(6, 20, 11, 17);
                g2.drawLine(16, 20, 11, 17);
                g2.drawLine(11, 5, 11, 11);
                g2.drawLine(8, 8, 14, 8);
            } else if ("chart".equals(name)) {
                g2.drawLine(3, 19, 20, 19);
                g2.drawRoundRect(5, 11, 3, 8, 1, 1);
                g2.drawRoundRect(10, 7, 3, 12, 1, 1);
                g2.drawRoundRect(15, 3, 3, 16, 1, 1);
            } else if ("logout".equals(name)) {
                g2.drawRoundRect(3, 3, 10, 16, 2, 2);
                g2.drawLine(9, 11, 20, 11);
                g2.drawLine(16, 7, 20, 11);
                g2.drawLine(16, 15, 20, 11);
            }
            g2.dispose();
        }
    }
}
