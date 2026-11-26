package id.ac.unhasy.seminar.ui.admin;

import id.ac.unhasy.seminar.data.CertificateRepository;
import id.ac.unhasy.seminar.data.ParticipantRepository;
import id.ac.unhasy.seminar.data.SeminarRepository;
import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.service.SeminarReportPdfService;
import id.ac.unhasy.seminar.service.SeminarReportService;
import id.ac.unhasy.seminar.service.ReportChartScale;
import id.ac.unhasy.seminar.service.SeminarReportService.AttendanceSegment;
import id.ac.unhasy.seminar.service.SeminarReportService.FacultyStats;
import id.ac.unhasy.seminar.service.SeminarReportService.ReportFilter;
import id.ac.unhasy.seminar.service.SeminarReportService.ReportSnapshot;
import id.ac.unhasy.seminar.service.SeminarReportService.SeminarRow;
import id.ac.unhasy.seminar.ui.common.SurfacePanel;
import id.ac.unhasy.seminar.ui.common.Theme;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.filechooser.FileSystemView;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.Month;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class SeminarReportPanel extends JPanel {
    private static final int PAGE_SIZE = 7;
    private static final Locale INDONESIAN = new Locale("id", "ID");
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy", INDONESIAN);
    private static final Color BLUE = new Color(65, 139, 223);
    private static final Color GREEN = new Color(76, 158, 118);
    private static final Color LIGHT_GOLD = new Color(232, 211, 154);
    private static final String PAGE_DESCRIPTION =
            "Rekapitulasi data pendaftaran, tingkat kehadiran peserta, dan penerbitan sertifikat seminar.";

    private final SeminarRepository seminarRepository;
    private final ParticipantRepository participantRepository;
    private final CertificateRepository certificateRepository;
    private final SeminarReportService reportService = new SeminarReportService();
    private final SeminarReportPdfService pdfService = new SeminarReportPdfService();
    private final JComboBox<SeminarOption> seminarFilter = new JComboBox<>();
    private final JComboBox<String> facultyFilter = new JComboBox<>();
    private final JComboBox<PeriodOption> monthFilter = new JComboBox<>();
    private final JComboBox<PeriodOption> yearFilter = new JComboBox<>();
    private final HintField searchField = new HintField("Cari nama seminar atau fakultas...");
    private final JButton applyFilterButton = new JButton("⌕  Terapkan Filter");
    private final JButton exportButton = new JButton("▣  Export PDF");
    private final JButton previousButton = new JButton("‹ Sebelumnya");
    private final JButton nextButton = new JButton("Berikutnya ›");
    private final JLabel pageLabel = new JLabel();
    private final JLabel rangeLabel = new JLabel();
    private final JLabel seminarCount = new JLabel("0");
    private final JLabel registrantCount = new JLabel("0");
    private final JLabel attendanceRate = new JLabel("0%");
    private final JLabel certificateCount = new JLabel("0");
    private final FacultyBarChart barChart = new FacultyBarChart();
    private final AttendanceDonutChart donutChart = new AttendanceDonutChart();
    private final ReportTableModel tableModel = new ReportTableModel();
    private final JTable table = new JTable(tableModel);
    private final JScrollPane tableScrollPane = new JScrollPane(table);

    private JPanel summaryCards;
    private SurfacePanel filterCard;
    private JPanel filterControls;
    private JPanel charts;
    private SurfacePanel barChartCard;
    private SurfacePanel donutChartCard;
    private JPanel header;
    private JPanel headerText;
    private JPanel headerActions;
    private JLabel headerDescription;
    private ReportContent contentView;
    private List<Seminar> seminars = List.of();
    private ReportFilter appliedFilter;
    private ReportSnapshot currentReport;
    private List<SeminarRow> filteredRows = List.of();
    private int currentPage;
    private boolean updatingFilters;
    private int lastResponsiveWidth = -1;

    public SeminarReportPanel(
            SeminarRepository seminarRepository,
            ParticipantRepository participantRepository,
            CertificateRepository certificateRepository) {
        this.seminarRepository = seminarRepository;
        this.participantRepository = participantRepository;
        this.certificateRepository = certificateRepository;
        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);
        add(createScrollableContent(), BorderLayout.CENTER);
        configureTable();
        configureListeners();
        refreshData();
    }

    public void refreshData() {
        String oldSeminarId = appliedFilter == null ? null : appliedFilter.seminarId();
        String oldFaculty = appliedFilter == null ? null : appliedFilter.faculty();
        Integer oldMonth = appliedFilter == null ? null : appliedFilter.month();
        Integer oldYear = appliedFilter == null ? null : appliedFilter.year();
        seminars = seminarRepository.findAll().stream()
                .sorted(Comparator.comparing(Seminar::date).reversed().thenComparing(Seminar::title))
                .toList();
        updateFilterOptions(oldSeminarId, oldFaculty, oldMonth, oldYear);
        applySelectedFilters();
    }

    private JScrollPane createScrollableContent() {
        ReportContent content = new ReportContent();
        contentView = content;
        content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(20, 28, 22, 28));
        content.add(createHeader());
        content.add(javax.swing.Box.createVerticalStrut(12));
        content.add(createSummaryCards());
        content.add(javax.swing.Box.createVerticalStrut(12));
        content.add(createFilters());
        content.add(javax.swing.Box.createVerticalStrut(12));
        content.add(createCharts());
        content.add(javax.swing.Box.createVerticalStrut(12));
        content.add(createReportTable());
        content.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                updateResponsiveLayout(content.getWidth());
            }
        });

        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        scrollPane.getViewport().setBackground(Theme.BACKGROUND);
        return scrollPane;
    }

    private JPanel createHeader() {
        header = new JPanel(new BorderLayout(16, 8));
        header.setOpaque(false);
        headerText = new JPanel();
        headerText.setOpaque(false);
        headerText.setMinimumSize(new Dimension(0, 0));
        headerText.setLayout(new javax.swing.BoxLayout(headerText, javax.swing.BoxLayout.Y_AXIS));
        JLabel breadcrumb = new JLabel(
                "Sistem Pengelolaan Seminar   /   Admin   /   Laporan Seminar & Kehadiran");
        breadcrumb.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        breadcrumb.setForeground(Theme.MUTED);
        JLabel title = new JLabel("Laporan Seminar & Kehadiran");
        title.setFont(Theme.TITLE);
        title.setForeground(Theme.NAVY);
        headerDescription = new JLabel(PAGE_DESCRIPTION);
        headerDescription.setFont(Theme.BODY);
        headerDescription.setForeground(Theme.TEXT);
        headerText.add(breadcrumb);
        headerText.add(javax.swing.Box.createVerticalStrut(5));
        headerText.add(title);
        headerText.add(javax.swing.Box.createVerticalStrut(3));
        headerText.add(headerDescription);
        stylePrimaryButton(exportButton);
        exportButton.addActionListener(event -> exportReport(currentReport, "Laporan-Seminar"));
        headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        headerActions.setOpaque(false);
        headerActions.add(exportButton);
        header.add(headerText, BorderLayout.CENTER);
        header.add(headerActions, BorderLayout.EAST);
        header.setPreferredSize(new Dimension(900, 78));
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 78));
        return header;
    }

    private JPanel createSummaryCards() {
        summaryCards = new JPanel(new GridLayout(1, 4, 12, 0));
        summaryCards.setOpaque(false);
        summaryCards.setPreferredSize(new Dimension(900, 88));
        summaryCards.setMinimumSize(new Dimension(0, 88));
        summaryCards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 184));
        summaryCards.add(createMetricCard("▦", "Total Seminar", seminarCount, Theme.PALE_BLUE, Theme.NAVY));
        summaryCards.add(createMetricCard("♙", "Total Pendaftar", registrantCount, Theme.PALE_BLUE, Theme.NAVY));
        summaryCards.add(createMetricCard("◷", "Rata-rata Kehadiran", attendanceRate,
                new Color(228, 243, 232), GREEN));
        summaryCards.add(createMetricCard("♧", "Sertifikat Terbit", certificateCount,
                new Color(251, 239, 218), new Color(172, 112, 31)));
        return summaryCards;
    }

    private JPanel createMetricCard(
            String iconText, String caption, JLabel value, Color iconBackground, Color accent) {
        SurfacePanel card = new SurfacePanel(new BorderLayout(12, 0), Color.WHITE, 12);
        card.setBorder(BorderFactory.createEmptyBorder(10, 13, 10, 10));
        JLabel icon = new JLabel(iconText, SwingConstants.CENTER);
        icon.setOpaque(true);
        icon.setBackground(iconBackground);
        icon.setForeground(accent);
        icon.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 22));
        icon.setPreferredSize(new Dimension(46, 46));
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new javax.swing.BoxLayout(text, javax.swing.BoxLayout.Y_AXIS));
        value.setFont(new Font("Segoe UI", Font.BOLD, 24));
        value.setForeground(Theme.NAVY);
        JLabel label = new JLabel(caption);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        label.setForeground(Theme.TEXT);
        JLabel detail = new JLabel(caption.equals("Total Seminar") ? "Seminar terfilter"
                : caption.equals("Total Pendaftar") ? "Pendaftar aktif"
                : caption.equals("Rata-rata Kehadiran") ? "Kehadiran tercatat"
                : "Sertifikat diterbitkan");
        detail.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        detail.setForeground(Theme.MUTED);
        text.add(value);
        text.add(label);
        text.add(detail);
        card.add(icon, BorderLayout.WEST);
        card.add(text, BorderLayout.CENTER);
        return card;
    }

    private JPanel createFilters() {
        filterCard = new SurfacePanel(new BorderLayout(), Color.WHITE, 12);
        filterCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(3, 0, 0, 0, Theme.GOLD),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        styleCombo(seminarFilter, 190);
        styleCombo(facultyFilter, 170);
        styleCombo(monthFilter, 135);
        styleCombo(yearFilter, 110);
        stylePrimaryButton(applyFilterButton);
        filterControls = new JPanel(new GridBagLayout());
        filterControls.setOpaque(false);
        filterCard.add(filterControls, BorderLayout.CENTER);
        filterCard.setPreferredSize(new Dimension(900, 68));
        filterCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
        configureFilterControls(false);
        return filterCard;
    }

    private JPanel createCharts() {
        charts = new JPanel(new GridBagLayout());
        charts.setOpaque(false);
        barChartCard = createChartCard("Grafik Pendaftaran vs Kehadiran per Fakultas", barChart);
        donutChartCard = createChartCard("Status Kehadiran & Sertifikat", donutChart);
        barChartCard.setMinimumSize(new Dimension(0, 190));
        donutChartCard.setMinimumSize(new Dimension(0, 190));
        charts.add(barChartCard);
        charts.add(donutChartCard);
        configureChartLayout(false);
        charts.setPreferredSize(new Dimension(900, 204));
        charts.setMinimumSize(new Dimension(0, 204));
        charts.setMaximumSize(new Dimension(Integer.MAX_VALUE, 410));
        return charts;
    }

    void updateResponsiveLayout(int contentWidth) {
        int availableWidth = Math.max(0, contentWidth - 56);
        if (availableWidth == lastResponsiveWidth) {
            return;
        }
        lastResponsiveWidth = availableWidth;
        boolean compact = availableWidth < 900;

        if (header != null) {
            header.removeAll();
            header.setLayout(compact ? new BorderLayout(0, 6) : new BorderLayout(16, 8));
            header.add(headerText, BorderLayout.CENTER);
            header.add(headerActions, compact ? BorderLayout.SOUTH : BorderLayout.EAST);
            int descriptionWidth = Math.max(260, availableWidth - (compact ? 8 : 160));
            headerDescription.setText("<html><body style='width:" + descriptionWidth
                    + "px'>" + PAGE_DESCRIPTION + "</body></html>");
            header.setPreferredSize(new Dimension(900, compact ? 100 : 78));
            header.setMaximumSize(new Dimension(Integer.MAX_VALUE, compact ? 100 : 78));
        }
        if (summaryCards != null) {
            summaryCards.setLayout(new GridLayout(compact ? 2 : 1, compact ? 2 : 4, 12, 10));
            summaryCards.setPreferredSize(new Dimension(900, compact ? 184 : 88));
            summaryCards.setMaximumSize(new Dimension(Integer.MAX_VALUE, compact ? 184 : 88));
        }
        if (filterControls != null) {
            configureFilterControls(compact);
            int height = compact ? 116 : 68;
            filterCard.setPreferredSize(new Dimension(900, height));
            filterCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        }
        if (charts != null) {
            configureChartLayout(compact);
            int height = compact ? 410 : 204;
            charts.setPreferredSize(new Dimension(900, height));
            charts.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        }
        updateTableColumnWidths(compact);
        if (contentView != null) {
            contentView.revalidate();
            contentView.repaint();
        }
    }

    private void configureFilterControls(boolean compact) {
        filterControls.removeAll();
        if (compact) {
            addFilterControl(seminarFilter, 0, 0, 1);
            addFilterControl(facultyFilter, 1, 0, 1);
            addFilterControl(monthFilter, 0, 1, 1);
            addFilterControl(yearFilter, 1, 1, 0.8);
            addFilterControl(applyFilterButton, 2, 1, 0);
        } else {
            addFilterControl(seminarFilter, 0, 0, 1.15);
            addFilterControl(facultyFilter, 1, 0, 1);
            addFilterControl(monthFilter, 2, 0, 0.75);
            addFilterControl(yearFilter, 3, 0, 0.65);
            addFilterControl(applyFilterButton, 4, 0, 0);
        }
        filterControls.revalidate();
        filterControls.repaint();
    }

    private void addFilterControl(Component component, int x, int y, double weight) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = x;
        constraints.gridy = y;
        constraints.weightx = weight;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(3, 4, 3, 4);
        filterControls.add(component, constraints);
    }

    private void configureChartLayout(boolean compact) {
        charts.removeAll();
        if (compact) {
            charts.setLayout(new GridLayout(2, 1, 0, 10));
            charts.add(barChartCard);
            charts.add(donutChartCard);
        } else {
            charts.setLayout(new GridBagLayout());
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.gridy = 0;
            constraints.fill = GridBagConstraints.BOTH;
            constraints.weighty = 1;
            constraints.gridx = 0;
            constraints.weightx = 1.7;
            constraints.insets = new Insets(0, 0, 0, 10);
            charts.add(barChartCard, constraints);
            constraints.gridx = 1;
            constraints.weightx = 1;
            constraints.insets = new Insets(0, 0, 0, 0);
            charts.add(donutChartCard, constraints);
        }
        charts.revalidate();
        charts.repaint();
    }

    private void updateTableColumnWidths(boolean compact) {
        int[] widths = compact
                ? new int[]{40, 210, 82, 66, 54, 84, 82, 80}
                : new int[]{42, 270, 100, 75, 65, 105, 110, 94};
        for (int column = 0; column < widths.length; column++) {
            table.getColumnModel().getColumn(column).setPreferredWidth(widths[column]);
        }
        table.setAutoResizeMode(compact ? JTable.AUTO_RESIZE_ALL_COLUMNS : JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
    }

    private SurfacePanel createChartCard(String title, JPanel chart) {
        SurfacePanel card = new SurfacePanel(new BorderLayout(0, 7), Color.WHITE, 12);
        card.setBorder(BorderFactory.createEmptyBorder(11, 12, 10, 12));
        JLabel heading = new JLabel(title);
        heading.setFont(Theme.BODY_BOLD);
        heading.setForeground(Theme.TEXT);
        card.add(heading, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private JPanel createReportTable() {
        SurfacePanel section = new SurfacePanel(new BorderLayout(0, 10), Color.WHITE, 12);
        section.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(3, 0, 0, 0, Theme.GOLD),
                BorderFactory.createEmptyBorder(13, 13, 11, 13)));
        section.setPreferredSize(new Dimension(900, 430));
        section.setMinimumSize(new Dimension(0, 370));
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, 700));

        JPanel heading = new JPanel(new BorderLayout(12, 8));
        heading.setOpaque(false);
        JLabel title = new JLabel("Tabel Ringkasan Laporan Seminar");
        title.setFont(Theme.SUBTITLE);
        title.setForeground(Theme.NAVY);
        heading.add(title, BorderLayout.WEST);
        JPanel searchBox = new JPanel(new BorderLayout(8, 0));
        searchBox.setBackground(Color.WHITE);
        searchBox.setPreferredSize(new Dimension(280, 36));
        searchBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(0, 10, 0, 10)));
        JLabel searchIcon = new JLabel(new SearchIcon());
        searchField.setFont(Theme.BODY);
        searchField.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        searchBox.add(searchIcon, BorderLayout.WEST);
        searchBox.add(searchField, BorderLayout.CENTER);
        heading.add(searchBox, BorderLayout.EAST);

        tableScrollPane.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        tableScrollPane.getViewport().setBackground(Color.WHITE);
        tableScrollPane.setPreferredSize(new Dimension(0, 300));
        tableScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);

        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        rangeLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        rangeLabel.setForeground(Theme.MUTED);
        JPanel pagination = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pagination.setOpaque(false);
        styleSecondaryButton(previousButton);
        styleSecondaryButton(nextButton);
        pageLabel.setOpaque(true);
        pageLabel.setBackground(Theme.PALE_BLUE);
        pageLabel.setForeground(Theme.NAVY);
        pageLabel.setFont(Theme.BODY_BOLD);
        pageLabel.setBorder(BorderFactory.createEmptyBorder(5, 9, 5, 9));
        pagination.add(previousButton);
        pagination.add(pageLabel);
        pagination.add(nextButton);
        footer.add(rangeLabel, BorderLayout.WEST);
        footer.add(pagination, BorderLayout.EAST);

        section.add(heading, BorderLayout.NORTH);
        section.add(tableScrollPane, BorderLayout.CENTER);
        section.add(footer, BorderLayout.SOUTH);
        return section;
    }

    private <T> JComboBox<T> styleCombo(JComboBox<T> combo, int width) {
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        combo.setBackground(Color.WHITE);
        combo.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        combo.setPreferredSize(new Dimension(width, 38));
        return combo;
    }

    private void stylePrimaryButton(JButton button) {
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setForeground(Color.WHITE);
        button.setBackground(Theme.NAVY);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(9, 13, 9, 13));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private void styleSecondaryButton(JButton button) {
        button.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        button.setForeground(Theme.NAVY);
        button.setBackground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(6, 9, 6, 9)));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private void configureListeners() {
        applyFilterButton.addActionListener(event -> applySelectedFilters());
        exportButton.setToolTipText("Ekspor laporan PDF sesuai filter yang diterapkan");
        previousButton.addActionListener(event -> {
            if (currentPage > 0) {
                currentPage--;
                updateTablePage();
            }
        });
        nextButton.addActionListener(event -> {
            if ((currentPage + 1) * PAGE_SIZE < filteredRows.size()) {
                currentPage++;
                updateTablePage();
            }
        });
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                updateTableRows();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                updateTableRows();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                updateTableRows();
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (!SwingUtilities.isLeftMouseButton(event) || event.getClickCount() != 1) {
                    return;
                }
                int viewRow = table.rowAtPoint(event.getPoint());
                int viewColumn = table.columnAtPoint(event.getPoint());
                if (viewRow < 0 || viewColumn != 7) {
                    return;
                }
                int modelRow = table.convertRowIndexToModel(viewRow);
                int rowIndex = currentPage * PAGE_SIZE + modelRow;
                if (rowIndex < 0 || rowIndex >= filteredRows.size()) {
                    return;
                }
                Rectangle cell = table.getCellRect(viewRow, viewColumn, true);
                boolean download = event.getX() - cell.x >= cell.width / 2;
                handleRowAction(filteredRows.get(rowIndex), download);
            }
        });
        table.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                table.setCursor(Cursor.getPredefinedCursor(
                        table.columnAtPoint(event.getPoint()) == 7 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        });
    }

    private void configureTable() {
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setForeground(Theme.TEXT);
        table.setRowHeight(54);
        table.setShowGrid(true);
        table.setShowVerticalLines(true);
        table.setShowHorizontalLines(true);
        table.setGridColor(Theme.BORDER);
        table.setIntercellSpacing(new Dimension(1, 1));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        table.getTableHeader().setFont(Theme.BODY_BOLD);
        table.getTableHeader().setForeground(Theme.NAVY);
        table.getTableHeader().setBackground(new Color(235, 242, 248));
        table.getTableHeader().setPreferredSize(new Dimension(0, 40));
        table.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer();
        headerRenderer.setOpaque(true);
        headerRenderer.setFont(Theme.BODY_BOLD);
        headerRenderer.setForeground(Theme.NAVY);
        headerRenderer.setBackground(new Color(235, 242, 248));
        headerRenderer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 1, Theme.BORDER),
                BorderFactory.createEmptyBorder(0, 8, 0, 6)));
        table.getTableHeader().setDefaultRenderer(headerRenderer);
        table.getColumnModel().getColumn(0).setPreferredWidth(42);
        table.getColumnModel().getColumn(1).setPreferredWidth(270);
        table.getColumnModel().getColumn(2).setPreferredWidth(100);
        table.getColumnModel().getColumn(3).setPreferredWidth(75);
        table.getColumnModel().getColumn(4).setPreferredWidth(65);
        table.getColumnModel().getColumn(5).setPreferredWidth(105);
        table.getColumnModel().getColumn(6).setPreferredWidth(110);
        table.getColumnModel().getColumn(7).setPreferredWidth(94);
        table.getColumnModel().getColumn(0).setCellRenderer(new CenterRenderer());
        table.getColumnModel().getColumn(1).setCellRenderer(new SeminarNameRenderer());
        for (int column = 2; column <= 6; column++) {
            table.getColumnModel().getColumn(column).setCellRenderer(new CenterRenderer());
        }
        table.getColumnModel().getColumn(7).setCellRenderer(new ActionRenderer());
    }

    private void updateFilterOptions(String oldSeminarId, String oldFaculty, Integer month, Integer year) {
        updatingFilters = true;
        DefaultComboBoxModel<SeminarOption> seminarOptions = new DefaultComboBoxModel<>();
        seminarOptions.addElement(new SeminarOption(null, "Semua Seminar"));
        seminars.forEach(seminar -> seminarOptions.addElement(new SeminarOption(seminar.id(), seminar.title())));
        seminarFilter.setModel(seminarOptions);
        selectSeminar(oldSeminarId);

        DefaultComboBoxModel<String> facultyOptions = new DefaultComboBoxModel<>();
        facultyOptions.addElement("Semua Fakultas");
        seminars.stream().map(Seminar::faculty).distinct().sorted(String.CASE_INSENSITIVE_ORDER)
                .forEach(facultyOptions::addElement);
        facultyFilter.setModel(facultyOptions);
        if (oldFaculty != null && facultyOptions.getIndexOf(oldFaculty) >= 0) {
            facultyFilter.setSelectedItem(oldFaculty);
        }

        DefaultComboBoxModel<PeriodOption> months = new DefaultComboBoxModel<>();
        months.addElement(new PeriodOption(null, "Semua Bulan"));
        for (int value = 1; value <= 12; value++) {
            months.addElement(new PeriodOption(value,
                    Month.of(value).getDisplayName(java.time.format.TextStyle.SHORT, INDONESIAN)));
        }
        monthFilter.setModel(months);
        selectPeriod(monthFilter, month);

        DefaultComboBoxModel<PeriodOption> years = new DefaultComboBoxModel<>();
        years.addElement(new PeriodOption(null, "Semua Tahun"));
        List<Integer> yearValues = new ArrayList<>(seminars.stream()
                .map(seminar -> seminar.date().getYear())
                .distinct()
                .toList());
        if (!yearValues.contains(Year.now().getValue())) {
            yearValues.add(Year.now().getValue());
        }
        yearValues.sort(Comparator.reverseOrder());
        yearValues.forEach(value -> years.addElement(new PeriodOption(value, Integer.toString(value))));
        yearFilter.setModel(years);
        selectPeriod(yearFilter, year);
        updatingFilters = false;
    }

    private void selectSeminar(String seminarId) {
        for (int index = 0; index < seminarFilter.getItemCount(); index++) {
            SeminarOption option = seminarFilter.getItemAt(index);
            if (java.util.Objects.equals(option.id(), seminarId)) {
                seminarFilter.setSelectedIndex(index);
                return;
            }
        }
        seminarFilter.setSelectedIndex(0);
    }

    private void selectPeriod(JComboBox<PeriodOption> combo, Integer value) {
        for (int index = 0; index < combo.getItemCount(); index++) {
            if (java.util.Objects.equals(combo.getItemAt(index).value(), value)) {
                combo.setSelectedIndex(index);
                return;
            }
        }
        combo.setSelectedIndex(0);
    }

    private void applySelectedFilters() {
        if (updatingFilters) {
            return;
        }
        SeminarOption seminar = (SeminarOption) seminarFilter.getSelectedItem();
        PeriodOption month = (PeriodOption) monthFilter.getSelectedItem();
        PeriodOption year = (PeriodOption) yearFilter.getSelectedItem();
        String faculty = (String) facultyFilter.getSelectedItem();
        appliedFilter = new ReportFilter(
                seminar == null ? null : seminar.id(),
                "Semua Fakultas".equals(faculty) ? null : faculty,
                month == null ? null : (Integer) month.value(),
                year == null ? null : (Integer) year.value());
        currentReport = reportService.createReport(
                seminars,
                participantRepository.findAllRegistrations(),
                participantRepository.findAllParticipants(),
                certificateRepository.findAll(),
                appliedFilter);
        updateSummary(currentReport);
        barChart.setFacultyStats(currentReport.facultyStats());
        donutChart.setSegments(currentReport.attendanceSegments());
        currentPage = 0;
        updateTableRows();
    }

    private void updateSummary(ReportSnapshot report) {
        seminarCount.setText(NumberFormat.getIntegerInstance(INDONESIAN).format(report.rows().size()));
        registrantCount.setText(NumberFormat.getIntegerInstance(INDONESIAN).format(report.totalRegistrants()));
        attendanceRate.setText(String.format(INDONESIAN, "%.1f%%", report.averageAttendanceRate()));
        certificateCount.setText(NumberFormat.getIntegerInstance(INDONESIAN)
                .format(report.certificatesIssued()));
    }

    private void updateTableRows() {
        if (currentReport == null) {
            return;
        }
        String query = searchField.getText().trim().toLowerCase(INDONESIAN);
        filteredRows = currentReport.rows().stream()
                .filter(row -> query.isEmpty()
                        || row.seminar().title().toLowerCase(INDONESIAN).contains(query)
                        || row.seminar().faculty().toLowerCase(INDONESIAN).contains(query))
                .toList();
        currentPage = Math.min(currentPage, Math.max(0, (filteredRows.size() - 1) / PAGE_SIZE));
        updateTablePage();
    }

    private void updateTablePage() {
        int start = currentPage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, filteredRows.size());
        tableModel.setRows(filteredRows.subList(start, end), start);
        int totalPages = Math.max(1, (filteredRows.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        pageLabel.setText((currentPage + 1) + " / " + totalPages);
        rangeLabel.setText(filteredRows.isEmpty()
                ? "Tidak ada seminar sesuai filter"
                : "Menampilkan " + (start + 1) + "–" + end + " dari " + filteredRows.size() + " seminar");
        previousButton.setEnabled(currentPage > 0);
        nextButton.setEnabled(end < filteredRows.size());
    }

    private void handleRowAction(SeminarRow row, boolean download) {
        if (download) {
            ReportFilter rowFilter = new ReportFilter(
                    row.seminar().id(), appliedFilter.faculty(), appliedFilter.month(), appliedFilter.year());
            ReportSnapshot rowReport = reportService.createReport(
                    seminars,
                    participantRepository.findAllRegistrations(),
                    participantRepository.findAllParticipants(),
                    certificateRepository.findAll(),
                    rowFilter);
            exportReport(rowReport, safeFileName(row.seminar().title()));
        } else {
            showPreview(row);
        }
    }

    private void showPreview(SeminarRow row) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Preview Laporan Seminar", java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout(0, 14));
        JPanel content = new JPanel();
        content.setBackground(Color.WHITE);
        content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(4, 0, 0, 0, Theme.GOLD),
                BorderFactory.createEmptyBorder(18, 22, 16, 22)));
        JLabel title = new JLabel(row.seminar().title());
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(Theme.NAVY);
        JLabel faculty = new JLabel(row.seminar().faculty() + "  •  "
                + row.seminar().date().format(DATE_FORMAT));
        faculty.setFont(Theme.BODY);
        faculty.setForeground(Theme.MUTED);
        content.add(title);
        content.add(javax.swing.Box.createVerticalStrut(6));
        content.add(faculty);
        content.add(javax.swing.Box.createVerticalStrut(16));
        content.add(previewMetric("Pendaftar", row.registrants()));
        content.add(previewMetric("Hadir", row.attended()));
        content.add(previewMetric("Tingkat Hadir", formatRate(row.attendanceRate())));
        content.add(previewMetric("Sertifikat Terbit", row.certificatesIssued()));
        JButton close = new JButton("Tutup");
        stylePrimaryButton(close);
        close.addActionListener(event -> dialog.dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 18));
        footer.add(close);
        dialog.add(content, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.setSize(520, 360);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JLabel previewMetric(String label, Object value) {
        JLabel metric = new JLabel(label + ":  " + value);
        metric.setFont(Theme.BODY_BOLD);
        metric.setForeground(Theme.TEXT);
        metric.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(9, 0, 9, 0)));
        return metric;
    }

    private void exportReport(ReportSnapshot report, String suggestedName) {
        if (report == null) {
            JOptionPane.showMessageDialog(this, "Data laporan belum tersedia.",
                    "Export PDF", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JFileChooser chooser = new JFileChooser(initialExportDirectory().toFile());
        chooser.setDialogTitle("Simpan Laporan Seminar");
        chooser.setFileFilter(new FileNameExtensionFilter("Dokumen PDF (*.pdf)", "pdf"));
        chooser.setSelectedFile(new java.io.File(suggestedName + ".pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path destination = chooser.getSelectedFile().toPath();
        if (!destination.getFileName().toString().toLowerCase(INDONESIAN).endsWith(".pdf")) {
            destination = destination.resolveSibling(destination.getFileName() + ".pdf");
        }
        if (Files.exists(destination)) {
            int overwrite = JOptionPane.showConfirmDialog(this,
                    "File sudah ada. Apakah ingin menggantinya?", "Konfirmasi Simpan",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (overwrite != JOptionPane.YES_OPTION) {
                return;
            }
        }
        try {
            pdfService.writePdf(report, destination);
            JOptionPane.showMessageDialog(this, "Laporan PDF berhasil disimpan:\n" + destination,
                    "Export PDF", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException | IllegalArgumentException | IllegalStateException exception) {
            JOptionPane.showMessageDialog(this, "Gagal membuat laporan PDF: " + exception.getMessage(),
                    "Export PDF", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Path initialExportDirectory() {
        Path home = Path.of(System.getProperty("user.home", ".")).toAbsolutePath().normalize();
        for (String folder : List.of("Downloads", "Documents", "Desktop")) {
            Path candidate = home.resolve(folder);
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
        }
        java.io.File defaultDirectory = FileSystemView.getFileSystemView().getDefaultDirectory();
        return defaultDirectory != null && defaultDirectory.isDirectory()
                ? defaultDirectory.toPath() : home;
    }

    private String safeFileName(String title) {
        String normalized = title.replaceAll("[\\\\/:*?\"<>|]", "-").trim();
        return normalized.isBlank() ? "Laporan-Seminar" : "Laporan-" + normalized;
    }

    private String formatRate(double rate) {
        return String.format(INDONESIAN, "%.1f%%", rate);
    }

    private record SeminarOption(String id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private record PeriodOption(Integer value, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private static final class ReportTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {
                "No.", "Nama Seminar & Fakultas", "Tanggal", "Pendaftar",
                "Hadir", "Tingkat Hadir", "Sertifikat Terbit", "Aksi"
        };
        private List<SeminarRow> rows = List.of();
        private int firstRow;

        private void setRows(List<SeminarRow> rows, int firstRow) {
            this.rows = List.copyOf(rows);
            this.firstRow = firstRow;
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            SeminarRow row = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> firstRow + rowIndex + 1;
                case 1 -> row;
                case 2 -> row.seminar().date().format(DATE_FORMAT);
                case 3 -> row.registrants();
                case 4 -> row.attended();
                case 5 -> String.format(INDONESIAN, "%.1f%%", row.attendanceRate());
                case 6 -> row.certificatesIssued();
                case 7 -> row;
                default -> throw new IndexOutOfBoundsException("Kolom laporan tidak dikenal: " + columnIndex);
            };
        }
    }

    private static final class CenterRenderer extends DefaultTableCellRenderer {
        private CenterRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
            setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 5));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(source, value, selected, focused, row, column);
            setForeground(selected ? Theme.NAVY : Theme.TEXT);
            setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            return this;
        }
    }

    private static final class SeminarNameRenderer extends JPanel implements TableCellRenderer {
        private final JLabel title = new JLabel();
        private final JLabel faculty = new JLabel();

        private SeminarNameRenderer() {
            setOpaque(true);
            setLayout(new javax.swing.BoxLayout(this, javax.swing.BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(6, 9, 5, 6));
            title.setFont(new Font("Segoe UI", Font.BOLD, 12));
            title.setForeground(Theme.NAVY);
            faculty.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            faculty.setForeground(Theme.MUTED);
            add(title);
            add(faculty);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focused, int row, int column) {
            SeminarRow reportRow = (SeminarRow) value;
            title.setText("<html><div style='width:250px'>" + escapeHtml(reportRow.seminar().title()) + "</div></html>");
            faculty.setText(reportRow.seminar().faculty());
            setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            return this;
        }

        private static String escapeHtml(String value) {
            return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }
    }

    private static final class ActionRenderer extends JPanel implements TableCellRenderer {
        private final JLabel preview = new JLabel("◉", SwingConstants.CENTER);
        private final JLabel download = new JLabel("⇩", SwingConstants.CENTER);

        private ActionRenderer() {
            setOpaque(true);
            setLayout(new GridLayout(1, 2, 6, 0));
            setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            styleIcon(preview, "Preview laporan");
            styleIcon(download, "Unduh laporan PDF");
            add(preview);
            add(download);
        }

        private void styleIcon(JLabel label, String tooltip) {
            label.setFont(new Font("Segoe UI Symbol", Font.BOLD, 16));
            label.setForeground(Theme.NAVY);
            label.setOpaque(true);
            label.setBackground(new Color(247, 250, 252));
            label.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
            label.setToolTipText(tooltip);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focused, int row, int column) {
            setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            return this;
        }
    }

    private static final class FacultyBarChart extends JPanel {
        private List<FacultyStats> stats = List.of();

        private FacultyBarChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(540, 155));
        }

        private void setFacultyStats(List<FacultyStats> stats) {
            this.stats = List.copyOf(stats);
            StringBuilder details = new StringBuilder("<html>");
            for (FacultyStats value : stats) {
                details.append(escapeHtml(value.faculty()))
                        .append(": ")
                        .append(value.registrants())
                        .append(" pendaftar, ")
                        .append(value.attended())
                        .append(" hadir<br>");
            }
            setToolTipText(stats.isEmpty() ? "Belum ada data fakultas." : details.append("</html>").toString());
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int right = getWidth() - 12;
            int top = 31;
            int bottom = getHeight() - 44;
            int plotHeight = Math.max(1, bottom - top);
            if (stats.isEmpty()) {
                g2.setColor(Theme.MUTED);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                g2.drawString("Tidak ada data pada filter ini.", 52, top + plotHeight / 2);
                g2.dispose();
                return;
            }
            int dataMaximum = stats.stream().mapToInt(FacultyStats::registrants).max().orElse(0);
            if (dataMaximum == 0) {
                g2.setColor(Theme.MUTED);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                g2.drawString("Belum ada pendaftar.", 52, top + plotHeight / 2);
                g2.dispose();
                return;
            }
            ReportChartScale scale = ReportChartScale.forMaximum(dataMaximum);
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 9));
            FontMetrics metrics = g2.getFontMetrics();
            int left = Math.max(42,
                    metrics.stringWidth(NumberFormat.getIntegerInstance(INDONESIAN).format(scale.maximum())) + 10);
            for (int tick = 0; tick < scale.tickCount(); tick++) {
                int tickValue = tick * scale.step();
                int y = bottom - plotHeight * tickValue / scale.maximum();
                g2.setColor(new Color(226, 232, 237));
                g2.drawLine(left, y, right, y);
                g2.setColor(Theme.MUTED);
                g2.drawString(NumberFormat.getIntegerInstance(INDONESIAN).format(tickValue),
                        2, y + 4);
            }
            int groupWidth = Math.max(1, (right - left) / stats.size());
            int barWidth = Math.max(7, Math.min(20, groupWidth / 4));
            for (int index = 0; index < stats.size(); index++) {
                FacultyStats value = stats.get(index);
                int center = left + groupWidth * index + groupWidth / 2;
                int firstHeight = plotHeight * value.registrants() / scale.maximum();
                int secondHeight = plotHeight * value.attended() / scale.maximum();
                g2.setColor(BLUE);
                g2.fillRoundRect(center - barWidth - 2, bottom - firstHeight, barWidth, firstHeight, 5, 5);
                g2.setColor(Theme.NAVY);
                g2.fillRoundRect(center + 2, bottom - secondHeight, barWidth, secondHeight, 5, 5);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 8));
                g2.setColor(Theme.TEXT);
                drawCentered(g2, Integer.toString(value.registrants()),
                        center - barWidth / 2 - 1, bottom - firstHeight - 3);
                drawCentered(g2, Integer.toString(value.attended()),
                        center + 2 + barWidth / 2, bottom - secondHeight - 3);

                g2.setFont(new Font("Segoe UI", Font.PLAIN, 8));
                g2.setColor(Theme.MUTED);
                FontMetrics labelMetrics = g2.getFontMetrics();
                List<String> labelLines = wrapLabel(
                        value.faculty(), labelMetrics, Math.max(34, groupWidth - 4));
                int baseline = bottom + 12;
                for (String line : labelLines) {
                    int labelWidth = labelMetrics.stringWidth(line);
                    g2.drawString(line, center - labelWidth / 2, baseline);
                    baseline += labelMetrics.getHeight() - 1;
                }
            }
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 9));
            g2.setColor(BLUE);
            g2.fillRoundRect(Math.max(left + 8, right - 128), 5, 9, 9, 3, 3);
            g2.setColor(Theme.TEXT);
            g2.drawString("Pendaftar", Math.max(left + 21, right - 115), 14);
            g2.setColor(Theme.NAVY);
            g2.fillRoundRect(Math.max(left + 82, right - 62), 5, 9, 9, 3, 3);
            g2.setColor(Theme.TEXT);
            g2.drawString("Hadir", Math.max(left + 95, right - 49), 14);
            g2.dispose();
        }

        private void drawCentered(Graphics2D graphics, String text, int centerX, int baseline) {
            FontMetrics metrics = graphics.getFontMetrics();
            graphics.drawString(text, centerX - metrics.stringWidth(text) / 2, baseline);
        }

        private List<String> wrapLabel(String value, FontMetrics metrics, int maxWidth) {
            List<String> lines = new ArrayList<>();
            StringBuilder line = new StringBuilder();
            for (String word : value.split("\\s+")) {
                String candidate = line.isEmpty() ? word : line + " " + word;
                if (!line.isEmpty() && metrics.stringWidth(candidate) > maxWidth) {
                    lines.add(line.toString());
                    line.setLength(0);
                    line.append(word);
                } else {
                    line.setLength(0);
                    line.append(candidate);
                }
            }
            if (!line.isEmpty()) {
                lines.add(line.toString());
            }
            return lines;
        }

        private String escapeHtml(String value) {
            return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }
    }

    private static final class AttendanceDonutChart extends JPanel {
        private List<AttendanceSegment> segments = List.of();
        private final Color[] colors = {Theme.NAVY, BLUE, LIGHT_GOLD, new Color(180, 190, 199)};

        private AttendanceDonutChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(320, 155));
        }

        private void setSegments(List<AttendanceSegment> segments) {
            this.segments = List.copyOf(segments);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int total = segments.stream().mapToInt(AttendanceSegment::count).sum();
            int diameter = Math.min(112, Math.max(68, getHeight() - 22));
            int x = 8;
            int y = (getHeight() - diameter) / 2;
            if (total == 0) {
                g2.setColor(new Color(229, 236, 241));
                g2.fillOval(x, y, diameter, diameter);
            } else {
                double start = 90;
                for (int index = 0; index < segments.size(); index++) {
                    AttendanceSegment segment = segments.get(index);
                    double extent = segment.count() * 360d / total;
                    if (extent > 0) {
                        g2.setColor(colors[index]);
                        g2.fill(new java.awt.geom.Arc2D.Double(
                                x, y, diameter, diameter, start, -extent, java.awt.geom.Arc2D.PIE));
                    }
                    start -= extent;
                }
            }
            int hole = (int) (diameter * 0.62);
            g2.setColor(Color.WHITE);
            g2.fillOval(x + (diameter - hole) / 2, y + (diameter - hole) / 2, hole, hole);
            g2.setColor(Theme.NAVY);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 15));
            String totalLabel = NumberFormat.getIntegerInstance(INDONESIAN).format(total);
            FontMetrics metrics = g2.getFontMetrics();
            g2.drawString(totalLabel, x + (diameter - metrics.stringWidth(totalLabel)) / 2,
                    y + diameter / 2 + 2);
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 9));
            g2.setColor(Theme.MUTED);
            g2.drawString("Total", x + (diameter - g2.getFontMetrics().stringWidth("Total")) / 2,
                    y + diameter / 2 + 15);

            int legendX = x + diameter + 16;
            int legendY = Math.max(22, (getHeight() - segments.size() * 27) / 2);
            for (int index = 0; index < segments.size(); index++) {
                AttendanceSegment segment = segments.get(index);
                g2.setColor(colors[index]);
                g2.fillRoundRect(legendX, legendY - 8, 9, 9, 3, 3);
                g2.setColor(Theme.TEXT);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                String label = chartLabel(segment.label()) + ": " + segment.count();
                label = clipLabel(label, Math.max(80, getWidth() - legendX - 18), g2);
                g2.drawString(label, legendX + 15, legendY);
                legendY += 27;
            }
            g2.dispose();
        }

        private String clipLabel(String text, int width, Graphics2D graphics) {
            FontMetrics metrics = graphics.getFontMetrics();
            String result = text;
            while (!result.isEmpty() && metrics.stringWidth(result) > width) {
                result = result.substring(0, result.length() - 1);
            }
            return result.equals(text) ? result : result + "…";
        }

        private String chartLabel(String label) {
            return switch (label) {
                case "Hadir & Bersertifikat" -> "Hadir & sertifikat";
                case "Hadir Belum Bersertifikat" -> "Hadir, belum sertifikat";
                case "Dibatalkan" -> "Dibatalkan";
                default -> "Belum hadir / izin";
            };
        }
    }

    private static final class SearchIcon implements javax.swing.Icon {
        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setColor(Theme.MUTED);
            g2.setStroke(new BasicStroke(1.7f));
            g2.drawOval(x + 2, y + 2, 9, 9);
            g2.drawLine(x + 10, y + 10, x + 14, y + 14);
            g2.dispose();
        }
    }

    private static final class HintField extends JTextField {
        private final String hint;

        private HintField(String hint) {
            this.hint = hint;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (getText().isEmpty() && !isFocusOwner()) {
                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setColor(Theme.MUTED);
                g2.setFont(getFont());
                g2.drawString(hint, getInsets().left + 1,
                        getHeight() / 2 + g2.getFontMetrics().getAscent() / 2 - 1);
                g2.dispose();
            }
        }
    }

    private static final class ReportContent extends JPanel implements javax.swing.Scrollable {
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
}
