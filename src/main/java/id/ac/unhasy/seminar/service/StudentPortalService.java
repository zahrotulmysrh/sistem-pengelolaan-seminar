package id.ac.unhasy.seminar.service;

import id.ac.unhasy.seminar.data.CertificateRepository;
import id.ac.unhasy.seminar.data.ParticipantRepository;
import id.ac.unhasy.seminar.data.SeminarRepository;
import id.ac.unhasy.seminar.model.AttendanceStatus;
import id.ac.unhasy.seminar.model.CertificateRecord;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.ParticipantRegistration;
import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.model.SeminarStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class StudentPortalService {
    private final SeminarRepository seminarRepository;
    private final ParticipantRepository participantRepository;
    private final CertificateRepository certificateRepository;

    public StudentPortalService(
            SeminarRepository seminarRepository,
            ParticipantRepository participantRepository,
            CertificateRepository certificateRepository) {
        this.seminarRepository = Objects.requireNonNull(seminarRepository);
        this.participantRepository = Objects.requireNonNull(participantRepository);
        this.certificateRepository = Objects.requireNonNull(certificateRepository);
    }

    public Participant requireParticipant(String participantId) {
        return participantRepository.findAllParticipants().stream()
                .filter(participant -> participant.id().equals(participantId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Profil Mahasiswa untuk akun ini tidak ditemukan."));
    }

    public List<Seminar> discoverableSeminars(String participantId) {
        Participant participant = requireParticipant(participantId);
        return seminarRepository.findAll().stream()
                .filter(seminar -> seminar.status() == SeminarStatus.PUBLISHED)
                .filter(seminar -> isAvailableToFaculty(seminar, participant.institution()))
                .sorted(java.util.Comparator.comparing(Seminar::date)
                        .thenComparing(Seminar::title, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public List<ParticipantRegistration> registrationsFor(String participantId) {
        requireParticipant(participantId);
        return participantRepository.findAllRegistrations().stream()
                .filter(registration -> registration.participantId().equals(participantId))
                .sorted(java.util.Comparator.comparing(
                        ParticipantRegistration::registeredAt).reversed())
                .toList();
    }

    public List<CertificateRecord> certificatesFor(String participantId) {
        Set<String> registrationIds = registrationsFor(participantId).stream()
                .map(ParticipantRegistration::id)
                .collect(Collectors.toSet());
        return certificateRepository.findAll().stream()
                .filter(certificate -> certificate.participantId().equals(participantId))
                .filter(certificate -> registrationIds.contains(certificate.registrationId()))
                .sorted(java.util.Comparator.comparing(CertificateRecord::issuedAt).reversed())
                .toList();
    }

    public ParticipantRegistration register(String participantId, String seminarId) {
        String unavailableReason = registrationUnavailableReason(participantId, seminarId);
        if (unavailableReason != null) {
            throw new IllegalStateException(unavailableReason);
        }
        return participantRepository.registerForParticipant(
                seminarId, participantId, LocalDateTime.now());
    }

    public String registrationUnavailableReason(String participantId, String seminarId) {
        Participant participant = requireParticipant(participantId);
        Seminar seminar = seminarRepository.findAll().stream()
                .filter(item -> item.id().equals(seminarId))
                .findFirst().orElse(null);

        if (seminar == null) {
            return "Seminar tidak ditemukan.";
        }
        if (seminar.status() != SeminarStatus.PUBLISHED) {
            return "Seminar ini belum dipublikasikan.";
        }
        if (!isAvailableToFaculty(seminar, participant.institution())) {
            return "Seminar ini tidak ditujukan untuk fakultas Anda.";
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        if (seminar.date().isBefore(today)) {
            return "Periode seminar ini telah berakhir.";
        }
        if (seminar.date().isEqual(today)
                && seminar.startTime() != null
                && !now.toLocalTime().isBefore(seminar.startTime())) {
            return "Seminar sudah dimulai.";
        }
        if (seminar.registrationOpen() != null && today.isBefore(seminar.registrationOpen())) {
            return "Pendaftaran seminar belum dibuka.";
        }
        if (seminar.registrationClose() != null && today.isAfter(seminar.registrationClose())) {
            return "Periode pendaftaran seminar telah ditutup.";
        }
        List<ParticipantRegistration> registrations = participantRepository.findAllRegistrations();
        if (registrations.stream().anyMatch(registration ->
                registration.seminarId().equals(seminarId)
                        && registration.participantId().equals(participantId))) {
            return "Anda sudah terdaftar pada seminar ini.";
        }
        long activeRegistrations = registrations.stream()
                .filter(registration -> registration.seminarId().equals(seminarId))
                .filter(registration -> registration.attendanceStatus() != AttendanceStatus.CANCELLED)
                .count();
        if (activeRegistrations >= seminar.quota()) {
            return "Kuota peserta seminar sudah penuh.";
        }
        return null;
    }

    public long activeRegistrationCount(String seminarId) {
        return participantRepository.findAllRegistrations().stream()
                .filter(registration -> registration.seminarId().equals(seminarId))
                .filter(registration -> registration.attendanceStatus() != AttendanceStatus.CANCELLED)
                .count();
    }

    public boolean isRegistered(String participantId, String seminarId) {
        return participantRepository.findAllRegistrations().stream()
                .anyMatch(registration -> registration.participantId().equals(participantId)
                        && registration.seminarId().equals(seminarId));
    }

    private boolean isAvailableToFaculty(Seminar seminar, String institution) {
        if (seminar.targetMode() == null || seminar.targetMode().equalsIgnoreCase("Semua Fakultas")) {
            return true;
        }
        if (seminar.targetFaculties() == null || seminar.targetFaculties().isEmpty()) {
            return false;
        }
        return seminar.targetFaculties().stream()
                .anyMatch(faculty -> faculty.equalsIgnoreCase(institution));
    }
}
