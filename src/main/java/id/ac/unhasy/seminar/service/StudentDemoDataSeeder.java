package id.ac.unhasy.seminar.service;

import id.ac.unhasy.seminar.data.CertificateRepository;
import id.ac.unhasy.seminar.data.ParticipantRepository;
import id.ac.unhasy.seminar.data.SeminarRepository;
import id.ac.unhasy.seminar.data.UserAccountRepository;
import id.ac.unhasy.seminar.model.AttendanceStatus;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.ParticipantRegistration;
import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.model.SeminarStatus;
import id.ac.unhasy.seminar.model.UserRole;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public final class StudentDemoDataSeeder {
    private static final String STUDENT_NIM = "2595124009";
    private static final String THIRD_COMPLETED_SEMINAR_ID = "DEMO-ZAHROTUL-SEM-COMPLETED-003";
    private static final String PENDING_SEMINAR_ID = "DUMMY-SEM-001";
    private static final String CANCELLED_SEMINAR_ID = "DUMMY-SEM-004";

    private final UserAccountRepository accountRepository;
    private final ParticipantRepository participantRepository;
    private final SeminarRepository seminarRepository;
    private final CertificateIssuanceService certificateIssuanceService;
    private final CertificateRepository certificateRepository;

    public StudentDemoDataSeeder(
            UserAccountRepository accountRepository,
            ParticipantRepository participantRepository,
            SeminarRepository seminarRepository,
            CertificateRepository certificateRepository) {
        this.accountRepository = accountRepository;
        this.participantRepository = participantRepository;
        this.seminarRepository = seminarRepository;
        this.certificateRepository = certificateRepository;
        this.certificateIssuanceService = new CertificateIssuanceService(certificateRepository);
    }

    public boolean seed() {
        List<Participant> matchingProfiles = participantRepository.findAllParticipants().stream()
                .filter(participant -> participant.identityNumber().equals(STUDENT_NIM))
                .toList();
        if (matchingProfiles.size() != 1) {
            return false;
        }

        Participant storedParticipant = matchingProfiles.get(0);
        boolean hasLinkedStudentAccount = accountRepository.findAll().stream()
                .anyMatch(account -> account.role() == UserRole.STUDENT
                        && storedParticipant.id().equals(account.participantId()));
        if (!hasLinkedStudentAccount) {
            return false;
        }

        Participant participant = updateProfile(storedParticipant);
        ensureThirdCompletedSeminar();

        List<Seminar> completedSeminars = List.of(
                requireSeminar("DUMMY-SEM-005"),
                requireSeminar("DUMMY-SEM-006"),
                requireSeminar(THIRD_COMPLETED_SEMINAR_ID));
        for (Seminar seminar : completedSeminars) {
            ParticipantRegistration registration = ensureRegistration(
                    participant, seminar, AttendanceStatus.PRESENT,
                    seminar.date().minusDays(7).atTime(LocalTime.of(10, 0)));
            if (registration.attendanceStatus() == AttendanceStatus.PRESENT
                    && certificateRepository.findByRegistrationId(registration.id()).isEmpty()) {
                certificateIssuanceService.issue(registration, participant, seminar);
            }
        }

        ensureRegistration(
                participant, requireSeminar(PENDING_SEMINAR_ID),
                AttendanceStatus.UNCONFIRMED, LocalDateTime.now());
        Seminar cancelledSeminar = requireSeminar(CANCELLED_SEMINAR_ID);
        ensureRegistration(
                participant, cancelledSeminar, AttendanceStatus.CANCELLED,
                cancelledSeminar.date().minusDays(14).atTime(LocalTime.of(10, 0)));
        return true;
    }

    private Participant updateProfile(Participant participant) {
        Participant updated = new Participant(
                participant.id(), "ZAHROTUL MUYASSAROH", STUDENT_NIM,
                "Teknologi Informasi (FTI)", "Sistem Informasi", participant.email());
        if (!participant.equals(updated)) {
            participantRepository.updateParticipant(updated);
        }
        return updated;
    }

    private void ensureThirdCompletedSeminar() {
        Optional<Seminar> existing = seminarRepository.findAll().stream()
                .filter(seminar -> seminar.id().equals(THIRD_COMPLETED_SEMINAR_ID))
                .findFirst();
        if (existing.isPresent()) {
            if (existing.get().status() != SeminarStatus.COMPLETED) {
                throw new IllegalStateException("Seminar demonstrasi yang sudah ada bukan berstatus selesai.");
            }
            return;
        }

        seminarRepository.save(new Seminar(
                THIRD_COMPLETED_SEMINAR_ID,
                "Seminar Demonstrasi Sistem Informasi dan Transformasi Digital",
                "Penerapan Sistem Informasi untuk Layanan Kampus",
                "Teknologi Informasi (FTI)",
                LocalDate.of(2026, 11, 18),
                "Auditorium Universitas Hasyim Asy'ari",
                0,
                SeminarStatus.COMPLETED,
                null,
                "Seminar demonstrasi untuk aktivitas akun Mahasiswa.",
                "Semua Fakultas",
                List.of(),
                LocalTime.of(9, 0),
                LocalTime.of(12, 0),
                LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 11, 15),
                150,
                "standard",
                null));
    }

    private ParticipantRegistration ensureRegistration(
            Participant participant,
            Seminar seminar,
            AttendanceStatus status,
            LocalDateTime registeredAt) {
        Optional<ParticipantRegistration> existing = participantRepository.findAllRegistrations().stream()
                .filter(registration -> registration.participantId().equals(participant.id())
                        && registration.seminarId().equals(seminar.id()))
                .findFirst();
        if (existing.isPresent()) {
            return existing.get();
        }

        ParticipantRegistration created = participantRepository.registerForParticipant(
                seminar.id(), participant.id(), registeredAt);
        if (created.attendanceStatus() != status) {
            created = created.withAttendanceStatus(status);
            participantRepository.updateRegistration(created);
        }
        return created;
    }

    private Seminar requireSeminar(String seminarId) {
        return seminarRepository.findAll().stream()
                .filter(seminar -> seminar.id().equals(seminarId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Seminar demonstrasi tidak ditemukan: " + seminarId));
    }
}
