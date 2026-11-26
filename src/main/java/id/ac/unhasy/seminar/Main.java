package id.ac.unhasy.seminar;

import id.ac.unhasy.seminar.app.MainFrame;
import id.ac.unhasy.seminar.app.LoginFrame;
import id.ac.unhasy.seminar.app.StudentHomeFrame;
import id.ac.unhasy.seminar.data.MySqlSeminarRepository;
import id.ac.unhasy.seminar.data.UserAccountRepository;
import id.ac.unhasy.seminar.data.ParticipantRepository;
import id.ac.unhasy.seminar.data.SeminarRepository;
import id.ac.unhasy.seminar.data.MySqlParticipantRepository;
import id.ac.unhasy.seminar.data.MySqlUserAccountRepository;
import id.ac.unhasy.seminar.data.CertificateRepository;
import id.ac.unhasy.seminar.data.MySqlCertificateRepository;
import id.ac.unhasy.seminar.model.UserRole;
import id.ac.unhasy.seminar.service.AuthenticationService;
import id.ac.unhasy.seminar.service.StudentDemoDataSeeder;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UIManager.put("Button.focus", new java.awt.Color(0, 0, 0, 0));
            SeminarRepository seminarRepository = new MySqlSeminarRepository();
ParticipantRepository participantRepository =
        new MySqlParticipantRepository(seminarRepository);
CertificateRepository certificateRepository = new MySqlCertificateRepository();
UserAccountRepository userAccountRepository = new MySqlUserAccountRepository();
            AuthenticationService authenticationService = new AuthenticationService(
                    userAccountRepository, participantRepository);
            new StudentDemoDataSeeder(
                    userAccountRepository, participantRepository,
                    seminarRepository, certificateRepository).seed();
            Runnable[] showLogin = new Runnable[1];
            showLogin[0] = () -> new LoginFrame(
                    authenticationService, participantRepository, account -> {
                        if (account.role() == UserRole.ADMIN) {
                            new MainFrame(seminarRepository, participantRepository,
                                    certificateRepository, showLogin[0]).setVisible(true);
                        } else {
                            new StudentHomeFrame(account, seminarRepository, participantRepository,
                                    certificateRepository, showLogin[0]).setVisible(true);
                        }
                    }).setVisible(true);
            showLogin[0].run();
        });
    }
}
