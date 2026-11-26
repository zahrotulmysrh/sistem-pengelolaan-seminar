package id.ac.unhasy.seminar.ui.admin;

import id.ac.unhasy.seminar.data.SeminarRepository;
import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.model.SeminarStatus;
import id.ac.unhasy.seminar.ui.common.SurfacePanel;
import id.ac.unhasy.seminar.ui.common.Theme;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import javax.swing.border.AbstractBorder;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.RenderingHints;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.io.File;
import java.net.URL;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.time.LocalDate;

public class SeminarPanel extends JPanel {
    private static final int PAGE_SIZE = 8;
    private final SeminarRepository repository;
    private final BiConsumer<String, Seminar> workspaceHandler;
    private final SeminarTableModel tableModel = new SeminarTableModel();
    private final JTable table = new JTable(tableModel);
    private final HintTextField searchField = new HintTextField();
    private final JComboBox<String> facultyFilter = new JComboBox<>();
    private final JComboBox<String> statusFilter = new JComboBox<>();
    private final JComboBox<String> sortFilter = new JComboBox<>(new String[]{"Terbaru", "Terlama", "Nama A-Z"});
    private final JLabel pageLabel = new JLabel();
    private final JLabel rowsLabel = new JLabel("Belum ada data seminar");
    private final JLabel dataCountLabel = new JLabel();
    private final JButton previousButton = new JButton("← Sebelumnya");
    private final JButton nextButton = new JButton("Berikutnya →");
    private final JLabel totalCount = new JLabel("0");
    private final JLabel activeCount = new JLabel("0");
    private final JLabel upcomingCount = new JLabel("0");
    private final JLabel completedCount = new JLabel("0");
    private List<Seminar> allSeminars = List.of();
    private List<Seminar> filteredSeminars = List.of();
    private int currentPage;

    public SeminarPanel(SeminarRepository repository, BiConsumer<String, Seminar> workspaceHandler) {
        this.repository = repository;
        this.workspaceHandler = workspaceHandler;
        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);

        SeminarContent content = new SeminarContent();
        content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));
        content.add(createPageHeader());
        content.add(javax.swing.Box.createVerticalStrut(14));
        content.add(createSummaryCards());
        content.add(javax.swing.Box.createVerticalStrut(14));
        content.add(createListCard());

        JScrollPane pageScroll = new JScrollPane(content);
        pageScroll.setBorder(null);
        pageScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pageScroll.getVerticalScrollBar().setUnitIncrement(18);
        pageScroll.getViewport().setBackground(Theme.BACKGROUND);
        add(pageScroll, BorderLayout.CENTER);

        configureTable();
        configureFilters();
        refreshData();
    }

    private JPanel createPageHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 8));
        header.setOpaque(false);
        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new javax.swing.BoxLayout(titleBlock, javax.swing.BoxLayout.Y_AXIS));
        JLabel breadcrumb = new JLabel("Sistem Pengelolaan Seminar   /   Admin   /   Data Seminar");
        breadcrumb.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        breadcrumb.setForeground(Theme.MUTED);
        JLabel title = new JLabel("Data Seminar");
        title.setFont(Theme.TITLE);
        title.setForeground(Theme.NAVY);
        JLabel subtitle = new JLabel("Kelola informasi dan jadwal seminar Universitas Hasyim Asy'ari.");
        subtitle.setFont(Theme.BODY);
        subtitle.setForeground(Theme.MUTED);
        titleBlock.add(breadcrumb);
        titleBlock.add(javax.swing.Box.createVerticalStrut(6));
        titleBlock.add(title);
        titleBlock.add(javax.swing.Box.createVerticalStrut(4));
        titleBlock.add(subtitle);
        header.add(titleBlock, BorderLayout.CENTER);

        JButton addButton = new JButton("+  Tambah Seminar");
        addButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        addButton.setForeground(Color.WHITE);
        addButton.setBackground(Theme.NAVY);
        addButton.setFocusPainted(false);
        addButton.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        addButton.setMargin(new Insets(0, 0, 0, 0));
        addButton.setBorder(BorderFactory.createCompoundBorder(
                new RoundedLineBorder(Theme.GOLD, 10),
                BorderFactory.createEmptyBorder(2, 7, 2, 7)));
        addButton.addActionListener(event -> workspaceHandler.accept("add", null));
        header.add(addButton, BorderLayout.EAST);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 94));
        return header;
    }

    private JPanel createSummaryCards() {
        JPanel cards = new JPanel(new GridLayout(1, 4, 14, 0));
        cards.setOpaque(false);
        cards.setPreferredSize(new Dimension(900, 104));
        cards.setMinimumSize(new Dimension(500, 96));
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 104));
        cards.add(createSummaryCard("▦", "Total Seminar", "Semua data",
                totalCount, Theme.PALE_BLUE, Theme.NAVY));
        cards.add(createSummaryCard("◷", "Seminar Aktif", "Status aktif",
                activeCount, new Color(228, 243, 232), new Color(40, 145, 91)));
        cards.add(createSummaryCard("◷", "Akan Datang", "Mendatang",
                upcomingCount, new Color(251, 239, 218), new Color(172, 112, 31)));
        cards.add(createSummaryCard("✓", "Seminar Selesai", "Selesai",
                completedCount, Theme.PALE_BLUE, Theme.NAVY));
        return cards;
    }

    private JPanel createSummaryCard(String iconText, String label, String detail, JLabel value,
                                     Color iconColor, Color accent) {
        SurfacePanel card = new SurfacePanel(new BorderLayout(12, 0), Theme.WHITE, 12);
        card.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 12));
        JLabel icon = new SummaryIcon(iconText, iconColor, accent);
        card.add(icon, BorderLayout.WEST);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new javax.swing.BoxLayout(text, javax.swing.BoxLayout.Y_AXIS));
        value.setFont(new Font("Segoe UI", Font.BOLD, 25));
        value.setForeground(Theme.NAVY);
        JLabel caption = new JLabel(label);
        caption.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        caption.setForeground(Theme.MUTED);
        PillLabel detailLabel = new PillLabel();
        detailLabel.setText(detail);
        detailLabel.setFont(new Font("Segoe UI", Font.BOLD, 10));
        detailLabel.setForeground(accent);
        detailLabel.setPillColor(iconColor);
        text.add(value);
        text.add(caption);
        text.add(javax.swing.Box.createVerticalStrut(4));
        text.add(detailLabel);
        card.add(text, BorderLayout.CENTER);
        return card;
    }

    private JPanel createListCard() {
        SurfacePanel card = new SurfacePanel(new BorderLayout(0, 14), Theme.WHITE, 12);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(3, 0, 0, 0, Theme.GOLD),
                BorderFactory.createEmptyBorder(14, 14, 12, 14)));

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(createToolbar(), BorderLayout.NORTH);
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        tableScroll.getViewport().setBackground(Color.WHITE);
        tableScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        body.add(tableScroll, BorderLayout.CENTER);
        body.add(createPagination(), BorderLayout.SOUTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel createToolbar() {
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        toolbar.setOpaque(false);
        searchField.setFont(Theme.BODY);
        searchField.setToolTipText("Cari nama seminar, lokasi, atau fakultas");
        searchField.setPlaceholder("Cari nama seminar, lokasi, atau fakultas...");
        searchField.setOpaque(false);
        searchField.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        JPanel searchBox = new JPanel(new BorderLayout(8, 0));
        searchBox.setOpaque(true);
        searchBox.setBackground(Color.WHITE);
        searchBox.setPreferredSize(new Dimension(300, 38));
        searchBox.setBorder(BorderFactory.createCompoundBorder(
                new RoundedLineBorder(Theme.BORDER, 10),
                BorderFactory.createEmptyBorder(0, 10, 0, 10)));
        JLabel searchIcon = new JLabel(new SearchIcon());
        searchBox.add(searchIcon, BorderLayout.WEST);
        searchBox.add(searchField, BorderLayout.CENTER);
        toolbar.add(searchBox);
        toolbar.add(styleFilter(facultyFilter, 170));
        toolbar.add(styleFilter(statusFilter, 150));
        toolbar.add(styleFilter(sortFilter, 130));
        return toolbar;
    }

    private JPanel styleFilter(JComboBox<String> filter, int width) {
        filter.setFont(Theme.BODY);
        filter.setBackground(Color.WHITE);
        filter.setOpaque(false);
        filter.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        JPanel filterBox = new JPanel(new BorderLayout());
        filterBox.setOpaque(true);
        filterBox.setBackground(Color.WHITE);
        filterBox.setPreferredSize(new Dimension(width, 38));
        filterBox.setBorder(new RoundedLineBorder(Theme.BORDER, 10));
        filterBox.add(filter, BorderLayout.CENTER);
        return filterBox;
    }

    private JPanel createPagination() {
        JPanel pagination = new JPanel(new BorderLayout(8, 0));
        pagination.setOpaque(false);
        rowsLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        rowsLabel.setForeground(Theme.MUTED);
        pagination.add(rowsLabel, BorderLayout.WEST);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        pageLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        pageLabel.setForeground(Theme.TEXT);
        pageLabel.setOpaque(true);
        pageLabel.setBackground(Theme.PALE_BLUE);
        pageLabel.setBorder(BorderFactory.createEmptyBorder(5, 9, 5, 9));
        stylePageButton(previousButton);
        stylePageButton(nextButton);
        previousButton.addActionListener(event -> {
            if (currentPage > 0) {
                currentPage--;
                updatePage();
            }
        });
        nextButton.addActionListener(event -> {
            if ((currentPage + 1) * PAGE_SIZE < filteredSeminars.size()) {
                currentPage++;
                updatePage();
            }
        });
        controls.add(previousButton);
        controls.add(pageLabel);
        controls.add(nextButton);
        pagination.add(controls, BorderLayout.EAST);
        return pagination;
    }

    private void stylePageButton(JButton button) {
        button.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        button.setForeground(Theme.NAVY);
        button.setBackground(Color.WHITE);
        button.setFocusPainted(false);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
    }

    private void configureTable() {
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(Theme.TEXT);
        table.setRowHeight(70);
        table.setShowGrid(true);
        table.setGridColor(Theme.BORDER);
        table.setIntercellSpacing(new Dimension(1, 1));
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 14));
        table.getTableHeader().setForeground(Theme.NAVY);
        table.getTableHeader().setBackground(Theme.PALE_BLUE);
        table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
        table.getTableHeader().setPreferredSize(new Dimension(0, 42));
        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer();
        headerRenderer.setOpaque(true);
        headerRenderer.setFont(new Font("Segoe UI", Font.BOLD, 14));
        headerRenderer.setForeground(Theme.NAVY);
        headerRenderer.setBackground(Theme.PALE_BLUE);
        headerRenderer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 1, Theme.BORDER),
                BorderFactory.createEmptyBorder(0, 10, 0, 8)));
        table.getTableHeader().setDefaultRenderer(headerRenderer);
        table.setDefaultRenderer(Object.class, new TableTextRenderer());
        table.setDefaultRenderer(Seminar.class, new PosterRenderer());
        table.getColumnModel().getColumn(2).setCellRenderer(new SeminarTitleRenderer());
        table.getColumnModel().getColumn(0).setPreferredWidth(48);
        table.getColumnModel().getColumn(1).setPreferredWidth(84);
        table.getColumnModel().getColumn(2).setPreferredWidth(270);
        table.getColumnModel().getColumn(3).setPreferredWidth(190);
        table.getColumnModel().getColumn(4).setPreferredWidth(175);
        table.getColumnModel().getColumn(5).setPreferredWidth(120);
        table.getColumnModel().getColumn(6).setPreferredWidth(110);
        table.getColumnModel().getColumn(6).setCellRenderer(new ActionCell());
        table.getColumnModel().getColumn(5).setCellRenderer(new StatusRenderer());
        table.getColumnModel().getColumn(0).setMaxWidth(70);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (!SwingUtilities.isLeftMouseButton(event) || event.getClickCount() != 1) {
                    return;
                }
                int viewRow = table.rowAtPoint(event.getPoint());
                int viewColumn = table.columnAtPoint(event.getPoint());
                if (viewRow < 0 || viewColumn != 6) {
                    return;
                }
                Rectangle actionCell = table.getCellRect(viewRow, viewColumn, true);
                double actionPosition = (event.getX() - actionCell.x) / (double) actionCell.width;
                String action = actionPosition < 1.0 / 3.0 ? "detail"
                        : actionPosition < 2.0 / 3.0 ? "edit" : "delete";
                handleRowAction(action, table.convertRowIndexToModel(viewRow));
            }
        });
        table.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                int column = table.columnAtPoint(event.getPoint());
                table.setCursor(java.awt.Cursor.getPredefinedCursor(
                        column == 6 ? java.awt.Cursor.HAND_CURSOR : java.awt.Cursor.DEFAULT_CURSOR));
            }
        });
    }

    private void configureFilters() {
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                applyFilters();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                applyFilters();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                applyFilters();
            }
        });
        facultyFilter.addActionListener(event -> applyFilters());
        statusFilter.addActionListener(event -> applyFilters());
        sortFilter.addActionListener(event -> applyFilters());
    }

    public void refreshData() {
        allSeminars = repository.findAll().stream()
                .sorted(Comparator.comparing(Seminar::date).reversed())
                .toList();
        totalCount.setText(Integer.toString(allSeminars.size()));
        activeCount.setText(Long.toString(countStatus(SeminarStatus.ACTIVE)));
        upcomingCount.setText(Long.toString(countStatus(SeminarStatus.UPCOMING)));
        completedCount.setText(Long.toString(countStatus(SeminarStatus.COMPLETED)));

        String selectedFaculty = (String) facultyFilter.getSelectedItem();
        DefaultComboBoxModel<String> facultyModel = new DefaultComboBoxModel<>();
        facultyModel.addElement("Semua Fakultas");
        allSeminars.stream().map(Seminar::faculty).distinct().sorted()
                .forEach(facultyModel::addElement);
        facultyFilter.setModel(facultyModel);
        if (selectedFaculty != null) {
            facultyFilter.setSelectedItem(selectedFaculty);
            if (facultyFilter.getSelectedItem() == null) {
                facultyFilter.setSelectedIndex(0);
            }
        }

        DefaultComboBoxModel<String> statusModel = new DefaultComboBoxModel<>();
        statusModel.addElement("Semua Status");
        for (SeminarStatus status : SeminarStatus.values()) {
            statusModel.addElement(status.getLabel());
        }
        String selectedStatus = (String) statusFilter.getSelectedItem();
        statusFilter.setModel(statusModel);
        if (selectedStatus != null) {
            statusFilter.setSelectedItem(selectedStatus);
            if (statusFilter.getSelectedItem() == null) {
                statusFilter.setSelectedIndex(0);
            }
        }
        applyFilters();
    }

    private long countStatus(SeminarStatus status) {
        if (status == SeminarStatus.ACTIVE) {
            return allSeminars.stream().filter(seminar ->
                    seminar.status() == SeminarStatus.ACTIVE
                    || seminar.status() == SeminarStatus.PUBLISHED).count();
        }
        if (status == SeminarStatus.UPCOMING) {
            return allSeminars.stream().filter(seminar ->
                    seminar.status() == SeminarStatus.UPCOMING
                    || (seminar.status() == SeminarStatus.PUBLISHED
                    && seminar.date().isAfter(LocalDate.now()))).count();
        }
        if (status == SeminarStatus.COMPLETED) {
            return allSeminars.stream()
                    .filter(seminar -> seminar.status() == SeminarStatus.COMPLETED)
                    .count();
        }
        return allSeminars.stream().filter(seminar -> seminar.status() == status).count();
    }

    private void applyFilters() {
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        String faculty = (String) facultyFilter.getSelectedItem();
        String status = (String) statusFilter.getSelectedItem();
        String sort = (String) sortFilter.getSelectedItem();
        filteredSeminars = allSeminars.stream()
                .filter(seminar -> query.isEmpty()
                        || seminar.title().toLowerCase(Locale.ROOT).contains(query)
                        || seminar.location().toLowerCase(Locale.ROOT).contains(query)
                        || seminar.faculty().toLowerCase(Locale.ROOT).contains(query))
                .filter(seminar -> faculty == null || faculty.equals("Semua Fakultas")
                        || seminar.faculty().equals(faculty))
                .filter(seminar -> status == null || status.equals("Semua Status")
                        || seminar.status().getLabel().equals(status))
                .sorted((first, second) -> {
                    if ("Terlama".equals(sort)) {
                        return first.date().compareTo(second.date());
                    }
                    if ("Nama A-Z".equals(sort)) {
                        return first.title().compareToIgnoreCase(second.title());
                    }
                    return second.date().compareTo(first.date());
                })
                .toList();
        currentPage = 0;
        dataCountLabel.setText(filteredSeminars.size() + " seminar");
        updatePage();
    }

    private void updatePage() {
        int start = currentPage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, filteredSeminars.size());
        tableModel.setSeminars(filteredSeminars.subList(start, end));
        int pageCount = Math.max(1, (filteredSeminars.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        pageLabel.setText((currentPage + 1) + " / " + pageCount);
        previousButton.setEnabled(currentPage > 0);
        nextButton.setEnabled(end < filteredSeminars.size());
        rowsLabel.setText(filteredSeminars.isEmpty()
                ? "Belum ada data seminar"
                : "Menampilkan " + (start + 1) + "–" + end + " dari " + filteredSeminars.size() + " seminar");
    }

    private void handleRowAction(String action, int modelRow) {
        if (modelRow < 0 || modelRow >= tableModel.getRowCount()) {
            return;
        }
        Seminar seminar = tableModel.getSeminarAt(modelRow);
        if ("delete".equals(action)) {
            int choice = javax.swing.JOptionPane.showConfirmDialog(
                    this,
                    "Hapus seminar \"" + seminar.title() + "\"?",
                    "Konfirmasi Hapus",
                    javax.swing.JOptionPane.YES_NO_OPTION,
                    javax.swing.JOptionPane.WARNING_MESSAGE);
            if (choice == javax.swing.JOptionPane.YES_OPTION) {
                repository.deleteById(seminar.id());
                refreshData();
            }
            return;
        }
        workspaceHandler.accept(action, seminar);
    }

    private static final class RoundedLineBorder extends AbstractBorder {
        private final Color color;
        private final int radius;

        private RoundedLineBorder(Color color, int radius) {
            this.color = color;
            this.radius = radius;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(1, 1, 1, 1);
        }

        @Override
        public Insets getBorderInsets(Component component, Insets insets) {
            insets.set(1, 1, 1, 1);
            return insets;
        }
    }

    private static final class HintTextField extends JTextField {
        private String placeholder = "";

        private void setPlaceholder(String placeholder) {
            this.placeholder = placeholder;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (!getText().isEmpty() || placeholder.isEmpty()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setColor(Theme.MUTED);
            FontMetrics metrics = g2.getFontMetrics(getFont());
            g2.drawString(placeholder, 0,
                    (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            g2.dispose();
        }
    }

    private static final class SearchIcon implements javax.swing.Icon {
        @Override
        public int getIconWidth() {
            return 18;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.translate(x, y);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.MUTED);
            g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawOval(2, 2, 10, 10);
            g2.drawLine(11, 11, 16, 16);
            g2.dispose();
        }
    }

    private static final class SummaryIcon extends JLabel {
        private final Color tileColor;

        private SummaryIcon(String text, Color tileColor, Color foreground) {
            super(text, SwingConstants.CENTER);
            this.tileColor = tileColor;
            setFont(new Font("Segoe UI Symbol", Font.BOLD, 22));
            setForeground(foreground);
            setPreferredSize(new Dimension(48, 48));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(tileColor);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g2.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class ActionCell extends JPanel implements TableCellRenderer {
        private ActionCell() {
            super(new FlowLayout(FlowLayout.CENTER, 3, 16));
            setOpaque(true);
            add(actionIcon("detail", "Detail", Theme.NAVY));
            add(actionIcon("edit", "Edit", new Color(172, 112, 31)));
            add(actionIcon("delete", "Hapus", new Color(173, 54, 54)));
        }

        private static JLabel actionIcon(String name, String tooltip, Color color) {
            JLabel icon = new JLabel(new ActionIcon(name));
            icon.setToolTipText(tooltip);
            icon.setForeground(color);
            icon.setPreferredSize(new Dimension(25, 27));
            return icon;
        }

        @Override
        public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            return this;
        }
    }

    private static final class TableTextRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 8));
            setForeground(selected ? Theme.NAVY : Theme.TEXT);
            setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            if (column == 0 || column == 3 || column == 5) {
                setHorizontalAlignment(SwingConstants.CENTER);
            } else {
                setHorizontalAlignment(SwingConstants.LEFT);
            }
            return this;
        }
    }

    private final class SeminarTitleRenderer extends JPanel implements TableCellRenderer {
        private final JLabel title = new JLabel();
        private final JLabel faculty = new JLabel();

        private SeminarTitleRenderer() {
            setLayout(new javax.swing.BoxLayout(this, javax.swing.BoxLayout.Y_AXIS));
            setOpaque(true);
            title.setFont(new Font("Segoe UI", Font.BOLD, 13));
            faculty.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            faculty.setForeground(Theme.MUTED);
            add(title);
            add(faculty);
        }

        @Override
        public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            Seminar seminar = tableModel.getSeminarAt(source.convertRowIndexToModel(row));
            title.setText(seminar.title());
            faculty.setText(seminar.faculty());
            title.setForeground(selected ? Theme.NAVY : Theme.TEXT);
            setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 8));
            return this;
        }
    }

    private static final class StatusRenderer extends JPanel implements TableCellRenderer {
        private final PillLabel badge = new PillLabel();

        private StatusRenderer() {
            super(new FlowLayout(FlowLayout.CENTER, 0, 0));
            setOpaque(true);
            badge.setHorizontalAlignment(SwingConstants.CENTER);
            badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
            add(badge);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            badge.setText(String.valueOf(value));
            String status = String.valueOf(value);
            if (SeminarStatus.ACTIVE.getLabel().equals(status)) {
                badge.setPillColor(new Color(228, 243, 232));
                badge.setForeground(new Color(40, 125, 76));
            } else if (SeminarStatus.UPCOMING.getLabel().equals(status)) {
                badge.setPillColor(new Color(251, 239, 218));
                badge.setForeground(new Color(154, 97, 22));
            } else {
                badge.setPillColor(Theme.PALE_BLUE);
                badge.setForeground(Theme.NAVY);
            }
            setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            return this;
        }
    }

    private static final class PillLabel extends JLabel {
        private Color pillColor = Theme.PALE_BLUE;

        private PillLabel() {
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(5, 9, 5, 9));
        }

        private void setPillColor(Color pillColor) {
            this.pillColor = pillColor;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(pillColor);
            g2.fillRoundRect(0, 1, getWidth(), getHeight() - 2, getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class ActionIcon implements javax.swing.Icon {
        private final String type;

        private ActionIcon(String type) {
            this.type = type;
        }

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
            g2.translate(x, y);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(component == null ? Theme.NAVY : component.getForeground());
            if ("detail".equals(type)) {
                g2.drawOval(1, 5, 14, 7);
                g2.fillOval(6, 7, 4, 4);
            } else if ("edit".equals(type)) {
                g2.draw(new Line2D.Float(3, 12, 5, 10));
                g2.draw(new Line2D.Float(5, 10, 12, 3));
                g2.draw(new Line2D.Float(12, 3, 14, 5));
                g2.draw(new Line2D.Float(14, 5, 7, 12));
                g2.draw(new Line2D.Float(3, 12, 2, 14));
                g2.draw(new Line2D.Float(2, 14, 7, 12));
            } else {
                g2.drawRoundRect(3, 5, 10, 9, 2, 2);
                g2.drawLine(2, 5, 14, 5);
                g2.drawLine(6, 2, 10, 2);
                g2.drawLine(6, 8, 6, 12);
                g2.drawLine(10, 8, 10, 12);
            }
            g2.dispose();
        }
    }

    private static final class PosterRenderer extends JPanel implements TableCellRenderer {
        private Seminar seminar;
        private ImageIcon posterImage;
        private boolean selected;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            this.seminar = (Seminar) value;
            this.selected = selected;
            setOpaque(true);
            setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            posterImage = loadPoster(seminar.posterResource());
            setPreferredSize(new Dimension(56, 54));
            return this;
        }

        private ImageIcon loadPoster(String posterResource) {
            if (posterResource == null || posterResource.isBlank()) {
                return null;
            }
            File posterFile = new File(posterResource);
            if (posterFile.isFile()) {
                ImageIcon image = new ImageIcon(posterFile.getAbsolutePath());
                return image.getIconWidth() > 0 ? image : null;
            }
            String resourcePath = posterResource.startsWith("/") ? posterResource : "/" + posterResource;
            URL posterUrl = SeminarPanel.class.getResource(resourcePath);
            return posterUrl == null ? null : new ImageIcon(posterUrl);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = Math.min(54, getWidth() - 12);
            int height = Math.min(48, getHeight() - 12);
            int x = (getWidth() - width) / 2;
            int y = (getHeight() - height) / 2;
            g2.setColor(selected ? Theme.PALE_BLUE : new Color(220, 236, 247));
            g2.fillRoundRect(x, y, width, height, 10, 10);
            if (posterImage != null && posterImage.getIconWidth() > 0 && posterImage.getIconHeight() > 0) {
                double scale = Math.max((double) width / posterImage.getIconWidth(),
                        (double) height / posterImage.getIconHeight());
                int imageWidth = (int) Math.ceil(posterImage.getIconWidth() * scale);
                int imageHeight = (int) Math.ceil(posterImage.getIconHeight() * scale);
                Graphics2D posterGraphics = (Graphics2D) g2.create();
                posterGraphics.clip(new java.awt.geom.RoundRectangle2D.Float(x, y, width, height, 10, 10));
                posterGraphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                posterGraphics.drawImage(posterImage.getImage(),
                        x + (width - imageWidth) / 2, y + (height - imageHeight) / 2,
                        imageWidth, imageHeight, this);
                posterGraphics.dispose();
            } else {
                g2.setColor(Theme.NAVY);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                String[] words = seminar.title().strip().replaceAll("[^\\p{L}\\p{N} ]", " ")
                        .trim().split("\\s+");
                String initials = words.length > 1
                        ? words[0].substring(0, 1) + words[1].substring(0, 1)
                        : seminar.title().substring(0, Math.min(2, seminar.title().length())).toUpperCase(Locale.ROOT);
                int textWidth = g2.getFontMetrics().stringWidth(initials);
                g2.drawString(initials, x + (width - textWidth) / 2, y + height / 2 + 5);
            }
            g2.dispose();
        }
    }

    private static final class SeminarContent extends JPanel implements Scrollable {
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
