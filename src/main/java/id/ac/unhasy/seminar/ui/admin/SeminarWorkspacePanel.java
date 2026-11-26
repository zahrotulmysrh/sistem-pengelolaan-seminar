package id.ac.unhasy.seminar.ui.admin;

import id.ac.unhasy.seminar.data.SeminarRepository;
import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.model.SeminarStatus;
import id.ac.unhasy.seminar.ui.common.Theme;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.Icon;
import javax.swing.SwingConstants;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.BasicStroke;
import java.awt.Color;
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
import java.awt.Component;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.UUID;

public class SeminarWorkspacePanel extends JPanel {
    private static final DateTimeFormatter DATE_INPUT_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter TIME_INPUT_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);
    private static final List<String> FACULTIES = List.of(
            "Fakultas Agama Islam",
            "Fakultas Ekonomi dan Bisnis",
            "Fakultas Teknik",
            "Fakultas Ilmu Pendidikan",
            "Fakultas Teknologi Informasi");

    private final SeminarRepository repository;
    private final Runnable onBack;
    private final Runnable onSaved;
    private final JLabel pageTitle = new JLabel("Tambah Seminar");
    private final PlaceholderTextField nameField = new PlaceholderTextField();
    private final PlaceholderTextField themeField = new PlaceholderTextField();
    private final PlaceholderTextArea descriptionField = new PlaceholderTextArea(3, 20);
    private final JComboBox<String> facultyField = new JComboBox<>();
    private final PlaceholderTextField seminarDate = new PlaceholderTextField();
    private final PlaceholderTextField seminarTime = new PlaceholderTextField();
    private final JTextField location = new JTextField();
    private final PlaceholderTextField registrationOpen = new PlaceholderTextField();
    private final PlaceholderTextField registrationClose = new PlaceholderTextField();
    private final JTextField quota = new JTextField();
    private final JRadioButton draftStatus = new JRadioButton("Draft");
    private final JRadioButton publishedStatus = new JRadioButton("Dipublikasikan", true);
    private final JRadioButton completedStatus = new JRadioButton("Selesai");
    private final PosterPreview posterPreview = new PosterPreview();
    private final JButton uploadPoster = new JButton("Unggah Poster");
    private final JButton replacePoster = new JButton("Ganti Poster");
    private final JButton removePoster = new JButton("Hapus Poster");
    private final JButton resetButton = new JButton("Reset");
    private final JButton draftButton = new JButton("Simpan Draft");
    private final JButton publishButton = new JButton("Simpan dan Publikasikan");
    private final JButton saveChangesButton = new JButton("Simpan Perubahan");
    private JPanel footer;
    private Seminar editingSeminar;
    private String mode = "add";
    private Path selectedPoster;

    public SeminarWorkspacePanel(SeminarRepository repository, Runnable onBack, Runnable onSaved) {
        this.repository = repository;
        this.onBack = onBack;
        this.onSaved = onSaved;
        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);

        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(12, 22, 10, 22));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 8, 0);
        c.gridy = 0;
        content.add(createHeader(), c);

        JPanel columns = new JPanel(new GridBagLayout());
        columns.setOpaque(false);
        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.weightx = 1.12;
        left.weighty = 1;
        left.fill = GridBagConstraints.BOTH;
        left.insets = new Insets(0, 0, 0, 12);
        JPanel leftColumn = new JPanel();
        leftColumn.setOpaque(false);
        leftColumn.setLayout(new javax.swing.BoxLayout(leftColumn, javax.swing.BoxLayout.Y_AXIS));
        leftColumn.add(createMainInfoCard());
        leftColumn.add(javax.swing.Box.createVerticalStrut(12));
        leftColumn.add(createPosterCard());
        columns.add(leftColumn, left);

        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.weightx = 0.88;
        right.weighty = 1;
        right.fill = GridBagConstraints.BOTH;
        right.insets = new Insets(0, 0, 0, 0);
        JPanel rightColumn = new JPanel();
        rightColumn.setOpaque(false);
        rightColumn.setLayout(new javax.swing.BoxLayout(rightColumn, javax.swing.BoxLayout.Y_AXIS));
        rightColumn.add(createScheduleCard());
        rightColumn.add(javax.swing.Box.createVerticalStrut(12));
        rightColumn.add(createRegistrationCard());
        rightColumn.add(javax.swing.Box.createVerticalStrut(12));
        rightColumn.add(createStatusCard());
        columns.add(rightColumn, right);

        c.gridy = 1;
        content.add(columns, c);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getViewport().setBackground(Theme.BACKGROUND);
        add(scroll, BorderLayout.CENTER);
        add(createFooter(), BorderLayout.SOUTH);
    }

    private JPanel createHeader() {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new javax.swing.BoxLayout(header, javax.swing.BoxLayout.Y_AXIS));
        pageTitle.setFont(Theme.TITLE);
        pageTitle.setForeground(Theme.NAVY);
        JLabel step = new JLabel("Buat & Publikasikan Seminar Baru");
        step.setFont(new Font("Segoe UI", Font.BOLD, 10));
        step.setForeground(new Color(112, 82, 25));
        step.setOpaque(true);
        step.setBackground(Theme.CREAM);
        step.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(234, 220, 184)),
                BorderFactory.createEmptyBorder(4, 9, 4, 9)));
        JLabel subtitle = new JLabel("Isi informasi seminar yang akan dipublikasikan");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(Theme.MUTED);
        pageTitle.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 0));
        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        titleRow.add(pageTitle);
        titleRow.add(step);
        header.add(titleRow);
        header.add(javax.swing.Box.createVerticalStrut(2));
        header.add(subtitle);
        return header;
    }

    private JPanel createMainInfoCard() {
        WorkspaceCard card = new WorkspaceCard(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        card.setPreferredSize(new Dimension(520, 430));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 430));
        card.add(sectionHeader("Informasi Utama"), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(12, 18, 0, 18));
        nameField.setPlaceholder("Masukkan judul seminar...");
        themeField.setPlaceholder("Contoh: Teknologi, Pendidikan, Agama...");
        descriptionField.setPlaceholder("Tulis detail dan deskripsi lengkap seminar...");
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 7, 0);

        c.gridy = 0;
        form.add(field("Nama Seminar *", nameField, "seminar"), c);
        c.gridy = 1;
        form.add(field("Tema Seminar", themeField, "theme"), c);
        c.gridy = 2;
        descriptionField.setLineWrap(true);
        descriptionField.setWrapStyleWord(true);
        descriptionField.setRows(4);
        descriptionField.setColumns(40);
        descriptionField.setFont(Theme.BODY);
        form.add(field("Deskripsi Seminar", descriptionField, "description"), c);
        c.gridy = 3;
        facultyField.removeAllItems();
        facultyField.addItem("Pilih Fakultas...");
        for (String faculty : FACULTIES) {
            facultyField.addItem(faculty);
        }
        form.add(field("Fakultas Penyelenggara *", facultyField, "faculty"), c);
        card.add(form, BorderLayout.CENTER);
        return card;
    }

    private JPanel createScheduleCard() {
        WorkspaceCard card = new WorkspaceCard(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        card.setPreferredSize(new Dimension(430, 158));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 158));
        card.add(sectionHeader("Jadwal dan Lokasi"), BorderLayout.NORTH);
        JPanel form = new JPanel(new GridLayout(1, 3, 8, 0));
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(12, 14, 0, 14));
        seminarDate.setPreferredSize(new Dimension(110, 34));
        seminarTime.setPreferredSize(new Dimension(110, 34));
        location.setPreferredSize(new Dimension(110, 34));
        seminarDate.setPlaceholder("dd-mm-yyyy");
        seminarTime.setPlaceholder("HH:mm - HH:mm");
        form.add(field("<html>Tanggal<br>Seminar</html>", seminarDate, "date"));
        form.add(field("<html>Waktu<br>Seminar</html>", seminarTime, "clock"));
        form.add(field("<html>Lokasi<br>Seminar</html>", location, "location"));
        card.add(form, BorderLayout.CENTER);
        return card;
    }

    private JPanel createRegistrationCard() {
        WorkspaceCard card = new WorkspaceCard(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        card.setPreferredSize(new Dimension(430, 158));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 158));
        card.add(sectionHeader("Informasi Pendaftaran"), BorderLayout.NORTH);
        JPanel form = new JPanel(new GridLayout(1, 3, 10, 0));
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(12, 14, 0, 14));
        registrationOpen.setPlaceholder("dd-mm-yyyy");
        registrationClose.setPlaceholder("dd-mm-yyyy");
        form.add(field("<html>Tanggal<br>Pendaftaran</html>", registrationOpen, "date"));
        form.add(field("<html>Batas<br>Pendaftaran</html>", registrationClose, "deadline"));
        form.add(field("<html>Kuota<br>Peserta</html>", quota, "quota"));
        card.add(form, BorderLayout.CENTER);
        return card;
    }

    private JPanel createStatusCard() {
        WorkspaceCard card = new WorkspaceCard(new BorderLayout(0, 8));
        card.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        card.setPreferredSize(new Dimension(430, 116));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 116));
        card.add(sectionHeader("Status Seminar"), BorderLayout.NORTH);
        JPanel status = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        status.setOpaque(false);
        status.setBorder(BorderFactory.createEmptyBorder(10, 14, 0, 14));
        draftStatus.setOpaque(false);
        publishedStatus.setOpaque(false);
        completedStatus.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        group.add(draftStatus);
        group.add(publishedStatus);
        group.add(completedStatus);
        status.add(draftStatus);
        status.add(publishedStatus);
        status.add(completedStatus);
        card.add(status, BorderLayout.CENTER);
        return card;
    }

    private JPanel createPosterCard() {
        WorkspaceCard card = new WorkspaceCard(new BorderLayout(0, 8));
        card.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        card.setPreferredSize(new Dimension(520, 176));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 176));
        card.add(sectionHeader("Poster Seminar"), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(12, 0));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(10, 14, 8, 14));
        posterPreview.setPreferredSize(new Dimension(96, 96));
        posterPreview.setBorder(BorderFactory.createDashedBorder(
                new Color(183, 199, 212), 1.2f, 4f, 3f, true));
        body.add(posterPreview, BorderLayout.WEST);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new GridLayout(3, 1, 0, 4));
        styleActionButton(uploadPoster, Theme.NAVY, Color.WHITE);
        styleActionButton(replacePoster, Color.WHITE, Theme.NAVY);
        styleActionButton(removePoster, new Color(253, 240, 239), new Color(153, 48, 48));
        uploadPoster.setPreferredSize(new Dimension(150, 32));
        replacePoster.setPreferredSize(new Dimension(150, 32));
        removePoster.setPreferredSize(new Dimension(150, 32));
        uploadPoster.addActionListener(event -> choosePoster());
        replacePoster.addActionListener(event -> choosePoster());
        removePoster.addActionListener(event -> clearPoster());
        actions.add(uploadPoster);
        actions.add(replacePoster);
        actions.add(removePoster);
        body.add(actions, BorderLayout.CENTER);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel createFooter() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setOpaque(true);
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(0, 14, 0, 14)));
        JButton back = new JButton("Kembali");
        styleFooterButton(back, Color.WHITE, Theme.TEXT);
        styleFooterButton(resetButton, new Color(253, 240, 239), new Color(153, 48, 48));
        styleFooterButton(draftButton, Theme.CREAM, new Color(112, 82, 25));
        styleFooterButton(publishButton, Theme.NAVY, Color.WHITE);
        styleFooterButton(saveChangesButton, Theme.NAVY, Color.WHITE);
        back.addActionListener(event -> onBack.run());
        resetButton.addActionListener(event -> resetForm());
        draftButton.addActionListener(event -> save(SeminarStatus.DRAFT));
        publishButton.addActionListener(event -> save(SeminarStatus.PUBLISHED));
        saveChangesButton.addActionListener(event -> save(selectedStatus()));
        footer.add(back);
        footer.add(resetButton);
        footer.add(draftButton);
        footer.add(publishButton);
        footer.add(saveChangesButton);
        this.footer = footer;
        return footer;
    }

    private JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text, SwingIcon.forSection(text), SwingConstants.LEFT);
        label.setFont(Theme.SUBTITLE);
        label.setForeground(Theme.NAVY);
        label.setIconTextGap(8);
        return label;
    }

    private JPanel sectionHeader(String text) {
        JPanel header = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setColor(new Color(251, 248, 239));
                g2.fillRoundRect(0, 0, getWidth(), getHeight() + 12, 14, 14);
                g2.fillRect(0, Math.max(0, getHeight() - 14), getWidth(), 14);
                g2.dispose();
            }
        };
        header.setOpaque(false);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(237, 226, 194)),
                BorderFactory.createEmptyBorder(9, 14, 9, 14)));
        JLabel title = sectionTitle(text);
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        header.add(title, BorderLayout.WEST);
        return header;
    }

    private JPanel field(String labelText, java.awt.Component input) {
        return field(labelText, input, null);
    }

    private JPanel field(String labelText, java.awt.Component input, String iconName) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        JLabel label = iconName == null
                ? new JLabel(labelText)
                : new JLabel(labelText, new FieldIcon(iconName), SwingConstants.LEFT);
        label.setFont(new Font("Segoe UI", Font.BOLD, 13));
        label.setForeground(Theme.TEXT);
        label.setIconTextGap(7);
        panel.add(label, BorderLayout.NORTH);
        if (input instanceof JTextField textField) {
            textField.setFont(Theme.BODY);
            textField.setOpaque(true);
            textField.setBackground(Color.WHITE);
            textField.setPreferredSize(new Dimension(100, 38));
            textField.setMinimumSize(new Dimension(80, 38));
            textField.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(194, 208, 220)),
                    BorderFactory.createEmptyBorder(9, 11, 9, 11)));
        } else if (input instanceof JTextArea textArea) {
            textArea.setFont(Theme.BODY);
            textArea.setOpaque(true);
            textArea.setBackground(Color.WHITE);
            textArea.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER),
                    BorderFactory.createEmptyBorder(8, 10, 8, 10)));
            JScrollPane scroll = new JScrollPane(textArea);
            scroll.setOpaque(true);
            scroll.getViewport().setBackground(Color.WHITE);
            scroll.setPreferredSize(new Dimension(100, 118));
            scroll.setMinimumSize(new Dimension(100, 118));
            scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
            panel.add(scroll, BorderLayout.CENTER);
            return panel;
        } else if (input instanceof JComboBox<?> combo) {
            combo.setFont(Theme.BODY);
            combo.setOpaque(true);
            combo.setBackground(Color.WHITE);
            combo.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        }
        panel.add(input, BorderLayout.CENTER);
        return panel;
    }

    private void styleActionButton(JButton button, Color background, Color foreground) {
        button.setFont(new Font("Segoe UI", Font.BOLD, 11));
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFocusPainted(false);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(145, 40));
        button.setIcon(new ActionIcon(button.getText()));
        button.setIconTextGap(7);
        Color borderColor = background.equals(Theme.NAVY) ? Theme.NAVY
                : foreground.getRed() > 130 && foreground.getGreen() < 100
                        ? new Color(231, 195, 191) : Theme.BORDER;
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor),
                BorderFactory.createEmptyBorder(7, 9, 7, 9)));
    }

    private void styleFooterButton(JButton button, Color background, Color foreground) {
        button.setFont(Theme.BODY_BOLD);
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFocusPainted(false);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        if (button.getText().equals("Simpan Draft") || button.getText().equals("Simpan dan Publikasikan")) {
            button.setIcon(new ActionIcon("Unggah"));
        } else if (button.getText().equals("Kembali")) {
            button.setIcon(new ActionIcon("Kembali"));
        } else if (button.getText().equals("Reset")) {
            button.setIcon(new ActionIcon("Hapus"));
        }
        button.setIconTextGap(6);
        Color borderColor = background.equals(Theme.NAVY) ? Theme.NAVY
                : foreground.getRed() > 130 && foreground.getGreen() < 100
                        ? new Color(231, 195, 191)
                        : background.equals(Theme.CREAM) ? new Color(234, 220, 184) : Theme.BORDER;
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
    }

    public void showWorkspace(String mode, Seminar seminar) {
        this.mode = mode;
        editingSeminar = seminar;
        if ("edit".equals(mode) && seminar != null) {
            pageTitle.setText("Edit Seminar");
            populate(seminar);
        } else if ("detail".equals(mode) && seminar != null) {
            pageTitle.setText("Detail Seminar");
            populate(seminar);
            setEditable(false);
        } else {
            pageTitle.setText("Tambah Seminar");
            clearForm();
        }
        updateFooterForMode();
    }

    private void populate(Seminar seminar) {
        nameField.setText(seminar.title());
        themeField.setText(seminar.theme());
        descriptionField.setText(seminar.description());
        facultyField.setSelectedItem(seminar.faculty());
        seminarDate.setText(seminar.date() == null ? "" : DATE_INPUT_FORMAT.format(seminar.date()));
        seminarTime.setText(seminar.startTime() == null
                ? ""
                : TIME_INPUT_FORMAT.format(seminar.startTime())
                        + (seminar.endTime() == null
                                ? "" : " - " + TIME_INPUT_FORMAT.format(seminar.endTime())));
        location.setText(seminar.location());
        registrationOpen.setText(seminar.registrationOpen() == null
                ? "" : DATE_INPUT_FORMAT.format(seminar.registrationOpen()));
        registrationClose.setText(seminar.registrationClose() == null
                ? "" : DATE_INPUT_FORMAT.format(seminar.registrationClose()));
        quota.setText(Integer.toString(seminar.quota()));
        draftStatus.setSelected(seminar.status() == SeminarStatus.DRAFT);
        completedStatus.setSelected(seminar.status() == SeminarStatus.COMPLETED);
        publishedStatus.setSelected(seminar.status() != SeminarStatus.DRAFT
                && seminar.status() != SeminarStatus.COMPLETED);
        selectedPoster = seminar.posterResource() == null ? null : Path.of(seminar.posterResource());
        posterPreview.setImagePath(seminar.posterResource());
        setEditable(!"detail".equals(mode));
    }

    private void clearForm() {
        nameField.setText("");
        themeField.setText("");
        descriptionField.setText("");
        facultyField.setSelectedIndex(0);
        seminarDate.setText("");
        seminarTime.setText("");
        location.setText("");
        registrationOpen.setText("");
        registrationClose.setText("");
        quota.setText("");
        draftStatus.setSelected(true);
        completedStatus.setSelected(false);
        selectedPoster = null;
        posterPreview.clear();
        setEditable(true);
    }

    private void resetForm() {
        int choice = JOptionPane.showConfirmDialog(this,
                "Kosongkan seluruh isian formulir?",
                "Konfirmasi Reset",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            clearForm();
        }
    }

    private void setEditable(boolean editable) {
        nameField.setEditable(editable);
        themeField.setEditable(editable);
        descriptionField.setEditable(editable);
        facultyField.setEnabled(editable);
        seminarDate.setEditable(editable);
        seminarTime.setEditable(editable);
        location.setEditable(editable);
        registrationOpen.setEditable(editable);
        registrationClose.setEditable(editable);
        quota.setEditable(editable);
        draftStatus.setEnabled(editable);
        publishedStatus.setEnabled(editable);
        completedStatus.setEnabled(editable);
        uploadPoster.setEnabled(editable);
        replacePoster.setEnabled(editable);
        removePoster.setEnabled(editable);
    }

    private void choosePoster() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Pilih Poster Seminar");
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter("Gambar JPG/PNG", "jpg", "jpeg", "png"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!isValidImage(file)) {
            JOptionPane.showMessageDialog(this,
                    "File harus berupa gambar JPG, JPEG, atau PNG yang valid.",
                    "Poster Tidak Valid",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        selectedPoster = file.toPath();
        posterPreview.setImagePath(selectedPoster.toString());
    }

    private void clearPoster() {
        selectedPoster = null;
        posterPreview.clear();
    }

    private boolean isValidImage(File file) {
        String name = file.getName().toLowerCase();
        if (!(name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png"))) {
            return false;
        }
        try {
            return ImageIO.read(file) != null;
        } catch (Exception exception) {
            return false;
        }
    }

    private void updateFooterForMode() {
        boolean adding = "add".equals(mode);
        boolean editing = "edit".equals(mode);
        boolean editable = adding || editing;
        completedStatus.setVisible(!adding);
        resetButton.setVisible(editable);
        draftButton.setVisible(adding);
        publishButton.setVisible(adding);
        saveChangesButton.setVisible(editing);
        footer.revalidate();
        footer.repaint();
    }

    private SeminarStatus selectedStatus() {
        if (completedStatus.isSelected()) {
            return SeminarStatus.COMPLETED;
        }
        return draftStatus.isSelected() ? SeminarStatus.DRAFT : SeminarStatus.PUBLISHED;
    }

    private void save(SeminarStatus status) {
        String validationError = validateForm(status == SeminarStatus.PUBLISHED);
        if (validationError != null) {
            JOptionPane.showMessageDialog(this, validationError, "Validasi",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            String posterPath = selectedPoster == null ? null
                    : editingSeminar != null
                            && selectedPoster.toString().equals(editingSeminar.posterResource())
                                    ? editingSeminar.posterResource()
                                    : repository.copyAsset(selectedPoster);
            String id = editingSeminar == null
                    ? "SEM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
                    : editingSeminar.id();
            SeminarTimeRange timeRange = parseTimeRange(seminarTime.getText().trim());
            Seminar seminar = new Seminar(
                    id,
                    nameField.getText().trim(),
                    themeField.getText().trim(),
                    (String) facultyField.getSelectedItem(),
                    parseDateInput(seminarDate.getText().trim()),
                    location.getText().trim(),
                    editingSeminar == null ? 0 : editingSeminar.registrantCount(),
                    status,
                    posterPath,
                    descriptionField.getText().trim(),
                    editingSeminar == null ? "Semua Fakultas" : editingSeminar.targetMode(),
                    editingSeminar == null ? List.of() : editingSeminar.targetFaculties(),
                    timeRange.start(),
                    timeRange.end(),
                    registrationOpen.getText().trim().isEmpty()
                            ? null : parseDateInput(registrationOpen.getText().trim()),
                    parseDateInput(registrationClose.getText().trim()),
                    Integer.parseInt(quota.getText().trim()),
                    editingSeminar == null ? "standard" : editingSeminar.certificateMode(),
                    editingSeminar == null ? null : editingSeminar.certificateBackground());
            if ("edit".equals(mode)) {
                repository.update(seminar);
            } else {
                repository.save(seminar);
            }
            String successMessage = "edit".equals(mode)
                    ? "Seminar berhasil diperbarui dengan status " + status.getLabel() + "."
                    : status == SeminarStatus.PUBLISHED
                            ? "Seminar berhasil disimpan dan dipublikasikan."
                            : "Seminar berhasil disimpan sebagai Draft.";
            JOptionPane.showMessageDialog(this,
                    successMessage,
                    "Berhasil",
                    JOptionPane.INFORMATION_MESSAGE);
            onSaved.run();
        } catch (DateTimeParseException | NumberFormatException exception) {
            JOptionPane.showMessageDialog(this,
                    "Periksa format tanggal, waktu, dan kuota peserta.",
                    "Validasi",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private String validateForm(boolean publish) {
        if (nameField.getText().trim().isEmpty()) {
            return "Nama seminar wajib diisi.";
        }
        if (facultyField.getSelectedIndex() <= 0) {
            return "Fakultas penyelenggara wajib dipilih.";
        }
        LocalDate seminarDateValue;
        LocalDate registrationCloseValue;
        SeminarTimeRange seminarTimeValue;
        LocalDate registrationOpenValue = null;
        try {
            seminarDateValue = parseDateInput(seminarDate.getText().trim());
            seminarTimeValue = parseTimeRange(seminarTime.getText().trim());
            registrationCloseValue = parseDateInput(registrationClose.getText().trim());
            if (!registrationOpen.getText().trim().isEmpty()) {
                registrationOpenValue = parseDateInput(registrationOpen.getText().trim());
            }
        } catch (DateTimeParseException exception) {
            return "Tanggal harus berformat dd-MM-yyyy dan waktu HH:mm - HH:mm (24 jam), contoh 09:00 - 12:00.";
        }
        if (!seminarTimeValue.start().isBefore(seminarTimeValue.end())) {
            return "Waktu selesai harus setelah waktu mulai.";
        }
        if (location.getText().trim().isEmpty()) {
            return "Lokasi seminar wajib diisi.";
        }
        if (registrationCloseValue.isAfter(seminarDateValue)) {
            return "Batas pendaftaran tidak boleh melewati tanggal seminar.";
        }
        if (registrationOpenValue != null && registrationOpenValue.isAfter(registrationCloseValue)) {
            return "Tanggal pembukaan tidak boleh melewati batas pendaftaran.";
        }
        int quotaValue;
        try {
            quotaValue = Integer.parseInt(quota.getText().trim());
        } catch (NumberFormatException exception) {
            return "Kuota peserta harus berupa angka.";
        }
        if (quotaValue <= 0) {
            return "Kuota peserta harus bernilai positif.";
        }
        if (publish && selectedPoster == null) {
            return "Poster seminar wajib tersedia sebelum dipublikasikan.";
        }
        return null;
    }

    private LocalDate parseDateInput(String value) {
        return LocalDate.parse(value, DATE_INPUT_FORMAT);
    }

    private LocalTime parseTimeInput(String value) {
        return LocalTime.parse(value, TIME_INPUT_FORMAT);
    }

    private SeminarTimeRange parseTimeRange(String value) {
        String[] times = value.split("\\s*-\\s*", -1);
        if (times.length != 2) {
            throw new DateTimeParseException("Waktu harus memuat jam mulai dan selesai.", value, 0);
        }
        return new SeminarTimeRange(parseTimeInput(times[0]), parseTimeInput(times[1]));
    }

    private record SeminarTimeRange(LocalTime start, LocalTime end) {
    }

    private static final class PlaceholderTextField extends JTextField {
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
            int baseline = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
            g2.drawString(placeholder, getInsets().left, baseline);
            g2.dispose();
        }
    }

    private static final class PlaceholderTextArea extends JTextArea {
        private String placeholder = "";

        private PlaceholderTextArea(int rows, int columns) {
            super(rows, columns);
        }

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
            g2.drawString(placeholder, getInsets().left,
                    getInsets().top + metrics.getAscent());
            g2.dispose();
        }
    }

    private static final class WorkspaceCard extends JPanel {
        private WorkspaceCard(java.awt.LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            g2.setColor(new Color(16, 52, 84, 16));
            g2.fillRoundRect(2, 4, width - 5, height - 6, 14, 14);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, width - 4, height - 5, 14, 14);
            g2.setColor(new Color(220, 225, 230));
            g2.drawRoundRect(0, 0, width - 5, height - 6, 14, 14);
            g2.dispose();
        }
    }

    private static final class FieldIcon implements Icon {
        private final String name;
        private final Color color;

        private FieldIcon(String name) {
            this(name, Theme.NAVY);
        }

        private FieldIcon(String name, Color color) {
            this.name = name;
            this.color = color;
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
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (name) {
                case "seminar" -> {
                    g2.drawRoundRect(3, 2, 12, 14, 2, 2);
                    g2.drawLine(6, 6, 12, 6);
                    g2.drawLine(6, 9, 12, 9);
                }
                case "theme" -> g2.drawLine(3, 9, 15, 9);
                case "description" -> {
                    g2.drawLine(3, 5, 15, 5);
                    g2.drawLine(3, 9, 15, 9);
                    g2.drawLine(3, 13, 11, 13);
                }
                case "faculty" -> {
                    g2.draw(new Ellipse2D.Float(6, 2, 6, 6));
                    g2.drawArc(3, 8, 12, 8, 0, 180);
                }
                case "date" -> {
                    g2.drawRoundRect(2, 4, 14, 12, 2, 2);
                    g2.drawLine(2, 8, 16, 8);
                    g2.drawLine(6, 2, 6, 6);
                    g2.drawLine(12, 2, 12, 6);
                }
                case "clock" -> {
                    g2.drawOval(2, 2, 14, 14);
                    g2.drawLine(9, 5, 9, 9);
                    g2.drawLine(9, 9, 13, 11);
                }
                case "location" -> {
                    g2.draw(new Ellipse2D.Float(5, 2, 8, 10));
                    g2.drawLine(9, 12, 9, 16);
                    g2.drawLine(5, 16, 13, 16);
                }
                case "deadline" -> {
                    g2.drawRoundRect(2, 4, 14, 12, 2, 2);
                    g2.drawLine(2, 8, 16, 8);
                    g2.drawLine(12, 10, 12, 14);
                }
                case "quota" -> {
                    g2.drawOval(3, 3, 5, 5);
                    g2.drawOval(10, 3, 5, 5);
                    g2.drawArc(1, 8, 9, 8, 0, 180);
                    g2.drawArc(8, 8, 9, 8, 0, 180);
                }
                default -> g2.drawRect(3, 3, 12, 12);
            }
            g2.dispose();
        }
    }

    private static final class SwingIcon {
        private SwingIcon() {
        }

        private static Icon forSection(String title) {
            if (title.contains("Utama")) {
                return new FieldIcon("seminar", Theme.GOLD);
            }
            if (title.contains("Jadwal")) {
                return new FieldIcon("clock", Theme.GOLD);
            }
            if (title.contains("Pendaftaran")) {
                return new FieldIcon("deadline", Theme.GOLD);
            }
            if (title.contains("Poster")) {
                return new FieldIcon("theme", Theme.GOLD);
            }
            if (title.contains("Status")) {
                return new FieldIcon("quota", Theme.GOLD);
            }
            return new FieldIcon("seminar");
        }
    }

    private static final class ActionIcon implements Icon {
        private final String label;

        private ActionIcon(String label) {
            this.label = label;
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
            g2.setColor(component.getForeground());
            g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (label.equals("Kembali")) {
                g2.drawLine(13, 8, 3, 8);
                g2.drawLine(3, 8, 7, 4);
                g2.drawLine(3, 8, 7, 12);
            } else if (label.contains("Unggah") || label.contains("Ganti")) {
                g2.drawLine(8, 2, 8, 11);
                g2.drawLine(4, 6, 8, 2);
                g2.drawLine(12, 6, 8, 2);
                g2.drawLine(3, 12, 13, 12);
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

    private static class PosterPreview extends JPanel {
        private String imagePath;

        void setImagePath(String path) {
            imagePath = path;
            repaint();
        }

        void clear() {
            setImagePath(null);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(220, 236, 247));
            g2.fillRect(0, 0, getWidth(), getHeight());
            if (imagePath == null) {
                g2.setColor(Theme.MUTED);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                String title = "Poster";
                FontMetrics titleMetrics = g2.getFontMetrics();
                g2.drawString(title, (getWidth() - titleMetrics.stringWidth(title)) / 2,
                        getHeight() / 2 - 2);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                String subtitle = "belum dipilih";
                FontMetrics subtitleMetrics = g2.getFontMetrics();
                g2.drawString(subtitle, (getWidth() - subtitleMetrics.stringWidth(subtitle)) / 2,
                        getHeight() / 2 + 14);
            } else {
                try {
                    java.awt.Image image = ImageIO.read(new File(imagePath));
                    if (image != null) {
                        double scale = Math.min((double) getWidth() / image.getWidth(null),
                                (double) getHeight() / image.getHeight(null));
                        int width = (int) (image.getWidth(null) * scale);
                        int height = (int) (image.getHeight(null) * scale);
                        g2.drawImage(image, (getWidth() - width) / 2,
                                (getHeight() - height) / 2, width, height, null);
                    }
                } catch (Exception ignored) {
                }
            }
            g2.dispose();
        }
    }
}
