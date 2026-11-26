package id.ac.unhasy.seminar.ui.admin;

import id.ac.unhasy.seminar.ui.common.CampusImagePanel;
import id.ac.unhasy.seminar.ui.common.SurfacePanel;
import id.ac.unhasy.seminar.ui.common.Theme;
import id.ac.unhasy.seminar.data.SeminarRepository;
import id.ac.unhasy.seminar.data.CertificateRepository;
import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.model.SeminarStatus;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.time.LocalDate;

public class DashboardPanel extends JPanel {
    private static final Color GREEN = new Color(40, 145, 91);
    private static final Color BLUE = new Color(43, 122, 184);
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy", new Locale("id", "ID"));
    private final SeminarRepository seminarRepository;
    private final CertificateRepository certificateRepository;
    private JPanel statistics;
    private JPanel seminarRows;
    private RegistrationChart registrationChart;

    public DashboardPanel() {
        this(null, null);
    }

    public DashboardPanel(SeminarRepository seminarRepository) {
        this(seminarRepository, null);
    }

    public DashboardPanel(
            SeminarRepository seminarRepository, CertificateRepository certificateRepository) {
        this.seminarRepository = seminarRepository;
        this.certificateRepository = certificateRepository;
        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);

        JPanel content = new DashboardContent();
        content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(14, 24, 18, 24));
        content.add(createWelcomeBanner());
        content.add(javax.swing.Box.createVerticalStrut(14));
        statistics = createStatistics();
        content.add(statistics);
        content.add(javax.swing.Box.createVerticalStrut(16));
        content.add(createMainSections());
        content.add(javax.swing.Box.createVerticalStrut(16));
        content.add(createBottomSections());

        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getViewport().setBackground(Theme.BACKGROUND);
        scrollPane.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                boolean compact = scrollPane.getViewport().getWidth() < 1000;
                statistics.setLayout(new GridLayout(compact ? 3 : 1, compact ? 2 : 5, 12, compact ? 12 : 0));
                statistics.setPreferredSize(new Dimension(900, compact ? 306 : 90));
                statistics.setMaximumSize(new Dimension(Integer.MAX_VALUE, compact ? 306 : 90));
                statistics.revalidate();
                content.revalidate();
            }
        });
        add(scrollPane, BorderLayout.CENTER);
        refreshData();
    }

    private JPanel createWelcomeBanner() {
        WelcomeBanner banner = new WelcomeBanner();
        banner.setLayout(new BorderLayout(18, 0));
        banner.setBorder(BorderFactory.createEmptyBorder(16, 28, 17, 26));
        banner.setPreferredSize(new Dimension(900, 138));
        banner.setMinimumSize(new Dimension(400, 130));
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 138));

        JPanel welcome = new JPanel(new BorderLayout(12, 0));
        welcome.setOpaque(false);
        JPanel greeting = new JPanel();
        greeting.setOpaque(false);
        greeting.setLayout(new javax.swing.BoxLayout(greeting, javax.swing.BoxLayout.Y_AXIS));
        JPanel titleLine = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        titleLine.setOpaque(false);
        JLabel greetingText = new JLabel("Selamat Datang, ");
        greetingText.setFont(new Font("Serif", Font.ITALIC, 29));
        greetingText.setForeground(Color.WHITE);
        JLabel adminText = new JLabel("Admin!");
        adminText.setFont(new Font("Serif", Font.BOLD | Font.ITALIC, 29));
        adminText.setForeground(new Color(247, 197, 103));
        titleLine.add(greetingText);
        titleLine.add(adminText);
        titleLine.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitle = new JLabel("Kelola seluruh kegiatan seminar dengan mudah dan terstruktur.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(new Color(238, 245, 251));
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        greeting.add(titleLine);
        greeting.add(subtitle);
        welcome.add(greeting, BorderLayout.CENTER);

        JPanel university = new JPanel();
        university.setOpaque(false);
        university.setLayout(new javax.swing.BoxLayout(university, javax.swing.BoxLayout.Y_AXIS));
        JLabel universityName = new JLabel("Universitas Hasyim Asy'ari");
        universityName.setFont(new Font("Serif", Font.ITALIC, 15));
        universityName.setForeground(new Color(255, 250, 239));
        universityName.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel motto = new JLabel("Berilmu, Berakhlak, dan Berkarya");
        motto.setFont(new Font("Serif", Font.ITALIC, 11));
        motto.setForeground(new Color(245, 241, 231));
        motto.setAlignmentX(Component.RIGHT_ALIGNMENT);
        university.add(universityName);
        university.add(javax.swing.Box.createVerticalStrut(3));
        university.add(motto);
        university.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 0));
        welcome.add(university, BorderLayout.EAST);
        banner.add(welcome, BorderLayout.CENTER);
        return banner;
    }

    private JPanel createStatistics() {
        JPanel statistics = new JPanel(new GridLayout(1, 5, 14, 0));
        statistics.setOpaque(false);
        statistics.setPreferredSize(new Dimension(900, 90));
        statistics.setMinimumSize(new Dimension(400, 90));
        statistics.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        return statistics;
    }

    public void refreshData() {
        if (statistics == null) {
            return;
        }
        List<Seminar> seminars = seminarRepository == null ? List.of() : seminarRepository.findAll();
        updateStatistics(seminars);
        updateSeminarRows(seminars);
        if (registrationChart != null) {
            registrationChart.setSeminars(seminars);
        }
    }

    private void updateStatistics(List<Seminar> seminars) {
        statistics.removeAll();
        long active = seminars.stream().filter(seminar ->
                seminar.status() == SeminarStatus.ACTIVE
                        || seminar.status() == SeminarStatus.PUBLISHED).count();
        long upcoming = seminars.stream()
                .filter(seminar -> dashboardStatus(seminar) == SeminarStatus.UPCOMING).count();
        long completed = seminars.stream()
                .filter(seminar -> seminar.status() == SeminarStatus.COMPLETED).count();
        statistics.add(new StatCard("calendar", Integer.toString(seminars.size()),
                "Total Seminar", Theme.PALE_BLUE));
        statistics.add(new StatCard("check", Long.toString(active),
                "Seminar Aktif", Theme.PALE_BLUE));
        statistics.add(new StatCard("calendar", Long.toString(upcoming),
                "Seminar Akan Datang", new Color(228, 243, 232)));
        statistics.add(new StatCard("check", Long.toString(completed),
                "Seminar Selesai", new Color(251, 239, 218)));
        long issuedCertificates = certificateRepository == null
                ? 0
                : certificateRepository.findAll().size();
        statistics.add(new StatCard("award", Long.toString(issuedCertificates),
                "Sertifikat Terbit", new Color(251, 239, 218)));
        statistics.revalidate();
        statistics.repaint();
    }

    private void updateSeminarRows(List<Seminar> seminars) {
        seminarRows.removeAll();
        LocalDate today = LocalDate.now();
        List<Seminar> orderedSeminars = seminars.stream()
                .sorted((first, second) -> {
                    boolean firstUpcoming = !first.date().isBefore(today);
                    boolean secondUpcoming = !second.date().isBefore(today);
                    if (firstUpcoming != secondUpcoming) {
                        return firstUpcoming ? -1 : 1;
                    }
                    int dateOrder = firstUpcoming
                            ? first.date().compareTo(second.date())
                            : second.date().compareTo(first.date());
                    return dateOrder != 0 ? dateOrder : first.title().compareToIgnoreCase(second.title());
                })
                .toList();
        seminarRows.setLayout(new GridLayout(3, 1, 0, 0));
        if (orderedSeminars.isEmpty()) {
            seminarRows.add(createEmptyState("Belum ada data seminar."));
        } else {
            orderedSeminars.stream().limit(3).forEach(seminar -> seminarRows.add(new SeminarRow(seminar)));
        }
        while (seminarRows.getComponentCount() < 3) {
            JPanel spacer = new JPanel();
            spacer.setOpaque(false);
            seminarRows.add(spacer);
        }
        seminarRows.revalidate();
        seminarRows.repaint();
    }

    private JLabel createEmptyState(String message) {
        JLabel emptyState = new JLabel(message, SwingConstants.CENTER);
        emptyState.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        emptyState.setForeground(Theme.MUTED);
        return emptyState;
    }

    private static SeminarStatus dashboardStatus(Seminar seminar) {
        if (seminar.status() != SeminarStatus.PUBLISHED) {
            return seminar.status();
        }
        LocalDate today = LocalDate.now();
        if (seminar.date().isAfter(today)) {
            return SeminarStatus.UPCOMING;
        }
        if (seminar.date().isEqual(today)) {
            return SeminarStatus.ACTIVE;
        }
        return SeminarStatus.PUBLISHED;
    }

    private JPanel createMainSections() {
        JPanel sections = new JPanel(new GridBagLayout());
        sections.setOpaque(false);
        sections.setPreferredSize(new Dimension(900, 250));
        sections.setMinimumSize(new Dimension(400, 230));
        sections.setMaximumSize(new Dimension(Integer.MAX_VALUE, 250));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.fill = GridBagConstraints.BOTH;
        constraints.weighty = 1;
        constraints.gridx = 0;
        constraints.weightx = 1.17;
        constraints.insets = new Insets(0, 0, 0, 12);
        sections.add(createSeminarSection(), constraints);
        constraints.gridx = 1;
        constraints.weightx = 0.9;
        constraints.insets = new Insets(0, 2, 0, 0);
        sections.add(createActivitySection(), constraints);
        return sections;
    }

    private JPanel createBottomSections() {
        JPanel bottom = new JPanel(new GridBagLayout());
        bottom.setOpaque(false);
        bottom.setPreferredSize(new Dimension(900, 174));
        bottom.setMinimumSize(new Dimension(400, 160));
        bottom.setMaximumSize(new Dimension(Integer.MAX_VALUE, 174));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.fill = GridBagConstraints.BOTH;
        constraints.weighty = 1;
        constraints.gridx = 0;
        constraints.weightx = 1.5;
        constraints.insets = new Insets(0, 0, 0, 14);
        bottom.add(createChartSection(), constraints);
        constraints.gridx = 1;
        constraints.weightx = 0.65;
        constraints.insets = new Insets(0, 0, 0, 0);
        bottom.add(createQuoteCard(), constraints);
        return bottom;
    }

    private JPanel createSeminarSection() {
        SurfacePanel panel = createSection("Jadwal Seminar Terdekat", "Lihat Semua  →");
        seminarRows = new JPanel(new GridLayout(1, 1, 0, 0));
        seminarRows.setOpaque(false);
        seminarRows.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        panel.add(seminarRows, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createActivitySection() {
        SurfacePanel panel = createSection("Aktivitas Terbaru", "Lihat Semua  →");
        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        body.add(createEmptyState("<html><div style='text-align:center'>"
                + "Riwayat aktivitas belum tersedia.<br>"
                + "Sistem belum menyimpan waktu perubahan data.</div></html>"), BorderLayout.CENTER);
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    private SurfacePanel createSection(String title, String action) {
        SurfacePanel panel = new SurfacePanel(new BorderLayout(), Theme.WHITE, 12);
        panel.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        PanelHeader titleBar = new PanelHeader(new BorderLayout());
        titleBar.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 12));
        JPanel headingGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        headingGroup.setOpaque(false);
        String iconText = title.contains("Seminar") ? "◈" : "ϟ";
        JLabel icon = new JLabel(iconText);
        icon.setFont(new Font("Segoe UI Symbol", Font.BOLD, 19));
        icon.setForeground(Color.WHITE);
        headingGroup.add(icon);
        JLabel heading = new JLabel(title);
        heading.setFont(Theme.SUBTITLE);
        heading.setForeground(Color.WHITE);
        headingGroup.add(heading);
        titleBar.add(headingGroup, BorderLayout.CENTER);
        JLabel seeAll = new JLabel(action);
        seeAll.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        seeAll.setForeground(Color.WHITE);
        titleBar.add(seeAll, BorderLayout.EAST);
        panel.add(titleBar, BorderLayout.NORTH);
        return panel;
    }

    private JPanel createChartSection() {
        SurfacePanel panel = new SurfacePanel(new BorderLayout(), Theme.WHITE, 12);
        panel.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        PanelHeader titleBar = new PanelHeader(new BorderLayout());
        titleBar.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 12));
        JPanel headingGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        headingGroup.setOpaque(false);
        JLabel chartIcon = new JLabel("▥");
        chartIcon.setFont(new Font("Segoe UI Symbol", Font.BOLD, 19));
        chartIcon.setForeground(Color.WHITE);
        headingGroup.add(chartIcon);
        JLabel heading = new JLabel("Seminar per Status");
        heading.setFont(Theme.SUBTITLE);
        heading.setForeground(Color.WHITE);
        headingGroup.add(heading);
        titleBar.add(headingGroup, BorderLayout.CENTER);
        JPanel legend = new JPanel(new GridLayout(1, 1, 8, 0));
        legend.setOpaque(false);
        legend.add(new LegendItem(new Color(150, 203, 239), "Jumlah seminar"));
        titleBar.add(legend, BorderLayout.EAST);
        JPanel chartArea = new JPanel(new BorderLayout());
        chartArea.setOpaque(false);
        chartArea.setBorder(BorderFactory.createEmptyBorder(4, 8, 8, 8));
        registrationChart = new RegistrationChart();
        chartArea.add(registrationChart, BorderLayout.CENTER);
        panel.add(titleBar, BorderLayout.NORTH);
        panel.add(chartArea, BorderLayout.CENTER);
        return panel;
    }

    private static final class PanelHeader extends JPanel {
        private PanelHeader(java.awt.LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            int radius = 14;
            Path2D shape = new Path2D.Float();
            shape.moveTo(0, height);
            shape.lineTo(0, radius);
            shape.quadTo(0, 0, radius, 0);
            shape.lineTo(width - radius, 0);
            shape.quadTo(width, 0, width, radius);
            shape.lineTo(width, height);
            shape.closePath();
            g2.setColor(Theme.NAVY);
            g2.fill(shape);
            g2.dispose();
        }
    }

    private static final class DashboardContent extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(18, visibleRect.height - 18);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private static final class LegendItem extends JPanel {
        private LegendItem(Color color, String label) {
            setOpaque(false);
            setLayout(new BorderLayout(5, 0));
            JLabel dot = new JLabel("●");
            dot.setFont(new Font("Segoe UI", Font.BOLD, 10));
            dot.setForeground(color);
            JLabel text = new JLabel(label);
            text.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            text.setForeground(Color.WHITE);
            add(dot, BorderLayout.WEST);
            add(text, BorderLayout.CENTER);
        }
    }

    private JPanel createQuoteCard() {
        SurfacePanel quote = new SurfacePanel(new BorderLayout(0, 4), Theme.CREAM, 12);
        quote.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        JLabel quoteMark = new JLabel("“");
        quoteMark.setHorizontalAlignment(SwingConstants.CENTER);
        quoteMark.setFont(new Font("Serif", Font.BOLD, 32));
        quoteMark.setForeground(new Color(135, 184, 218));
        quote.add(quoteMark, BorderLayout.NORTH);

        JLabel text = new JLabel("<html><div style='text-align:center'>Maju bersama dalam kegiatan<br>"
                + "akademik yang inspiratif.</div></html>", SwingConstants.CENTER);
        text.setFont(new Font("Serif", Font.ITALIC, 15));
        text.setForeground(Theme.NAVY);
        quote.add(text, BorderLayout.CENTER);

        JPanel attribution = new JPanel(new BorderLayout());
        attribution.setOpaque(false);
        attribution.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER));
        JLabel university = new JLabel("Universitas Hasyim Asy'ari", SwingConstants.CENTER);
        university.setFont(new Font("Segoe UI", Font.BOLD, 10));
        university.setForeground(Theme.NAVY_LIGHT);
        attribution.add(university, BorderLayout.CENTER);
        quote.add(attribution, BorderLayout.SOUTH);
        return quote;
    }

    private static final class WelcomeBanner extends CampusImagePanel {
        private WelcomeBanner() {
            super("/images/image(1).png", Theme.NAVY, 0.42f, Theme.NAVY, 0f, 0.78f);
            setBackground(Theme.CREAM);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.clip(new RoundRectangle2D.Float(0, 0, getWidth() - 5, getHeight() - 7, 16, 16));

            if (getWidth() > 0) {
                g2.setPaint(new LinearGradientPaint(
                        0, 0, getWidth(), 0,
                        new float[]{0f, 0.55f, 1f},
                        new Color[]{
                                new Color(10, 55, 98, 165),
                                new Color(13, 66, 113, 75),
                                new Color(8, 41, 72, 0)
                        }));
            }
            g2.fillRoundRect(0, 0, getWidth() - 5, getHeight() - 7, 16, 16);
            g2.setColor(new Color(255, 252, 244, 235));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(0, 0, getWidth() - 5, getHeight() - 7, 16, 16);
            g2.dispose();
        }
    }

    private static final class StatCard extends SurfacePanel {
        private StatCard(String iconName, String value, String label, Color iconBackground) {
            super(new BorderLayout(11, 0), Theme.WHITE, 12);
            setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 10));

            Color discColor = "check".equals(iconName) ? GREEN : Theme.NAVY;
            Color glyphColor = "award".equals(iconName) ? Theme.GOLD : Color.WHITE;
            add(new StatIconBadge(iconName, iconBackground, discColor, glyphColor), BorderLayout.WEST);

            JPanel details = new JPanel();
            details.setOpaque(false);
            details.setLayout(new javax.swing.BoxLayout(details, javax.swing.BoxLayout.Y_AXIS));
            JLabel number = new JLabel(value);
            number.setFont(new Font("Segoe UI", Font.BOLD, 27));
            number.setForeground(Theme.NAVY);
            JLabel title = new JLabel("<html><span style='white-space:nowrap'>" + label + "</span></html>");
            title.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            title.setForeground(Theme.TEXT);
            details.add(number);
            details.add(javax.swing.Box.createVerticalStrut(2));
            details.add(title);
            add(details, BorderLayout.CENTER);
        }
    }

    private static final class StatIconBadge extends JPanel {
        private final Color outerColor;
        private final Color discColor;

        private StatIconBadge(String iconName, Color outerColor, Color discColor, Color glyphColor) {
            super(new java.awt.GridBagLayout());
            this.outerColor = outerColor;
            this.discColor = discColor;
            setOpaque(false);
            setPreferredSize(new Dimension(58, 58));
            add(new DashboardIcon(iconName, glyphColor, 27));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(outerColor);
            g2.fill(new Ellipse2D.Float(1, 1, 54, 54));
            g2.setColor(discColor);
            g2.fill(new Ellipse2D.Float(9, 9, 38, 38));
            g2.dispose();
        }
    }

    private static final class SeminarRow extends JPanel {
        private SeminarRow(Seminar seminar) {
            setLayout(new BorderLayout(12, 0));
            setOpaque(false);
            setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(231, 235, 239)));

            String code = seminar.id().replaceAll("[^A-Za-z0-9]", "");
            code = code.substring(0, Math.min(2, code.length())).toUpperCase(Locale.ROOT);
            String posterTitle = seminar.title().substring(0, Math.min(14, seminar.title().length()));
            add(new MiniPoster(code, posterTitle), BorderLayout.WEST);
            JPanel details = new JPanel();
            details.setOpaque(false);
            details.setLayout(new javax.swing.BoxLayout(details, javax.swing.BoxLayout.Y_AXIS));
            JLabel seminarName = new JLabel(seminar.title());
            seminarName.setFont(new Font("Segoe UI", Font.BOLD, 14));
            seminarName.setForeground(Theme.NAVY);
            JLabel meta = new JLabel("▦  " + seminar.date().format(DATE_FORMAT) + "    ◉  " + seminar.location());
            meta.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            meta.setForeground(Theme.TEXT);
            details.add(seminarName);
            details.add(javax.swing.Box.createVerticalStrut(7));
            details.add(meta);
            add(details, BorderLayout.CENTER);

            SeminarStatus status = dashboardStatus(seminar);
            JLabel badge = new JLabel("<html><div style='text-align:center'>"
                    + status.getLabel() + "</div></html>", SwingConstants.CENTER);
            badge.setOpaque(true);
            badge.setBackground(statusBackground(status));
            badge.setForeground(statusForeground(status));
            badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
            badge.setBorder(BorderFactory.createEmptyBorder(7, 9, 7, 9));
            add(badge, BorderLayout.EAST);
        }

        private static Color statusBackground(SeminarStatus status) {
            return switch (status) {
                case DRAFT -> new Color(235, 238, 241);
                case PUBLISHED, ACTIVE -> Theme.PALE_BLUE;
                case UPCOMING -> new Color(251, 239, 218);
                case COMPLETED -> new Color(228, 243, 232);
            };
        }

        private static Color statusForeground(SeminarStatus status) {
            return switch (status) {
                case DRAFT -> Theme.MUTED;
                case PUBLISHED -> BLUE;
                case ACTIVE, COMPLETED -> GREEN;
                case UPCOMING -> new Color(172, 112, 31);
            };
        }
    }

    private static final class MiniPoster extends JPanel {
        private final String code;
        private final String title;

        private MiniPoster(String code, String title) {
            this.code = code;
            this.title = title;
            setOpaque(false);
            setPreferredSize(new Dimension(82, 66));
            setMinimumSize(new Dimension(70, 60));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            g2.setPaint(new GradientPaint(0, 0, Theme.NAVY_LIGHT, width, height, Theme.NAVY));
            g2.fill(new RoundRectangle2D.Float(0, 0, width - 1, height - 1, 12, 12));
            g2.setColor(new Color(255, 255, 255, 22));
            g2.fill(new Ellipse2D.Float(width - 28, -12, 42, 42));
            g2.setColor(Theme.GOLD);
            g2.setStroke(new BasicStroke(1.7f));
            g2.draw(new Ellipse2D.Float(width - 20, 5, 12, 12));
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 17));
            g2.drawString(code, 8, Math.max(30, height / 2 + 3));
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 6));
            g2.setColor(new Color(255, 255, 255, 220));
            g2.drawString(title, 8, height - 9);
            g2.dispose();
        }
    }

    private static final class RegistrationChart extends JPanel {
        private List<Integer> seminarCounts = List.of(0, 0, 0, 0, 0);
        private final List<SeminarStatus> statuses = List.of(SeminarStatus.DRAFT,
                SeminarStatus.PUBLISHED, SeminarStatus.ACTIVE, SeminarStatus.UPCOMING, SeminarStatus.COMPLETED);

        private RegistrationChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(500, 140));
        }

        private void setSeminars(List<Seminar> seminars) {
            EnumMap<SeminarStatus, Integer> counts = new EnumMap<>(SeminarStatus.class);
            for (SeminarStatus status : statuses) {
                counts.put(status, 0);
            }
            for (Seminar seminar : seminars) {
                SeminarStatus status = seminar.status();
                counts.put(status, counts.get(status) + 1);
            }
            seminarCounts = statuses.stream().map(counts::get).toList();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (getWidth() < 80 || getHeight() < 60) {
                return;
            }
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int left = 34;
            int right = getWidth() - 12;
            int top = 23;
            int bottom = getHeight() - 24;
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 9));
            int maximum = seminarCounts.stream().mapToInt(Integer::intValue).max().orElse(0);
            int scale = Math.max(1, maximum);
            List<Integer> gridValues = scale < 2 ? List.of(0, scale) : List.of(0, scale / 2, scale);
            for (int value : gridValues) {
                int y = bottom - (bottom - top) * value / scale;
                g2.setColor(new Color(225, 231, 236));
                g2.drawLine(left, y, right, y);
                g2.setColor(Theme.MUTED);
                g2.drawString(Integer.toString(value), 4, y + 3);
            }

            int slotWidth = (right - left) / statuses.size();
            int barWidth = Math.min(34, slotWidth / 2);
            for (int i = 0; i < statuses.size(); i++) {
                int x = left + i * slotWidth + slotWidth / 2;
                int barHeight = (bottom - top) * seminarCounts.get(i) / scale;
                g2.setColor(new Color(150, 203, 239));
                g2.fillRoundRect(x - barWidth / 2, bottom - barHeight, barWidth,
                        Math.max(0, barHeight), 7, 7);
                g2.setColor(Theme.MUTED);
                String label = switch (statuses.get(i)) {
                    case DRAFT -> "Draft";
                    case PUBLISHED -> "Publikasi";
                    case ACTIVE -> "Aktif";
                    case UPCOMING -> "Akan datang";
                    case COMPLETED -> "Selesai";
                };
                int labelWidth = g2.getFontMetrics().stringWidth(label);
                g2.drawString(label, x - labelWidth / 2, getHeight() - 5);
            }
            g2.dispose();
        }
    }

    private static final class DashboardIcon extends JPanel {
        private final String type;
        private final Color color;
        private final int size;

        private DashboardIcon(String type, Color color, int size) {
            this.type = type;
            this.color = color;
            this.size = size;
            setOpaque(false);
            setPreferredSize(new Dimension(size, size));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int center = size / 2;
            if ("calendar".equals(type)) {
                g2.drawRoundRect(5, 7, size - 10, size - 12, 5, 5);
                g2.drawLine(5, 13, size - 5, 13);
                g2.drawLine(11, 4, 11, 10);
                g2.drawLine(size - 11, 4, size - 11, 10);
                g2.fill(new Ellipse2D.Float(10, 17, 3, 3));
                g2.fill(new Ellipse2D.Float(17, 17, 3, 3));
            } else if ("users".equals(type)) {
                g2.fill(new Ellipse2D.Float(center - 4, 4, 8, 8));
                g2.fill(new Ellipse2D.Float(3, 8, 6, 6));
                g2.fill(new Ellipse2D.Float(size - 9, 8, 6, 6));
                g2.drawRoundRect(center - 8, 14, 16, 11, 7, 7);
                g2.drawArc(1, 16, 11, 9, 10, 155);
                g2.drawArc(size - 12, 16, 11, 9, 15, 155);
            } else if ("check".equals(type)) {
                g2.drawRoundRect(5, 4, size - 10, size - 8, 5, 5);
                g2.drawLine(10, center, center - 1, center + 5);
                g2.drawLine(center - 1, center + 5, size - 8, 10);
            } else if ("award".equals(type)) {
                g2.draw(new Ellipse2D.Float(5, 3, size - 10, size - 10));
                g2.drawLine(10, size - 8, 8, size - 2);
                g2.drawLine(size - 10, size - 8, size - 8, size - 2);
                g2.drawLine(8, size - 2, center, size - 6);
                g2.drawLine(size - 8, size - 2, center, size - 6);
                g2.drawLine(center, 7, center, 15);
                g2.drawLine(center - 4, 11, center + 4, 11);
            }
            g2.dispose();
        }
    }
}
