package id.ac.unhasy.seminar.ui.admin;

import id.ac.unhasy.seminar.data.CertificateRepository;
import id.ac.unhasy.seminar.data.ParticipantRepository;
import id.ac.unhasy.seminar.data.SeminarRepository;
import id.ac.unhasy.seminar.model.AttendanceStatus;
import id.ac.unhasy.seminar.model.CertificateRecord;
import id.ac.unhasy.seminar.model.CertificateTemplate;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.ParticipantRegistration;
import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.model.SeminarStatus;
import id.ac.unhasy.seminar.service.CertificateIssuanceService;
import id.ac.unhasy.seminar.service.CertificatePdfService;
import id.ac.unhasy.seminar.ui.common.SurfacePanel;
import id.ac.unhasy.seminar.ui.common.Theme;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultComboBoxModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.filechooser.FileSystemView;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;

public class CertificateManagementPanel extends JPanel {
    private static final int PAGE_SIZE = 5;
    private static final Color GREEN = new Color(47, 139, 91);
    private static final Color YELLOW = new Color(172, 119, 31);
    private static final Color RED = new Color(186, 72, 72);
    private static final Color BLUE = new Color(47, 119, 174);
    private static final Color GRAY = new Color(104, 116, 128);
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy", new Locale("id", "ID"));

    private final SeminarRepository seminarRepository;
    private final ParticipantRepository participantRepository;
    private final CertificateRepository certificateRepository;
    private final CertificateIssuanceService issuanceService;
    private final JComboBox<SeminarOption> seminarSelector = new JComboBox<>();
    private final HintTextField searchField = new HintTextField();
    private final JComboBox<Object> certificateFilter = new JComboBox<>();
    private final JButton templateButton = new JButton("▦  Atur Template");
    private final JButton issueAllButton = new JButton("♙  Terbitkan Semua (0)");
    private final JButton resetButton = new JButton("↻");
    private final JButton previousPageButton = new JButton("‹");
    private final JButton nextPageButton = new JButton("›");
    private final JLabel emptyState = new JLabel("", SwingConstants.CENTER);
    private final JLabel rangeLabel = new JLabel();
    private final JLabel pageLabel = new JLabel();
    private final CertificateTableModel tableModel = new CertificateTableModel();
    private final JTable participantTable = new JTable(tableModel);
    private final JScrollPane tableScrollPane = new JScrollPane(participantTable);
    private final CardLayout tableCardLayout = new CardLayout();
    private final JPanel tableArea = new JPanel(tableCardLayout);
    private final JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
    private final SummaryCard eligibleCard = new SummaryCard("♙", "Peserta Memenuhi Syarat",
            Theme.PALE_BLUE, Theme.NAVY);
    private final SummaryCard issuedCard = new SummaryCard("✓", "Sertifikat Terbit",
            new Color(229, 244, 235), GREEN);
    private final SummaryCard waitingCard = new SummaryCard("♜", "Menunggu Penerbitan",
            new Color(251, 242, 222), YELLOW);
    private final SummaryCard lockedCard = new SummaryCard("⊗", "Tidak Memenuhi Syarat",
            new Color(237, 239, 242), GRAY);
    private List<Seminar> completedSeminars = List.of();
    private List<CertificateRow> currentRows = List.of();
    private List<CertificateRow> filteredRows = List.of();
    private String selectedSeminarId;
    private int currentPage;
    private boolean updatingSeminarOptions;

    public CertificateManagementPanel(
            SeminarRepository seminarRepository,
            ParticipantRepository participantRepository,
            CertificateRepository certificateRepository) {
        this.seminarRepository = seminarRepository;
        this.participantRepository = participantRepository;
        this.certificateRepository = certificateRepository;
        issuanceService = new CertificateIssuanceService(certificateRepository);
        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);
        add(createScrollableContent(), BorderLayout.CENTER);
        configureListeners();
        configureTable();
        refreshData();
    }

    public void refreshData() {
        String previousSeminarId = selectedSeminarId;
        if (certificateFilter.getSelectedIndex() != 0) {
            certificateFilter.setSelectedIndex(0);
        }
        completedSeminars = seminarRepository.findAll().stream()
                .filter(seminar -> seminar.status() == SeminarStatus.COMPLETED)
                .sorted(Comparator.comparing(Seminar::date).reversed().thenComparing(Seminar::title))
                .toList();

        updatingSeminarOptions = true;
        DefaultComboBoxModel<SeminarOption> options = new DefaultComboBoxModel<>();
        options.addElement(new SeminarOption(null, "Semua Seminar yang Selesai"));
        completedSeminars.forEach(seminar ->
                options.addElement(new SeminarOption(seminar.id(), seminar.title())));
        seminarSelector.setModel(options);
        if (previousSeminarId != null) {
            for (int index = 1; index < options.getSize(); index++) {
                if (previousSeminarId.equals(options.getElementAt(index).id())) {
                    seminarSelector.setSelectedIndex(index);
                    break;
                }
            }
        }
        updatingSeminarOptions = false;
        updateSelectedSeminar();
    }

    private JScrollPane createScrollableContent() {
        JPanel content = new CertificateContent();
        content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        content.add(createHeader());
        content.add(javax.swing.Box.createVerticalStrut(18));
        content.add(createSummaryCards());
        content.add(javax.swing.Box.createVerticalStrut(20));
        content.add(createParticipantTable());

        JScrollPane pageScrollPane = new JScrollPane(content);
        pageScrollPane.setBorder(null);
        pageScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pageScrollPane.getVerticalScrollBar().setUnitIncrement(16);
        pageScrollPane.getViewport().setBackground(Theme.BACKGROUND);
        return pageScrollPane;
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(18, 0));
        header.setOpaque(false);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new javax.swing.BoxLayout(text, javax.swing.BoxLayout.Y_AXIS));
        JLabel breadcrumb = new JLabel("Sistem Pengelolaan Seminar   /   Admin   /   Kelola Sertifikat");
        breadcrumb.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        breadcrumb.setForeground(Theme.MUTED);
        JLabel title = new JLabel("Kelola Sertifikat");
        title.setFont(Theme.TITLE);
        title.setForeground(Theme.NAVY);
        JLabel description = new JLabel(
                "Atur template sertifikat dan terbitkan e-sertifikat otomatis untuk peserta yang telah hadir.");
        description.setFont(Theme.BODY);
        description.setForeground(Theme.TEXT);
        text.add(breadcrumb);
        text.add(javax.swing.Box.createVerticalStrut(7));
        text.add(title);
        text.add(javax.swing.Box.createVerticalStrut(4));
        text.add(description);

        styleSecondaryButton(templateButton);
        stylePrimaryButton(issueAllButton);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(templateButton);
        actions.add(issueAllButton);
        header.add(text, BorderLayout.CENTER);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel createSummaryCards() {
        cards.setOpaque(false);
        cards.setPreferredSize(new Dimension(900, 98));
        cards.setMinimumSize(new Dimension(600, 98));
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 98));
        cards.add(eligibleCard);
        cards.add(issuedCard);
        cards.add(waitingCard);
        cards.add(lockedCard);
        return cards;
    }

    private JPanel createParticipantTable() {
        SurfacePanel section = new SurfacePanel(new BorderLayout(0, 12), Theme.WHITE, 14);
        section.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(3, 0, 0, 0, Theme.GOLD),
                BorderFactory.createEmptyBorder(14, 14, 12, 14)));
        section.setPreferredSize(new Dimension(1060, 470));
        section.setMinimumSize(new Dimension(650, 400));
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, 650));

        JPanel controls = new JPanel(new GridBagLayout());
        controls.setOpaque(false);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = 0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, 0, 0, 8);
        constraints.gridx = 0;
        constraints.weightx = 0.9;
        controls.add(styleCombo(seminarSelector), constraints);
        constraints.gridx = 1;
        constraints.weightx = 1.15;
        searchField.setFont(Theme.BODY);
        searchField.setToolTipText("Cari nama, NIM, atau nomor sertifikat");
        searchField.setPlaceholder("Cari nama, NIM, atau nomor sertifikat...");
        searchField.setOpaque(false);
        searchField.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        JPanel searchBox = new JPanel(new BorderLayout(8, 0));
        searchBox.setOpaque(true);
        searchBox.setBackground(Color.WHITE);
        searchBox.setPreferredSize(new Dimension(300, 40));
        searchBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(0, 10, 0, 10)));
        searchBox.add(new JLabel(new SearchIcon()), BorderLayout.WEST);
        searchBox.add(searchField, BorderLayout.CENTER);
        controls.add(searchBox, constraints);
        constraints.gridx = 2;
        constraints.weightx = 0.7;
        controls.add(styleCombo(certificateFilter), constraints);
        constraints.gridx = 3;
        constraints.weightx = 0;
        constraints.insets = new Insets(0, 0, 0, 0);
        styleSecondaryButton(resetButton);
        resetButton.setToolTipText("Reset pencarian dan filter");
        controls.add(resetButton, constraints);

        tableArea.add(tableScrollPane, "table");
        emptyState.setFont(Theme.BODY);
        emptyState.setForeground(Theme.MUTED);
        emptyState.setBorder(BorderFactory.createEmptyBorder(30, 12, 30, 12));
        tableArea.add(emptyState, "empty");

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        rangeLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        rangeLabel.setForeground(Theme.MUTED);
        JPanel pagination = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pagination.setOpaque(false);
        styleSecondaryButton(previousPageButton);
        styleSecondaryButton(nextPageButton);
        pageLabel.setFont(Theme.BODY_BOLD);
        pageLabel.setForeground(Theme.NAVY);
        pagination.add(previousPageButton);
        pagination.add(pageLabel);
        pagination.add(nextPageButton);
        footer.add(rangeLabel, BorderLayout.WEST);
        footer.add(pagination, BorderLayout.EAST);

        section.add(controls, BorderLayout.NORTH);
        section.add(tableArea, BorderLayout.CENTER);
        section.add(footer, BorderLayout.SOUTH);
        return section;
    }

    private <T> JComboBox<T> styleCombo(JComboBox<T> combo) {
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        combo.setBackground(Color.WHITE);
        combo.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        combo.setPreferredSize(new Dimension(150, 40));
        return combo;
    }

    private void stylePrimaryButton(JButton button) {
        button.setFont(Theme.BODY_BOLD);
        button.setForeground(Color.WHITE);
        button.setBackground(Theme.NAVY);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    private void styleSecondaryButton(JButton button) {
        button.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        button.setForeground(Theme.NAVY);
        button.setBackground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    private void configureListeners() {
        certificateFilter.addItem("Semua Status");
        for (CertificateState state : CertificateState.values()) {
            certificateFilter.addItem(state);
        }
        seminarSelector.addActionListener(event -> {
            if (!updatingSeminarOptions) {
                updateSelectedSeminar();
            }
        });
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
        certificateFilter.addActionListener(event -> applyFilters());
        resetButton.addActionListener(event -> resetFilters());
        templateButton.addActionListener(event -> openTemplateSettings());
        issueAllButton.addActionListener(event -> issueAllEligible());
        previousPageButton.addActionListener(event -> {
            if (currentPage > 0) {
                currentPage--;
                updateTablePage();
            }
        });
        nextPageButton.addActionListener(event -> {
            if ((currentPage + 1) * PAGE_SIZE < filteredRows.size()) {
                currentPage++;
                updateTablePage();
            }
        });
    }

    private void configureTable() {
        participantTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        participantTable.setForeground(Theme.TEXT);
        participantTable.setRowHeight(62);
        participantTable.setShowVerticalLines(true);
        participantTable.setShowHorizontalLines(true);
        participantTable.setGridColor(Theme.BORDER);
        participantTable.setIntercellSpacing(new Dimension(1, 1));
        participantTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        participantTable.setFillsViewportHeight(true);
        participantTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        tableScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        tableScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        tableScrollPane.getHorizontalScrollBar().setUnitIncrement(24);
        participantTable.getTableHeader().setFont(Theme.BODY_BOLD);
        participantTable.getTableHeader().setForeground(Theme.NAVY);
        participantTable.getTableHeader().setBackground(new Color(235, 242, 248));
        participantTable.getTableHeader().setPreferredSize(new Dimension(0, 42));
        participantTable.getTableHeader().setReorderingAllowed(false);
        participantTable.getColumnModel().getColumn(0).setPreferredWidth(48);
        participantTable.getColumnModel().getColumn(1).setPreferredWidth(280);
        participantTable.getColumnModel().getColumn(2).setPreferredWidth(230);
        participantTable.getColumnModel().getColumn(3).setPreferredWidth(160);
        participantTable.getColumnModel().getColumn(4).setPreferredWidth(170);
        participantTable.getColumnModel().getColumn(5).setPreferredWidth(170);
        participantTable.getColumnModel().getColumn(0).setCellRenderer(new CenteredRenderer());
        participantTable.getColumnModel().getColumn(1).setCellRenderer(new ParticipantRenderer());
        participantTable.getColumnModel().getColumn(2).setCellRenderer(new CenteredRenderer());
        participantTable.getColumnModel().getColumn(3).setCellRenderer(new BadgeRenderer());
        participantTable.getColumnModel().getColumn(4).setCellRenderer(new BadgeRenderer());
        participantTable.getColumnModel().getColumn(5).setCellRenderer(new ActionRenderer());
        participantTable.getColumnModel().getColumn(5).setCellEditor(new ActionEditor());
        tableScrollPane.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        tableScrollPane.getViewport().setBackground(Color.WHITE);
    }

    private void updateSelectedSeminar() {
        SeminarOption selected = (SeminarOption) seminarSelector.getSelectedItem();
        selectedSeminarId = selected == null ? null : selected.id();
        currentPage = 0;
        Map<String, Seminar> seminarsById = new HashMap<>();
        for (Seminar seminar : completedSeminars) {
            seminarsById.put(seminar.id(), seminar);
        }
        Map<String, Participant> participantsById = new HashMap<>();
        for (Participant participant : participantRepository.findAllParticipants()) {
            participantsById.put(participant.id(), participant);
        }
        Map<String, CertificateRecord> certificatesByRegistration = new HashMap<>();
        for (CertificateRecord certificate : certificateRepository.findAll()) {
            certificatesByRegistration.put(certificate.registrationId(), certificate);
        }
        currentRows = participantRepository.findAllRegistrations().stream()
                .filter(registration -> selectedSeminarId == null
                        || registration.seminarId().equals(selectedSeminarId))
                .filter(registration -> seminarsById.containsKey(registration.seminarId()))
                .map(registration -> {
                    Participant participant = participantsById.get(registration.participantId());
                    if (participant == null) {
                        throw new IllegalStateException(
                                "Data peserta tidak ditemukan untuk pendaftaran " + registration.id());
                    }
                    return new CertificateRow(registration, participant,
                            seminarsById.get(registration.seminarId()),
                            certificatesByRegistration.get(registration.id()));
                })
                .sorted(Comparator.comparing(
                        (CertificateRow row) -> row.registration().registeredAt()).reversed())
                .toList();
        updateSummaryCards();
        updateIssueAllButton();
        applyFilters();
    }

    private void updateSummaryCards() {
        long issued = currentRows.stream().filter(row -> row.certificate() != null).count();
        long waiting = currentRows.stream().filter(this::isReady).count();
        long ineligible = currentRows.stream()
                .filter(row -> row.certificate() == null && !isPresent(row))
                .count();
        eligibleCard.setValue(issued + waiting);
        issuedCard.setValue(issued);
        waitingCard.setValue(waiting);
        lockedCard.setValue(ineligible);
    }

    private void updateIssueAllButton() {
        long ready = allReadyRows().size();
        issueAllButton.setText("♙  Terbitkan Semua (" + ready + ")");
        issueAllButton.setEnabled(ready > 0);
    }

    private boolean isReady(CertificateRow row) {
        return row.certificate() == null && isPresent(row);
    }

    private boolean isPresent(CertificateRow row) {
        return row.registration().attendanceStatus() == AttendanceStatus.PRESENT;
    }

    private void applyFilters() {
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        Object selectedStatus = certificateFilter.getSelectedItem();
        CertificateState state = selectedStatus instanceof CertificateState value ? value : null;
        filteredRows = currentRows.stream()
                .filter(row -> query.isEmpty()
                        || row.participant().name().toLowerCase(Locale.ROOT).contains(query)
                        || row.participant().identityNumber().toLowerCase(Locale.ROOT).contains(query)
                        || (row.certificate() != null
                        && row.certificate().certificateNumber().toLowerCase(Locale.ROOT).contains(query)))
                .filter(row -> state == null || stateOf(row) == state)
                .toList();
        currentPage = Math.min(currentPage, Math.max(0, pageCount() - 1));
        updateTablePage();
    }

    private CertificateState stateOf(CertificateRow row) {
        if (row.certificate() != null) {
            return CertificateState.ISSUED;
        }
        return isReady(row) ? CertificateState.READY : CertificateState.LOCKED;
    }

    private int pageCount() {
        return (filteredRows.size() + PAGE_SIZE - 1) / PAGE_SIZE;
    }

    private void updateTablePage() {
        int start = currentPage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, filteredRows.size());
        List<CertificateRow> pageRows = start < end
                ? filteredRows.subList(start, end)
                : List.of();
        tableModel.setRows(pageRows, start);
        boolean hasRows = !filteredRows.isEmpty();
        tableCardLayout.show(tableArea, hasRows ? "table" : "empty");
        if (!hasRows) {
            if (completedSeminars.isEmpty()) {
                emptyState.setText("Belum ada seminar berstatus Selesai.");
            } else if (currentRows.isEmpty()) {
                emptyState.setText("Belum ada pendaftaran pada seminar yang selesai.");
            } else {
                emptyState.setText("Tidak ada peserta yang sesuai dengan pencarian atau filter.");
            }
        }
        rangeLabel.setText("Menampilkan " + (filteredRows.isEmpty() ? 0 : start + 1) + "-"
                + end + " dari " + filteredRows.size() + " peserta");
        int pages = Math.max(1, pageCount());
        pageLabel.setText((currentPage + 1) + " / " + pages);
        previousPageButton.setEnabled(currentPage > 0);
        nextPageButton.setEnabled(currentPage + 1 < pages);
        tableScrollPane.revalidate();
        tableScrollPane.repaint();
    }

    private void resetFilters() {
        searchField.setText("");
        certificateFilter.setSelectedIndex(0);
        currentPage = 0;
        applyFilters();
    }

    private List<CertificateRow> allReadyRows() {
        Map<String, Seminar> seminarsById = new HashMap<>();
        seminarRepository.findAll().stream()
                .filter(seminar -> seminar.status() == SeminarStatus.COMPLETED)
                .forEach(seminar -> seminarsById.put(seminar.id(), seminar));
        Map<String, Participant> participantsById = new HashMap<>();
        participantRepository.findAllParticipants().forEach(participant ->
                participantsById.put(participant.id(), participant));
        Map<String, CertificateRecord> issuedByRegistration = new HashMap<>();
        certificateRepository.findAll().forEach(certificate ->
                issuedByRegistration.put(certificate.registrationId(), certificate));

        List<CertificateRow> ready = new ArrayList<>();
        for (ParticipantRegistration registration : participantRepository.findAllRegistrations()) {
            Seminar seminar = seminarsById.get(registration.seminarId());
            Participant participant = participantsById.get(registration.participantId());
            if (seminar == null) {
                continue;
            }
            if (participant == null) {
                throw new IllegalStateException(
                        "Data peserta tidak ditemukan untuk pendaftaran " + registration.id());
            }
            if (registration.attendanceStatus() != AttendanceStatus.PRESENT
                    || issuedByRegistration.containsKey(registration.id())) {
                continue;
            }
            ready.add(new CertificateRow(registration, participant, seminar, null));
        }
        return ready;
    }

    private void issueAllEligible() {
        List<CertificateRow> ready = allReadyRows();
        if (ready.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Tidak ada peserta yang siap menerima sertifikat.",
                    "Penerbitan Sertifikat", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int confirmation = JOptionPane.showConfirmDialog(this,
                "Terbitkan sertifikat untuk " + ready.size() + " peserta yang memenuhi syarat?\n"
                        + "Sertifikat yang sudah terbit tidak akan dibuat ulang.",
                "Konfirmasi Terbitkan Semua", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }
        issueAllButton.setEnabled(false);
        issueAllButton.setText("Memproses penerbitan...");
        new SwingWorker<BatchResult, Void>() {
            @Override
            protected BatchResult doInBackground() {
                int issued = 0;
                List<String> failures = new ArrayList<>();
                for (CertificateRow row : ready) {
                    try {
                        issueLatestRegistration(row);
                        issued++;
                    } catch (RuntimeException exception) {
                        failures.add(row.participant().name() + ": " + exception.getMessage());
                    }
                }
                return new BatchResult(issued, failures);
            }

            @Override
            protected void done() {
                issueAllButton.setEnabled(true);
                try {
                    BatchResult result = get();
                    refreshData();
                    String message = "Sertifikat berhasil diterbitkan: " + result.issued() + ".";
                    if (!result.failures().isEmpty()) {
                        message += "\nGagal: " + result.failures().size() + ".\n"
                                + String.join("\n", result.failures().stream().limit(5).toList());
                        if (result.failures().size() > 5) {
                            message += "\n... dan " + (result.failures().size() - 5) + " kegagalan lainnya.";
                        }
                    }
                    JOptionPane.showMessageDialog(CertificateManagementPanel.this, message,
                            "Hasil Penerbitan", result.failures().isEmpty()
                                    ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    JOptionPane.showMessageDialog(CertificateManagementPanel.this,
                            "Proses penerbitan terhenti.", "Penerbitan Sertifikat",
                            JOptionPane.ERROR_MESSAGE);
                } catch (ExecutionException exception) {
                    JOptionPane.showMessageDialog(CertificateManagementPanel.this,
                            "Gagal menyelesaikan penerbitan: " + exception.getCause().getMessage(),
                            "Penerbitan Sertifikat", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void issueOne(CertificateRow row) {
        if (!isReady(row)) {
            JOptionPane.showMessageDialog(this, "Peserta belum memenuhi syarat untuk diterbitkan.",
                    "Sertifikat Terkunci", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirmation = JOptionPane.showConfirmDialog(this,
                "Terbitkan sertifikat untuk " + row.participant().name() + " pada seminar ini?",
                "Konfirmasi Penerbitan", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            CertificateRecord issued = issueLatestRegistration(row);
            refreshData();
            JOptionPane.showMessageDialog(this,
                    "Sertifikat berhasil diterbitkan.\nNomor: " + issued.certificateNumber(),
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Gagal Menerbitkan Sertifikat", JOptionPane.ERROR_MESSAGE);
            refreshData();
        }
    }

    private CertificateRecord issueLatestRegistration(CertificateRow row) {
        ParticipantRegistration latest = participantRepository.findAllRegistrations().stream()
                .filter(registration -> registration.id().equals(row.registration().id()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Pendaftaran peserta tidak ditemukan."));
        return issuanceService.issue(latest, row.participant(), row.seminar());
    }

    private void preview(CertificateRow row) {
        if (row.certificate() == null && !isReady(row)) {
            JOptionPane.showMessageDialog(this,
                    "Sertifikat belum dapat diterbitkan karena status kehadiran peserta adalah "
                            + row.registration().attendanceStatus().getLabel() + ".",
                    "Sertifikat Belum Tersedia", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            BufferedImage image = issuanceService.preview(
                    row.registration(), row.participant(), row.seminar());
            Rectangle screenBounds = GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getMaximumWindowBounds();
            Dimension previewSize = fitPreviewImage(
                    new Dimension(image.getWidth(), image.getHeight()),
                    new Dimension(Math.max(1, screenBounds.width - 140),
                            Math.max(1, screenBounds.height - 180)));
            int width = previewSize.width;
            int height = previewSize.height;
            ImageIcon icon = new ImageIcon(image.getScaledInstance(
                    width, height, java.awt.Image.SCALE_SMOOTH));
            JLabel preview = new JLabel(icon, SwingConstants.CENTER);
            JPanel previewCanvas = new JPanel(new GridBagLayout());
            previewCanvas.setBackground(Color.WHITE);
            previewCanvas.add(preview);
            previewCanvas.setPreferredSize(new Dimension(width + 32, height + 32));
            JOptionPane optionPane = new JOptionPane(
                    previewCanvas, JOptionPane.PLAIN_MESSAGE, JOptionPane.DEFAULT_OPTION);
            Component dialogParent = SwingUtilities.getWindowAncestor(this);
            JDialog dialog = optionPane.createDialog(
                    dialogParent == null ? this : dialogParent, "Preview Sertifikat");
            dialog.setResizable(false);
            dialog.pack();
            dialog.setLocationRelativeTo(null);
            dialog.setVisible(true);
            dialog.dispose();
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Gagal Menampilkan Preview", JOptionPane.ERROR_MESSAGE);
        }
    }

    static Dimension fitPreviewImage(Dimension imageSize, Dimension availableSize) {
        if (imageSize == null || availableSize == null
                || imageSize.width <= 0 || imageSize.height <= 0
                || availableSize.width <= 0 || availableSize.height <= 0) {
            throw new IllegalArgumentException("Ukuran gambar dan area preview harus valid.");
        }
        float scale = Math.min(1f, Math.min(
                availableSize.width / (float) imageSize.width,
                availableSize.height / (float) imageSize.height));
        return new Dimension(
                Math.max(1, Math.round(imageSize.width * scale)),
                Math.max(1, Math.round(imageSize.height * scale)));
    }

    static Path resolveInitialTemplateDirectory(Path home, Path defaultDirectory) {
        if (home != null) {
            for (String folder : List.of("Downloads", "Documents")) {
                Path candidate = home.resolve(folder);
                if (Files.isDirectory(candidate)) {
                    return candidate;
                }
            }
        }
        if (defaultDirectory != null && Files.isDirectory(defaultDirectory)) {
            return defaultDirectory;
        }
        if (home != null && Files.isDirectory(home)) {
            return home;
        }
        throw new IllegalStateException("Folder awal pemilihan desain tidak ditemukan.");
    }

    private void download(CertificateRow row) {
        if (row.certificate() == null) {
            return;
        }
        Path source = Path.of(row.certificate().pdfPath());
        if (!Files.isRegularFile(source)) {
            JOptionPane.showMessageDialog(this, "File PDF sertifikat tidak ditemukan.",
                    "Gagal Mengunduh", JOptionPane.ERROR_MESSAGE);
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Salinan Sertifikat");
        chooser.setSelectedFile(source.getFileName().toFile());
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path destination = chooser.getSelectedFile().toPath();
        if (!destination.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            destination = destination.resolveSibling(destination.getFileName() + ".pdf");
        }
        if (source.toAbsolutePath().normalize().equals(destination.toAbsolutePath().normalize())) {
            JOptionPane.showMessageDialog(this, "File sertifikat sudah berada pada lokasi tersebut.",
                    "Unduh Sertifikat", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
            JOptionPane.showMessageDialog(this, "Sertifikat berhasil disimpan ke:\n" + destination,
                    "Unduh Sertifikat", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException exception) {
            JOptionPane.showMessageDialog(this, "Gagal menyalin PDF: " + exception.getMessage(),
                    "Gagal Mengunduh", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openTemplateSettings() {
        if (completedSeminars.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Template sertifikat dapat diatur setelah terdapat seminar berstatus Selesai.",
                    "Seminar Belum Selesai", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        TemplateSettingsDialog settings = new TemplateSettingsDialog();
        int choice = JOptionPane.showConfirmDialog(this, settings,
                "Atur Template Sertifikat", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        SeminarOption selected = (SeminarOption) settings.seminarSelector.getSelectedItem();
        if (selected == null || selected.id() == null) {
            JOptionPane.showMessageDialog(this, "Pilih seminar untuk menyimpan template.",
                    "Template Belum Dipilih", JOptionPane.WARNING_MESSAGE);
            return;
        }
        boolean useSystemTemplate = settings.systemTemplateButton.isSelected();
        if (!useSystemTemplate && settings.selectedImagePath == null) {
            JOptionPane.showMessageDialog(this, "Unggah desain PNG atau JPG terlebih dahulu.",
                    "Desain Belum Dipilih", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            certificateRepository.saveTemplate(
                    selected.id(), useSystemTemplate, settings.selectedImagePath,
                    ((Number) settings.xPosition.getValue()).intValue(),
                    ((Number) settings.yPosition.getValue()).intValue(),
                    ((Number) settings.fontSize.getValue()).intValue());
            JOptionPane.showMessageDialog(this, "Template sertifikat berhasil disimpan.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Gagal Menyimpan Template", JOptionPane.ERROR_MESSAGE);
        }
    }

    private class TemplateSettingsDialog extends JPanel {
        private final JComboBox<SeminarOption> seminarSelector = new JComboBox<>();
        private final javax.swing.JRadioButton systemTemplateButton =
                new javax.swing.JRadioButton("Template bawaan sistem");
        private final javax.swing.JRadioButton customTemplateButton =
                new javax.swing.JRadioButton("Upload desain sertifikat sendiri");
        private final JButton uploadButton = new JButton("Unggah / Ganti Desain");
        private final JButton removeButton = new JButton("Hapus Desain");
        private final JLabel previewLabel = new JLabel("", SwingConstants.CENTER);
        private final JSpinner xPosition = new JSpinner(new SpinnerNumberModel(50, 25, 75, 1));
        private final JSpinner yPosition = new JSpinner(new SpinnerNumberModel(84, 55, 90, 1));
        private final JSpinner fontSize = new JSpinner(new SpinnerNumberModel(16, 12, 36, 1));
        private final CertificatePdfService previewPdfService = new CertificatePdfService();
        private Path selectedImagePath;
        private TemplateSettingsDialog() {
            setLayout(new BorderLayout(10, 10));
            setPreferredSize(new Dimension(680, 480));
            seminarSelector.addItem(new SeminarOption(null, "Pilih seminar..."));
            completedSeminars.forEach(seminar ->
                    seminarSelector.addItem(new SeminarOption(seminar.id(), seminar.title())));
            seminarSelector.addActionListener(event -> loadSelectedTemplate());

            ButtonGroup templateGroup = new ButtonGroup();
            templateGroup.add(systemTemplateButton);
            templateGroup.add(customTemplateButton);
            systemTemplateButton.addActionListener(event -> updateTemplatePreview());
            customTemplateButton.addActionListener(event -> updateTemplatePreview());
            xPosition.addChangeListener(event -> updateTemplatePreview());
            yPosition.addChangeListener(event -> updateTemplatePreview());
            fontSize.addChangeListener(event -> updateTemplatePreview());
            uploadButton.addActionListener(event -> chooseTemplateImage());
            removeButton.addActionListener(event -> {
                selectedImagePath = null;
                systemTemplateButton.setSelected(true);
                updateTemplatePreview();
            });

            JPanel controls = new JPanel(new GridBagLayout());
            GridBagConstraints c = new GridBagConstraints();
            c.insets = new Insets(4, 5, 4, 5);
            c.fill = GridBagConstraints.HORIZONTAL;
            c.gridx = 0;
            c.gridy = 0;
            c.gridwidth = 2;
            c.weightx = 1;
            controls.add(new JLabel("Seminar"), c);
            c.gridy++;
            controls.add(seminarSelector, c);
            c.gridy++;
            controls.add(systemTemplateButton, c);
            c.gridy++;
            controls.add(customTemplateButton, c);
            c.gridy++;
            c.gridwidth = 1;
            c.weightx = 0;
            controls.add(uploadButton, c);
            c.gridx = 1;
            controls.add(removeButton, c);

            JPanel positionSettings = new JPanel(new GridLayout(1, 6, 8, 0));
            positionSettings.setBorder(BorderFactory.createTitledBorder("Posisi dan ukuran tulisan"));
            positionSettings.add(new JLabel("Posisi X (%)"));
            positionSettings.add(xPosition);
            positionSettings.add(new JLabel("Posisi Y (%)"));
            positionSettings.add(yPosition);
            positionSettings.add(new JLabel("Ukuran"));
            positionSettings.add(fontSize);

            JPanel top = new JPanel(new BorderLayout(0, 6));
            top.add(controls, BorderLayout.CENTER);
            top.add(positionSettings, BorderLayout.SOUTH);
            previewLabel.setOpaque(true);
            previewLabel.setBackground(new Color(248, 250, 252));
            previewLabel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createTitledBorder("Preview desain"),
                    BorderFactory.createEmptyBorder(8, 8, 8, 8)));
            add(top, BorderLayout.NORTH);
            add(previewLabel, BorderLayout.CENTER);
            seminarSelector.setSelectedIndex(1);
        }

        private void loadSelectedTemplate() {
            SeminarOption selected = (SeminarOption) seminarSelector.getSelectedItem();
            if (selected == null || selected.id() == null) {
                selectedImagePath = null;
                systemTemplateButton.setSelected(true);
                updateTemplatePreview();
                return;
            }
            CertificateTemplate template = certificateRepository.findTemplate(selected.id());
            selectedImagePath = template.imagePath() == null ? null : Path.of(template.imagePath());
            systemTemplateButton.setSelected(template.usesSystemTemplate());
            customTemplateButton.setSelected(!template.usesSystemTemplate());
            xPosition.setValue(template.textXPercent());
            yPosition.setValue(template.textYPercent());
            fontSize.setValue(template.fontSize());
            updateTemplatePreview();
        }

        private void chooseTemplateImage() {
            JFileChooser chooser = new JFileChooser(initialTemplateDirectory().toFile());
            chooser.setDialogTitle("Pilih Desain Sertifikat");
            chooser.setFileFilter(new FileNameExtensionFilter(
                    "Gambar sertifikat (PNG, JPG, JPEG)", "png", "jpg", "jpeg"));
            chooser.setPreferredSize(new Dimension(900, 600));
            if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
                return;
            }
            Path selected = chooser.getSelectedFile().toPath();
            try {
                BufferedImage image = ImageIO.read(selected.toFile());
                if (image == null) {
                    throw new IllegalArgumentException("File bukan gambar PNG atau JPEG yang valid.");
                }
                selectedImagePath = selected;
                customTemplateButton.setSelected(true);
                updateTemplatePreview();
            } catch (IOException | IllegalArgumentException exception) {
                JOptionPane.showMessageDialog(this, exception.getMessage(),
                        "Gagal Membuka Desain", JOptionPane.ERROR_MESSAGE);
            }
        }

        private Path initialTemplateDirectory() {
            Path home = Path.of(System.getProperty("user.home", "."));
            File defaultDirectory = FileSystemView.getFileSystemView().getDefaultDirectory();
            return resolveInitialTemplateDirectory(
                    home, defaultDirectory == null ? null : defaultDirectory.toPath());
        }

        private void updateTemplatePreview() {
            removeButton.setEnabled(selectedImagePath != null && Files.isRegularFile(selectedImagePath));
            uploadButton.setEnabled(customTemplateButton.isSelected());
            SeminarOption selected = (SeminarOption) seminarSelector.getSelectedItem();
            if (selected == null || selected.id() == null) {
                previewLabel.setIcon(null);
                previewLabel.setText("Pilih seminar untuk melihat preview desain sertifikat.");
                return;
            }
            Seminar seminar = completedSeminars.stream()
                    .filter(item -> item.id().equals(selected.id()))
                    .findFirst()
                    .orElse(null);
            if (seminar == null) {
                previewLabel.setIcon(null);
                previewLabel.setText("Data seminar tidak ditemukan.");
                return;
            }
            boolean useSystemTemplate = systemTemplateButton.isSelected();
            if (!useSystemTemplate && (selectedImagePath == null || !Files.isRegularFile(selectedImagePath))) {
                previewLabel.setIcon(null);
                previewLabel.setText("Unggah desain PNG atau JPG untuk melihat preview.");
                return;
            }
            try {
                if (!useSystemTemplate) {
                    BufferedImage selectedImage = ImageIO.read(selectedImagePath.toFile());
                    if (selectedImage == null) {
                        throw new IOException("Format gambar tidak dapat dibaca.");
                    }
                }
                CertificateTemplate template = new CertificateTemplate(
                        selected.id(),
                        useSystemTemplate ? null : selectedImagePath.toAbsolutePath().toString(),
                        ((Number) xPosition.getValue()).intValue(),
                        ((Number) yPosition.getValue()).intValue(),
                        ((Number) fontSize.getValue()).intValue());
                Participant sampleParticipant = new Participant(
                        "template-preview", "Nama Peserta", "NIM/NIK",
                        "Fakultas Contoh", "Program Studi Contoh", "preview@example.com");
                byte[] pdf = previewPdfService.createPdf(
                        sampleParticipant, seminar, "BELUM DITERBITKAN", template);
                BufferedImage image = previewPdfService.renderPreview(pdf);
                float scale = Math.min(600f / image.getWidth(), 260f / image.getHeight());
                int width = Math.max(1, Math.round(image.getWidth() * scale));
                int height = Math.max(1, Math.round(image.getHeight() * scale));
                previewLabel.setText("");
                previewLabel.setIcon(new ImageIcon(
                        image.getScaledInstance(width, height, java.awt.Image.SCALE_SMOOTH)));
            } catch (IOException | RuntimeException exception) {
                previewLabel.setIcon(null);
                previewLabel.setText("Gagal membaca desain: " + exception.getMessage());
            }
        }
    }

    private enum CertificateState {
        ISSUED("Sudah Terbit"),
        READY("Siap Terbit"),
        LOCKED("Terkunci");

        private final String label;

        CertificateState(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private record SeminarOption(String id, String title) {
        @Override
        public String toString() {
            return title;
        }
    }

    private record CertificateRow(
            ParticipantRegistration registration,
            Participant participant,
            Seminar seminar,
            CertificateRecord certificate) {
    }

    private record BatchResult(int issued, List<String> failures) {
    }

    private static final class CertificateTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {
                "No.", "Nama & Identitas Peserta", "Nomor Sertifikat",
                "Status Kehadiran", "Status Sertifikat", "Aksi"
        };
        private List<CertificateRow> rows = List.of();
        private int firstRowNumber;

        private void setRows(List<CertificateRow> rows, int firstRowNumber) {
            this.rows = new ArrayList<>(rows);
            this.firstRowNumber = firstRowNumber;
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
        public Class<?> getColumnClass(int columnIndex) {
            return switch (columnIndex) {
                case 0 -> Integer.class;
                case 1 -> Participant.class;
                case 2 -> String.class;
                case 3 -> AttendanceStatus.class;
                case 4 -> CertificateState.class;
                case 5 -> CertificateRow.class;
                default -> Object.class;
            };
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            CertificateRow row = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> firstRowNumber + rowIndex + 1;
                case 1 -> row.participant();
                case 2 -> row.certificate() == null ? "—" : row.certificate().certificateNumber();
                case 3 -> row.registration().attendanceStatus();
                case 4 -> stateOfRow(row);
                case 5 -> row;
                default -> "";
            };
        }

        private CertificateState stateOfRow(CertificateRow row) {
            if (row.certificate() != null) {
                return CertificateState.ISSUED;
            }
            return row.registration().attendanceStatus() == AttendanceStatus.PRESENT
                    ? CertificateState.READY : CertificateState.LOCKED;
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == 5;
        }
    }

    private static final class SummaryCard extends SurfacePanel {
        private final JLabel value = new JLabel("0");

        private SummaryCard(String icon, String title, Color iconBackground, Color iconForeground) {
            super(new BorderLayout(12, 0), Theme.WHITE, 12);
            setBorder(BorderFactory.createEmptyBorder(13, 14, 13, 12));
            JPanel iconBadge = new JPanel(new BorderLayout());
            iconBadge.setBackground(iconBackground);
            iconBadge.setPreferredSize(new Dimension(52, 52));
            JLabel iconLabel = new JLabel(icon, SwingConstants.CENTER);
            iconLabel.setFont(new Font("Segoe UI Symbol", Font.BOLD, 24));
            iconLabel.setForeground(iconForeground);
            iconBadge.add(iconLabel, BorderLayout.CENTER);
            JPanel content = new JPanel();
            content.setOpaque(false);
            content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));
            value.setFont(new Font("Segoe UI", Font.BOLD, 25));
            value.setForeground(Theme.NAVY);
            JLabel label = new JLabel(title);
            label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            label.setForeground(Theme.TEXT);
            content.add(value);
            content.add(javax.swing.Box.createVerticalStrut(2));
            content.add(label);
            add(iconBadge, BorderLayout.WEST);
            add(content, BorderLayout.CENTER);
        }

        private void setValue(long count) {
            value.setText(Long.toString(count));
        }
    }

    private static final class CertificateContent extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return Math.max(16, visibleRect.height - 16);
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

    private static final class CenteredRenderer extends DefaultTableCellRenderer {
        private CenteredRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setForeground(Theme.TEXT);
            setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            return this;
        }
    }

    private static final class ParticipantRenderer extends JPanel implements TableCellRenderer {
        private final JLabel name = new JLabel();
        private final JLabel identity = new JLabel();

        private ParticipantRenderer() {
            setOpaque(true);
            setLayout(new javax.swing.BoxLayout(this, javax.swing.BoxLayout.Y_AXIS));
            name.setFont(Theme.BODY_BOLD);
            name.setForeground(Theme.NAVY);
            identity.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            identity.setForeground(Theme.MUTED);
            add(name);
            add(javax.swing.Box.createVerticalStrut(3));
            add(identity);
            setBorder(BorderFactory.createEmptyBorder(6, 9, 6, 6));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            Participant participant = (Participant) value;
            name.setText(participant.name());
            identity.setText("NIM/NIK: " + participant.identityNumber() + "  •  "
                    + participant.studyProgram());
            setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            return this;
        }
    }

    private static final class BadgeRenderer extends JPanel implements TableCellRenderer {
        private final JLabel badge = new JLabel("", SwingConstants.CENTER);

        private BadgeRenderer() {
            setOpaque(true);
            setLayout(new FlowLayout(FlowLayout.CENTER, 0, 17));
            badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
            badge.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            badge.setOpaque(true);
            add(badge);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            if (value instanceof AttendanceStatus status) {
                badge.setText(status.getLabel());
                badge.setForeground(attendanceForeground(status));
                badge.setBackground(attendanceBackground(status));
            } else if (value instanceof CertificateState state) {
                badge.setText(state.label);
                badge.setForeground(certificateForeground(state));
                badge.setBackground(certificateBackground(state));
            }
            setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            return this;
        }

        private Color attendanceForeground(AttendanceStatus status) {
            return switch (status) {
                case PRESENT -> GREEN;
                case UNCONFIRMED -> YELLOW;
                case ABSENT, CANCELLED -> RED;
                case EXCUSED -> BLUE;
            };
        }

        private Color attendanceBackground(AttendanceStatus status) {
            return switch (status) {
                case PRESENT -> new Color(229, 244, 235);
                case UNCONFIRMED -> new Color(251, 242, 222);
                case ABSENT, CANCELLED -> new Color(250, 231, 231);
                case EXCUSED -> new Color(228, 239, 249);
            };
        }

        private Color certificateForeground(CertificateState state) {
            return switch (state) {
                case ISSUED -> GREEN;
                case READY -> YELLOW;
                case LOCKED -> GRAY;
            };
        }

        private Color certificateBackground(CertificateState state) {
            return switch (state) {
                case ISSUED -> new Color(229, 244, 235);
                case READY -> new Color(251, 242, 222);
                case LOCKED -> new Color(237, 239, 242);
            };
        }
    }

    private final class ActionRenderer extends JPanel implements TableCellRenderer {
        private ActionRenderer() {
            setOpaque(true);
            setLayout(new FlowLayout(FlowLayout.CENTER, 4, 15));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            removeAll();
            CertificateRow certificateRow = (CertificateRow) value;
            setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            JButton preview = actionButton("Preview sertifikat", "◉");
            JButton download = actionButton("Unduh PDF", "↓");
            JButton issue = actionButton("Terbitkan sertifikat", "✓");
            preview.setEnabled(true);
            download.setEnabled(certificateRow.certificate() != null);
            issue.setEnabled(isReady(certificateRow));
            add(preview);
            add(download);
            add(issue);
            return this;
        }
    }

    private final class ActionEditor extends javax.swing.AbstractCellEditor implements TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 15));
        private final JButton preview = actionButton("Preview sertifikat", "◉");
        private final JButton download = actionButton("Unduh PDF", "↓");
        private final JButton issue = actionButton("Terbitkan sertifikat", "✓");
        private CertificateRow row;

        private ActionEditor() {
            panel.setOpaque(true);
            preview.addActionListener(event -> runAction("preview"));
            download.addActionListener(event -> runAction("download"));
            issue.addActionListener(event -> runAction("issue"));
            panel.add(preview);
            panel.add(download);
            panel.add(issue);
        }

        @Override
        public Component getTableCellEditorComponent(
                JTable table, Object value, boolean selected, int rowIndex, int column) {
            row = (CertificateRow) value;
            panel.setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            preview.setEnabled(true);
            download.setEnabled(row.certificate() != null);
            issue.setEnabled(isReady(row));
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return row;
        }

        private void runAction(String action) {
            fireEditingStopped();
            if (row == null) {
                return;
            }
            switch (action) {
                case "preview" -> preview(row);
                case "download" -> download(row);
                case "issue" -> issueOne(row);
                default -> throw new IllegalArgumentException("Aksi sertifikat tidak dikenal: " + action);
            }
        }
    }

    private static JButton actionButton(String accessibleLabel, String icon) {
        JButton button = new JButton(icon);
        button.setToolTipText(accessibleLabel);
        button.getAccessibleContext().setAccessibleName(accessibleLabel);
        button.setFont(new Font("Segoe UI Symbol", Font.BOLD, 16));
        button.setForeground(Theme.NAVY);
        button.setBackground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(2, 5, 2, 5)));
        button.setPreferredSize(new Dimension(34, 30));
        return button;
    }
}
