package id.ac.unhasy.seminar.service;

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
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudentPortalServiceTest {
    @Test
    void registrationIsBoundToCurrentStudentAndAppearsInTheirHistory() {
        Seminar open = seminar("open", SeminarStatus.PUBLISHED, 5, 5,
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(2));
        InMemorySeminars seminars = new InMemorySeminars(List.of(open));
        InMemoryParticipants participants = new InMemoryParticipants(List.of(student("p1"), student("p2")));
        StudentPortalService service = new StudentPortalService(
                seminars, participants, new InMemoryCertificates());

        ParticipantRegistration created = service.register("p1", "open");

        assertEquals("p1", created.participantId());
        assertTrue(service.isRegistered("p1", "open"));
        assertFalse(service.isRegistered("p2", "open"));
        assertEquals(List.of(created), service.registrationsFor("p1"));
        assertEquals(1, service.activeRegistrationCount("open"));
        assertThrows(IllegalStateException.class, () -> service.register("p1", "open"));
    }

    @Test
    void publishedSeminarsAndRegistrationRulesUseCurrentStoredData() {
        Seminar published = seminar("published", SeminarStatus.PUBLISHED, 5, 3,
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(2));
        Seminar full = seminar("full", SeminarStatus.PUBLISHED, 1, 0,
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(2));
        Seminar closed = seminar("closed", SeminarStatus.PUBLISHED, 5, 0,
                LocalDate.now().minusDays(3), LocalDate.now().minusDays(1));
        Seminar draft = seminar("draft", SeminarStatus.DRAFT, 5, 0,
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(2));
        ParticipantRegistration fullSeat = registration("full-r", "full", "p2",
                AttendanceStatus.UNCONFIRMED);
        StudentPortalService service = new StudentPortalService(
                new InMemorySeminars(List.of(published, full, closed, draft)),
                new InMemoryParticipants(List.of(student("p1"), student("p2"), fullSeat)),
                new InMemoryCertificates());

        assertEquals(List.of("closed", "full", "published"),
                service.discoverableSeminars("p1").stream().map(Seminar::id).toList());
        assertNotNull(service.registrationUnavailableReason("p1", "full"));
        assertTrue(service.registrationUnavailableReason("p1", "closed").contains("ditutup"));
        assertTrue(service.registrationUnavailableReason("p1", "draft").contains("dipublikasikan"));
        assertNull(service.registrationUnavailableReason("p1", "published"));
    }

    @Test
    void onlyCertificatesLinkedToTheSignedInStudentsRegistrationsAreReturned() {
        ParticipantRegistration own = registration("own-r", "completed", "p1", AttendanceStatus.PRESENT);
        ParticipantRegistration other = registration("other-r", "completed", "p2", AttendanceStatus.PRESENT);
        CertificateRecord ownCertificate = certificate("CERT-OWN", own, "p1");
        CertificateRecord otherCertificate = certificate("CERT-OTHER", other, "p2");
        StudentPortalService service = new StudentPortalService(
                new InMemorySeminars(List.of()),
                new InMemoryParticipants(List.of(student("p1"), student("p2"), own, other)),
                new InMemoryCertificates(List.of(ownCertificate, otherCertificate)));

        assertEquals(List.of(ownCertificate), service.certificatesFor("p1"));
    }

    private Seminar seminar(
            String id, SeminarStatus status, int quota, int currentCount,
            LocalDate opens, LocalDate closes) {
        return new Seminar(id, "Seminar " + id, "Tema", "Fakultas Sains",
                LocalDate.now().plusDays(7), "Aula", currentCount, status, null,
                "Deskripsi", "Semua Fakultas", List.of(), LocalTime.of(9, 0),
                LocalTime.of(12, 0), opens, closes, quota, "standard", null);
    }

    private Participant student(String id) {
        return new Participant(id, "Mahasiswa " + id, "NIM-" + id,
                "Fakultas Sains", "Informatika", id + "@example.invalid");
    }

    private ParticipantRegistration registration(
            String id, String seminarId, String participantId, AttendanceStatus status) {
        return new ParticipantRegistration(id, seminarId, participantId,
                LocalDateTime.now().minusDays(1), status);
    }

    private CertificateRecord certificate(
            String number, ParticipantRegistration registration, String participantId) {
        return new CertificateRecord(number, registration.id(), participantId,
                registration.seminarId(), LocalDateTime.now(), number + ".pdf");
    }

    private static final class InMemorySeminars implements SeminarRepository {
        private final List<Seminar> values;

        private InMemorySeminars(List<Seminar> values) {
            this.values = new ArrayList<>(values);
        }

        @Override
        public List<Seminar> findAll() {
            return List.copyOf(values);
        }

        @Override
        public void save(Seminar seminar) {
            values.add(seminar);
        }

        @Override
        public void update(Seminar seminar) {
            values.replaceAll(value -> value.id().equals(seminar.id()) ? seminar : value);
        }

        @Override
        public void deleteById(String seminarId) {
            values.removeIf(value -> value.id().equals(seminarId));
        }
    }

    private static final class InMemoryParticipants implements ParticipantRepository {
        private final List<Participant> students = new ArrayList<>();
        private final List<ParticipantRegistration> registrations = new ArrayList<>();

        private InMemoryParticipants(List<?> values) {
            for (Object value : values) {
                if (value instanceof Participant participant) {
                    students.add(participant);
                } else if (value instanceof ParticipantRegistration registration) {
                    registrations.add(registration);
                }
            }
        }

        @Override
        public List<Participant> findAllParticipants() {
            return List.copyOf(students);
        }

        @Override
        public List<ParticipantRegistration> findAllRegistrations() {
            return List.copyOf(registrations);
        }

        @Override
        public void createParticipant(Participant participant) {
            students.add(participant);
        }

        @Override
        public void deleteParticipant(String participantId) {
            students.removeIf(participant -> participant.id().equals(participantId));
        }

        @Override
        public void updateParticipant(Participant participant) {
            students.replaceAll(value -> value.id().equals(participant.id()) ? participant : value);
        }

        @Override
        public ParticipantRegistration register(
                String seminarId, Participant participant, LocalDateTime registeredAt) {
            return registerForParticipant(seminarId, participant.id(), registeredAt);
        }

        @Override
        public ParticipantRegistration registerForParticipant(
                String seminarId, String participantId, LocalDateTime registeredAt) {
            ParticipantRegistration registration = new ParticipantRegistration(
                    "new-" + registrations.size(), seminarId, participantId,
                    registeredAt, AttendanceStatus.UNCONFIRMED);
            registrations.add(registration);
            return registration;
        }

        @Override
        public void updateRegistration(ParticipantRegistration registration) {
            registrations.replaceAll(value -> value.id().equals(registration.id()) ? registration : value);
        }

        @Override
        public void deleteRegistration(String registrationId) {
            registrations.removeIf(value -> value.id().equals(registrationId));
        }
    }

    private static final class InMemoryCertificates implements CertificateRepository {
        private final List<CertificateRecord> values;

        private InMemoryCertificates() {
            this(List.of());
        }

        private InMemoryCertificates(List<CertificateRecord> values) {
            this.values = List.copyOf(values);
        }

        @Override
        public List<CertificateRecord> findAll() {
            return values;
        }

        @Override
        public Optional<CertificateRecord> findByRegistrationId(String registrationId) {
            return values.stream().filter(value -> value.registrationId().equals(registrationId)).findFirst();
        }

        @Override
        public String nextCertificateNumber(int year) {
            return "CERT-" + year + "-001";
        }

        @Override
        public void save(CertificateRecord certificate) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CertificateTemplate findTemplate(String seminarId) {
            return new CertificateTemplate(seminarId, null, 50, 84, 16);
        }

        @Override
        public CertificateTemplate saveTemplate(
                String seminarId, boolean useSystemTemplate, Path imageSource,
                int textXPercent, int textYPercent, int fontSize) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Path getCertificatesDirectory() {
            return Path.of(".");
        }
    }
}
