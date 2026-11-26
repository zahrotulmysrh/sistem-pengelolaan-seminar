package id.ac.unhasy.seminar.app;

import id.ac.unhasy.seminar.ui.admin.AdminSidebar;
import id.ac.unhasy.seminar.ui.admin.DashboardPanel;
import id.ac.unhasy.seminar.ui.admin.CertificateManagementPanel;
import id.ac.unhasy.seminar.ui.admin.ParticipantManagementPanel;
import id.ac.unhasy.seminar.ui.admin.SeminarPanel;
import id.ac.unhasy.seminar.ui.admin.SeminarWorkspacePanel;
import id.ac.unhasy.seminar.ui.admin.SeminarReportPanel;
import id.ac.unhasy.seminar.data.ParticipantRepository;
import id.ac.unhasy.seminar.data.SeminarRepository;
import id.ac.unhasy.seminar.data.CertificateRepository;
import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.ui.common.Theme;

import javax.swing.BoxLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.LinkedHashMap;
import java.util.Map;

public class MainFrame extends JFrame {
    private final CardLayout pageLayout = new CardLayout();
    private final JPanel pageContainer = new JPanel(pageLayout);
    private final Map<String, String> pageTitles = new LinkedHashMap<>();
    private final SeminarRepository seminarRepository;
    private final ParticipantRepository participantRepository;
    private final CertificateRepository certificateRepository;
    private final Runnable logoutHandler;
    private final AdminSidebar sidebar;
    private final SeminarWorkspacePanel seminarWorkspace;
    private SeminarPanel seminarPanel;
    private ParticipantManagementPanel participantPanel;
    private CertificateManagementPanel certificatePanel;
    private DashboardPanel dashboardPanel;
    private SeminarReportPanel reportPanel;

    public MainFrame(
            SeminarRepository seminarRepository,
            ParticipantRepository participantRepository,
            CertificateRepository certificateRepository,
            Runnable logoutHandler) {
        super("Sistem Pengelolaan Seminar - Admin");
        this.seminarRepository = seminarRepository;
        this.participantRepository = participantRepository;
        this.certificateRepository = certificateRepository;
        this.logoutHandler = logoutHandler;
        pageTitles.put("dashboard", "Dashboard");
        pageTitles.put("seminar", "Data Seminar");
        pageTitles.put("peserta", "Kelola Peserta & Kehadiran");
        pageTitles.put("sertifikat", "Kelola Sertifikat");
        pageTitles.put("laporan", "Laporan Seminar & Kehadiran");

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1080, 700));
        setPreferredSize(new Dimension(1366, 768));
        getContentPane().setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BACKGROUND);

        sidebar = new AdminSidebar(this::showPage, this::confirmLogout);
        seminarWorkspace = new SeminarWorkspacePanel(
                seminarRepository,
                () -> showPage("seminar"),
                this::refreshSeminarPage);
        addPages();
        add(sidebar, BorderLayout.WEST);
        add(pageContainer, BorderLayout.CENTER);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                confirmLogout();
            }
        });

        pack();
        setLocationRelativeTo(null);
    }

    private void addPages() {
        pageContainer.setBackground(Theme.BACKGROUND);
        dashboardPanel = new DashboardPanel(seminarRepository, certificateRepository);
        pageContainer.add(dashboardPanel, "dashboard");
        seminarPanel = new SeminarPanel(seminarRepository, this::openSeminarWorkspace);
        pageContainer.add(seminarPanel, "seminar");
        pageContainer.add(seminarWorkspace, "seminar-workspace");
        participantPanel = new ParticipantManagementPanel(seminarRepository, participantRepository);
        pageContainer.add(participantPanel, "peserta");
        certificatePanel = new CertificateManagementPanel(
                seminarRepository, participantRepository, certificateRepository);
        pageContainer.add(certificatePanel, "sertifikat");
        reportPanel = new SeminarReportPanel(
                seminarRepository, participantRepository, certificateRepository);
        pageContainer.add(reportPanel, "laporan");
    }

    private void refreshSeminarPage() {
        seminarPanel.refreshData();
        dashboardPanel.refreshData();
        participantPanel.refreshData();
        certificatePanel.refreshData();
        showPage("seminar");
    }

    private void showPage(String pageId) {
        if (!pageTitles.containsKey(pageId)) {
            JOptionPane.showMessageDialog(this, "Halaman tidak ditemukan.", "Navigasi",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        pageLayout.show(pageContainer, pageId);
        if ("dashboard".equals(pageId)) {
            dashboardPanel.refreshData();
        } else if ("peserta".equals(pageId)) {
            participantPanel.refreshData();
        } else if ("sertifikat".equals(pageId)) {
            certificatePanel.refreshData();
        } else if ("laporan".equals(pageId)) {
            reportPanel.refreshData();
        }
        setTitle("Sistem Pengelolaan Seminar - Admin | " + pageTitles.get(pageId));
    }

    private void openSeminarWorkspace(String mode, Seminar seminar) {
        seminarWorkspace.showWorkspace(mode, seminar);
        pageLayout.show(pageContainer, "seminar-workspace");
        sidebar.select("seminar");
        setTitle("Sistem Pengelolaan Seminar - Admin | " + switch (mode) {
            case "add" -> "Tambah Seminar";
            case "edit" -> "Edit Seminar";
            case "detail" -> "Detail Seminar";
            default -> throw new IllegalArgumentException("Mode halaman seminar tidak dikenal: " + mode);
        });
    }

    private void confirmLogout() {
        JDialog dialog = new JDialog(this, "Konfirmasi Keluar", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);

        JPanel content = new JPanel(new BorderLayout(0, 24));
        content.setBackground(Theme.WHITE);
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(24, 26, 22, 26)));

        JPanel message = new JPanel(new BorderLayout(14, 0));
        message.setOpaque(false);

        JLabel icon = new JLabel("\u2197", SwingConstants.CENTER);
        icon.setFont(Theme.SUBTITLE);
        icon.setForeground(Theme.NAVY);
        icon.setOpaque(true);
        icon.setBackground(Theme.PALE_BLUE);
        icon.setPreferredSize(new Dimension(46, 46));
        message.add(icon, BorderLayout.WEST);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Keluar dari sistem?");
        title.setFont(Theme.SUBTITLE);
        title.setForeground(Theme.TEXT);
        JLabel description = new JLabel("Anda yakin ingin mengakhiri sesi ini?");
        description.setFont(Theme.BODY);
        description.setForeground(Theme.MUTED);
        description.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));
        text.add(title);
        text.add(description);
        message.add(text, BorderLayout.CENTER);
        content.add(message, BorderLayout.CENTER);

        JButton cancelButton = createDialogButton("Batal", Theme.WHITE, Theme.TEXT);
        cancelButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(9, 15, 9, 15)));
        cancelButton.addActionListener(event -> dialog.dispose());

        JButton exitButton = createDialogButton("Ya, keluar", Theme.NAVY, Theme.WHITE);
        exitButton.addActionListener(event -> {
            dialog.dispose();
            dispose();
            logoutHandler.run();
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(cancelButton);
        actions.add(exitButton);
        content.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(cancelButton);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JButton createDialogButton(String text, Color background, Color foreground) {
        JButton button = new JButton(text);
        button.setFont(Theme.BODY_BOLD);
        button.setForeground(foreground);
        button.setBackground(background);
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }
}
