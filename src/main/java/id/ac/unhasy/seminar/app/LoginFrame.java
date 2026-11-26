package id.ac.unhasy.seminar.app;

import id.ac.unhasy.seminar.data.ParticipantRepository;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.UserAccount;
import id.ac.unhasy.seminar.model.UserRole;
import id.ac.unhasy.seminar.service.AuthenticationService;
import id.ac.unhasy.seminar.ui.common.Theme;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.function.Consumer;

public final class LoginFrame extends JFrame {
    private static final Color OFF_WHITE = new Color(249, 248, 245);
    private static final Color NAVY_TEXT = new Color(16, 43, 69);
    private final AuthenticationService authenticationService;
    private final ParticipantRepository participantRepository;
    private final Consumer<UserAccount> loginHandler;
    private final JTextField usernameField = new PlaceholderTextField("Masukkan Username atau NIM");
    private final JPasswordField passwordField = new PlaceholderPasswordField("Masukkan Password");
    private final JRadioButton studentRole = new JRadioButton("Mahasiswa");
    private final JRadioButton adminRole = new JRadioButton("Admin");
    private final JButton registerLink = new JButton("Daftar Akun Mahasiswa");
    private final JLabel loginError = new JLabel(" ");

    public LoginFrame(
            AuthenticationService authenticationService,
            ParticipantRepository participantRepository,
            Consumer<UserAccount> loginHandler) {
        super("Sistem Pengelolaan Seminar - Login");
        this.authenticationService = authenticationService;
        this.participantRepository = participantRepository;
        this.loginHandler = loginHandler;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1080, 650));
        setPreferredSize(new Dimension(1280, 760));
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(createPage(), BorderLayout.CENTER);
        pack();
        setLocationRelativeTo(null);

        SwingUtilities.invokeLater(this::showInitialAdminSetup);
    }

    private JPanel createPage() {
        JPanel page = new JPanel(new GridLayout(1, 2, 0, 0));
        page.setBackground(OFF_WHITE);
        page.add(createWelcomePanel());
        page.add(createLoginPanel());
        return page;
    }

    private JPanel createWelcomePanel() {
        GeometricPanel panel = new GeometricPanel();
        panel.setLayout(new BorderLayout(20, 20));
        panel.setBorder(BorderFactory.createEmptyBorder(32, 38, 22, 38));
        panel.add(createUniversityIdentity(true), BorderLayout.NORTH);

        JPanel message = new JPanel();
        message.setOpaque(false);
        message.setLayout(new javax.swing.BoxLayout(message, javax.swing.BoxLayout.Y_AXIS));
        JLabel greeting = new JLabel("Selamat Datang di");
        greeting.setForeground(Color.WHITE);
        greeting.setFont(new Font("Segoe UI", Font.PLAIN, 23));
        JLabel title = new JLabel("Sistem Pengelolaan Seminar");
        title.setForeground(new Color(244, 215, 157));
        title.setFont(new Font("Georgia", Font.BOLD, 28));
        JLabel underline = new JLabel("━━━━━━━━");
        underline.setForeground(Theme.GOLD);
        JLabel description = new JLabel(
                "<html><div style='width:410px; line-height:1.55'>"
                        + "Satu ruang digital untuk pendaftaran, pengelolaan, dan partisipasi seminar akademik."
                        + "</div></html>");
        description.setForeground(new Color(222, 233, 242));
        description.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        message.add(greeting);
        message.add(javax.swing.Box.createVerticalStrut(8));
        message.add(title);
        message.add(javax.swing.Box.createVerticalStrut(8));
        message.add(underline);
        message.add(javax.swing.Box.createVerticalStrut(12));
        message.add(description);
        panel.add(message, BorderLayout.CENTER);
        panel.add(createCampusBottom(), BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createCampusBottom() {
        JPanel bottom = new JPanel(new BorderLayout(0, 0));
        bottom.setOpaque(false);
        JPanel campus = new JPanel() {
            private final ImageIcon photo = loadImageIcon("/images/image(1).png");

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                int sourceWidth = photo.getIconWidth();
                int sourceHeight = photo.getIconHeight();
                if (sourceWidth > 0 && sourceHeight > 0) {
                    double scale = Math.min(getWidth() / (double) sourceWidth,
                            getHeight() / (double) sourceHeight);
                    int imageWidth = (int) Math.ceil(sourceWidth * scale);
                    int imageHeight = (int) Math.ceil(sourceHeight * scale);
                    g2.drawImage(photo.getImage(), (getWidth() - imageWidth) / 2,
                            (getHeight() - imageHeight) / 2, imageWidth, imageHeight, this);
                    g2.setPaint(new GradientPaint(0, (float) (getHeight() * 0.42),
                            new Color(11, 41, 69, 0), 0, getHeight(),
                            new Color(11, 41, 69, 225)));
                    g2.fillRect(0, 0, getWidth(), getHeight());
                }
                g2.dispose();
            }
        };
        campus.setOpaque(true);
        campus.setBackground(Theme.NAVY_DARK);
        campus.setPreferredSize(new Dimension(560, 315));
        bottom.add(campus, BorderLayout.CENTER);
        bottom.add(createFeatureStrip(), BorderLayout.SOUTH);
        return bottom;
    }

    private JPanel createFeatureStrip() {
        JPanel features = new JPanel(new GridBagLayout());
        features.setOpaque(false);
        String[][] items = {
                {"Daftar Seminar", "Lihat jadwal dan daftar seminar"},
                {"Ikuti & Hadir", "Pantau partisipasi seminar"},
                {"Sertifikat", "Unduh sertifikat setelah acara"}
        };
        LineIcon.Kind[] icons = {
                LineIcon.Kind.CALENDAR, LineIcon.Kind.CHECK, LineIcon.Kind.CERTIFICATE
        };
        for (int index = 0; index < items.length; index++) {
            JPanel item = new JPanel();
            item.setOpaque(false);
            item.setLayout(new javax.swing.BoxLayout(item, javax.swing.BoxLayout.Y_AXIS));
            JPanel heading = new JPanel(new BorderLayout(7, 0));
            heading.setOpaque(false);
            heading.add(new JLabel(new LineIcon(icons[index], new Color(222, 194, 136), 17)),
                    BorderLayout.WEST);
            JLabel title = new JLabel(items[index][0]);
            title.setForeground(Color.WHITE);
            title.setFont(new Font("Segoe UI", Font.BOLD, 12));
            heading.add(title, BorderLayout.CENTER);
            JLabel detail = new JLabel("<html><div style='width:150px'>" + items[index][1] + "</div></html>");
            detail.setForeground(new Color(205, 220, 232));
            detail.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            item.add(heading);
            item.add(javax.swing.Box.createVerticalStrut(5));
            item.add(detail);
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.gridx = index;
            constraints.weightx = 1;
            constraints.fill = GridBagConstraints.HORIZONTAL;
            constraints.anchor = GridBagConstraints.WEST;
            constraints.insets = new Insets(10, index == 0 ? 0 : 12, 4, index == 2 ? 0 : 12);
            if (index > 0) {
                item.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0,
                        new Color(255, 255, 255, 55)));
                item.setBorder(BorderFactory.createCompoundBorder(item.getBorder(),
                        BorderFactory.createEmptyBorder(0, 10, 0, 0)));
            }
            features.add(item, constraints);
        }
        features.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        return features;
    }

    private JPanel createLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(OFF_WHITE);
        JPanel card = new RoundedCard();
        card.setLayout(new javax.swing.BoxLayout(card, javax.swing.BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(27, 34, 24, 34));
        card.setPreferredSize(new Dimension(490, 565));
        card.add(createUniversityIdentity(false));
        card.add(javax.swing.Box.createVerticalStrut(13));
        JLabel welcome = centeredLabel("Selamat Datang! Silakan masuk ke akun Anda.", 14, NAVY_TEXT, false);
        card.add(welcome);
        card.add(javax.swing.Box.createVerticalStrut(17));
        card.add(createRoleSelector());
        card.add(javax.swing.Box.createVerticalStrut(16));
        card.add(createFieldLabel("Username / NIM"));
        card.add(javax.swing.Box.createVerticalStrut(7));
        styleInput(usernameField, "Masukkan Username atau NIM");
        card.add(createInputRow(usernameField, LineIcon.Kind.USER));
        card.add(javax.swing.Box.createVerticalStrut(12));
        card.add(createFieldLabel("Password"));
        card.add(javax.swing.Box.createVerticalStrut(7));

        styleInput(passwordField, "Masukkan Password");
        card.add(createPasswordRow());
        JPanel forgotRow = new JPanel(new BorderLayout());
        forgotRow.setOpaque(false);
        forgotRow.setAlignmentX(LEFT_ALIGNMENT);
        forgotRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        JButton forgotPassword = linkButton("Lupa Password?");
        forgotPassword.addActionListener(event -> JOptionPane.showMessageDialog(this,
                "Pemulihan password belum tersedia. Silakan hubungi Admin untuk bantuan.",
                "Lupa Password", JOptionPane.INFORMATION_MESSAGE));
        forgotRow.add(forgotPassword, BorderLayout.EAST);
        card.add(forgotRow);
        card.add(javax.swing.Box.createVerticalStrut(5));

        JButton signIn = new JButton("<html><div style='text-align:center'>MASUK &nbsp;→"
                + "<br><span style='font-size:10px;font-weight:normal'>Login ke Sistem</span></div></html>");
        signIn.setAlignmentX(CENTER_ALIGNMENT);
        signIn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        signIn.setPreferredSize(new Dimension(410, 54));
        signIn.setBackground(Theme.NAVY);
        signIn.setForeground(Color.WHITE);
        signIn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        signIn.setFocusPainted(false);
        signIn.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        signIn.addActionListener(event -> signIn());
        passwordField.addActionListener(event -> signIn());
        card.add(signIn);
        loginError.setAlignmentX(CENTER_ALIGNMENT);
        loginError.setForeground(new Color(176, 44, 44));
        loginError.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        card.add(loginError);
        card.add(javax.swing.Box.createVerticalStrut(13));
        registerLink.setAlignmentX(CENTER_ALIGNMENT);
        registerLink.setBorderPainted(false);
        registerLink.setContentAreaFilled(false);
        registerLink.setForeground(Theme.NAVY);
        registerLink.setFont(new Font("Segoe UI", Font.BOLD, 13));
        registerLink.addActionListener(event -> openRegistration());
        JPanel registrationPrompt = new JPanel();
        registrationPrompt.setOpaque(false);
        registrationPrompt.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER));
        registrationPrompt.add(centeredLabel("Belum punya akun?", 13, Theme.TEXT, false));
        registrationPrompt.add(registerLink);
        card.add(registrationPrompt);
        JLabel note = centeredLabel("Khusus Mahasiswa: buat akun untuk mulai menggunakan sistem.", 11,
                Theme.MUTED, false);
        card.add(note);

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(20, 16, 20, 16);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        panel.add(card, constraints);
        ButtonGroup roleGroup = new ButtonGroup();
        roleGroup.add(studentRole);
        roleGroup.add(adminRole);
        studentRole.setSelected(true);
        studentRole.addActionListener(event -> updateRoleControls());
        adminRole.addActionListener(event -> updateRoleControls());
        updateRoleControls();
        return panel;
    }

    private JPanel createInputRow(JTextField field, LineIcon.Kind iconKind) {
        RoundedInput row = new RoundedInput();
        row.setLayout(new BorderLayout(9, 0));
        row.setBorder(BorderFactory.createEmptyBorder(2, 11, 2, 11));
        row.add(new JLabel(new LineIcon(iconKind, NAVY_TEXT, 18)), BorderLayout.WEST);
        row.add(field, BorderLayout.CENTER);
        return row;
    }

    private JPanel createPasswordRow() {
        RoundedInput row = new RoundedInput();
        row.setLayout(new BorderLayout(9, 0));
        row.setBorder(BorderFactory.createEmptyBorder(2, 11, 2, 7));
        row.add(new JLabel(new LineIcon(LineIcon.Kind.LOCK, NAVY_TEXT, 18)), BorderLayout.WEST);
        row.add(passwordField, BorderLayout.CENTER);

        JButton reveal = new JButton(new LineIcon(LineIcon.Kind.EYE_OFF, NAVY_TEXT, 19));
        reveal.setToolTipText("Tampilkan password");
        reveal.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        reveal.setContentAreaFilled(false);
        reveal.setFocusPainted(false);
        reveal.setFocusable(false);
        boolean[] visible = {false};
        reveal.addActionListener(event -> {
            visible[0] = !visible[0];
            passwordField.setEchoChar(visible[0] ? (char) 0 : '\u2022');
            reveal.setIcon(new LineIcon(visible[0] ? LineIcon.Kind.EYE : LineIcon.Kind.EYE_OFF,
                    NAVY_TEXT, 19));
            reveal.setToolTipText(visible[0] ? "Sembunyikan password" : "Tampilkan password");
        });
        row.add(reveal, BorderLayout.EAST);
        return row;
    }

    private JPanel createRoleSelector() {
        RoundedInput selector = new RoundedInput();
        selector.setLayout(new GridBagLayout());
        selector.setPreferredSize(new Dimension(420, 50));
        selector.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        selector.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        styleRoleButton(studentRole);
        styleRoleButton(adminRole);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = 0;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.BOTH;
        constraints.insets = new Insets(4, 4, 4, 2);
        selector.add(studentRole, constraints);
        constraints.gridx = 1;
        constraints.insets = new Insets(4, 2, 4, 4);
        selector.add(adminRole, constraints);
        return selector;
    }

    private JPanel createUniversityIdentity(boolean light) {
        JPanel identity = new JPanel(new BorderLayout(12, 0));
        identity.setOpaque(false);
        JLabel logo = new JLabel(loadIcon("/images/logo.png", 58, 58));
        identity.add(logo, BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new javax.swing.BoxLayout(text, javax.swing.BoxLayout.Y_AXIS));
        JLabel university = new JLabel("UNIVERSITAS HASYIM ASY'ARI");
        university.setForeground(light ? Color.WHITE : NAVY_TEXT);
        university.setFont(new Font("Segoe UI", Font.BOLD, light ? 16 : 17));
        JLabel product = new JLabel(light ? "TEBUIRENG JOMBANG" : "SISTEM PENGELOLAAN SEMINAR");
        product.setForeground(light ? new Color(218, 228, 237) : Theme.MUTED);
        product.setFont(new Font("Segoe UI", Font.BOLD, 11));
        text.add(university);
        text.add(javax.swing.Box.createVerticalStrut(4));
        text.add(product);
        identity.add(text, BorderLayout.CENTER);
        identity.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        return identity;
    }

    private void signIn() {
        char[] password = passwordField.getPassword();
        try {
            UserRole role = studentRole.isSelected() ? UserRole.STUDENT : UserRole.ADMIN;
            UserAccount account = authenticationService.authenticate(usernameField.getText(), password, role);
            if (account == null) {
                loginError.setText("Username/NIM atau password tidak sesuai.");
                passwordField.setText("");
                return;
            }
            loginError.setText(" ");
            loginHandler.accept(account);
            dispose();
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Login Gagal", JOptionPane.ERROR_MESSAGE);
        } finally {
            java.util.Arrays.fill(password, '\0');
        }
    }

    private void updateRoleControls() {
        boolean student = studentRole.isSelected();
        registerLink.setVisible(student);
        studentRole.setBackground(student ? Theme.PALE_BLUE : Color.WHITE);
        adminRole.setBackground(student ? Color.WHITE : Theme.PALE_BLUE);
        loginError.setText(" ");
    }

    private void openRegistration() {
        StudentRegistrationDialog dialog = new StudentRegistrationDialog(this);
        dialog.setVisible(true);
    }

    private void showInitialAdminSetup() {
        if (isDisplayable() && !authenticationService.hasAdminAccount()) {
            new AdminSetupDialog(this).setVisible(true);
        }
    }

    private void styleRoleButton(JRadioButton button) {
        button.setOpaque(true);
        button.setBackground(Color.WHITE);
        button.setForeground(NAVY_TEXT);
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setHorizontalAlignment(SwingConstants.CENTER);
        button.setIcon(new LineIcon(button == studentRole
                ? LineIcon.Kind.STUDENT : LineIcon.Kind.ADMIN, NAVY_TEXT, 19));
        button.setIconTextGap(8);
    }

    private void styleInput(JTextField input, String tooltip) {
        input.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        input.setForeground(Theme.TEXT);
        input.setBackground(Color.WHITE);
        input.setToolTipText(tooltip);
        input.setBorder(BorderFactory.createEmptyBorder(8, 2, 8, 2));
        input.setPreferredSize(new Dimension(280, 34));
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setForeground(Theme.TEXT);
        label.setFont(new Font("Segoe UI", Font.BOLD, 13));
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, label.getPreferredSize().height));
        return label;
    }

    private JLabel centeredLabel(String text, int size, Color color, boolean bold) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setAlignmentX(CENTER_ALIGNMENT);
        label.setForeground(color);
        label.setFont(new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size));
        return label;
    }

    private JButton linkButton(String text) {
        JButton button = new JButton(text);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setForeground(Theme.NAVY);
        button.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        return button;
    }

    private ImageIcon loadIcon(String resource, int width, int height) {
        URL url = getClass().getResource(resource);
        if (url == null) {
            return new ImageIcon(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB));
        }
        ImageIcon source = new ImageIcon(url);
        return new ImageIcon(source.getImage().getScaledInstance(width, height, java.awt.Image.SCALE_SMOOTH));
    }

    private ImageIcon loadImageIcon(String resource) {
        URL url = getClass().getResource(resource);
        return url == null ? new ImageIcon() : new ImageIcon(url);
    }

    private final class StudentRegistrationDialog extends JDialog {
        private final JTextField username = new JTextField();
        private final JTextField name = new JTextField();
        private final JTextField nim = new JTextField();
        private final JTextField faculty = new JTextField();
        private final JTextField studyProgram = new JTextField();
        private final JTextField email = new JTextField();
        private final JPasswordField password = new JPasswordField();
        private final JPasswordField confirmation = new JPasswordField();

        private StudentRegistrationDialog(JFrame owner) {
            super(owner, "Registrasi Akun Mahasiswa", true);
            setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            JPanel form = new JPanel(new GridBagLayout());
            form.setBackground(Color.WHITE);
            form.setBorder(BorderFactory.createEmptyBorder(24, 28, 20, 28));
            addRow(form, 0, "Username", username);
            addRow(form, 1, "Nama Lengkap", name);
            addRow(form, 2, "NIM", nim);
            addRow(form, 3, "Fakultas", faculty);
            addRow(form, 4, "Program Studi", studyProgram);
            addRow(form, 5, "Email", email);
            addRow(form, 6, "Password (minimal 8 karakter)", password);
            addRow(form, 7, "Ulangi Password", confirmation);
            JButton submit = new JButton("Buat Akun");
            submit.setBackground(Theme.NAVY);
            submit.setForeground(Color.WHITE);
            submit.setFont(Theme.BODY_BOLD);
            submit.addActionListener(event -> register());
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.gridx = 1;
            constraints.gridy = 8;
            constraints.weightx = 1;
            constraints.fill = GridBagConstraints.HORIZONTAL;
            constraints.insets = new Insets(12, 8, 0, 0);
            form.add(submit, constraints);
            setContentPane(form);
            setSize(560, 650);
            setLocationRelativeTo(owner);
        }

        private void addRow(JPanel form, int row, String labelText, JTextField input) {
            GridBagConstraints labelConstraints = new GridBagConstraints();
            labelConstraints.gridx = 0;
            labelConstraints.gridy = row;
            labelConstraints.anchor = GridBagConstraints.WEST;
            labelConstraints.insets = new Insets(7, 0, 7, 12);
            JLabel label = new JLabel(labelText);
            label.setFont(Theme.BODY_BOLD);
            form.add(label, labelConstraints);

            styleInput(input, labelText);
            GridBagConstraints inputConstraints = new GridBagConstraints();
            inputConstraints.gridx = 1;
            inputConstraints.gridy = row;
            inputConstraints.weightx = 1;
            inputConstraints.fill = GridBagConstraints.HORIZONTAL;
            inputConstraints.insets = new Insets(7, 0, 7, 0);
            form.add(input, inputConstraints);
        }

        private void register() {
            char[] passwordValue = password.getPassword();
            char[] confirmationValue = confirmation.getPassword();
            try {
                if (!java.util.Arrays.equals(passwordValue, confirmationValue)) {
                    throw new IllegalArgumentException("Konfirmasi password tidak sama.");
                }
                authenticationService.registerStudent(
                        username.getText(), name.getText(), nim.getText(), faculty.getText(),
                        studyProgram.getText(), email.getText(), passwordValue);
                usernameField.setText(nim.getText().trim());
                studentRole.setSelected(true);
                updateRoleControls();
                JOptionPane.showMessageDialog(this, "Akun berhasil dibuat. Silakan login menggunakan NIM atau username.",
                        "Registrasi Berhasil", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            } catch (IllegalArgumentException | IllegalStateException exception) {
                JOptionPane.showMessageDialog(this, exception.getMessage(),
                        "Registrasi Gagal", JOptionPane.ERROR_MESSAGE);
            } finally {
                java.util.Arrays.fill(passwordValue, '\0');
                java.util.Arrays.fill(confirmationValue, '\0');
                password.setText("");
                confirmation.setText("");
            }
        }
    }

    private final class AdminSetupDialog extends JDialog {
        private AdminSetupDialog(JFrame owner) {
            super(owner, "Penyiapan Akun Admin", true);
            JTextField username = new JTextField();
            JPasswordField password = new JPasswordField();
            JPasswordField confirmation = new JPasswordField();
            JPanel panel = new JPanel(new GridBagLayout());
            panel.setBorder(BorderFactory.createEmptyBorder(16, 20, 14, 20));
            addDialogRow(panel, 0, "Username Admin", username);
            addDialogRow(panel, 1, "Password (minimal 8 karakter)", password);
            addDialogRow(panel, 2, "Ulangi Password", confirmation);
            JLabel info = new JLabel("<html>Buat kredensial Admin pertama kali. Password disimpan sebagai hash.</html>");
            info.setForeground(Theme.MUTED);
            GridBagConstraints infoConstraints = new GridBagConstraints();
            infoConstraints.gridx = 0;
            infoConstraints.gridy = 3;
            infoConstraints.gridwidth = 2;
            infoConstraints.anchor = GridBagConstraints.WEST;
            infoConstraints.insets = new Insets(10, 0, 6, 0);
            panel.add(info, infoConstraints);
            int choice = JOptionPane.showConfirmDialog(owner, panel,
                    "Buat Akun Admin Pertama", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice == JOptionPane.OK_OPTION) {
                char[] first = password.getPassword();
                char[] second = confirmation.getPassword();
                try {
                    if (!java.util.Arrays.equals(first, second)) {
                        throw new IllegalArgumentException("Konfirmasi password tidak sama.");
                    }
                    authenticationService.createInitialAdmin(username.getText(), first);
                    JOptionPane.showMessageDialog(owner, "Akun Admin berhasil disiapkan. Silakan login.",
                            "Setup Berhasil", JOptionPane.INFORMATION_MESSAGE);
                } catch (IllegalArgumentException | IllegalStateException exception) {
                    JOptionPane.showMessageDialog(owner, exception.getMessage(),
                            "Setup Gagal", JOptionPane.ERROR_MESSAGE);
                    SwingUtilities.invokeLater(LoginFrame.this::showInitialAdminSetup);
                } finally {
                    java.util.Arrays.fill(first, '\0');
                    java.util.Arrays.fill(second, '\0');
                    password.setText("");
                    confirmation.setText("");
                }
            }
        }

        private void addDialogRow(JPanel panel, int row, String labelText, JTextField field) {
            GridBagConstraints labelConstraints = new GridBagConstraints();
            labelConstraints.gridx = 0;
            labelConstraints.gridy = row;
            labelConstraints.anchor = GridBagConstraints.WEST;
            labelConstraints.insets = new Insets(6, 0, 6, 12);
            panel.add(new JLabel(labelText), labelConstraints);
            styleInput(field, labelText);
            GridBagConstraints fieldConstraints = new GridBagConstraints();
            fieldConstraints.gridx = 1;
            fieldConstraints.gridy = row;
            fieldConstraints.weightx = 1;
            fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
            fieldConstraints.insets = new Insets(6, 0, 6, 0);
            panel.add(field, fieldConstraints);
        }
    }

    private static final class RoundedCard extends JPanel {
        private RoundedCard() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0, 0, 0, 18));
            g2.fillRoundRect(3, 5, getWidth() - 6, getHeight() - 8, 20, 20);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 6, getHeight() - 8, 20, 20);
            g2.setColor(new Color(225, 225, 222));
            g2.drawRoundRect(0, 0, getWidth() - 7, getHeight() - 9, 20, 20);
            g2.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class RoundedInput extends JPanel {
        private RoundedInput() {
            setOpaque(false);
            setPreferredSize(new Dimension(360, 44));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 9, 9);
            g2.setColor(new Color(197, 205, 212));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 9, 9);
            g2.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class PlaceholderTextField extends JTextField {
        private final String placeholder;

        private PlaceholderTextField(String placeholder) {
            this.placeholder = placeholder;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (!getText().isEmpty() || hasFocus()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setColor(Theme.MUTED);
            g2.setFont(getFont());
            java.awt.Insets insets = getInsets();
            int baseline = (getHeight() - g2.getFontMetrics().getHeight()) / 2
                    + g2.getFontMetrics().getAscent();
            g2.drawString(placeholder, insets.left, baseline);
            g2.dispose();
        }
    }

    private static final class PlaceholderPasswordField extends JPasswordField {
        private final String placeholder;

        private PlaceholderPasswordField(String placeholder) {
            this.placeholder = placeholder;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (getPassword().length > 0 || hasFocus()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setColor(Theme.MUTED);
            g2.setFont(getFont());
            java.awt.Insets insets = getInsets();
            int baseline = (getHeight() - g2.getFontMetrics().getHeight()) / 2
                    + g2.getFontMetrics().getAscent();
            g2.drawString(placeholder, insets.left, baseline);
            g2.dispose();
        }
    }

    private static final class LineIcon implements javax.swing.Icon {
        private enum Kind {
            USER, LOCK, EYE, EYE_OFF, STUDENT, ADMIN, CALENDAR, CHECK, CERTIFICATE
        }

        private final Kind kind;
        private final Color color;
        private final int size;

        private LineIcon(Kind kind, Color color, int size) {
            this.kind = kind;
            this.color = color;
            this.size = size;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(java.awt.Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.translate(x, y);
            g2.scale(size / 20d, size / 20d);
            g2.setColor(color);
            g2.setStroke(new java.awt.BasicStroke(1.7f, java.awt.BasicStroke.CAP_ROUND,
                    java.awt.BasicStroke.JOIN_ROUND));
            switch (kind) {
                case USER -> {
                    g2.draw(new java.awt.geom.Ellipse2D.Double(7, 2, 6, 6));
                    g2.draw(new java.awt.geom.Arc2D.Double(3, 10, 14, 11, 0, 180,
                            java.awt.geom.Arc2D.OPEN));
                }
                case LOCK -> {
                    g2.drawRoundRect(3, 9, 14, 10, 2, 2);
                    g2.draw(new java.awt.geom.Arc2D.Double(6, 2, 8, 13, 0, 180,
                            java.awt.geom.Arc2D.OPEN));
                    g2.drawLine(10, 12, 10, 15);
                }
                case EYE, EYE_OFF -> {
                    java.awt.geom.Path2D eye = new java.awt.geom.Path2D.Double();
                    eye.moveTo(1, 10);
                    eye.curveTo(5, 3, 15, 3, 19, 10);
                    eye.curveTo(15, 17, 5, 17, 1, 10);
                    g2.draw(eye);
                    g2.draw(new java.awt.geom.Ellipse2D.Double(7, 7, 6, 6));
                    if (kind == Kind.EYE_OFF) {
                        g2.drawLine(3, 17, 17, 3);
                    }
                }
                case STUDENT -> {
                    java.awt.geom.Path2D cap = new java.awt.geom.Path2D.Double();
                    cap.moveTo(1, 7);
                    cap.lineTo(10, 2);
                    cap.lineTo(19, 7);
                    cap.lineTo(10, 12);
                    cap.closePath();
                    g2.draw(cap);
                    g2.drawLine(5, 10, 5, 15);
                    g2.drawLine(15, 10, 15, 15);
                    g2.drawLine(5, 15, 10, 18);
                    g2.drawLine(10, 18, 15, 15);
                }
                case ADMIN -> {
                    g2.draw(new java.awt.geom.Ellipse2D.Double(6, 2, 6, 6));
                    g2.draw(new java.awt.geom.Arc2D.Double(2, 10, 14, 10, 0, 180,
                            java.awt.geom.Arc2D.OPEN));
                    g2.draw(new java.awt.geom.Ellipse2D.Double(14, 9, 5, 5));
                    g2.draw(new java.awt.geom.Arc2D.Double(13, 13, 7, 6, 0, 180,
                            java.awt.geom.Arc2D.OPEN));
                }
                case CALENDAR -> {
                    g2.drawRoundRect(2, 4, 16, 14, 2, 2);
                    g2.drawLine(2, 8, 18, 8);
                    g2.drawLine(6, 2, 6, 6);
                    g2.drawLine(14, 2, 14, 6);
                    g2.drawLine(6, 11, 8, 11);
                    g2.drawLine(11, 11, 13, 11);
                }
                case CHECK -> {
                    g2.draw(new java.awt.geom.Ellipse2D.Double(2, 2, 16, 16));
                    g2.drawLine(6, 10, 9, 13);
                    g2.drawLine(9, 13, 15, 7);
                }
                case CERTIFICATE -> {
                    g2.drawRoundRect(4, 2, 12, 13, 1, 1);
                    g2.drawLine(7, 6, 13, 6);
                    g2.drawLine(7, 9, 13, 9);
                    g2.draw(new java.awt.geom.Ellipse2D.Double(7, 12, 6, 6));
                    g2.drawLine(8, 17, 7, 20);
                    g2.drawLine(12, 17, 13, 20);
                }
            }
            g2.dispose();
        }
    }

    private static final class GeometricPanel extends JPanel {
        private GeometricPanel() {
            setBackground(Theme.NAVY_DARK);
            setOpaque(true);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, new Color(11, 41, 69),
                    getWidth(), getHeight(), new Color(24, 67, 103)));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(new Color(112, 160, 194, 32));
            g2.setStroke(new java.awt.BasicStroke(1.2f));
            drawOrnament(g2, getWidth() - 168, 12, 45);
            drawOrnament(g2, getWidth() - 128, 112, 35);
            drawOrnament(g2, 12, getHeight() - 360, 40);
            drawOrnament(g2, getWidth() - 178, getHeight() - 340, 32);
            g2.setColor(new Color(148, 183, 208, 38));
            g2.drawLine(0, 0, getWidth(), getHeight());
            g2.drawLine(0, getHeight() / 3, getWidth() / 2, getHeight());
            g2.dispose();
        }

        private void drawOrnament(Graphics2D graphics, int x, int y, int size) {
            int centerX = x + size / 2;
            int centerY = y + size / 2;
            for (int index = 0; index < 4; index++) {
                int offset = index * 13;
                int left = x - offset / 2;
                int top = y - offset / 2;
                int side = size + offset;
                int middleX = left + side / 2;
                int middleY = top + side / 2;
                graphics.drawRect(left, top, side, side);
                java.awt.geom.Path2D diamond = new java.awt.geom.Path2D.Double();
                diamond.moveTo(middleX, top);
                diamond.lineTo(left + side, middleY);
                diamond.lineTo(middleX, top + side);
                diamond.lineTo(left, middleY);
                diamond.closePath();
                graphics.draw(diamond);
                graphics.drawLine(left, top, left + side, top + side);
                graphics.drawLine(left + side, top, left, top + side);
            }
            int dot = 4;
            graphics.fillOval(centerX - dot / 2, centerY - dot / 2, dot, dot);
        }
    }
}
