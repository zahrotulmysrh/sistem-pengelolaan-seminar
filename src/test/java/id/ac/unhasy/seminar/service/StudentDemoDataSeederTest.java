package id.ac.unhasy.seminar.service;

import id.ac.unhasy.seminar.data.CertificateRepository;
import id.ac.unhasy.seminar.data.FileCertificateRepository;
import id.ac.unhasy.seminar.data.ParticipantRepository;
import id.ac.unhasy.seminar.data.SeminarRepository;
import id.ac.unhasy.seminar.data.UserAccountRepository;
import id.ac.unhasy.seminar.model.AttendanceStatus;
import id.ac.unhasy.seminar.model.CertificateRecord;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.ParticipantRegistration;
import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.model.SeminarStatus;
import id.ac.unhasy.seminar.model.UserAccount;
import id.ac.unhasy.seminar.model.UserRole;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudentDemoDataSeederTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void seedsLinkedStudentActivitiesAndValidCertificatesOnlyOnce() throws IOException {
        String participantId = "participant-zahrotul";
        Participant existingProfile = new Participant(
                participantId, "Zahrotul Muyassaroh", "2595124009",
                "Teknologi Informasi", "Sistem Informasi", "zahrotul@example.test");
        InMemoryAccounts accounts = new InMemoryAccounts(List.of(new UserAccount(
                "zahroo", UserRole.STUDENT, participantId, "unchanged-salt", "unchanged-hash")));
        InMemoryParticipants participants = new InMemoryParticipants(existingProfile);
        InMemorySeminars seminars = new InMemorySeminars(List.of(
                seminar("DUMMY-SEM-005", SeminarStatus.COMPLETED, LocalDate.of(2026, 10, 25)),
                seminar("DUMMY-SEM-006", SeminarStatus.COMPLETED, LocalDate.of(2026, 11, 9)),
                seminar("DUMMY-SEM-001", SeminarStatus.PUBLISHED, LocalDate.of(2026, 12, 26)),
                seminar("DUMMY-SEM-004", SeminarStatus.PUBLISHED, LocalDate.of(2026, 12, 17))));
        CertificateRepository certificates =
                new FileCertificateRepository(temporaryDirectory.resolve("app-data"));
        StudentDemoDataSeeder seeder =
                new StudentDemoDataSeeder(accounts, participants, seminars, certificates);

        assertTrue(seeder.seed());
        assertTrue(seeder.seed());

        Participant updated = participants.findAllParticipants().get(0);
        assertEquals("ZAHROTUL MUYASSAROH", updated.name());
        assertEquals("2595124009", updated.identityNumber());
        assertEquals("Teknologi Informasi (FTI)", updated.institution());
        assertEquals("Sistem Informasi", updated.studyProgram());
        assertEquals("zahrotul@example.test", updated.email());
        assertEquals(5, participants.findAllRegistrations().size());
        assertEquals(5, seminars.findAll().size());

        List<ParticipantRegistration> registrations = participants.findAllRegistrations();
        assertEquals(3, registrations.stream()
                .filter(item -> item.attendanceStatus() == AttendanceStatus.PRESENT).count());
        assertEquals(1, registrations.stream()
                .filter(item -> item.attendanceStatus() == AttendanceStatus.UNCONFIRMED).count());
        assertEquals(1, registrations.stream()
                .filter(item -> item.attendanceStatus() == AttendanceStatus.CANCELLED).count());

        List<CertificateRecord> issued = certificates.findAll();
        assertEquals(3, issued.size());
        for (CertificateRecord certificate : issued) {
            assertEquals(participantId, certificate.participantId());
            assertTrue(Files.isRegularFile(Path.of(certificate.pdfPath())));
            try (PDDocument pdf = PDDocument.load(Path.of(certificate.pdfPath()).toFile())) {
                assertFalse(pdf.getNumberOfPages() == 0);
            }
        }
        assertEquals("unchanged-hash", accounts.findAll().get(0).passwordHash());
    }

    private static Seminar seminar(String id, SeminarStatus status, LocalDate date) {
        return new Seminar(id, "Seminar " + id, "Fakultas Teknologi Informasi",
                date, "Auditorium", 0, status, null);
    }

    private static final class InMemoryAccounts implements UserAccountRepository {
        private final List<UserAccount> accounts;

        private InMemoryAccounts(List<UserAccount> accounts) {
            this.accounts = new ArrayList<>(accounts);
        }

        @Override
        public List<UserAccount> findAll() {
            return List.copyOf(accounts);
        }

        @Override
        public Optional<UserAccount> findByUsername(String username) {
            return accounts.stream()
                    .filter(account -> account.username().equalsIgnoreCase(username))
                    .findFirst();
        }

        @Override
        public void save(UserAccount account) {
            if (findByUsername(account.username()).isPresent()) {
                throw new IllegalArgumentException("Username sudah digunakan.");
            }
            accounts.add(account);
        }

        @Override
        public void deleteByUsername(String username) {
            accounts.removeIf(account -> account.username().equalsIgnoreCase(username));
        }
    }

    private static final class InMemoryParticipants implements ParticipantRepository {
        private final List<Participant> participants = new ArrayList<>();
        private final List<ParticipantRegistration> registrations = new ArrayList<>();

        private InMemoryParticipants(Participant participant) {
            participants.add(participant);
        }

        @Override
        public List<Participant> findAllParticipants() {
            return List.copyOf(participants);
        }

        @Override
        public List<ParticipantRegistration> findAllRegistrations() {
            return List.copyOf(registrations);
        }

        @Override
        public void createParticipant(Participant participant) {
            participants.add(participant);
        }

        @Override
        public void deleteParticipant(String participantId) {
            participants.removeIf(item -> item.id().equals(participantId));
        }

        @Override
        public void updateParticipant(Participant participant) {
            participants.replaceAll(item -> item.id().equals(participant.id()) ? participant : item);
        }

        @Override
        public ParticipantRegistration register(
                String seminarId, Participant participant, LocalDateTime registeredAt) {
            ParticipantRegistration registration = new ParticipantRegistration(
                    UUID.randomUUID().toString(), seminarId, participant.id(), registeredAt,
                    AttendanceStatus.UNCONFIRMED);
            registrations.add(registration);
            return registration;
        }

        @Override
        public ParticipantRegistration registerForParticipant(
                String seminarId, String participantId, LocalDateTime registeredAt) {
            Participant participant = participants.stream()
                    .filter(item -> item.id().equals(participantId))
                    .findFirst()
                    .orElseThrow();
            return register(seminarId, participant, registeredAt);
        }

        @Override
        public void updateRegistration(ParticipantRegistration registration) {
            registrations.replaceAll(item -> item.id().equals(registration.id()) ? registration : item);
        }

        @Override
        public void deleteRegistration(String registrationId) {
            registrations.removeIf(item -> item.id().equals(registrationId));
        }
    }

    private static final class InMemorySeminars implements SeminarRepository {
        private final List<Seminar> seminars = new ArrayList<>();

        private InMemorySeminars(List<Seminar> initialSeminars) {
            seminars.addAll(initialSeminars);
        }

        @Override
        public List<Seminar> findAll() {
            return List.copyOf(seminars);
        }

        @Override
        public void save(Seminar seminar) {
            seminars.add(seminar);
        }

        @Override
        public void update(Seminar seminar) {
            seminars.replaceAll(item -> item.id().equals(seminar.id()) ? seminar : item);
        }

        @Override
        public void deleteById(String seminarId) {
            seminars.removeIf(item -> item.id().equals(seminarId));
        }
    }
}
