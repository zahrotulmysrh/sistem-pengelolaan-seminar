package id.ac.unhasy.seminar.ui.admin;

import id.ac.unhasy.seminar.data.ParticipantRepository;
import id.ac.unhasy.seminar.data.SeminarRepository;
import id.ac.unhasy.seminar.model.AttendanceStatus;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.ParticipantRegistration;
import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.ui.common.SurfacePanel;
import id.ac.unhasy.seminar.ui.common.Theme;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.BasicStroke;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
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
import java.awt.RenderingHints;
import java.awt.Rectangle;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

public class ParticipantManagementPanel extends JPanel {
    private static final int PAGE_SIZE = 5;
    private static final DateTimeFormatter REGISTRATION_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", new Locale("id", "ID"));
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Color GREEN = new Color(47, 139, 91);
    private static final Color YELLOW = new Color(172, 119, 31);
    private static final Color RED = new Color(186, 72, 72);
    private static final Color BLUE = new Color(47, 119, 174);
    private static final Color GRAY = new Color(104, 116, 128);

    private final SeminarRepository seminarRepository;
    private final ParticipantRepository participantRepository;
    private final JComboBox<SeminarOption> seminarSelector = new JComboBox<>();
    private final HintTextField searchField = new HintTextField();
    private final JComboBox<Object> attendanceFilter = new JComboBox<>();
    private final JButton addParticipantButton = new JButton("+ Tambah Peserta");
    private final ParticipantTableModel tableModel = new ParticipantTableModel();
    private final JTable participantTable = new JTable(tableModel);
    private final JScrollPane tableScrollPane = new JScrollPane(participantTable);
    private final CardLayout tableCardLayout = new CardLayout();
    private final JPanel tableArea = new JPanel(tableCardLayout);
    private final JLabel emptyState = new JLabel("", SwingConstants.CENTER);
    private final JLabel rangeLabel = new JLabel();
    private final JLabel pageLabel = new JLabel();
    private final JButton previousPageButton = new JButton("‹ Sebelumnya");
    private final JButton nextPageButton = new JButton("Berikutnya ›");
    private final SummaryCard totalCard = new SummaryCard("♙", "Total Peserta", Theme.PALE_BLUE, Theme.NAVY);
    private final SummaryCard presentCard = new SummaryCard("✓", "Hadir", new Color(229, 244, 235), GREEN);
    private final SummaryCard pendingCard = new SummaryCard("◷", "Belum Dikonfirmasi",
            new Color(251, 242, 222), YELLOW);
    private final SummaryCard absentCard = new SummaryCard("⊘", "Belum Hadir",
            new Color(250, 231, 231), RED);
    private List<Seminar> availableSeminars = List.of();
    private List<ParticipantRow> currentRows = List.of();
    private List<ParticipantRow> filteredRows = List.of();
    private String selectedSeminarId;
    private int currentPage;
    private boolean updatingSeminarOptions;

    public ParticipantManagementPanel(
            SeminarRepository seminarRepository, ParticipantRepository participantRepository) {
        this.seminarRepository = seminarRepository;
        this.participantRepository = participantRepository;
        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);
        add(createScrollableContent(), BorderLayout.CENTER);
        configureListeners();
        configureTable();
        refreshData();
    }

    public void refreshData() {
        String previousSeminarId = selectedSeminarId;
        availableSeminars = seminarRepository.findAll();
        updatingSeminarOptions = true;
        DefaultComboBoxModel<SeminarOption> options = new DefaultComboBoxModel<>();
        options.addElement(new SeminarOption(null, "Semua Seminar"));
        availableSeminars.stream()
                .sorted(Comparator.comparing(Seminar::date).reversed().thenComparing(Seminar::title))
                .forEach(seminar -> options.addElement(new SeminarOption(seminar.id(), seminar.title())));
        seminarSelector.setModel(options);
        if (previousSeminarId != null) {
            for (int i = 1; i < options.getSize(); i++) {
                if (options.getElementAt(i).id().equals(previousSeminarId)) {
                    seminarSelector.setSelectedIndex(i);
                    break;
                }
            }
        }
        updatingSeminarOptions = false;
        updateSelectedSeminar();
    }

    private JScrollPane createScrollableContent() {
        JPanel content = new ParticipantContent();
        content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(26, 28, 24, 28));
        content.add(createHeader());
        content.add(javax.swing.Box.createVerticalStrut(18));
        content.add(createSummarySection());
        content.add(javax.swing.Box.createVerticalStrut(18));
        content.add(createParticipantSection());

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
        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new javax.swing.BoxLayout(titleBlock, javax.swing.BoxLayout.Y_AXIS));
        JLabel breadcrumb = new JLabel("Sistem Pengelolaan Seminar   /   Admin   /   Kelola Peserta & Kehadiran");
        breadcrumb.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        breadcrumb.setForeground(Theme.MUTED);
        JLabel title = new JLabel("Kelola Peserta & Kehadiran");
        title.setFont(Theme.TITLE);
        title.setForeground(Theme.NAVY);
        JLabel description = new JLabel(
                "Kelola data pendaftar, verifikasi pendaftaran, dan catat kehadiran peserta seminar.");
        description.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        description.setForeground(Theme.TEXT);
        titleBlock.add(breadcrumb);
        titleBlock.add(javax.swing.Box.createVerticalStrut(8));
        titleBlock.add(title);
        titleBlock.add(javax.swing.Box.createVerticalStrut(4));
        titleBlock.add(description);

        addParticipantButton.setFont(Theme.BODY_BOLD);
        addParticipantButton.setForeground(Color.WHITE);
        addParticipantButton.setBackground(Theme.NAVY);
        addParticipantButton.setFocusPainted(false);
        addParticipantButton.setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16));
        addParticipantButton.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(addParticipantButton);
        header.add(titleBlock, BorderLayout.CENTER);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel createSummarySection() {
        JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
        cards.setOpaque(false);
        cards.setPreferredSize(new Dimension(900, 98));
        cards.setMinimumSize(new Dimension(600, 98));
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 98));
        cards.add(totalCard);
        cards.add(presentCard);
        cards.add(pendingCard);
        cards.add(absentCard);
        return cards;
    }

    private JPanel createParticipantSection() {
        SurfacePanel section = new SurfacePanel(new BorderLayout(0, 12), Theme.WHITE, 14);
        section.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(3, 0, 0, 0, Theme.GOLD),
                BorderFactory.createEmptyBorder(14, 14, 12, 14)));
        section.setPreferredSize(new Dimension(980, 468));
        section.setMinimumSize(new Dimension(600, 390));
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, 600));

        JPanel controls = new JPanel(new GridBagLayout());
        controls.setOpaque(false);
        controls.setBorder(BorderFactory.createEmptyBorder(0, 0, 2, 0));
        java.awt.GridBagConstraints c = new java.awt.GridBagConstraints();
        c.gridy = 0;
        c.fill = java.awt.GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 0, 10);
        c.gridx = 0;
        c.weightx = 0.9;
        controls.add(styleCombo(seminarSelector), c);
        c.gridx = 1;
        c.weightx = 1.15;
        searchField.setFont(Theme.BODY);
        searchField.setToolTipText("Cari nama, NIM atau email peserta");
        searchField.setPlaceholder("Cari nama, NIM atau email...");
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
        controls.add(searchBox, c);
        c.gridx = 2;
        c.weightx = 0.65;
        controls.add(styleCombo(attendanceFilter), c);
        c.gridx = 3;
        c.weightx = 0;
        c.insets = new Insets(0, 0, 0, 0);
        JButton reset = new JButton("Reset");
        styleSecondaryButton(reset);
        reset.addActionListener(event -> resetFilters());
        controls.add(reset, c);

        tableArea.setOpaque(false);
        emptyState.setFont(Theme.BODY);
        emptyState.setForeground(Theme.MUTED);
        emptyState.setBorder(BorderFactory.createEmptyBorder(28, 12, 28, 12));
        tableArea.add(tableScrollPane, "table");
        tableArea.add(emptyState, "empty");

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        rangeLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        rangeLabel.setForeground(Theme.MUTED);
        JPanel pagination = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pagination.setOpaque(false);
        pageLabel.setFont(Theme.BODY_BOLD);
        pageLabel.setForeground(Theme.NAVY);
        styleSecondaryButton(previousPageButton);
        styleSecondaryButton(nextPageButton);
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
        attendanceFilter.addItem("Semua Kehadiran");
        for (AttendanceStatus status : AttendanceStatus.values()) {
            attendanceFilter.addItem(status);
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
        attendanceFilter.addActionListener(event -> applyFilters());
        addParticipantButton.addActionListener(event -> addParticipant());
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
        participantTable.getTableHeader().setFont(Theme.BODY_BOLD);
        participantTable.getTableHeader().setForeground(Theme.NAVY);
        participantTable.getTableHeader().setBackground(new Color(235, 242, 248));
        participantTable.getTableHeader().setPreferredSize(new Dimension(0, 42));
        participantTable.getTableHeader().setReorderingAllowed(false);
        participantTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        configureTableColumns();
        tableScrollPane.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        tableScrollPane.getViewport().setBackground(Color.WHITE);
    }

    private void configureTableColumns() {
        int timeColumn = tableModel.showsSeminarColumn() ? 4 : 3;
        int statusColumn = timeColumn + 1;
        int actionColumn = statusColumn + 1;
        participantTable.getColumnModel().getColumn(0).setPreferredWidth(48);
        participantTable.getColumnModel().getColumn(1).setPreferredWidth(240);
        participantTable.getColumnModel().getColumn(2).setPreferredWidth(190);
        if (tableModel.showsSeminarColumn()) {
            participantTable.getColumnModel().getColumn(3).setPreferredWidth(220);
        }
        participantTable.getColumnModel().getColumn(timeColumn).setPreferredWidth(145);
        participantTable.getColumnModel().getColumn(statusColumn).setPreferredWidth(155);
        participantTable.getColumnModel().getColumn(actionColumn).setPreferredWidth(140);
        participantTable.getColumnModel().getColumn(0).setCellRenderer(new CenteredTextRenderer());
        participantTable.getColumnModel().getColumn(1).setCellRenderer(new ParticipantCellRenderer());
        participantTable.getColumnModel().getColumn(2).setCellRenderer(new WrappingTextRenderer());
        participantTable.getColumnModel().getColumn(timeColumn).setCellRenderer(new CenteredTextRenderer());
        participantTable.getColumnModel().getColumn(statusColumn).setCellRenderer(new AttendanceCellRenderer());
        participantTable.getColumnModel().getColumn(actionColumn).setCellRenderer(new ActionCellRenderer());
        participantTable.getColumnModel().getColumn(actionColumn).setCellEditor(new ActionCellEditor());
    }

    private void updateSelectedSeminar() {
        SeminarOption selected = (SeminarOption) seminarSelector.getSelectedItem();
        selectedSeminarId = selected == null ? null : selected.id();
        currentPage = 0;
        addParticipantButton.setEnabled(!availableSeminars.isEmpty());
        tableModel.setShowSeminarColumn(selectedSeminarId == null);
        configureTableColumns();
        Map<String, Participant> participantsById = new HashMap<>();
        for (Participant participant : participantRepository.findAllParticipants()) {
            participantsById.put(participant.id(), participant);
        }
        Map<String, String> seminarTitlesById = new HashMap<>();
        for (Seminar seminar : availableSeminars) {
            seminarTitlesById.put(seminar.id(), seminar.title());
        }
        currentRows = participantRepository.findAllRegistrations().stream()
                .filter(registration -> selectedSeminarId == null
                        || registration.seminarId().equals(selectedSeminarId))
                .map(registration -> {
                    Participant participant = participantsById.get(registration.participantId());
                    if (participant == null) {
                        throw new IllegalStateException(
                                "Data peserta tidak ditemukan untuk pendaftaran " + registration.id());
                    }
                    return new ParticipantRow(registration, participant,
                            seminarTitlesById.getOrDefault(registration.seminarId(), registration.seminarId()));
                })
                .sorted(Comparator.comparing(
                        (ParticipantRow row) -> row.registration().registeredAt()).reversed())
                .toList();
        updateSummaryCards();
        applyFilters();
    }

    private void updateSummaryCards() {
        totalCard.setValue(currentRows.size());
        presentCard.setValue(countStatus(AttendanceStatus.PRESENT));
        pendingCard.setValue(countStatus(AttendanceStatus.UNCONFIRMED));
        absentCard.setValue(countStatus(AttendanceStatus.ABSENT));
    }

    private long countStatus(AttendanceStatus status) {
        return currentRows.stream()
                .filter(row -> row.registration().attendanceStatus() == status)
                .count();
    }

    private void applyFilters() {
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        Object selectedStatus = attendanceFilter.getSelectedItem();
        AttendanceStatus filter = selectedStatus instanceof AttendanceStatus status ? status : null;
        filteredRows = currentRows.stream()
                .filter(row -> query.isEmpty()
                        || row.participant().name().toLowerCase(Locale.ROOT).contains(query)
                        || row.participant().identityNumber().toLowerCase(Locale.ROOT).contains(query)
                        || row.participant().email().toLowerCase(Locale.ROOT).contains(query))
                .filter(row -> filter == null || row.registration().attendanceStatus() == filter)
                .toList();
        currentPage = Math.min(currentPage, Math.max(0, pageCount() - 1));
        updateTablePage();
    }

    private int pageCount() {
        return (filteredRows.size() + PAGE_SIZE - 1) / PAGE_SIZE;
    }

    private void updateTablePage() {
        int start = currentPage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, filteredRows.size());
        List<ParticipantRow> pageRows = start < end ? filteredRows.subList(start, end) : List.of();
        tableModel.setRows(pageRows, start);
        boolean hasRows = !filteredRows.isEmpty();
        tableCardLayout.show(tableArea, hasRows ? "table" : "empty");
        if (!hasRows) {
            if (currentRows.isEmpty() && selectedSeminarId == null) {
                emptyState.setText("Belum ada peserta yang terdaftar pada semua seminar.");
            } else if (currentRows.isEmpty()) {
                emptyState.setText("Belum ada peserta yang terdaftar pada seminar ini.");
            } else {
                emptyState.setText("Tidak ada peserta yang sesuai dengan pencarian atau filter.");
            }
        }
        int first = filteredRows.isEmpty() ? 0 : start + 1;
        int last = filteredRows.isEmpty() ? 0 : end;
        rangeLabel.setText("Menampilkan " + first + "-" + last + " dari " + filteredRows.size() + " peserta");
        int pages = Math.max(1, pageCount());
        pageLabel.setText((currentPage + 1) + " / " + pages);
        previousPageButton.setEnabled(currentPage > 0);
        nextPageButton.setEnabled(currentPage + 1 < pages);
        tableScrollPane.revalidate();
        tableScrollPane.repaint();
    }

    private void resetFilters() {
        searchField.setText("");
        attendanceFilter.setSelectedIndex(0);
        currentPage = 0;
        applyFilters();
    }

    private void addParticipant() {
        if (availableSeminars.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Belum ada seminar untuk menerima pendaftaran.",
                    "Seminar Tidak Tersedia", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JComboBox<SeminarOption> registrationSeminarSelector = new JComboBox<>();
        registrationSeminarSelector.addItem(new SeminarOption(null, "Pilih seminar..."));
        availableSeminars.stream()
                .sorted(Comparator.comparing(Seminar::date).reversed().thenComparing(Seminar::title))
                .forEach(seminar -> registrationSeminarSelector.addItem(
                        new SeminarOption(seminar.id(), seminar.title())));
        if (selectedSeminarId == null) {
            registrationSeminarSelector.setSelectedIndex(0);
        } else {
            for (int i = 1; i < registrationSeminarSelector.getItemCount(); i++) {
                if (registrationSeminarSelector.getItemAt(i).id().equals(selectedSeminarId)) {
                    registrationSeminarSelector.setSelectedIndex(i);
                    break;
                }
            }
            registrationSeminarSelector.setEnabled(false);
        }
        JTextField nameField = new JTextField(26);
        JTextField identityField = new JTextField(26);
        JTextField institutionField = new JTextField(26);
        JTextField studyProgramField = new JTextField(26);
        JTextField emailField = new JTextField(26);
        JPanel inputFields = new JPanel(new GridLayout(6, 1, 0, 8));
        inputFields.setOpaque(false);
        inputFields.add(createParticipantFormField("Seminar *", registrationSeminarSelector));
        inputFields.add(createParticipantFormField("Nama Peserta *", nameField));
        inputFields.add(createParticipantFormField("NIM/NIK *", identityField));
        inputFields.add(createParticipantFormField("Fakultas atau Instansi *", institutionField));
        inputFields.add(createParticipantFormField("Program Studi *", studyProgramField));
        inputFields.add(createParticipantFormField("Email *", emailField));

        JPanel formContent = new JPanel(new BorderLayout(0, 12));
        formContent.setBackground(Theme.WHITE);
        formContent.setBorder(BorderFactory.createEmptyBorder(18, 20, 12, 20));
        formContent.add(inputFields, BorderLayout.CENTER);

        JPanel formHeader = new JPanel(new java.awt.GridLayout(2, 1, 0, 4));
        formHeader.setBackground(Theme.NAVY);
        formHeader.setBorder(BorderFactory.createEmptyBorder(16, 20, 14, 20));
        JLabel formTitle = new JLabel("Pendaftaran Peserta");
        formTitle.setFont(Theme.SUBTITLE);
        formTitle.setForeground(Theme.WHITE);
        JLabel formDescription = new JLabel("Masukkan data peserta dengan lengkap dan benar.");
        formDescription.setFont(Theme.BODY);
        formDescription.setForeground(Theme.PALE_BLUE);
        formHeader.add(formTitle);
        formHeader.add(formDescription);

        JLabel requiredNote = new JLabel("* Semua kolom wajib diisi");
        requiredNote.setFont(Theme.BODY);
        requiredNote.setForeground(Theme.NAVY);
        requiredNote.setOpaque(true);
        requiredNote.setBackground(Theme.CREAM);
        requiredNote.setBorder(BorderFactory.createEmptyBorder(9, 20, 9, 20));

        JPanel form = new JPanel(new BorderLayout());
        form.setBackground(Theme.WHITE);
        form.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        form.add(formHeader, BorderLayout.NORTH);
        form.add(formContent, BorderLayout.CENTER);
        form.add(requiredNote, BorderLayout.SOUTH);
        form.setPreferredSize(new Dimension(560, 470));

        while (true) {
            int choice = JOptionPane.showConfirmDialog(this, form,
                    "Tambah Peserta", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                return;
            }
            SeminarOption selectedSeminar = (SeminarOption) registrationSeminarSelector.getSelectedItem();
            if (selectedSeminar == null || selectedSeminar.id() == null) {
                JOptionPane.showMessageDialog(this, "Pilih seminar untuk pendaftaran peserta.",
                        "Seminar Belum Dipilih", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            String name = nameField.getText().trim();
            String identityNumber = identityField.getText().trim();
            String institution = institutionField.getText().trim();
            String studyProgram = studyProgramField.getText().trim();
            String email = emailField.getText().trim();
            String validationError = validateParticipant(name, identityNumber, institution, studyProgram, email);
            if (validationError != null) {
                JOptionPane.showMessageDialog(this, validationError,
                        "Validasi Peserta", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            try {
                Participant participant = new Participant(
                        UUID.randomUUID().toString(), name, identityNumber, institution, studyProgram, email);
                participantRepository.register(selectedSeminar.id(), participant, LocalDateTime.now());
                JOptionPane.showMessageDialog(this, "Peserta berhasil didaftarkan.",
                        "Berhasil", JOptionPane.INFORMATION_MESSAGE);
                refreshData();
                return;
            } catch (IllegalArgumentException | IllegalStateException exception) {
                JOptionPane.showMessageDialog(this, exception.getMessage(),
                        "Gagal Menyimpan Peserta", JOptionPane.ERROR_MESSAGE);
                if (exception instanceof IllegalArgumentException) {
                    continue;
                }
                return;
            }
        }
    }

    private JPanel createParticipantFormField(String labelText, JComponent input) {
        JLabel label = new JLabel(labelText);
        label.setFont(Theme.BODY_BOLD);
        label.setForeground(Theme.TEXT);

        input.setFont(Theme.BODY);
        input.setForeground(Theme.TEXT);
        input.setBackground(Theme.WHITE);
        input.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        input.setPreferredSize(new Dimension(500, 36));

        JPanel field = new JPanel(new BorderLayout(0, 4));
        field.setOpaque(false);
        field.add(label, BorderLayout.NORTH);
        field.add(input, BorderLayout.CENTER);
        return field;
    }

    private String validateParticipant(
            String name, String identityNumber, String institution, String studyProgram, String email) {
        if (name.isBlank() || identityNumber.isBlank() || institution.isBlank()
                || studyProgram.isBlank() || email.isBlank()) {
            return "Semua kolom wajib diisi.";
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            return "Format email tidak valid.";
        }
        return null;
    }

    private void showDetails(ParticipantRow row) {
        Participant participant = row.participant();
        ParticipantRegistration registration = row.registration();
        JPanel details = new JPanel(new GridBagLayout());
        details.setBackground(Color.WHITE);
        details.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        addDetailField(details, 0, "Nama Peserta", participant.name());
        addDetailField(details, 1, "NIM/NIK", participant.identityNumber());
        addDetailField(details, 2, "Fakultas / Instansi", participant.institution());
        addDetailField(details, 3, "Program Studi", participant.studyProgram());
        addDetailField(details, 4, "Email", participant.email());
        addDetailField(details, 5, "Seminar", row.seminarTitle());
        addDetailField(details, 6, "Waktu Daftar", registration.registeredAt().format(REGISTRATION_FORMAT));
        addDetailField(details, 7, "Status Kehadiran", registration.attendanceStatus().getLabel());

        JPanel detailsHeader = new JPanel(new GridLayout(2, 1, 0, 4));
        detailsHeader.setBackground(Theme.NAVY);
        detailsHeader.setBorder(BorderFactory.createEmptyBorder(16, 20, 14, 20));
        JLabel detailsTitle = new JLabel("Informasi Peserta");
        detailsTitle.setFont(Theme.SUBTITLE);
        detailsTitle.setForeground(Theme.WHITE);
        JLabel detailsDescription = new JLabel("Data pendaftaran dan status kehadiran peserta.");
        detailsDescription.setFont(Theme.BODY);
        detailsDescription.setForeground(Theme.PALE_BLUE);
        detailsHeader.add(detailsTitle);
        detailsHeader.add(detailsDescription);

        details.setBorder(BorderFactory.createEmptyBorder(12, 20, 16, 20));
        details.setPreferredSize(new Dimension(610, 380));
        JPanel detailContent = new JPanel(new BorderLayout());
        detailContent.setBackground(Theme.WHITE);
        detailContent.add(detailsHeader, BorderLayout.NORTH);
        detailContent.add(details, BorderLayout.CENTER);

        JScrollPane detailsScrollPane = new JScrollPane(detailContent);
        detailsScrollPane.setPreferredSize(new Dimension(650, 420));
        detailsScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        detailsScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        detailsScrollPane.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        detailsScrollPane.getViewport().setBackground(Color.WHITE);
        JOptionPane.showMessageDialog(
                this, detailsScrollPane, "Detail Peserta", JOptionPane.INFORMATION_MESSAGE);
    }

    private void addDetailField(JPanel panel, int row, String label, String value) {
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = row;
        labelConstraints.anchor = GridBagConstraints.LINE_START;
        labelConstraints.fill = GridBagConstraints.HORIZONTAL;
        labelConstraints.weightx = 0;
        labelConstraints.insets = new Insets(5, 0, 5, 12);
        JLabel fieldLabel = new JLabel(label);
        fieldLabel.setFont(Theme.BODY_BOLD);
        fieldLabel.setForeground(Theme.NAVY);
        panel.add(fieldLabel, labelConstraints);

        GridBagConstraints valueConstraints = new GridBagConstraints();
        valueConstraints.gridx = 1;
        valueConstraints.gridy = row;
        valueConstraints.fill = GridBagConstraints.HORIZONTAL;
        valueConstraints.weightx = 1;
        valueConstraints.insets = new Insets(5, 0, 5, 0);
        JTextField valueField = new JTextField(value);
        valueField.setFont(Theme.BODY);
        valueField.setForeground(Theme.TEXT);
        valueField.setBackground(new Color(248, 250, 252));
        valueField.setEditable(false);
        valueField.setPreferredSize(new Dimension(420, 34));
        valueField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(7, 9, 7, 9)));
        panel.add(valueField, valueConstraints);
    }

    private void updateAttendance(ParticipantRow row) {
        AttendanceStatus[] editableStatuses = {
                AttendanceStatus.UNCONFIRMED,
                AttendanceStatus.PRESENT,
                AttendanceStatus.ABSENT,
                AttendanceStatus.EXCUSED
        };
        JComboBox<AttendanceStatus> statusSelector = new JComboBox<>(editableStatuses);
        if (row.registration().attendanceStatus() != AttendanceStatus.CANCELLED) {
            statusSelector.setSelectedItem(row.registration().attendanceStatus());
        }
        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.add(new JLabel("Pilih status kehadiran:"), BorderLayout.NORTH);
        content.add(statusSelector, BorderLayout.CENTER);
        int choice = JOptionPane.showConfirmDialog(this, content, "Ubah Kehadiran",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        AttendanceStatus status = (AttendanceStatus) statusSelector.getSelectedItem();
        ParticipantRegistration updated = row.registration().withAttendanceStatus(status);
        try {
            participantRepository.updateRegistration(updated);
            refreshData();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Gagal Mengubah Kehadiran", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteRegistration(ParticipantRow row) {
        int choice = JOptionPane.showConfirmDialog(this,
                "Hapus pendaftaran " + row.participant().name() + " dari seminar ini?\n"
                        + "Data identitas peserta tetap disimpan.",
                "Konfirmasi Hapus Pendaftaran",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            participantRepository.deleteRegistration(row.registration().id());
            refreshData();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Gagal Menghapus Pendaftaran", JOptionPane.ERROR_MESSAGE);
        }
    }

    private record SeminarOption(String id, String title) {
        @Override
        public String toString() {
            return title;
        }
    }

    private record ParticipantRow(
            ParticipantRegistration registration, Participant participant, String seminarTitle) {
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
            JLabel label = new JLabel("Belum Dikonfirmasi".equals(title)
                    ? "<html>Belum<br>Dikonfirmasi</html>" : title);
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

    private static final class ParticipantTableModel extends AbstractTableModel {
        private static final String[] ALL_SEMINAR_COLUMNS = {
                "No.", "Nama & Identitas Peserta", "Asal Instansi / Fakultas",
                "Nama Seminar", "Waktu Daftar", "Status Kehadiran", "Aksi"
        };
        private static final String[] SINGLE_SEMINAR_COLUMNS = {
                "No.", "Nama & Identitas Peserta", "Asal Instansi / Fakultas",
                "Waktu Daftar", "Status Kehadiran", "Aksi"
        };
        private List<ParticipantRow> rows = List.of();
        private int firstRowNumber;
        private boolean showSeminarColumn = true;

        private boolean showsSeminarColumn() {
            return showSeminarColumn;
        }

        private void setShowSeminarColumn(boolean show) {
            if (showSeminarColumn == show) {
                return;
            }
            showSeminarColumn = show;
            fireTableStructureChanged();
        }

        private void setRows(List<ParticipantRow> rows, int firstRowNumber) {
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
            return showSeminarColumn ? ALL_SEMINAR_COLUMNS.length : SINGLE_SEMINAR_COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return showSeminarColumn ? ALL_SEMINAR_COLUMNS[column] : SINGLE_SEMINAR_COLUMNS[column];
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            if (columnIndex == 0) {
                return Integer.class;
            }
            if (columnIndex == 1) {
                return Participant.class;
            }
            if (columnIndex == 2 || (showSeminarColumn && columnIndex == 3)) {
                return String.class;
            }
            int timeColumn = showSeminarColumn ? 4 : 3;
            if (columnIndex == timeColumn) {
                return LocalDateTime.class;
            }
            if (columnIndex == timeColumn + 1) {
                return AttendanceStatus.class;
            }
            if (columnIndex == timeColumn + 2) {
                return ParticipantRow.class;
            }
            return Object.class;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            ParticipantRow row = rows.get(rowIndex);
            if (columnIndex == 0) {
                return firstRowNumber + rowIndex + 1;
            }
            if (columnIndex == 1) {
                return row.participant();
            }
            if (columnIndex == 2) {
                return row.participant().institution();
            }
            int timeColumn = showSeminarColumn ? 4 : 3;
            if (showSeminarColumn && columnIndex == 3) {
                return row.seminarTitle();
            }
            if (columnIndex == timeColumn) {
                return row.registration().registeredAt();
            }
            if (columnIndex == timeColumn + 1) {
                return row.registration().attendanceStatus();
            }
            if (columnIndex == timeColumn + 2) {
                return row;
            }
            return "";
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == getColumnCount() - 1;
        }
    }

    private static final class CenteredTextRenderer extends DefaultTableCellRenderer {
        private CenteredTextRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setForeground(Theme.TEXT);
            setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            setBorder(BorderFactory.createEmptyBorder(4, 5, 4, 5));
            if (value instanceof LocalDateTime registeredAt) {
                setText(registeredAt.format(REGISTRATION_FORMAT));
            }
            return this;
        }
    }

    private static final class ParticipantCellRenderer extends JPanel implements TableCellRenderer {
        private final JLabel name = new JLabel();
        private final JLabel identity = new JLabel();

        private ParticipantCellRenderer() {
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
            identity.setText("NIM/NIK: " + participant.identityNumber() + "  •  " + participant.studyProgram());
            setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            return this;
        }
    }

    private static final class WrappingTextRenderer extends JTextArea implements TableCellRenderer {
        private WrappingTextRenderer() {
            setLineWrap(true);
            setWrapStyleWord(true);
            setEditable(false);
            setFont(new Font("Segoe UI", Font.PLAIN, 12));
            setBorder(BorderFactory.createEmptyBorder(7, 8, 7, 8));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            setText(value == null ? "" : value.toString());
            setForeground(Theme.TEXT);
            setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            return this;
        }
    }

    private static final class AttendanceCellRenderer extends JPanel implements TableCellRenderer {
        private final StatusBadge label = new StatusBadge();

        private AttendanceCellRenderer() {
            setOpaque(true);
            setLayout(new FlowLayout(FlowLayout.CENTER, 0, 0));
            label.setFont(new Font("Segoe UI", Font.BOLD, 11));
            label.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            add(label);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            AttendanceStatus status = (AttendanceStatus) value;
            label.setText(status.getLabel());
            label.setForeground(statusColor(status));
            label.setBadgeBackground(statusBackground(status));
            setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            return this;
        }

        private static Color statusColor(AttendanceStatus status) {
            return switch (status) {
                case PRESENT -> GREEN;
                case UNCONFIRMED -> YELLOW;
                case ABSENT -> RED;
                case EXCUSED -> BLUE;
                case CANCELLED -> GRAY;
            };
        }

        private static Color statusBackground(AttendanceStatus status) {
            return switch (status) {
                case PRESENT -> new Color(229, 244, 235);
                case UNCONFIRMED -> new Color(251, 242, 222);
                case ABSENT -> new Color(250, 231, 231);
                case EXCUSED -> new Color(228, 239, 249);
                case CANCELLED -> new Color(237, 239, 242);
            };
        }
    }

    private static final class StatusBadge extends JLabel {
        private Color badgeBackground = Color.WHITE;

        private StatusBadge() {
            super("", SwingConstants.CENTER);
            setOpaque(false);
        }

        private void setBadgeBackground(Color color) {
            badgeBackground = color;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(badgeBackground);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
            g2.dispose();
            super.paintComponent(graphics);
        }
    }

    private final class ActionCellRenderer extends JPanel implements TableCellRenderer {
        private ActionCellRenderer() {
            setOpaque(true);
            setLayout(new FlowLayout(FlowLayout.CENTER, 4, 11));
            add(actionButton("Detail peserta", ActionIcon.Type.DETAIL));
            add(actionButton("Ubah kehadiran", ActionIcon.Type.ATTENDANCE));
            add(actionButton("Hapus pendaftaran", ActionIcon.Type.DELETE));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            return this;
        }
    }

    private final class ActionCellEditor extends javax.swing.AbstractCellEditor implements TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 3, 11));
        private ParticipantRow row;

        private ActionCellEditor() {
            panel.setOpaque(true);
            panel.setLayout(new FlowLayout(FlowLayout.CENTER, 4, 11));
            JButton detail = actionButton("Detail peserta", ActionIcon.Type.DETAIL);
            JButton attendance = actionButton("Ubah kehadiran", ActionIcon.Type.ATTENDANCE);
            JButton delete = actionButton("Hapus pendaftaran", ActionIcon.Type.DELETE);
            detail.addActionListener(event -> runAction(this.row, "detail"));
            attendance.addActionListener(event -> runAction(this.row, "attendance"));
            delete.addActionListener(event -> runAction(this.row, "delete"));
            panel.add(detail);
            panel.add(attendance);
            panel.add(delete);
        }

        @Override
        public Component getTableCellEditorComponent(
                JTable table, Object value, boolean selected, int rowIndex, int column) {
            row = (ParticipantRow) value;
            panel.setBackground(selected ? Theme.PALE_BLUE : Color.WHITE);
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return row;
        }

        private void runAction(ParticipantRow selectedRow, String action) {
            fireEditingStopped();
            if (selectedRow == null) {
                return;
            }
            switch (action) {
                case "detail" -> showDetails(selectedRow);
                case "attendance" -> updateAttendance(selectedRow);
                case "delete" -> deleteRegistration(selectedRow);
                default -> throw new IllegalArgumentException("Aksi peserta tidak dikenal: " + action);
            }
        }
    }

    private static JButton actionButton(String accessibleLabel, ActionIcon.Type type) {
        JButton button = new JButton(new ActionIcon(type));
        button.setToolTipText(accessibleLabel);
        button.getAccessibleContext().setAccessibleName(accessibleLabel);
        button.setPreferredSize(new Dimension(32, 32));
        button.setForeground(type == ActionIcon.Type.DELETE ? RED : Theme.NAVY);
        button.setBackground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(3, 3, 3, 3)));
        button.setMargin(new Insets(0, 0, 0, 0));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        return button;
    }

    private static final class ActionIcon implements javax.swing.Icon {
        private enum Type {
            DETAIL, ATTENDANCE, DELETE
        }

        private final Type type;

        private ActionIcon(Type type) {
            this.type = type;
        }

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
            g2.setColor(type == Type.DELETE ? RED : Theme.NAVY);
            g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (type) {
                case DETAIL -> {
                    g2.drawOval(1, 3, 16, 11);
                    g2.drawOval(7, 6, 4, 4);
                }
                case ATTENDANCE -> {
                    g2.drawRoundRect(2, 2, 14, 14, 4, 4);
                    g2.drawLine(5, 9, 8, 12);
                    g2.drawLine(8, 12, 14, 5);
                }
                case DELETE -> {
                    g2.drawLine(3, 5, 15, 5);
                    g2.drawLine(6, 3, 12, 3);
                    g2.drawRoundRect(5, 6, 8, 10, 2, 2);
                    g2.drawLine(8, 8, 8, 13);
                    g2.drawLine(10, 8, 10, 13);
                }
            }
            g2.dispose();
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

    private static final class ParticipantContent extends JPanel implements javax.swing.Scrollable {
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
