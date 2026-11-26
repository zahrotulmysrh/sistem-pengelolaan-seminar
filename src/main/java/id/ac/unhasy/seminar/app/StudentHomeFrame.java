package id.ac.unhasy.seminar.app;

import id.ac.unhasy.seminar.data.CertificateRepository;
import id.ac.unhasy.seminar.data.ParticipantRepository;
import id.ac.unhasy.seminar.data.SeminarRepository;
import id.ac.unhasy.seminar.model.AttendanceStatus;
import id.ac.unhasy.seminar.model.CertificateRecord;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.ParticipantRegistration;
import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.model.SeminarStatus;
import id.ac.unhasy.seminar.model.UserAccount;
import id.ac.unhasy.seminar.model.UserRole;
import id.ac.unhasy.seminar.service.CertificatePdfService;
import id.ac.unhasy.seminar.service.StudentPortalService;
import id.ac.unhasy.seminar.ui.common.CampusImagePanel;
import id.ac.unhasy.seminar.ui.common.Theme;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.DefaultComboBoxModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.border.AbstractBorder;
import java.awt.BorderLayout;
import java.awt.BasicStroke;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LinearGradientPaint;
import java.awt.Rectangle;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class StudentHomeFrame extends JFrame {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMMM yyyy", new Locale("id", "ID"));
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", new Locale("id", "ID"));
    private static final DateTimeFormatter SHORT_DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy", new Locale("id", "ID"));
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("dd");
    private static final DateTimeFormatter MONTH_FORMAT =
            DateTimeFormatter.ofPattern("MMM", new Locale("id", "ID"));
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final String DASHBOARD = "dashboard";
    private static final String CATALOG = "catalog";
    private static final String DETAIL = "detail";
    private static final String HISTORY = "history";
    private static final String CERTIFICATES = "certificates";
    private static final String PROFILE = "profile";

    private final UserAccount account;
    private final SeminarRepository seminarRepository;
    private final ParticipantRepository participantRepository;
    private final StudentPortalService portalService;
    private final Runnable logoutHandler;
    private final CertificatePdfService certificatePdfService = new CertificatePdfService();
    private final CardLayout pageLayout = new CardLayout();
    private final JPanel pageCards = new ScrollableCards(pageLayout);
    private final JPanel dashboardPage = createDashboardPage();
    private final JPanel catalogPage = new JPanel(new GridBagLayout());
    private final JPanel detailPage = new JPanel(new BorderLayout(0, 14));
    private final JPanel historyPage = new JPanel(new BorderLayout(0, 14));
    private final JPanel certificatesPage = new JPanel(new BorderLayout(0, 14));
    private final JPanel profilePage = new JPanel(new BorderLayout(0, 14));
    private final JPanel dashboardBody = new JPanel();
    private final JPanel catalogBody = new JPanel(new BorderLayout());
    private final JPanel detailBody = new JPanel(new BorderLayout(0, 16));
    private final JPanel historyBody = new JPanel(new BorderLayout(0, 14));
    private final JPanel historyResults = new JPanel(new BorderLayout());
    private final JPanel certificatesBody = new JPanel(new GridLayout(0, 3, 14, 14));
    private final JPanel profileBody = new JPanel(new BorderLayout(0, 16));
    private final JPanel historySummaryCards = new JPanel(new GridLayout(1, 3, 14, 0));
    private final JPanel historyTableCard = new JPanel(new BorderLayout(0, 10));
    private final JPanel catalogRows = new JPanel(new GridLayout(0, 4, 12, 12));
    private final JPanel catalogHeroControls = new JPanel(new BorderLayout());
    private JPanel dashboardFooter;
    private final DefaultTableModel historyModel = new DefaultTableModel(
            new Object[]{"Seminar", "Tanggal Daftar", "Tanggal Acara", "Status", "Aksi"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable historyTable = new JTable(historyModel);
    private final JTextField historySearchField = new HintTextField("Cari seminar...");
    private final JComboBox<String> historyStatusFilter = new JComboBox<>(new String[]{
            "Semua Status", "Belum Dikonfirmasi", "Hadir", "Tidak Hadir", "Izin", "Dibatalkan"
    });
    private final JTextField certificatesSearchField = new HintTextField("Cari seminar atau topik...");
    private final JComboBox<String> certificatesYearFilter =
            new JComboBox<>(new String[]{"Semua Tahun"});
    private final JComboBox<String> certificatesSeminarFilter =
            new JComboBox<>(new String[]{"Semua Seminar"});
    private final JTextField searchField = new HintTextField("Cari seminar...");
    private final JComboBox<String> facultyFilter = new JComboBox<>();
    private final JComboBox<String> dateFilter = new JComboBox<>();
    private final JComboBox<String> categoryFilter = new JComboBox<>();
    private final JLabel catalogCount = new JLabel();
    private final JTextField profileName = new RoundedTextField();
    private final JTextField profileNim = new RoundedTextField();
    private final JTextField profileFaculty = new RoundedTextField();
    private final JTextField profileStudyProgram = new RoundedTextField();
    private final JTextField profileEmail = new RoundedTextField();
    private final ProfileAvatar profileAvatar = new ProfileAvatar();
    private final JLabel profileDisplayName = new JLabel("", SwingConstants.CENTER);
    private final JLabel profileDisplayNim = new JLabel("", SwingConstants.CENTER);
    private final JLabel profileDisplayStudyProgram = new JLabel("", SwingConstants.CENTER);
    private final JLabel profileDisplayFaculty = new JLabel("", SwingConstants.CENTER);
    private final JLabel profileDisplayEmail = new JLabel("", SwingConstants.CENTER);
    private final JLabel navbarName = new JLabel();
    private final JLabel navbarAvatar = new JLabel("", SwingConstants.CENTER);
    private final List<NavButton> navButtons = new ArrayList<>();
    private final Map<String, ImageIcon> certificatePreviewCache = new LinkedHashMap<>();
    private Participant participant;
    private Seminar selectedSeminar;
    private JButton detailRegisterButton;
    private JLabel detailAvailability;
    private JLabel detailRegistrationStatus;
    private boolean updatingCatalogFilters;
    private boolean updatingCertificateFilters;
    private final List<ParticipantRegistration> displayedHistoryRegistrations = new ArrayList<>();

    public StudentHomeFrame(
            UserAccount account,
            SeminarRepository seminarRepository,
            ParticipantRepository participantRepository,
            CertificateRepository certificateRepository,
            Runnable logoutHandler) {
        super("Sistem Pengelolaan Seminar - Mahasiswa");
        if (account == null || account.role() != UserRole.STUDENT) {
            throw new IllegalArgumentException("Sesi Mahasiswa yang valid wajib tersedia.");
        }
        this.account = account;
        this.seminarRepository = seminarRepository;
        this.participantRepository = participantRepository;
        this.portalService = new StudentPortalService(
                seminarRepository, participantRepository, certificateRepository);
        this.logoutHandler = logoutHandler;
        participant = portalService.requireParticipant(account.participantId());

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1020, 680));
        setPreferredSize(new Dimension(1280, 820));
        setLayout(new BorderLayout());
        add(createNavbar(), BorderLayout.NORTH);
        initializePages();
        JScrollPane pageScroll = new JScrollPane(pageCards);
        pageScroll.setBorder(BorderFactory.createEmptyBorder());
        pageScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        pageScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pageScroll.setWheelScrollingEnabled(true);
        javax.swing.JScrollBar pageVerticalBar = pageScroll.getVerticalScrollBar();
        pageVerticalBar.setPreferredSize(new Dimension(0, 0));
        pageVerticalBar.setMinimumSize(new Dimension(0, 0));
        pageVerticalBar.setMaximumSize(new Dimension(0, Integer.MAX_VALUE));
        pageVerticalBar.setUnitIncrement(18);
        add(pageScroll, BorderLayout.CENTER);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent event) {
                logout();
            }
        });
        refreshAll();
        showPage(DASHBOARD);
        pack();
        setLocationRelativeTo(null);
    }

    private void initializePages() {
        dashboardBody.setOpaque(false);
        dashboardBody.setLayout(new GridBagLayout());
        dashboardBody.setMaximumSize(new Dimension(1100, Integer.MAX_VALUE));
        catalogPage.setBackground(Color.WHITE);
        catalogPage.setOpaque(true);
        catalogPage.setBorder(BorderFactory.createEmptyBorder(16, 24, 0, 24));
        catalogBody.setOpaque(true);
        catalogBody.setBackground(Color.WHITE);
        catalogBody.setMaximumSize(new Dimension(1180, Integer.MAX_VALUE));
        detailBody.setOpaque(false);
        detailPage.setBackground(Theme.BACKGROUND);
        detailPage.setBorder(BorderFactory.createEmptyBorder(18, 30, 0, 30));
        historyBody.setOpaque(false);
        certificatesBody.setOpaque(false);
        certificatesPage.setBackground(Theme.BACKGROUND);
        profileBody.setOpaque(false);

        GridBagConstraints dashboardContent = new GridBagConstraints();
        dashboardContent.gridx = 0;
        dashboardContent.gridy = 0;
        dashboardContent.weightx = 1;
        dashboardContent.weighty = 1;
        dashboardContent.fill = GridBagConstraints.HORIZONTAL;
        dashboardContent.anchor = GridBagConstraints.PAGE_START;
        JPanel dashboardContentPanel = new JPanel(new GridBagLayout());
        dashboardContentPanel.setOpaque(false);
        dashboardContentPanel.add(dashboardBody, dashboardContent);
        dashboardPage.add(dashboardContentPanel, BorderLayout.CENTER);
        dashboardFooter = createProfileReminder();
        dashboardPage.add(dashboardFooter, BorderLayout.SOUTH);

        GridBagConstraints catalogContent = new GridBagConstraints();
        catalogContent.gridx = 0;
        catalogContent.gridy = 0;
        catalogContent.weightx = 1;
        catalogContent.weighty = 1;
        catalogContent.fill = GridBagConstraints.BOTH;
        catalogContent.anchor = GridBagConstraints.PAGE_START;
        catalogPage.add(catalogBody, catalogContent);
        detailPage.add(detailBody, BorderLayout.CENTER);
        historyPage.add(historyBody, BorderLayout.CENTER);
        certificatesPage.add(certificatesBody, BorderLayout.CENTER);
        profilePage.add(profileBody, BorderLayout.CENTER);

        pageCards.add(dashboardPage, DASHBOARD);
        pageCards.add(catalogPage, CATALOG);
        pageCards.add(detailPage, DETAIL);
        pageCards.add(historyPage, HISTORY);
        pageCards.add(certificatesPage, CERTIFICATES);
        pageCards.add(profilePage, PROFILE);
        initializeCatalog();
        initializeHistory();
        initializeCertificates();
        initializeProfile();
    }

    private JPanel createNavbar() {
        JPanel navbar = new JPanel(new BorderLayout(18, 0));
        navbar.setBackground(Theme.CREAM);
        navbar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(10, 22, 10, 22)));
        JPanel brand = new JPanel(new BorderLayout(9, 0));
        brand.setOpaque(false);
        JLabel logo = new JLabel(loadResourceIcon("/images/logo.png", 42, 42));
        brand.add(logo, BorderLayout.WEST);
        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel university = new JLabel("UNIVERSITAS HASYIM ASY'ARI");
        university.setFont(new Font("Segoe UI", Font.BOLD, 13));
        university.setForeground(Theme.NAVY);
        JLabel application = new JLabel("SISTEM PENGELOLAAN SEMINAR");
        application.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        application.setForeground(Theme.MUTED);
        brandText.add(university);
        brandText.add(Box.createVerticalStrut(3));
        brandText.add(application);
        brand.add(brandText, BorderLayout.CENTER);
        navbar.add(brand, BorderLayout.WEST);

        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.CENTER, 3, 0));
        navigation.setOpaque(false);
        navigation.add(createNavButton("Dashboard", DASHBOARD));
        navigation.add(createNavButton("Daftar Seminar", CATALOG));
        navigation.add(createNavButton("Riwayat", HISTORY));
        navigation.add(createNavButton("Sertifikat Saya", CERTIFICATES));
        navigation.add(createNavButton("Profil", PROFILE));
        navbar.add(navigation, BorderLayout.CENTER);

        JPanel userArea = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        userArea.setOpaque(false);
        JButton notification = new JButton("♧");
        notification.setToolTipText("Notifikasi");
        notification.setForeground(Theme.NAVY);
        notification.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 21));
        notification.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
        notification.setContentAreaFilled(false);
        notification.addActionListener(event -> showNotifications());
        userArea.add(notification);
        navbarAvatar.setOpaque(true);
        navbarAvatar.setPreferredSize(new Dimension(36, 36));
        navbarAvatar.setBackground(Theme.PALE_BLUE);
        navbarAvatar.setForeground(Theme.NAVY);
        navbarAvatar.setFont(new Font("Segoe UI", Font.BOLD, 12));
        userArea.add(navbarAvatar);
        navbarName.setFont(new Font("Segoe UI", Font.BOLD, 12));
        navbarName.setForeground(Theme.TEXT);
        userArea.add(navbarName);
        JButton signOut = new JButton("Keluar");
        signOut.setFont(new Font("Segoe UI", Font.BOLD, 11));
        signOut.setForeground(Theme.NAVY);
        signOut.setBackground(Theme.CREAM);
        signOut.setFocusPainted(false);
        signOut.addActionListener(event -> logout());
        userArea.add(signOut);
        navbar.add(userArea, BorderLayout.EAST);
        return navbar;
    }

    private JButton createNavButton(String title, String pageId) {
        NavButton button = new NavButton(title, pageId);
        button.addActionListener(event -> showPage(pageId));
        navButtons.add(button);
        return button;
    }

    private void showPage(String pageId) {
        pageLayout.show(pageCards, pageId);
        navButtons.forEach(button -> button.setActive(button.pageId.equals(pageId)
                || (DETAIL.equals(pageId) && CATALOG.equals(button.pageId))));
        if (DASHBOARD.equals(pageId)) {
            refreshDashboard();
        } else if (CATALOG.equals(pageId)) {
            refreshCatalog();
        } else if (DETAIL.equals(pageId)) {
            renderDetail();
        } else if (HISTORY.equals(pageId)) {
            refreshHistory();
        } else if (CERTIFICATES.equals(pageId)) {
            refreshCertificates();
        } else if (PROFILE.equals(pageId)) {
            refreshProfile();
        }
        pageCards.revalidate();
        pageCards.repaint();
    }

    private void refreshAll() {
        participant = portalService.requireParticipant(account.participantId());
        navbarName.setText(participant.name());
        navbarAvatar.setText(initials(participant.name()));
        refreshDashboard();
        refreshCatalog();
        refreshHistory();
        refreshCertificates();
        refreshProfile();
        if (selectedSeminar != null) {
            renderDetail();
        }
    }

    private JPanel createCatalogHero() {
        JPanel hero = new WelcomeBannerPanel(loadRequiredImage("/images/image(4).png"));
        hero.setPreferredSize(new Dimension(0, 238));
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        JPanel introduction = new JPanel();
        introduction.setOpaque(false);
        introduction.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 14));
        introduction.setLayout(new BoxLayout(introduction, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("<html><div style='width:310px'>Temukan Seminar<br>"
                + "Terbaik Untukmu!</div></html>");
        title.setFont(new Font("Segoe UI", Font.BOLD, 29));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        introduction.add(title);
        introduction.add(Box.createVerticalStrut(10));
        JLabel description = bodyLabel(
                "<html><div style='width:310px'>Jelajahi berbagai seminar berkualitas "
                        + "dan kembangkan potensimu.</div></html>");
        description.setForeground(new Color(220, 236, 247));
        description.setAlignmentX(Component.LEFT_ALIGNMENT);
        introduction.add(description);

        GridBagConstraints copy = new GridBagConstraints();
        copy.gridx = 0;
        copy.gridy = 0;
        copy.weightx = 0.38;
        copy.weighty = 1;
        copy.fill = GridBagConstraints.BOTH;
        hero.add(introduction, copy);

        return hero;
    }

    private JPanel createCatalogReminder() {
        JPanel reminder = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 14));
        reminder.setBackground(Theme.CREAM);
        JLabel message = bodyLabel(
                "Pastikan data diri Anda lengkap agar proses pendaftaran seminar berjalan lancar.");
        message.setForeground(Theme.TEXT);
        reminder.add(message);
        reminder.setPreferredSize(new Dimension(0, 48));
        reminder.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        return reminder;
    }

    private void styleCatalogFilter(JComboBox<String> filter) {
        filter.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        filter.setBackground(Color.WHITE);
        filter.setPreferredSize(new Dimension(110, 40));
        filter.setToolTipText("Pilih filter seminar");
    }

    private void addCatalogControl(
            JPanel panel, Component component, int column, double weightx, int width, int fill) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = column;
        constraints.gridy = 0;
        constraints.weightx = weightx;
        constraints.fill = fill;
        constraints.insets = new Insets(0, 4, 0, 4);
        if (width > 0) {
            component.setPreferredSize(new Dimension(width, 40));
        }
        panel.add(component, constraints);
    }

    private void setCatalogFilterOptions(
            JComboBox<String> filter,
            String allLabel,
            Iterable<String> options,
            Object previousSelection) {
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
        model.addElement(allLabel);
        options.forEach(model::addElement);
        filter.setModel(model);
        if (previousSelection != null && model.getIndexOf(previousSelection.toString()) >= 0) {
            filter.setSelectedItem(previousSelection);
        }
    }

    private boolean matchesCatalogDate(LocalDate date, String dateRange) {
        if (dateRange == null || dateRange.equals("Semua Tanggal")) {
            return true;
        }
        YearMonth targetMonth = YearMonth.from(date);
        YearMonth currentMonth = YearMonth.now();
        if (dateRange.equals("Bulan Ini")) {
            return targetMonth.equals(currentMonth);
        }
        return dateRange.equals("Bulan Depan")
                && targetMonth.equals(currentMonth.plusMonths(1));
    }

    private void initializeCatalog() {
        catalogHeroControls.setOpaque(false);
        catalogBody.add(createCatalogHero(), BorderLayout.NORTH);

        JPanel results = new JPanel(new BorderLayout(0, 14));
        results.setBackground(Color.WHITE);
        results.setBorder(BorderFactory.createEmptyBorder(8, 6, 20, 6));
        JPanel resultsHeader = new JPanel(new BorderLayout());
        resultsHeader.setOpaque(false);
        resultsHeader.add(sectionTitle("Seminar Terdekat"), BorderLayout.WEST);
        catalogCount.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        catalogCount.setForeground(Theme.MUTED);
        resultsHeader.add(catalogCount, BorderLayout.EAST);
        JPanel resultsTop = new JPanel();
        resultsTop.setOpaque(false);
        resultsTop.setLayout(new BoxLayout(resultsTop, BoxLayout.Y_AXIS));
        catalogHeroControls.setAlignmentX(Component.LEFT_ALIGNMENT);
        resultsHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        resultsTop.add(catalogHeroControls);
        resultsTop.add(Box.createVerticalStrut(12));
        resultsTop.add(resultsHeader);
        results.add(resultsTop, BorderLayout.NORTH);

        catalogRows.setOpaque(false);
        results.add(catalogRows, BorderLayout.CENTER);
        catalogBody.add(results, BorderLayout.CENTER);
        catalogBody.add(createCatalogReminder(), BorderLayout.SOUTH);

        searchField.setFont(Theme.BODY);
        searchField.setBackground(Color.WHITE);
        searchField.setBorder(BorderFactory.createCompoundBorder(
                new RoundedLineBorder(Theme.BORDER, 14),
                BorderFactory.createEmptyBorder(7, 36, 7, 10)));
        searchField.setOpaque(false);
        searchField.setMinimumSize(new Dimension(220, 40));
        searchField.setPreferredSize(new Dimension(280, 40));
        searchField.setToolTipText("Cari nama seminar, tema, atau fakultas");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                refreshCatalogRows();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                refreshCatalogRows();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                refreshCatalogRows();
            }
        });
        JButton searchButton = primaryButton("Cari");
        searchButton.setPreferredSize(new Dimension(74, 40));
        searchButton.addActionListener(event -> refreshCatalogRows());

        styleCatalogFilter(facultyFilter);
        styleCatalogFilter(dateFilter);
        styleCatalogFilter(categoryFilter);
        ActionListener filterListener = event -> {
            if (!updatingCatalogFilters) {
                refreshCatalogRows();
            }
        };
        facultyFilter.addActionListener(filterListener);
        dateFilter.addActionListener(filterListener);
        categoryFilter.addActionListener(filterListener);

        JPanel filters = new JPanel(new GridBagLayout());
        filters.setOpaque(false);
        filters.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 12));
        addCatalogControl(filters, searchField, 0, 0, 280, GridBagConstraints.HORIZONTAL);
        addCatalogControl(filters, searchButton, 1, 0, 0, GridBagConstraints.NONE);
        addCatalogControl(filters, facultyFilter, 2, 0, 118, GridBagConstraints.HORIZONTAL);
        addCatalogControl(filters, dateFilter, 3, 0, 108, GridBagConstraints.HORIZONTAL);
        addCatalogControl(filters, categoryFilter, 4, 0, 118, GridBagConstraints.HORIZONTAL);
        catalogHeroControls.add(filters, BorderLayout.CENTER);
    }

    private void refreshCatalog() {
        List<Seminar> seminars = portalService.discoverableSeminars(participant.id());
        Object previousFaculty = facultyFilter.getSelectedItem();
        Object previousDate = dateFilter.getSelectedItem();
        Object previousCategory = categoryFilter.getSelectedItem();
        Set<String> faculties = seminars.stream().map(Seminar::faculty)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> categories = seminars.stream().map(Seminar::theme)
                .filter(theme -> !safe(theme).isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));

        updatingCatalogFilters = true;
        try {
            setCatalogFilterOptions(facultyFilter, "Semua Fakultas", faculties, previousFaculty);
            setCatalogFilterOptions(dateFilter, "Semua Tanggal",
                    List.of("Bulan Ini", "Bulan Depan"), previousDate);
            setCatalogFilterOptions(categoryFilter, "Semua Kategori", categories, previousCategory);
        } finally {
            updatingCatalogFilters = false;
        }
        refreshCatalogRows();
    }

    private void refreshCatalogRows() {
        if (catalogRows == null) {
            return;
        }
        catalogRows.removeAll();
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        String faculty = (String) facultyFilter.getSelectedItem();
        String dateRange = (String) dateFilter.getSelectedItem();
        String category = (String) categoryFilter.getSelectedItem();
        List<Seminar> matching = portalService.discoverableSeminars(participant.id()).stream()
                .filter(seminar -> faculty == null || faculty.equals("Semua Fakultas")
                        || seminar.faculty().equals(faculty))
                .filter(seminar -> category == null || category.equals("Semua Kategori")
                        || safe(seminar.theme()).equals(category))
                .filter(seminar -> matchesCatalogDate(seminar.date(), dateRange))
                .filter(seminar -> query.isEmpty()
                        || seminar.title().toLowerCase(Locale.ROOT).contains(query)
                        || safe(seminar.theme()).toLowerCase(Locale.ROOT).contains(query)
                        || seminar.faculty().toLowerCase(Locale.ROOT).contains(query)
                        || seminar.location().toLowerCase(Locale.ROOT).contains(query))
                .toList();
        catalogCount.setText(matching.size() + " seminar tersedia");
        if (matching.isEmpty()) {
            catalogRows.setLayout(new BorderLayout());
            catalogRows.add(emptyState("Seminar yang cocok tidak ditemukan."), BorderLayout.CENTER);
        } else {
            catalogRows.setLayout(new GridLayout(0, 4, 12, 12));
            matching.forEach(seminar -> catalogRows.add(createSeminarCard(seminar)));
        }
        catalogRows.revalidate();
        catalogRows.repaint();
    }

    private JPanel createSeminarCard(Seminar seminar) {
        JPanel card = new CatalogSeminarCardPanel();
        card.add(catalogPoster(seminar.posterResource()), BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(6, 9, 7, 9));
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        String categoryText = safe(seminar.theme()).isBlank()
                ? seminar.faculty() : seminar.theme();
        JLabel category = new JLabel("<html><div style='width:220px;text-align:center'>"
                + escapeHtml(categoryText) + "</div></html>", SwingConstants.CENTER);
        category.setOpaque(true);
        category.setBackground(Theme.PALE_BLUE);
        category.setForeground(Theme.NAVY);
        category.setFont(new Font("Segoe UI", Font.BOLD, 9));
        category.setBorder(BorderFactory.createEmptyBorder(4, 7, 4, 7));
        category.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(category);
        content.add(Box.createVerticalStrut(5));

        JLabel title = new JLabel("<html><div style='width:220px;text-align:center'>"
                + escapeHtml(seminar.title()) + "</div></html>");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(Theme.NAVY_DARK);
        title.setOpaque(true);
        title.setBackground(new Color(241, 247, 252));
        title.setBorder(BorderFactory.createCompoundBorder(
                new RoundedLineBorder(Theme.PALE_BLUE, 10),
                BorderFactory.createEmptyBorder(7, 7, 7, 7)));
        title.setHorizontalAlignment(SwingConstants.CENTER);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(5));

        JPanel metadata = new JPanel();
        metadata.setOpaque(false);
        metadata.setLayout(new BoxLayout(metadata, BoxLayout.Y_AXIS));
        JLabel date = bodyLabel("▣  " + formatDate(seminar.date()));
        JLabel time = bodyLabel("◷  " + timeRange(seminar));
        JLabel location = bodyLabel("<html><div style='width:220px;text-align:center'>⌖  "
                + escapeHtml(seminar.location()) + "</div></html>");
        JLabel quota = bodyLabel("♙  Kuota: "
                + portalService.activeRegistrationCount(seminar.id()) + " / " + seminar.quota());
        List<JLabel> metadataRows = List.of(date, time, location, quota);
        for (int index = 0; index < metadataRows.size(); index++) {
            JLabel item = metadataRows.get(index);
            item.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            item.setHorizontalAlignment(SwingConstants.CENTER);
            item.setAlignmentX(Component.CENTER_ALIGNMENT);
            metadata.add(item);
            if (index < metadataRows.size() - 1) {
                metadata.add(Box.createVerticalStrut(1));
            }
        }
        content.add(metadata);
        content.add(Box.createVerticalStrut(2));

        JButton detail = primaryButton("Lihat Detail  →");
        detail.setFont(new Font("Segoe UI", Font.BOLD, 11));
        detail.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        detail.setPreferredSize(new Dimension(128, 30));
        detail.setAlignmentX(Component.CENTER_ALIGNMENT);
        detail.addActionListener(event -> openDetail(seminar));
        content.add(detail);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JComponent catalogPoster(String posterPath) {
        if (posterPath == null || posterPath.isBlank()) {
            return catalogPosterPlaceholder();
        }
        try {
            BufferedImage image = ImageIO.read(Path.of(posterPath).toFile());
            if (image == null) {
                throw new IOException("Format poster tidak dapat dibaca.");
            }
            return new CatalogPosterPanel(image);
        } catch (IOException | RuntimeException exception) {
            return catalogPosterPlaceholder();
        }
    }

    private JLabel catalogPosterPlaceholder() {
        JLabel placeholder = new JLabel("Poster tidak tersedia", SwingConstants.CENTER);
        placeholder.setOpaque(true);
        placeholder.setBackground(new Color(235, 240, 244));
        placeholder.setForeground(Theme.MUTED);
        placeholder.setPreferredSize(new Dimension(220, 84));
        return placeholder;
    }

    private void openDetail(Seminar seminar) {
        selectedSeminar = seminar;
        renderDetail();
        showPage(DETAIL);
    }

    private void renderDetail() {
        detailBody.removeAll();
        if (selectedSeminar == null) {
            detailBody.add(emptyState("Pilih seminar untuk melihat detail."), BorderLayout.CENTER);
            return;
        }
        Seminar seminar = seminarRepository.findAll().stream()
                .filter(item -> item.id().equals(selectedSeminar.id()))
                .findFirst().orElse(selectedSeminar);
        selectedSeminar = seminar;

        JPanel breadcrumb = new JPanel(new BorderLayout(12, 0));
        breadcrumb.setOpaque(false);
        JLabel breadcrumbLabel = bodyLabel("Daftar Seminar  /  Detail Seminar");
        breadcrumb.add(breadcrumbLabel, BorderLayout.WEST);
        JButton back = primaryButton("←  Kembali ke Daftar Seminar");
        back.setFont(new Font("Segoe UI", Font.BOLD, 12));
        back.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        back.addActionListener(event -> showPage(CATALOG));
        breadcrumb.add(back, BorderLayout.EAST);
        detailBody.add(breadcrumb, BorderLayout.NORTH);

        long registeredCount = portalService.activeRegistrationCount(seminar.id());
        int availableSeats = Math.max(0, seminar.quota() - (int) registeredCount);
        JPanel hero = new JPanel(new BorderLayout(18, 0));
        hero.setBackground(Theme.NAVY_DARK);
        hero.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 18));
        hero.setPreferredSize(new Dimension(0, 205));
        JPanel heroText = new JPanel();
        heroText.setOpaque(false);
        heroText.setLayout(new BoxLayout(heroText, BoxLayout.Y_AXIS));
        String categoryText = safe(seminar.theme()).isBlank()
                ? seminar.faculty() : seminar.theme();
        JLabel category = new JLabel(categoryText);
        category.setOpaque(true);
        category.setBackground(Theme.PALE_BLUE);
        category.setForeground(Theme.NAVY);
        category.setBorder(BorderFactory.createEmptyBorder(4, 9, 4, 9));
        category.setFont(new Font("Segoe UI", Font.BOLD, 11));
        category.setAlignmentX(Component.LEFT_ALIGNMENT);
        heroText.add(category);
        heroText.add(Box.createVerticalStrut(8));
        JLabel title = new JLabel("<html><div style='width:620px'>"
                + escapeHtml(seminar.title()) + "</div></html>");
        title.setFont(new Font("Segoe UI", Font.BOLD, 27));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        heroText.add(title);
        heroText.add(Box.createVerticalStrut(6));
        String description = safe(seminar.description()).isBlank()
                ? "Informasi lengkap seminar dan pendaftaran peserta."
                : safe(seminar.description());
        JLabel subtitle = bodyLabel("<html><div style='width:620px'>"
                + escapeHtml(description) + "</div></html>");
        subtitle.setForeground(new Color(220, 236, 247));
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        heroText.add(subtitle);
        heroText.add(Box.createVerticalGlue());
        JPanel heroMetadata = new JPanel(new GridLayout(1, 4, 12, 0));
        heroMetadata.setOpaque(false);
        heroMetadata.add(detailMeta("Tanggal", formatDate(seminar.date()), true));
        heroMetadata.add(detailMeta("Waktu", timeRange(seminar), true));
        heroMetadata.add(detailMeta("Lokasi", seminar.location(), true));
        heroMetadata.add(detailMeta(
                "Kuota Tersedia", availableSeats + " / " + seminar.quota(), true));
        heroText.add(Box.createVerticalStrut(10));
        heroText.add(heroMetadata);
        hero.add(heroText, BorderLayout.CENTER);

        JComponent poster = catalogPoster(seminar.posterResource());
        poster.setPreferredSize(new Dimension(330, 169));
        hero.add(poster, BorderLayout.EAST);

        JPanel lower = new JPanel(new GridBagLayout());
        lower.setOpaque(false);
        JPanel information = new JPanel();
        information.setOpaque(false);
        information.setLayout(new BoxLayout(information, BoxLayout.Y_AXIS));
        JPanel about = whiteCard(new BorderLayout(0, 9));
        about.add(sectionTitle("Tentang Seminar"), BorderLayout.NORTH);
        JLabel aboutText = bodyLabel("<html><div style='width:560px;line-height:1.5'>"
                + escapeHtml(description) + "</div></html>");
        about.add(aboutText, BorderLayout.CENTER);
        information.add(about);
        information.add(Box.createVerticalStrut(12));

        JPanel additionalInfo = whiteCard(new BorderLayout(0, 10));
        additionalInfo.add(sectionTitle("Informasi Seminar"), BorderLayout.NORTH);
        JPanel infoRows = new JPanel(new GridLayout(0, 2, 12, 8));
        infoRows.setOpaque(false);
        infoRows.add(detailMeta("Fakultas", seminar.faculty()));
        infoRows.add(detailMeta("Kategori", categoryText));
        infoRows.add(detailMeta("Pendaftaran Dibuka",
                formatDateOrDash(seminar.registrationOpen())));
        infoRows.add(detailMeta("Pendaftaran Ditutup",
                formatDateOrDash(seminar.registrationClose())));
        additionalInfo.add(infoRows, BorderLayout.CENTER);
        information.add(additionalInfo);

        JPanel registration = whiteCard(new BorderLayout(0, 10));
        JLabel registrationStatus = new JLabel("", SwingConstants.CENTER);
        registrationStatus.setOpaque(true);
        registrationStatus.setBackground(new Color(235, 231, 220));
        registrationStatus.setForeground(Theme.TEXT);
        registrationStatus.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
        registration.add(registrationStatus, BorderLayout.NORTH);
        JPanel registrationDetails = new JPanel();
        registrationDetails.setOpaque(false);
        registrationDetails.setLayout(new BoxLayout(registrationDetails, BoxLayout.Y_AXIS));
        registrationDetails.add(sectionTitle("Pendaftaran"));
        registrationDetails.add(Box.createVerticalStrut(10));
        registrationDetails.add(detailMeta("Batas Pendaftaran",
                seminar.registrationClose() == null
                        ? "Belum ditentukan"
                        : formatDate(seminar.registrationClose()) + ", 23.59 WIB"));
        registrationDetails.add(Box.createVerticalStrut(10));
        registrationDetails.add(detailMeta("Kuota Tersedia",
                availableSeats + " dari " + seminar.quota() + " peserta"));
        registrationDetails.add(Box.createVerticalStrut(10));
        String eligibility = seminar.targetMode() == null
                || seminar.targetMode().equalsIgnoreCase("Semua Fakultas")
                ? "Terbuka untuk seluruh fakultas."
                : seminar.targetFaculties() == null || seminar.targetFaculties().isEmpty()
                        ? "Belum ada fakultas yang ditentukan."
                        : "Khusus: " + String.join(", ", seminar.targetFaculties());
        registrationDetails.add(detailMeta("Persyaratan", eligibility));
        registration.add(registrationDetails, BorderLayout.CENTER);
        detailAvailability = bodyLabel("");
        detailAvailability.setForeground(Theme.MUTED);
        detailAvailability.setAlignmentX(Component.LEFT_ALIGNMENT);
        registrationDetails.add(Box.createVerticalStrut(10));
        registrationDetails.add(detailAvailability);
        detailRegisterButton = primaryButton("Daftar Sekarang  →");
        detailRegisterButton.setAlignmentX(LEFT_ALIGNMENT);
        detailRegisterButton.addActionListener(event -> registerForSelectedSeminar());
        registration.add(detailRegisterButton, BorderLayout.SOUTH);

        GridBagConstraints informationConstraints = new GridBagConstraints();
        informationConstraints.gridx = 0;
        informationConstraints.gridy = 0;
        informationConstraints.weightx = 1.8;
        informationConstraints.weighty = 1;
        informationConstraints.fill = GridBagConstraints.BOTH;
        informationConstraints.insets = new Insets(0, 0, 0, 8);
        lower.add(information, informationConstraints);
        GridBagConstraints registrationConstraints = new GridBagConstraints();
        registrationConstraints.gridx = 1;
        registrationConstraints.gridy = 0;
        registrationConstraints.weightx = 1;
        registrationConstraints.weighty = 1;
        registrationConstraints.fill = GridBagConstraints.BOTH;
        registrationConstraints.insets = new Insets(0, 8, 0, 0);
        lower.add(registration, registrationConstraints);

        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setOpaque(false);
        content.add(hero, BorderLayout.NORTH);
        content.add(lower, BorderLayout.CENTER);
        detailBody.add(content, BorderLayout.CENTER);
        detailBody.add(createCatalogReminder(), BorderLayout.SOUTH);
        detailRegistrationStatus = registrationStatus;
        updateDetailRegistrationState();
        detailBody.revalidate();
        detailBody.repaint();
    }

    private JPanel detailMeta(String label, String value) {
        return detailMeta(label, value, false);
    }

    private JPanel detailMeta(String label, String value, boolean light) {
        JPanel item = new JPanel();
        item.setOpaque(false);
        item.setLayout(new BoxLayout(item, BoxLayout.Y_AXIS));
        JLabel labelText = bodyLabel(label);
        labelText.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        labelText.setForeground(light ? new Color(190, 211, 231) : Theme.MUTED);
        JLabel valueText = bodyLabel("<html><div style='width:180px'>"
                + escapeHtml(value) + "</div></html>");
        valueText.setFont(new Font("Segoe UI", Font.BOLD, 12));
        valueText.setForeground(light ? Color.WHITE : Theme.TEXT);
        item.add(labelText);
        item.add(Box.createVerticalStrut(3));
        item.add(valueText);
        return item;
    }

    private void updateDetailRegistrationState() {
        if (selectedSeminar == null || detailRegisterButton == null || detailAvailability == null) {
            return;
        }
        boolean registered = portalService.isRegistered(participant.id(), selectedSeminar.id());
        String reason = portalService.registrationUnavailableReason(participant.id(), selectedSeminar.id());
        if (registered) {
            detailRegisterButton.setText("Sudah Terdaftar");
            detailRegisterButton.setEnabled(false);
            detailAvailability.setText("<html><div style='width:260px'>"
                    + "Pendaftaran Anda tercatat. Status kehadiran akan diperbarui oleh Admin."
                    + "</div></html>");
            if (detailRegistrationStatus != null) {
                detailRegistrationStatus.setText("Status Pendaftaran: Terdaftar");
                detailRegistrationStatus.setBackground(new Color(220, 241, 225));
            }
        } else if (reason != null) {
            detailRegisterButton.setText("Pendaftaran Tidak Tersedia");
            detailRegisterButton.setEnabled(false);
            detailAvailability.setText("<html><div style='width:260px'>"
                    + escapeHtml(reason) + "</div></html>");
            if (detailRegistrationStatus != null) {
                detailRegistrationStatus.setText("Status Pendaftaran: Tidak Tersedia");
                detailRegistrationStatus.setBackground(new Color(250, 231, 231));
            }
        } else {
            detailRegisterButton.setText("Daftar Sekarang  →");
            detailRegisterButton.setEnabled(true);
            detailAvailability.setText("<html><div style='width:260px'>"
                    + "Pendaftaran sedang dibuka.</div></html>");
            if (detailRegistrationStatus != null) {
                detailRegistrationStatus.setText("Status Pendaftaran: Belum Terdaftar");
                detailRegistrationStatus.setBackground(new Color(235, 231, 220));
            }
        }
    }

    private void registerForSelectedSeminar() {
        if (selectedSeminar == null) {
            return;
        }
        String unavailableReason = portalService.registrationUnavailableReason(
                participant.id(), selectedSeminar.id());
        if (unavailableReason != null) {
            showError(unavailableReason);
            updateDetailRegistrationState();
            return;
        }
        showRegistrationForm();
    }

    private void showRegistrationForm() {
        Seminar seminar = selectedSeminar;
        if (seminar == null) {
            return;
        }
        JDialog dialog = new JDialog(this, "Formulir Pendaftaran Seminar", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Formulir Pendaftaran Seminar");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(Theme.NAVY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.add(title);
        heading.add(Box.createVerticalStrut(5));
        JLabel sectionDescription = bodyLabel("Periksa kembali identitas Anda sebelum mengirim pendaftaran.");
        sectionDescription.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sectionDescription.setForeground(Theme.MUTED);
        sectionDescription.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.add(sectionDescription);
        heading.add(Box.createVerticalStrut(10));
        JPanel seminarSummary = new JPanel(new BorderLayout());
        seminarSummary.setBackground(Theme.PALE_BLUE);
        seminarSummary.setBorder(BorderFactory.createCompoundBorder(
                new RoundedLineBorder(new Color(190, 215, 233), 14),
                BorderFactory.createEmptyBorder(9, 12, 9, 12)));
        JLabel seminarTitle = bodyLabel("<html><div style='width:540px'>Seminar: "
                + escapeHtml(seminar.title()) + "</div></html>");
        seminarTitle.setFont(Theme.BODY_BOLD);
        seminarTitle.setForeground(Theme.NAVY);
        seminarSummary.add(seminarTitle, BorderLayout.CENTER);
        heading.add(seminarSummary);
        content.add(heading, BorderLayout.NORTH);

        JPanel identityForm = new JPanel(new GridBagLayout());
        identityForm.setBackground(Color.WHITE);
        identityForm.setBorder(BorderFactory.createCompoundBorder(
                new RoundedLineBorder(Theme.BORDER, 14),
                BorderFactory.createEmptyBorder(14, 14, 2, 14)));
        addRegistrationIdentityField(identityForm, 0, 0, 2, "Nama Lengkap", participant.name());
        addRegistrationIdentityField(
                identityForm, 0, 1, 1, "NIM", participant.identityNumber());
        addRegistrationIdentityField(
                identityForm, 1, 1, 1, "Email", participant.email());
        addRegistrationIdentityField(
                identityForm, 0, 2, 1, "Fakultas", participant.institution());
        addRegistrationIdentityField(
                identityForm, 1, 2, 1, "Program Studi", participant.studyProgram());
        JPanel identityPanel = new JPanel(new BorderLayout(0, 8));
        identityPanel.setOpaque(false);
        identityPanel.add(sectionTitle("Data Mahasiswa"), BorderLayout.NORTH);
        identityPanel.add(identityForm, BorderLayout.CENTER);
        content.add(identityPanel, BorderLayout.CENTER);

        JCheckBox consent = new JCheckBox(
                "Saya menyatakan data pendaftaran di atas sudah benar.");
        consent.setOpaque(false);
        consent.setFont(Theme.BODY);
        consent.setForeground(Theme.TEXT);
        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));
        actions.add(consent);
        JLabel profileNote = bodyLabel(
                "Data nama, NIM, fakultas, dan program studi hanya dapat diperbarui melalui Profil.");
        profileNote.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        profileNote.setForeground(Theme.MUTED);
        profileNote.setAlignmentX(Component.LEFT_ALIGNMENT);
        actions.add(profileNote);
        JButton editProfile = linkButton("Buka Halaman Profil");
        editProfile.setAlignmentX(Component.LEFT_ALIGNMENT);
        editProfile.addActionListener(event -> {
            dialog.dispose();
            showPage(PROFILE);
        });
        actions.add(editProfile);
        actions.add(Box.createVerticalStrut(8));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton cancel = secondaryButton("Batal");
        cancel.setPreferredSize(new Dimension(100, 38));
        cancel.addActionListener(event -> dialog.dispose());
        JButton confirm = primaryButton("Konfirmasi Pendaftaran");
        confirm.setPreferredSize(new Dimension(220, 38));
        confirm.setEnabled(false);
        consent.addActionListener(event -> confirm.setEnabled(consent.isSelected()));
        confirm.addActionListener(event -> {
            try {
                portalService.register(participant.id(), seminar.id());
                dialog.dispose();
                refreshAll();
                updateDetailRegistrationState();
                showPage(HISTORY);
                JOptionPane.showMessageDialog(this,
                        "Pendaftaran berhasil disimpan dan muncul pada Riwayat Pendaftaran.",
                        "Pendaftaran Berhasil", JOptionPane.INFORMATION_MESSAGE);
            } catch (IllegalArgumentException | IllegalStateException exception) {
                JOptionPane.showMessageDialog(dialog, exception.getMessage(),
                        "Pendaftaran Gagal", JOptionPane.ERROR_MESSAGE);
                updateDetailRegistrationState();
            }
        });
        buttons.add(cancel);
        buttons.add(confirm);
        actions.add(buttons);
        content.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.setMinimumSize(new Dimension(620, 500));
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void addRegistrationIdentityField(
            JPanel form, int column, int row, int columnSpan, String title, String value) {
        JPanel field = new JPanel();
        field.setOpaque(false);
        field.setLayout(new BoxLayout(field, BoxLayout.Y_AXIS));
        JLabel label = new JLabel(title);
        label.setFont(Theme.BODY_BOLD);
        label.setForeground(Theme.TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.add(label);
        field.add(Box.createVerticalStrut(5));
        JTextField valueField = new RoundedTextField(value);
        valueField.setFont(Theme.BODY);
        valueField.setEditable(false);
        valueField.setFocusable(false);
        valueField.setOpaque(false);
        valueField.setBackground(new Color(245, 248, 252));
        valueField.setBorder(BorderFactory.createCompoundBorder(
                new RoundedLineBorder(Theme.BORDER, 12),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        valueField.setPreferredSize(new Dimension(220, 40));
        valueField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        field.add(valueField);

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = column;
        constraints.gridy = row;
        constraints.gridwidth = columnSpan;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, column == 0 ? 0 : 8, 12,
                columnSpan == 2 ? 0 : 8);
        form.add(field, constraints);
    }

    private void initializeHistory() {
        historyPage.setBackground(Theme.BACKGROUND);
        historyPage.setBorder(BorderFactory.createEmptyBorder(18, 30, 0, 30));

        JPanel hero = new WelcomeBannerPanel(loadRequiredImage("/images/image(4).png"));
        hero.setPreferredSize(new Dimension(0, 208));
        JPanel introduction = new JPanel();
        introduction.setOpaque(false);
        introduction.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 14));
        introduction.setLayout(new BoxLayout(introduction, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("<html>Riwayat<br>Pendaftaran</html>");
        title.setFont(new Font("Segoe UI", Font.BOLD, 29));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        introduction.add(title);
        introduction.add(Box.createVerticalStrut(8));
        JLabel description = bodyLabel("Pantau semua seminar yang pernah Anda ikuti.");
        description.setForeground(new Color(220, 236, 247));
        description.setAlignmentX(Component.LEFT_ALIGNMENT);
        introduction.add(description);
        GridBagConstraints heroContent = new GridBagConstraints();
        heroContent.gridx = 0;
        heroContent.gridy = 0;
        heroContent.weightx = 1;
        heroContent.weighty = 1;
        heroContent.fill = GridBagConstraints.BOTH;
        hero.add(introduction, heroContent);

        historySearchField.setFont(Theme.BODY);
        historySearchField.setBackground(Color.WHITE);
        historySearchField.setBorder(BorderFactory.createCompoundBorder(
                new RoundedLineBorder(Theme.BORDER, 14),
                BorderFactory.createEmptyBorder(7, 36, 7, 10)));
        historySearchField.setOpaque(false);
        historySearchField.setMinimumSize(new Dimension(120, 40));
        historySearchField.setPreferredSize(new Dimension(300, 40));
        historySearchField.setToolTipText("Cari nama seminar");
        historySearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                refreshHistory();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                refreshHistory();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                refreshHistory();
            }
        });
        historyStatusFilter.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        historyStatusFilter.setBackground(Color.WHITE);
        historyStatusFilter.setPreferredSize(new Dimension(190, 40));
        historyStatusFilter.addActionListener(event -> refreshHistory());
        JPanel filters = new JPanel(new GridBagLayout());
        filters.setOpaque(false);
        addCatalogControl(filters, historySearchField, 0, 0, 300,
                GridBagConstraints.HORIZONTAL);
        addCatalogControl(filters, historyStatusFilter, 1, 0, 190,
                GridBagConstraints.HORIZONTAL);

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(hero);
        header.add(Box.createVerticalStrut(12));
        header.add(filters);
        historyPage.add(header, BorderLayout.NORTH);

        historyBody.setOpaque(false);
        historyBody.setLayout(new BoxLayout(historyBody, BoxLayout.Y_AXIS));
        historySummaryCards.setOpaque(false);
        historySummaryCards.setPreferredSize(new Dimension(0, 88));
        historySummaryCards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));
        historySummaryCards.setAlignmentX(Component.LEFT_ALIGNMENT);
        historyBody.add(historySummaryCards);
        historyBody.add(Box.createVerticalStrut(14));

        historyTableCard.setBackground(Color.WHITE);
        historyTableCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(10, 12, 12, 12)));
        historyTableCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel tableTitle = sectionTitle("Tabel Riwayat");
        historyTableCard.add(tableTitle, BorderLayout.NORTH);
        historyResults.setOpaque(false);
        historyTableCard.add(historyResults, BorderLayout.CENTER);
        historyBody.add(historyTableCard);
        historyPage.add(createCatalogReminder(), BorderLayout.SOUTH);

        historyTable.setRowHeight(38);
        historyTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        historyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        historyTable.setFillsViewportHeight(true);
        historyTable.setShowVerticalLines(false);
        historyTable.setGridColor(new Color(226, 231, 236));
        historyTable.setSelectionBackground(Theme.PALE_BLUE);
        historyTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        historyTable.getTableHeader().setBackground(new Color(245, 247, 249));
        historyTable.getTableHeader().setForeground(Theme.TEXT);
        historyTable.getTableHeader().setPreferredSize(new Dimension(0, 34));
        historyTable.getTableHeader().setReorderingAllowed(false);
        historyTable.getColumnModel().getColumn(4).setPreferredWidth(130);
        historyTable.getColumnModel().getColumn(4).setCellRenderer(
                (table, value, isSelected, hasFocus, row, column) -> {
                    JButton action = new JButton(String.valueOf(value));
                    action.setFont(new Font("Segoe UI", Font.BOLD, 10));
                    action.setForeground(Color.WHITE);
                    action.setBackground(Theme.NAVY);
                    action.setFocusPainted(false);
                    action.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                    return action;
                });
        historyTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event) {
                int row = historyTable.rowAtPoint(event.getPoint());
                int column = historyTable.columnAtPoint(event.getPoint());
                if (row >= 0 && column == 4) {
                    ParticipantRegistration registration =
                            displayedHistoryRegistrations.get(historyTable.convertRowIndexToModel(row));
                    seminarRepository.findAll().stream()
                            .filter(seminar -> seminar.id().equals(registration.seminarId()))
                            .findFirst()
                            .ifPresent(StudentHomeFrame.this::openDetail);
                }
            }
        });
    }

    private void refreshHistory() {
        historyModel.setRowCount(0);
        Map<String, Seminar> seminars = seminarRepository.findAll().stream()
                .collect(Collectors.toMap(Seminar::id, item -> item, (first, ignored) -> first));
        List<ParticipantRegistration> registrations = portalService.registrationsFor(participant.id())
                .stream()
                .sorted(Comparator.comparing(ParticipantRegistration::registeredAt).reversed())
                .toList();
        long activeCount = registrations.stream()
                .filter(registration -> registration.attendanceStatus() != AttendanceStatus.CANCELLED)
                .count();
        long completedCount = registrations.stream()
                .filter(registration -> registration.attendanceStatus() != AttendanceStatus.CANCELLED)
                .filter(registration -> seminars.containsKey(registration.seminarId()))
                .filter(registration -> seminars.get(registration.seminarId()).status()
                        == SeminarStatus.COMPLETED)
                .count();
        long cancelledCount = registrations.stream()
                .filter(registration -> registration.attendanceStatus() == AttendanceStatus.CANCELLED)
                .count();
        historySummaryCards.removeAll();
        historySummaryCards.add(summaryCard("Seminar Terdaftar",
                Long.toString(activeCount), "Aktif diikuti", "▦",
                Theme.PALE_BLUE, new Color(197, 221, 239)));
        historySummaryCards.add(summaryCard("Seminar Selesai",
                Long.toString(completedCount), "Telah diselesaikan", "✓",
                new Color(226, 241, 229), new Color(196, 226, 202)));
        historySummaryCards.add(summaryCard("Seminar Dibatalkan",
                Long.toString(cancelledCount), "Batal diikuti", "✕",
                new Color(250, 231, 231), new Color(240, 207, 207)));

        String query = historySearchField.getText().trim().toLowerCase(Locale.ROOT);
        String selectedStatus = (String) historyStatusFilter.getSelectedItem();
        displayedHistoryRegistrations.clear();
        for (ParticipantRegistration registration : registrations) {
            Seminar seminar = seminars.get(registration.seminarId());
            String title = seminar == null ? registration.seminarId() : seminar.title();
            String status = registration.attendanceStatus().getLabel();
            if (!query.isEmpty() && !title.toLowerCase(Locale.ROOT).contains(query)) {
                continue;
            }
            if (selectedStatus != null && !selectedStatus.equals("Semua Status")
                    && !selectedStatus.equals(status)) {
                continue;
            }
            displayedHistoryRegistrations.add(registration);
            historyModel.addRow(new Object[]{
                    title,
                    SHORT_DATE_FORMAT.format(registration.registeredAt()),
                    seminar == null || seminar.date() == null
                            ? "-" : SHORT_DATE_FORMAT.format(seminar.date()),
                    status,
                    "Lihat Detail  →"
            });
        }
        historyResults.removeAll();
        if (registrations.isEmpty()) {
            historyResults.add(emptyState("Belum ada riwayat pendaftaran seminar."),
                    BorderLayout.CENTER);
        } else if (historyModel.getRowCount() == 0) {
            historyResults.add(emptyState("Tidak ada riwayat yang sesuai dengan pencarian."),
                    BorderLayout.CENTER);
        } else {
            JScrollPane tableScroll = new JScrollPane(historyTable);
            tableScroll.setBorder(BorderFactory.createEmptyBorder());
            tableScroll.setPreferredSize(new Dimension(0, 220));
            historyResults.add(tableScroll, BorderLayout.CENTER);
        }
        historySummaryCards.revalidate();
        historyResults.revalidate();
        historyBody.revalidate();
        historyPage.revalidate();
        historyBody.repaint();
    }

    private void initializeCertificates() {
        certificatesPage.setBorder(BorderFactory.createEmptyBorder(18, 30, 0, 30));

        JPanel hero = new WelcomeBannerPanel(loadRequiredImage("/images/image(4).png"));
        hero.setPreferredSize(new Dimension(0, 208));
        JPanel introduction = new JPanel();
        introduction.setOpaque(false);
        introduction.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 14));
        introduction.setLayout(new BoxLayout(introduction, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Sertifikat Saya");
        title.setFont(new Font("Segoe UI", Font.BOLD, 29));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        introduction.add(title);
        introduction.add(Box.createVerticalStrut(8));
        JLabel description = bodyLabel(
                "<html><div style='width:350px'>Akses dan unduh sertifikat seminar "
                        + "yang telah Anda selesaikan.</div></html>");
        description.setForeground(new Color(220, 236, 247));
        description.setAlignmentX(Component.LEFT_ALIGNMENT);
        introduction.add(description);
        GridBagConstraints heroContent = new GridBagConstraints();
        heroContent.gridx = 0;
        heroContent.gridy = 0;
        heroContent.weightx = 1;
        heroContent.weighty = 1;
        heroContent.fill = GridBagConstraints.BOTH;
        hero.add(introduction, heroContent);

        certificatesSearchField.setFont(Theme.BODY);
        certificatesSearchField.setBackground(Color.WHITE);
        certificatesSearchField.setBorder(BorderFactory.createCompoundBorder(
                new RoundedLineBorder(Theme.BORDER, 14),
                BorderFactory.createEmptyBorder(7, 36, 7, 10)));
        certificatesSearchField.setOpaque(false);
        certificatesSearchField.setMinimumSize(new Dimension(120, 40));
        certificatesSearchField.setPreferredSize(new Dimension(300, 40));
        certificatesSearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                refreshCertificates();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                refreshCertificates();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                refreshCertificates();
            }
        });
        certificatesYearFilter.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        certificatesYearFilter.setBackground(Color.WHITE);
        certificatesYearFilter.setPreferredSize(new Dimension(150, 40));
        certificatesSeminarFilter.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        certificatesSeminarFilter.setBackground(Color.WHITE);
        certificatesSeminarFilter.setPreferredSize(new Dimension(250, 40));
        ActionListener filterListener = event -> {
            if (!updatingCertificateFilters) {
                refreshCertificates();
            }
        };
        certificatesYearFilter.addActionListener(filterListener);
        certificatesSeminarFilter.addActionListener(filterListener);

        JPanel filters = new JPanel(new GridBagLayout());
        filters.setOpaque(false);
        filters.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
        addCatalogControl(filters, certificatesSearchField, 0, 0, 300,
                GridBagConstraints.HORIZONTAL);
        addCatalogControl(filters, certificatesYearFilter, 1, 0, 150,
                GridBagConstraints.HORIZONTAL);
        addCatalogControl(filters, certificatesSeminarFilter, 2, 0, 250,
                GridBagConstraints.HORIZONTAL);

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(hero);
        header.add(Box.createVerticalStrut(12));
        header.add(filters);
        certificatesPage.add(header, BorderLayout.NORTH);
        certificatesPage.add(createCatalogReminder(), BorderLayout.SOUTH);
    }

    private void refreshCertificates() {
        certificatesBody.removeAll();
        Map<String, Seminar> seminars = seminarRepository.findAll().stream()
                .collect(Collectors.toMap(Seminar::id, item -> item, (first, ignored) -> first));
        List<CertificateRecord> certificates = portalService.certificatesFor(participant.id())
                .stream()
                .sorted(Comparator.comparing(CertificateRecord::issuedAt).reversed())
                .toList();
        Object previousYear = certificatesYearFilter.getSelectedItem();
        Object previousSeminar = certificatesSeminarFilter.getSelectedItem();
        List<String> years = certificates.stream()
                .map(certificate -> Integer.toString(certificate.issuedAt().getYear()))
                .distinct()
                .sorted(Comparator.reverseOrder())
                .toList();
        List<String> seminarTitles = certificates.stream()
                .map(certificate -> {
                    Seminar seminar = seminars.get(certificate.seminarId());
                    return seminar == null ? certificate.seminarId() : seminar.title();
                })
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
        updatingCertificateFilters = true;
        try {
            setCatalogFilterOptions(certificatesYearFilter, "Semua Tahun", years, previousYear);
            setCatalogFilterOptions(
                    certificatesSeminarFilter, "Semua Seminar", seminarTitles, previousSeminar);
        } finally {
            updatingCertificateFilters = false;
        }

        String query = certificatesSearchField.getText().trim().toLowerCase(Locale.ROOT);
        String selectedYear = (String) certificatesYearFilter.getSelectedItem();
        String selectedSeminar = (String) certificatesSeminarFilter.getSelectedItem();
        List<CertificateRecord> matching = certificates.stream()
                .filter(certificate -> {
                    Seminar seminar = seminars.get(certificate.seminarId());
                    String title = seminar == null ? certificate.seminarId() : seminar.title();
                    return query.isEmpty()
                            || title.toLowerCase(Locale.ROOT).contains(query)
                            || certificate.certificateNumber().toLowerCase(Locale.ROOT).contains(query);
                })
                .filter(certificate -> selectedYear == null || selectedYear.equals("Semua Tahun")
                        || selectedYear.equals(Integer.toString(certificate.issuedAt().getYear())))
                .filter(certificate -> {
                    Seminar seminar = seminars.get(certificate.seminarId());
                    String title = seminar == null ? certificate.seminarId() : seminar.title();
                    return selectedSeminar == null || selectedSeminar.equals("Semua Seminar")
                            || selectedSeminar.equals(title);
                })
                .toList();

        if (certificates.isEmpty()) {
            certificatesBody.add(emptyState("Belum ada sertifikat yang diterbitkan untuk akun Anda."));
        } else if (matching.isEmpty()) {
            certificatesBody.add(emptyState("Tidak ada sertifikat yang sesuai dengan filter."));
        } else {
            for (CertificateRecord certificate : matching) {
                Seminar seminar = seminars.get(certificate.seminarId());
                certificatesBody.add(createCertificateCard(certificate,
                        seminar == null ? certificate.seminarId() : seminar.title()));
            }
        }
        certificatesBody.revalidate();
        certificatesBody.repaint();
    }

    private JPanel createCertificateCard(CertificateRecord certificate, String seminarTitle) {
        JPanel card = whiteCard(new BorderLayout(0, 10));
        JLabel thumbnail = new JLabel("", SwingConstants.CENTER);
        thumbnail.setOpaque(true);
        thumbnail.setBackground(new Color(245, 247, 249));
        thumbnail.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        thumbnail.setPreferredSize(new Dimension(270, 130));
        ImageIcon icon = null;
        try {
            icon = certificateThumbnail(certificate);
        } catch (IOException | InvalidPathException | IllegalStateException exception) {
            thumbnail.setText("Pratinjau gagal dimuat");
            thumbnail.setToolTipText(exception.getMessage());
        }
        if (icon == null && thumbnail.getText().isEmpty()) {
            thumbnail.setText("Pratinjau sertifikat tidak tersedia");
            thumbnail.setForeground(Theme.MUTED);
            thumbnail.setToolTipText("Gunakan tombol Lihat Sertifikat untuk membuka PDF.");
        } else if (icon != null) {
            thumbnail.setIcon(icon);
        }
        card.add(thumbnail, BorderLayout.NORTH);

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("<html><div style='width:300px'>"
                + escapeHtml(seminarTitle) + "</div></html>");
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(Theme.NAVY_DARK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        info.add(title);
        info.add(Box.createVerticalStrut(6));
        JLabel issued = bodyLabel("Tanggal Terbit: "
                + SHORT_DATE_FORMAT.format(certificate.issuedAt()));
        issued.setAlignmentX(Component.LEFT_ALIGNMENT);
        info.add(issued);
        JLabel number = bodyLabel("Nomor Sertifikat: " + certificate.certificateNumber());
        number.setAlignmentX(Component.LEFT_ALIGNMENT);
        info.add(number);
        info.add(Box.createVerticalStrut(6));
        JLabel validated = new JLabel("●  Tervalidasi");
        validated.setOpaque(true);
        validated.setBackground(Theme.PALE_BLUE);
        validated.setForeground(Theme.NAVY);
        validated.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
        validated.setAlignmentX(Component.LEFT_ALIGNMENT);
        info.add(validated);
        card.add(info, BorderLayout.CENTER);

        JPanel actions = new JPanel(new GridLayout(1, 2, 8, 0));
        actions.setOpaque(false);
        JButton preview = secondaryButton("Lihat Sertifikat");
        preview.addActionListener(event -> previewCertificate(certificate));
        JButton download = primaryButton("Unduh");
        download.addActionListener(event -> downloadCertificate(certificate));
        actions.add(preview);
        actions.add(download);
        card.add(actions, BorderLayout.SOUTH);
        card.setPreferredSize(new Dimension(330, 340));
        return card;
    }

    private ImageIcon certificateThumbnail(CertificateRecord certificate) throws IOException {
        ImageIcon cached = certificatePreviewCache.get(certificate.pdfPath());
        if (cached != null) {
            return cached;
        }
        Path pdf = Path.of(certificate.pdfPath());
        if (!Files.isRegularFile(pdf)) {
            return null;
        }
        BufferedImage image = certificatePdfService.renderPreview(Files.readAllBytes(pdf));
        double scale = Math.min(270d / image.getWidth(), 130d / image.getHeight());
        ImageIcon icon = new ImageIcon(image.getScaledInstance(
                Math.max(1, (int) (image.getWidth() * scale)),
                Math.max(1, (int) (image.getHeight() * scale)),
                java.awt.Image.SCALE_SMOOTH));
        certificatePreviewCache.put(certificate.pdfPath(), icon);
        return icon;
    }

    private void previewCertificate(CertificateRecord certificate) {
        Path pdf = Path.of(certificate.pdfPath());
        if (!Files.isRegularFile(pdf)) {
            showError("File sertifikat yang tersimpan tidak ditemukan.");
            return;
        }
        try {
            BufferedImage image = certificatePdfService.renderPreview(Files.readAllBytes(pdf));
            Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            int maxWidth = Math.max(1, screen.width - 120);
            int maxHeight = Math.max(1, screen.height - 180);
            double scale = Math.min(1d, Math.min(
                    maxWidth / (double) image.getWidth(), maxHeight / (double) image.getHeight()));
            ImageIcon icon = new ImageIcon(image.getScaledInstance(
                    (int) (image.getWidth() * scale), (int) (image.getHeight() * scale),
                    java.awt.Image.SCALE_SMOOTH));
            JLabel preview = new JLabel(icon, SwingConstants.CENTER);
            preview.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
            JOptionPane.showMessageDialog(this, new JScrollPane(preview),
                    "Sertifikat " + certificate.certificateNumber(), JOptionPane.PLAIN_MESSAGE);
        } catch (IOException | RuntimeException exception) {
            showError("Gagal membaca sertifikat: " + exception.getMessage());
        }
    }

    private void downloadCertificate(CertificateRecord certificate) {
        Path source = Path.of(certificate.pdfPath());
        if (!Files.isRegularFile(source)) {
            showError("File sertifikat yang tersimpan tidak ditemukan.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Sertifikat");
        chooser.setSelectedFile(source.getFileName().toFile());
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path destination = chooser.getSelectedFile().toPath();
        if (!destination.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            destination = destination.resolveSibling(destination.getFileName() + ".pdf");
        }
        if (source.toAbsolutePath().normalize().equals(destination.toAbsolutePath().normalize())) {
            JOptionPane.showMessageDialog(this, "File sertifikat sudah berada di lokasi tersebut.",
                    "Unduh Sertifikat", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
            JOptionPane.showMessageDialog(this, "Sertifikat berhasil disimpan:\n" + destination,
                    "Unduh Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException exception) {
            showError("Gagal menyimpan PDF: " + exception.getMessage());
        }
    }

    private void initializeProfile() {
        profilePage.setBackground(Theme.BACKGROUND);
        profilePage.setBorder(BorderFactory.createEmptyBorder(18, 30, 0, 30));

        JPanel hero = new JPanel(new BorderLayout(20, 0));
        hero.setOpaque(true);
        hero.setBackground(Theme.PALE_BLUE);
        hero.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BLUE),
                BorderFactory.createEmptyBorder(17, 23, 17, 17)));
        hero.setPreferredSize(new Dimension(0, 190));
        JPanel introduction = new JPanel();
        introduction.setOpaque(false);
        introduction.setLayout(new BoxLayout(introduction, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Profil Mahasiswa");
        title.setFont(new Font("Segoe UI", Font.BOLD, 29));
        title.setForeground(Theme.NAVY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        introduction.add(title);
        introduction.add(Box.createVerticalStrut(8));
        JLabel description = bodyLabel(
                "<html><div style='width:470px'>Kelola informasi profil Anda agar data "
                        + "tetap akurat.</div></html>");
        description.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        description.setAlignmentX(Component.LEFT_ALIGNMENT);
        introduction.add(description);
        hero.add(introduction, BorderLayout.CENTER);
        CampusImagePanel campusImage = new CampusImagePanel(
                "/images/image(4).png", Color.WHITE, 0f, Color.WHITE, 0f);
        campusImage.setPreferredSize(new Dimension(390, 172));
        hero.add(campusImage, BorderLayout.EAST);
        profilePage.add(hero, BorderLayout.NORTH);
        profilePage.add(createCatalogReminder(), BorderLayout.SOUTH);

        profileBody.setLayout(new GridBagLayout());
        JPanel identityCard = whiteCard(new BorderLayout(0, 10));
        identityCard.setBorder(BorderFactory.createCompoundBorder(
                new ProfileMotifBorder(),
                BorderFactory.createEmptyBorder(18, 16, 16, 16)));
        JPanel identity = new JPanel();
        identity.setOpaque(false);
        identity.setLayout(new BoxLayout(identity, BoxLayout.Y_AXIS));
        profileAvatar.setAlignmentX(Component.CENTER_ALIGNMENT);
        identity.add(profileAvatar);
        identity.add(Box.createVerticalStrut(8));
        profileDisplayName.setFont(new Font("Segoe UI", Font.BOLD, 21));
        profileDisplayName.setForeground(Theme.NAVY_DARK);
        profileDisplayName.setAlignmentX(Component.CENTER_ALIGNMENT);
        identity.add(profileDisplayName);
        identity.add(Box.createVerticalStrut(5));
        JLabel activeStatus = new JLabel("Mahasiswa Aktif");
        activeStatus.setOpaque(true);
        activeStatus.setBackground(new Color(220, 241, 225));
        activeStatus.setForeground(new Color(35, 112, 63));
        activeStatus.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        activeStatus.setAlignmentX(Component.CENTER_ALIGNMENT);
        identity.add(activeStatus);
        identity.add(Box.createVerticalStrut(12));
        for (JLabel label : List.of(
                profileDisplayNim, profileDisplayStudyProgram,
                profileDisplayFaculty, profileDisplayEmail)) {
            label.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            label.setForeground(Theme.TEXT);
            label.setAlignmentX(Component.CENTER_ALIGNMENT);
            identity.add(label);
            identity.add(Box.createVerticalStrut(4));
        }
        identityCard.add(identity, BorderLayout.CENTER);

        JPanel accountCard = whiteCard(new BorderLayout(0, 12));
        accountCard.setBorder(BorderFactory.createCompoundBorder(
                new ProfileMotifBorder(),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        accountCard.add(sectionTitle("Informasi Akun"), BorderLayout.NORTH);
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
        addProfileFormField(form, 0, 0, 2, "Nama Lengkap", profileName, true);
        addProfileFormField(form, 0, 1, 1, "NIM", profileNim, false);
        addProfileFormField(form, 1, 1, 1, "Email", profileEmail, true);
        addProfileFormField(form, 0, 2, 1, "Program Studi", profileStudyProgram, true);
        addProfileFormField(form, 1, 2, 1, "Fakultas", profileFaculty, true);
        JButton save = primaryButton("Simpan Perubahan");
        save.setPreferredSize(new Dimension(0, 38));
        save.addActionListener(event -> saveProfile());
        GridBagConstraints saveConstraints = new GridBagConstraints();
        saveConstraints.gridx = 0;
        saveConstraints.gridy = 3;
        saveConstraints.gridwidth = 2;
        saveConstraints.weightx = 1;
        saveConstraints.fill = GridBagConstraints.HORIZONTAL;
        saveConstraints.insets = new Insets(8, 0, 0, 0);
        form.add(save, saveConstraints);
        accountCard.add(form, BorderLayout.CENTER);

        GridBagConstraints identityConstraints = new GridBagConstraints();
        identityConstraints.gridx = 0;
        identityConstraints.gridy = 0;
        identityConstraints.weightx = 0.9;
        identityConstraints.weighty = 1;
        identityConstraints.fill = GridBagConstraints.BOTH;
        identityConstraints.insets = new Insets(0, 0, 0, 8);
        profileBody.add(identityCard, identityConstraints);
        GridBagConstraints accountConstraints = new GridBagConstraints();
        accountConstraints.gridx = 1;
        accountConstraints.gridy = 0;
        accountConstraints.weightx = 1.6;
        accountConstraints.weighty = 1;
        accountConstraints.fill = GridBagConstraints.BOTH;
        accountConstraints.insets = new Insets(0, 8, 0, 0);
        profileBody.add(accountCard, accountConstraints);
    }

    private void addProfileFormField(
            JPanel form, int column, int row, int columnSpan,
            String title, JTextField input, boolean editable) {
        JPanel field = new JPanel();
        field.setOpaque(false);
        field.setLayout(new BoxLayout(field, BoxLayout.Y_AXIS));
        JLabel label = new JLabel(title);
        label.setFont(Theme.BODY_BOLD);
        label.setForeground(Theme.TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.add(label);
        field.add(Box.createVerticalStrut(5));
        input.setFont(Theme.BODY);
        input.setEditable(editable);
        input.setBackground(editable ? Color.WHITE : new Color(239, 242, 245));
        input.setOpaque(false);
        input.setBorder(BorderFactory.createCompoundBorder(
                new RoundedLineBorder(Theme.BORDER, 12),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        input.setPreferredSize(new Dimension(180, 38));
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        field.add(input);

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = column;
        constraints.gridy = row;
        constraints.gridwidth = columnSpan;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, column == 0 ? 0 : 7, 10, columnSpan == 2 ? 0 : 7);
        form.add(field, constraints);
    }

    private void refreshProfile() {
        profileName.setText(participant.name());
        profileNim.setText(participant.identityNumber());
        profileFaculty.setText(participant.institution());
        profileStudyProgram.setText(participant.studyProgram());
        profileEmail.setText(participant.email());
        profileAvatar.setInitials(initials(participant.name()));
        profileDisplayName.setText(participant.name());
        profileDisplayNim.setText("NIM: " + participant.identityNumber());
        profileDisplayStudyProgram.setText("Program Studi: " + participant.studyProgram());
        profileDisplayFaculty.setText("Fakultas: " + participant.institution());
        profileDisplayEmail.setText("<html><div style='width:300px'>Email: "
                + escapeHtml(participant.email()) + "</div></html>");
    }

    private void saveProfile() {
        try {
            Participant updated = new Participant(
                    participant.id(),
                    profileName.getText().trim(),
                    participant.identityNumber(),
                    profileFaculty.getText().trim(),
                    profileStudyProgram.getText().trim(),
                    profileEmail.getText().trim());
            participantRepository.updateParticipant(updated);
            participant = updated;
            refreshAll();
            JOptionPane.showMessageDialog(this, "Profil berhasil diperbarui.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            showError(exception.getMessage());
        }
    }

    private void refreshDashboard() {
        dashboardBody.removeAll();
        List<ParticipantRegistration> registrations = portalService.registrationsFor(participant.id());
        Map<String, Seminar> seminars = seminarRepository.findAll().stream()
                .collect(Collectors.toMap(Seminar::id, item -> item, (first, ignored) -> first));
        List<ParticipantRegistration> upcomingRegistrations = registrations.stream()
                .filter(registration -> registration.attendanceStatus() != AttendanceStatus.CANCELLED)
                .filter(registration -> seminars.containsKey(registration.seminarId()))
                .filter(registration -> !seminars.get(registration.seminarId()).date().isBefore(LocalDate.now()))
                .sorted(Comparator.comparing(registration ->
                        seminars.get(registration.seminarId()).date()))
                .toList();
        List<Seminar> recommendations = portalService.discoverableSeminars(participant.id()).stream()
                .filter(seminar -> !seminar.date().isBefore(LocalDate.now()))
                .filter(seminar -> portalService.registrationUnavailableReason(
                        participant.id(), seminar.id()) == null)
                .limit(3)
                .toList();

        JPanel hero = createHeroCard();

        JPanel summaryCards = new JPanel(new GridLayout(1, 3, 14, 0));
        summaryCards.setOpaque(false);
        long activeRegistrationCount = registrations.stream()
                .filter(registration -> registration.attendanceStatus() != AttendanceStatus.CANCELLED)
                .count();
        summaryCards.add(summaryCard("Seminar Terdaftar",
                Long.toString(activeRegistrationCount), "Aktif diikuti", "▦",
                Theme.PALE_BLUE, new Color(197, 221, 239)));
        summaryCards.add(summaryCard("Seminar Mendatang",
                Integer.toString(upcomingRegistrations.size()), "Terjadwal", "◷",
                Theme.CREAM, new Color(235, 221, 197)));
        summaryCards.add(summaryCard("Sertifikat Diperoleh",
                Integer.toString(portalService.certificatesFor(participant.id()).size()),
                "Total e-sertifikat", "♙", new Color(243, 219, 169), Theme.GOLD));
        setDashboardSectionSize(summaryCards, 76);

        JPanel lower = createDashboardLower(recommendations, upcomingRegistrations, seminars);
        addDashboardSection(hero, 0, 14);
        addDashboardSection(summaryCards, 1, 14);
        addDashboardSection(lower, 2, 0);
        dashboardBody.revalidate();
        dashboardBody.repaint();
    }

    private JPanel createDashboardPage() {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(Theme.BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(24, 30, 0, 30));
        return page;
    }

    private JPanel createHeroCard() {
        JPanel hero = new WelcomeBannerPanel(loadRequiredImage("/images/image(4).png"));
        hero.setPreferredSize(new Dimension(0, 214));
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        JPanel information = new JPanel();
        information.setOpaque(false);
        information.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 16));
        information.setLayout(new BoxLayout(information, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("<html><div style='width:440px'>Selamat datang, "
                + escapeHtml(participant.name()) + "</div></html>");
        title.setFont(new Font("Georgia", Font.BOLD | Font.ITALIC, 25));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        information.add(title);
        information.add(Box.createVerticalStrut(7));
        JLabel description = bodyLabel("Temukan dan ikuti seminar yang sesuai dengan minatmu.");
        description.setForeground(new Color(230, 238, 245));
        description.setAlignmentX(Component.LEFT_ALIGNMENT);
        information.add(description);
        information.add(Box.createVerticalStrut(14));
        JButton explore = new JButton("Jelajahi Seminar   →");
        explore.setFont(new Font("Segoe UI", Font.BOLD, 12));
        explore.setForeground(Theme.NAVY);
        explore.setBackground(Color.WHITE);
        explore.setFocusPainted(false);
        explore.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        explore.setAlignmentX(Component.LEFT_ALIGNMENT);
        explore.addActionListener(eventAction -> showPage(CATALOG));
        information.add(explore);

        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.gridy = 0;
        left.gridwidth = GridBagConstraints.REMAINDER;
        left.weightx = 1;
        left.weighty = 1;
        left.fill = GridBagConstraints.BOTH;
        hero.add(information, left);
        return hero;
    }

    private JPanel createDashboardLower(
            List<Seminar> recommendations,
            List<ParticipantRegistration> upcomingRegistrations,
            Map<String, Seminar> seminars) {
        JPanel lower = new JPanel(new GridBagLayout());
        lower.setOpaque(false);

        JPanel recommendationCard = whiteCard(new BorderLayout(0, 12));
        JPanel recommendationHeader = new JPanel(new BorderLayout());
        recommendationHeader.setOpaque(false);
        recommendationHeader.add(sectionTitle("Seminar Terdekat untuk Anda"), BorderLayout.WEST);
        JButton allSeminars = linkButton("Lihat Semua Seminar  →");
        allSeminars.addActionListener(event -> showPage(CATALOG));
        recommendationHeader.add(allSeminars, BorderLayout.EAST);
        recommendationCard.add(recommendationHeader, BorderLayout.NORTH);

        JPanel recommendationTiles = new JPanel(new GridLayout(1, 3, 10, 0));
        recommendationTiles.setOpaque(false);
        if (recommendations.isEmpty()) {
            recommendationTiles.add(emptyState("Belum ada seminar yang tersedia untuk didaftarkan."));
        } else {
            recommendations.forEach(seminar ->
                    recommendationTiles.add(createRecommendationTile(seminar)));
        }
        recommendationCard.add(recommendationTiles, BorderLayout.CENTER);

        JPanel agendaCard = whiteCard(new BorderLayout(0, 12));
        JPanel agendaHeader = new JPanel(new BorderLayout());
        agendaHeader.setOpaque(false);
        agendaHeader.add(sectionTitle("Agenda Berikutnya"), BorderLayout.WEST);
        JButton schedule = linkButton("Lihat Jadwal  →");
        schedule.addActionListener(event -> showPage(HISTORY));
        agendaHeader.add(schedule, BorderLayout.EAST);
        agendaCard.add(agendaHeader, BorderLayout.NORTH);

        JPanel agendaRows = new JPanel();
        agendaRows.setOpaque(false);
        agendaRows.setLayout(new BoxLayout(agendaRows, BoxLayout.Y_AXIS));
        List<ParticipantRegistration> visibleAgenda = upcomingRegistrations.stream().limit(3).toList();
        if (visibleAgenda.isEmpty()) {
            agendaRows.add(emptyState("Belum ada agenda seminar mendatang."));
        } else {
            for (int index = 0; index < visibleAgenda.size(); index++) {
                ParticipantRegistration registration = visibleAgenda.get(index);
                Seminar seminar = seminars.get(registration.seminarId());
                agendaRows.add(createAgendaRow(seminar, index));
                if (index < visibleAgenda.size() - 1) {
                    agendaRows.add(Box.createVerticalStrut(7));
                }
            }
        }
        agendaCard.add(agendaRows, BorderLayout.CENTER);

        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.gridy = 0;
        left.weightx = 1.65;
        left.weighty = 1;
        left.fill = GridBagConstraints.BOTH;
        left.insets = new Insets(0, 0, 0, 7);
        lower.add(recommendationCard, left);

        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.gridy = 0;
        right.weightx = 1;
        right.weighty = 1;
        right.fill = GridBagConstraints.BOTH;
        right.insets = new Insets(0, 7, 0, 0);
        lower.add(agendaCard, right);
        lower.setPreferredSize(new Dimension(0, 250));
        lower.setMaximumSize(new Dimension(Integer.MAX_VALUE, 250));
        return lower;
    }

    private JPanel createRecommendationTile(Seminar seminar) {
        JPanel tile = new JPanel(new BorderLayout(0, 6));
        tile.setBackground(Color.WHITE);
        tile.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(6, 6, 7, 6)));
        tile.add(posterLabel(seminar.posterResource(), 180, 78), BorderLayout.NORTH);

        JPanel details = new JPanel();
        details.setOpaque(false);
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
        JLabel faculty = new JLabel(seminar.faculty());
        faculty.setOpaque(true);
        faculty.setBackground(Theme.PALE_BLUE);
        faculty.setForeground(Theme.NAVY);
        faculty.setFont(new Font("Segoe UI", Font.BOLD, 9));
        faculty.setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 5));
        faculty.setAlignmentX(Component.LEFT_ALIGNMENT);
        details.add(faculty);
        details.add(Box.createVerticalStrut(4));

        JLabel title = new JLabel("<html><div style='width:155px'>"
                + escapeHtml(seminar.title()) + "</div></html>");
        title.setFont(new Font("Segoe UI", Font.BOLD, 11));
        title.setForeground(Theme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        details.add(title);
        details.add(Box.createVerticalStrut(4));
        JLabel date = bodyLabel("▢  " + formatDate(seminar.date()));
        date.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        date.setAlignmentX(Component.LEFT_ALIGNMENT);
        details.add(date);
        JLabel quota = bodyLabel("♙  Kuota: " + portalService.activeRegistrationCount(seminar.id())
                + " / " + seminar.quota());
        quota.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        quota.setAlignmentX(Component.LEFT_ALIGNMENT);
        details.add(quota);

        JButton detail = linkButton("Detail Seminar  →");
        detail.setHorizontalAlignment(SwingConstants.LEFT);
        detail.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));
        detail.addActionListener(event -> openDetail(seminar));
        details.add(detail);
        tile.add(details, BorderLayout.CENTER);
        return tile;
    }

    private JPanel createAgendaRow(Seminar seminar, int index) {
        Color[] backgrounds = {
                new Color(245, 248, 252), new Color(252, 248, 238), new Color(240, 247, 252)
        };
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setBackground(backgrounds[index % backgrounds.length]);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(6, 7, 6, 7)));

        JPanel dateBadge = new JPanel();
        dateBadge.setOpaque(false);
        dateBadge.setLayout(new BoxLayout(dateBadge, BoxLayout.Y_AXIS));
        JLabel day = new JLabel(DAY_FORMAT.format(seminar.date()), SwingConstants.CENTER);
        day.setFont(new Font("Segoe UI", Font.BOLD, 16));
        day.setForeground(Theme.NAVY);
        day.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel month = new JLabel(MONTH_FORMAT.format(seminar.date()).toUpperCase(new Locale("id", "ID")),
                SwingConstants.CENTER);
        month.setFont(new Font("Segoe UI", Font.BOLD, 9));
        month.setForeground(Theme.MUTED);
        month.setAlignmentX(Component.CENTER_ALIGNMENT);
        dateBadge.add(day);
        dateBadge.add(month);
        row.add(dateBadge, BorderLayout.WEST);

        JPanel information = new JPanel();
        information.setOpaque(false);
        information.setLayout(new BoxLayout(information, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("<html><div style='width:190px'>"
                + escapeHtml(seminar.title()) + "</div></html>");
        title.setFont(new Font("Segoe UI", Font.BOLD, 10));
        title.setForeground(Theme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        information.add(title);
        information.add(Box.createVerticalStrut(3));
        JLabel meta = bodyLabel(timeRange(seminar) + "  |  " + seminar.location());
        meta.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        meta.setAlignmentX(Component.LEFT_ALIGNMENT);
        information.add(meta);
        row.add(information, BorderLayout.CENTER);

        JButton detail = new JButton("Detail");
        detail.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        detail.setForeground(Theme.NAVY);
        detail.setBackground(Color.WHITE);
        detail.setFocusPainted(false);
        detail.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        detail.addActionListener(event -> openDetail(seminar));
        row.add(detail, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
        return row;
    }

    private JPanel createProfileReminder() {
        JPanel reminder = new JPanel(new BorderLayout(12, 0));
        reminder.setBackground(Theme.CREAM);
        reminder.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(232, 215, 173)),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        JLabel message = bodyLabel(
                "Pastikan data diri Anda lengkap agar proses pendaftaran seminar berjalan lancar.");
        reminder.add(message, BorderLayout.CENTER);
        JButton profile = linkButton("Ke Halaman Profil  →");
        profile.addActionListener(event -> showPage(PROFILE));
        reminder.add(profile, BorderLayout.EAST);
        reminder.setPreferredSize(new Dimension(0, 54));
        return reminder;
    }

    private JPanel summaryCard(
            String title,
            String value,
            String detail,
            String icon,
            Color background,
            Color iconBackground) {
        JPanel card = new SummaryCardPanel(background);
        JLabel iconLabel = new JLabel(icon, SwingConstants.CENTER);
        iconLabel.setOpaque(true);
        iconLabel.setBackground(iconBackground);
        iconLabel.setForeground(Theme.NAVY);
        iconLabel.setFont(new Font("Segoe UI Symbol", Font.BOLD, 20));
        iconLabel.setPreferredSize(new Dimension(42, 42));
        card.add(iconLabel, BorderLayout.WEST);

        JPanel text = new JPanel(new BorderLayout(8, 0));
        text.setOpaque(false);
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel titleLabel = bodyLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        titleLabel.setForeground(Theme.TEXT);
        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        valueLabel.setForeground(Theme.NAVY);
        JLabel detailLabel = bodyLabel(detail);
        detailLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        labels.add(titleLabel);
        labels.add(Box.createVerticalStrut(3));
        labels.add(detailLabel);
        text.add(labels, BorderLayout.CENTER);
        text.add(valueLabel, BorderLayout.EAST);
        card.add(text, BorderLayout.CENTER);
        return card;
    }

    private void addDashboardSection(JComponent section, int row, int gap) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, 0, gap, 0);
        dashboardBody.add(section, constraints);
    }

    private void setDashboardSectionSize(JComponent section, int height) {
        section.setPreferredSize(new Dimension(0, height));
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
    }

    private String timeRange(Seminar seminar) {
        if (seminar.startTime() == null && seminar.endTime() == null) {
            return "Waktu menyusul";
        }
        String start = seminar.startTime() == null ? "--:--" : TIME_FORMAT.format(seminar.startTime());
        String end = seminar.endTime() == null ? "--:--" : TIME_FORMAT.format(seminar.endTime());
        return start + " - " + end + " WIB";
    }

    private BufferedImage loadRequiredImage(String resource) {
        java.net.URL url = getClass().getResource(resource);
        if (url == null) {
            throw new IllegalStateException("Aset gambar tidak ditemukan: " + resource);
        }
        try {
            BufferedImage image = ImageIO.read(url);
            if (image == null) {
                throw new IllegalStateException("Aset bukan gambar yang dapat dibaca: " + resource);
            }
            return image;
        } catch (IOException exception) {
            throw new IllegalStateException("Gagal membaca aset gambar: " + resource, exception);
        }
    }

    private static final class ProfileAvatar extends JPanel {
        private String initials = "";

        private ProfileAvatar() {
            setOpaque(false);
            setPreferredSize(new Dimension(96, 96));
        }

        private void setInitials(String initials) {
            this.initials = initials;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D drawing = (Graphics2D) graphics.create();
            drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int diameter = Math.min(getWidth(), getHeight()) - 4;
            int x = (getWidth() - diameter) / 2;
            int y = (getHeight() - diameter) / 2;
            drawing.setColor(Theme.PALE_BLUE);
            drawing.fillOval(x, y, diameter, diameter);
            drawing.setColor(Theme.NAVY);
            drawing.setFont(new Font("Segoe UI", Font.BOLD, 25));
            java.awt.FontMetrics metrics = drawing.getFontMetrics();
            drawing.drawString(initials,
                    (getWidth() - metrics.stringWidth(initials)) / 2,
                    (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            drawing.dispose();
        }
    }

    private static class SummaryCardPanel extends JPanel {
        private final Color surface;

        private SummaryCardPanel(Color surface) {
            super(new BorderLayout(12, 0));
            this.surface = surface;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(12, 14, 14, 14));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D drawing = (Graphics2D) graphics.create();
            drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth() - 10;
            int height = getHeight() - 10;
            paintSoftShadow(drawing, 2, 2, width, height, 18);
            drawing.setColor(surface);
            drawing.fillRoundRect(2, 2, width, height, 18, 18);
            drawing.setColor(new Color(Theme.NAVY.getRed(), Theme.NAVY.getGreen(),
                    Theme.NAVY.getBlue(), 38));
            drawing.drawRoundRect(2, 2, width, height, 18, 18);
            drawing.dispose();
        }
    }

    private static final class CatalogSeminarCardPanel extends JPanel {
        private CatalogSeminarCardPanel() {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(4, 4, 5, 4));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D drawing = (Graphics2D) graphics.create();
            drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth() - 10;
            int height = getHeight() - 12;
            paintSoftShadow(drawing, 2, 2, width, height, 18);
            drawing.setColor(Color.WHITE);
            drawing.fillRoundRect(2, 2, width, height, 18, 18);
            drawing.setColor(Theme.BORDER);
            drawing.drawRoundRect(2, 2, width, height, 18, 18);
            drawing.dispose();
        }
    }

    private static final class CatalogPosterPanel extends JPanel {
        private final BufferedImage image;

        private CatalogPosterPanel(BufferedImage image) {
            this.image = image;
            setOpaque(true);
            setBackground(new Color(235, 240, 244));
            setPreferredSize(new Dimension(220, 84));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D drawing = (Graphics2D) graphics.create();
            drawing.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            double scale = Math.max(getWidth() / (double) image.getWidth(),
                    getHeight() / (double) image.getHeight());
            int width = (int) Math.round(image.getWidth() * scale);
            int height = (int) Math.round(image.getHeight() * scale);
            drawing.drawImage(image, (getWidth() - width) / 2,
                    (getHeight() - height) / 2, width, height, this);
            drawing.dispose();
        }
    }

    private static class RoundedTextField extends JTextField {
        private RoundedTextField() {
            super();
            setOpaque(false);
        }

        private RoundedTextField(String text) {
            super(text);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D drawing = (Graphics2D) graphics.create();
            drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            drawing.setColor(getBackground());
            drawing.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            drawing.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class RoundedLineBorder extends AbstractBorder {
        private final Color color;
        private final int radius;

        private RoundedLineBorder(Color color, int radius) {
            this.color = color;
            this.radius = radius;
        }

        @Override
        public void paintBorder(
                Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D drawing = (Graphics2D) graphics.create();
            drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            drawing.setColor(color);
            drawing.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
            drawing.dispose();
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

    private static final class ProfileMotifBorder extends AbstractBorder {
        @Override
        public void paintBorder(
                Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D drawing = (Graphics2D) graphics.create();
            drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            drawing.setColor(Theme.NAVY_DARK);
            drawing.setStroke(new BasicStroke(2f));
            drawing.drawRoundRect(x + 1, y + 1, width - 3, height - 3, 18, 18);

            drawing.setColor(Theme.BLUE);
            drawing.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND,
                    10f, new float[]{3f, 3f}, 0f));
            drawing.drawRoundRect(x + 6, y + 6, width - 13, height - 13, 12, 12);
            drawing.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(10, 10, 10, 10);
        }

        @Override
        public Insets getBorderInsets(Component component, Insets insets) {
            insets.set(10, 10, 10, 10);
            return insets;
        }
    }

    private static final class HintTextField extends RoundedTextField {
        private final String hint;

        private HintTextField(String hint) {
            this.hint = hint;
            addFocusListener(new java.awt.event.FocusAdapter() {
                @Override
                public void focusGained(java.awt.event.FocusEvent event) {
                    repaint();
                }

                @Override
                public void focusLost(java.awt.event.FocusEvent event) {
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D drawing = (Graphics2D) graphics.create();
            drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            drawing.setColor(Theme.MUTED);
            drawing.setStroke(new java.awt.BasicStroke(1.6f));
            int centerY = getHeight() / 2;
            drawing.drawOval(11, centerY - 6, 10, 10);
            drawing.drawLine(20, centerY + 3, 25, centerY + 8);
            if (!getText().isEmpty() || hasFocus()) {
                drawing.dispose();
                return;
            }
            drawing.setFont(getFont());
            int baseline = (getHeight() + drawing.getFontMetrics().getAscent()
                    - drawing.getFontMetrics().getDescent()) / 2;
            drawing.drawString(hint, getInsets().left + 2, baseline);
            drawing.dispose();
        }
    }

    private static final class WelcomeBannerPanel extends JPanel {
        private final BufferedImage campusImage;

        private WelcomeBannerPanel(BufferedImage campusImage) {
            super(new GridBagLayout());
            this.campusImage = campusImage;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D drawing = (Graphics2D) graphics.create();
            drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            int x = 3;
            int y = 3;
            int width = getWidth() - 12;
            int height = getHeight() - 12;
            if (width <= 0 || height <= 0) {
                drawing.dispose();
                return;
            }
            paintSoftShadow(drawing, x, y, width, height, 24);
            Graphics2D background = (Graphics2D) drawing.create();
            background.clip(new java.awt.geom.RoundRectangle2D.Float(
                    x, y, width, height, 24, 24));
            background.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            double scale = Math.max(width / (double) campusImage.getWidth(),
                    height / (double) campusImage.getHeight());
            int imageWidth = (int) Math.round(campusImage.getWidth() * scale);
            int imageHeight = (int) Math.round(campusImage.getHeight() * scale);
            int imageY = y + (int) Math.round((height - imageHeight) * 0.08);
            background.drawImage(campusImage,
                    x + (width - imageWidth) / 2,
                    imageY,
                    imageWidth, imageHeight, this);
            background.setPaint(new LinearGradientPaint(
                    x, y, x + width, y,
                    new float[]{0f, 0.30f, 0.58f, 1f},
                    new Color[]{
                            new Color(11, 41, 69, 238),
                            new Color(11, 41, 69, 180),
                            new Color(11, 41, 69, 80),
                            new Color(11, 41, 69, 10)
                    }));
            background.fillRoundRect(x, y, width, height, 24, 24);
            background.dispose();
            drawing.dispose();
        }
    }

    private static void paintSoftShadow(
            Graphics2D graphics, int x, int y, int width, int height, int arc) {
        for (int layer = 5; layer >= 1; layer--) {
            int alpha = 4 + (6 - layer) * 3;
            graphics.setColor(new Color(8, 28, 48, alpha));
            graphics.fillRoundRect(x + layer, y + layer + 2, width, height, arc, arc);
        }
    }

    private JPanel whiteCard(java.awt.LayoutManager layout) {
        JPanel card = new JPanel(layout);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        return card;
    }

    private JPanel emptyState(String message) {
        JPanel empty = new JPanel(new GridBagLayout());
        empty.setOpaque(false);
        JLabel label = new JLabel(message, SwingConstants.CENTER);
        label.setFont(Theme.BODY);
        label.setForeground(Theme.MUTED);
        empty.add(label);
        empty.setPreferredSize(new Dimension(400, 120));
        return empty;
    }

    private JLabel posterLabel(String posterPath, int width, int height) {
        JLabel poster = new JLabel("", SwingConstants.CENTER);
        poster.setPreferredSize(new Dimension(width, height));
        poster.setOpaque(true);
        poster.setBackground(new Color(235, 240, 244));
        poster.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        if (posterPath == null || posterPath.isBlank()) {
            poster.setText("Poster tidak tersedia");
            poster.setForeground(Theme.MUTED);
            return poster;
        }
        try {
            BufferedImage image = ImageIO.read(Path.of(posterPath).toFile());
            if (image == null) {
                throw new IOException("Format poster tidak dapat dibaca.");
            }
            double scale = Math.min(width / (double) image.getWidth(), height / (double) image.getHeight());
            int imageWidth = Math.max(1, (int) (image.getWidth() * scale));
            int imageHeight = Math.max(1, (int) (image.getHeight() * scale));
            poster.setIcon(new ImageIcon(image.getScaledInstance(
                    imageWidth, imageHeight, java.awt.Image.SCALE_SMOOTH)));
        } catch (IOException | RuntimeException exception) {
            poster.setText("Poster tidak tersedia");
            poster.setForeground(Theme.MUTED);
            poster.setToolTipText(exception.getMessage());
        }
        return poster;
    }

    private JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.SUBTITLE);
        label.setForeground(Theme.NAVY);
        return label;
    }

    private JLabel bodyLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.BODY);
        label.setForeground(Theme.TEXT);
        return label;
    }

    private JButton primaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(Theme.BODY_BOLD);
        button.setBackground(Theme.NAVY);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        return button;
    }

    private JButton secondaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setBackground(Theme.PALE_BLUE);
        button.setForeground(Theme.NAVY);
        button.setFocusPainted(false);
        return button;
    }

    private JButton linkButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 10));
        button.setForeground(Theme.NAVY);
        button.setBorder(BorderFactory.createEmptyBorder(5, 6, 5, 6));
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        return button;
    }

    private ImageIcon loadResourceIcon(String resource, int width, int height) {
        java.net.URL url = getClass().getResource(resource);
        if (url == null) {
            return new ImageIcon(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB));
        }
        ImageIcon icon = new ImageIcon(url);
        return new ImageIcon(icon.getImage().getScaledInstance(
                width, height, java.awt.Image.SCALE_SMOOTH));
    }

    private String formatDate(LocalDate date) {
        return date == null ? "-" : DATE_FORMAT.format(date);
    }

    private String formatDateOrDash(LocalDate date) {
        return date == null ? "-" : formatDate(date);
    }

    private String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase(Locale.ROOT);
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1))
                .toUpperCase(Locale.ROOT);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String escapeHtml(String value) {
        return safe(value).replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;");
    }

    private void showNotifications() {
        long upcoming = portalService.registrationsFor(participant.id()).stream()
                .filter(registration -> registration.attendanceStatus() != AttendanceStatus.CANCELLED)
                .filter(registration -> seminarRepository.findAll().stream()
                        .anyMatch(seminar -> seminar.id().equals(registration.seminarId())
                                && !seminar.date().isBefore(LocalDate.now())))
                .count();
        int issued = portalService.certificatesFor(participant.id()).size();
        String message = "Seminar mendatang yang Anda ikuti: " + upcoming
                + "\nSertifikat yang telah diterbitkan: " + issued;
        JOptionPane.showMessageDialog(this, message, "Ringkasan Notifikasi",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void logout() {
        int choice = JOptionPane.showConfirmDialog(this, "Keluar dari akun Mahasiswa?",
                "Konfirmasi Keluar", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            dispose();
            logoutHandler.run();
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Terjadi Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    private static final class NavButton extends JButton {
        private final String pageId;

        private NavButton(String text, String pageId) {
            super(text);
            this.pageId = pageId;
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setForeground(Theme.TEXT);
            setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            setFocusPainted(false);
            setContentAreaFilled(true);
        }

        private void setActive(boolean active) {
            setBackground(active ? Theme.PALE_BLUE : Theme.CREAM);
            setForeground(active ? Theme.NAVY : Theme.TEXT);
        }
    }

    private static final class ScrollableCards extends JPanel implements javax.swing.Scrollable {
        private ScrollableCards(CardLayout layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return new Dimension(1100, 700);
        }

        @Override
        public Dimension getPreferredSize() {
            for (Component page : getComponents()) {
                if (page.isVisible()) {
                    return page.getPreferredSize();
                }
            }
            return super.getPreferredSize();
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
            return getParent() instanceof javax.swing.JViewport viewport
                    && getPreferredSize().height < viewport.getHeight();
        }
    }
}
