package id.ac.unhasy.seminar.data;

import id.ac.unhasy.seminar.model.AttendanceStatus;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.ParticipantRegistration;
import id.ac.unhasy.seminar.model.Seminar;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class FileParticipantRepository implements ParticipantRepository {
    private final Path dataDirectory;
    private final Path participantsFile;
    private final Path registrationsFile;
    private final SeminarRepository seminarRepository;
    private final List<Participant> participants = new ArrayList<>();
    private final List<ParticipantRegistration> registrations = new ArrayList<>();

    public FileParticipantRepository(SeminarRepository seminarRepository) {
        this.seminarRepository = seminarRepository;
        String appData = System.getenv("APPDATA");
        Path base = appData == null || appData.isBlank()
                ? Path.of(System.getProperty("user.home"), ".sistem-seminar")
                : Path.of(appData, "SistemPengelolaanSeminar");
        dataDirectory = base.resolve("files");
        participantsFile = dataDirectory.resolve("participants.txt");
        registrationsFile = dataDirectory.resolve("registrations.txt");
        try {
            Files.createDirectories(dataDirectory);
            load();
            seedDummyParticipants();
        } catch (IOException exception) {
            throw new IllegalStateException("Gagal membuka penyimpanan peserta.", exception);
        }
    }

    @Override
    public synchronized List<Participant> findAllParticipants() {
        return List.copyOf(participants);
    }

    @Override
    public synchronized List<ParticipantRegistration> findAllRegistrations() {
        return List.copyOf(registrations);
    }

    @Override
    public synchronized void createParticipant(Participant participant) {
        boolean duplicate = participants.stream().anyMatch(existing ->
                existing.id().equals(participant.id())
                        || existing.identityNumber().equalsIgnoreCase(participant.identityNumber()));
        if (duplicate) {
            throw new IllegalArgumentException("NIM atau identitas peserta sudah terdaftar.");
        }
        participants.add(participant);
        try {
            persistParticipants();
        } catch (IllegalStateException exception) {
            participants.remove(participant);
            throw exception;
        }
    }

    @Override
    public synchronized void deleteParticipant(String participantId) {
        if (registrations.stream().anyMatch(registration ->
                registration.participantId().equals(participantId))) {
            throw new IllegalStateException("Profil peserta yang sudah memiliki pendaftaran tidak dapat dihapus.");
        }
        for (int index = 0; index < participants.size(); index++) {
            Participant participant = participants.get(index);
            if (participant.id().equals(participantId)) {
                participants.remove(index);
                try {
                    persistParticipants();
                } catch (IllegalStateException exception) {
                    participants.add(index, participant);
                    throw exception;
                }
                return;
            }
        }
    }

    @Override
    public synchronized void updateParticipant(Participant participant) {
        for (int index = 0; index < participants.size(); index++) {
            Participant existing = participants.get(index);
            if (!existing.id().equals(participant.id())
                    && existing.identityNumber().equalsIgnoreCase(participant.identityNumber())) {
                throw new IllegalArgumentException("NIM atau identitas peserta sudah digunakan.");
            }
            if (existing.id().equals(participant.id())) {
                participants.set(index, participant);
                try {
                    persistParticipants();
                } catch (IllegalStateException exception) {
                    participants.set(index, existing);
                    throw exception;
                }
                return;
            }
        }
        throw new IllegalArgumentException("Profil peserta tidak ditemukan: " + participant.id());
    }

    @Override
    public synchronized ParticipantRegistration register(
            String seminarId, Participant participant, LocalDateTime registeredAt) {
        boolean seminarExists = seminarRepository.findAll().stream()
                .anyMatch(seminar -> seminar.id().equals(seminarId));
        if (!seminarExists) {
            throw new IllegalArgumentException("Seminar tidak ditemukan.");
        }

        Participant savedParticipant = participants.stream()
                .filter(item -> item.identityNumber().equalsIgnoreCase(participant.identityNumber().trim()))
                .findFirst()
                .orElse(null);
        boolean newParticipant = savedParticipant == null;
        if (newParticipant) {
            boolean duplicateId = participants.stream().anyMatch(item -> item.id().equals(participant.id()));
            if (duplicateId) {
                throw new IllegalArgumentException("ID peserta sudah digunakan.");
            }
            savedParticipant = participant;
        }

        Participant participantForRegistration = savedParticipant;
        boolean duplicateRegistration = registrations.stream().anyMatch(item ->
                item.seminarId().equals(seminarId)
                        && item.participantId().equals(participantForRegistration.id()));
        if (duplicateRegistration) {
            throw new IllegalArgumentException("Peserta dengan NIM/NIK tersebut sudah terdaftar pada seminar ini.");
        }

        if (registeredAt == null) {
            throw new IllegalArgumentException("Waktu pendaftaran wajib diisi.");
        }
        if (newParticipant) {
            participants.add(savedParticipant);
            try {
                persistParticipants();
            } catch (IllegalStateException exception) {
                participants.remove(savedParticipant);
                throw exception;
            }
        }
        ParticipantRegistration registration = new ParticipantRegistration(
                UUID.randomUUID().toString(), seminarId, savedParticipant.id(),
                registeredAt, AttendanceStatus.UNCONFIRMED);
        registrations.add(registration);
        try {
            persistRegistrations();
        } catch (IllegalStateException exception) {
            registrations.remove(registration);
            throw exception;
        }
        return registration;
    }

    @Override
    public synchronized ParticipantRegistration registerForParticipant(
            String seminarId, String participantId, LocalDateTime registeredAt) {
        boolean seminarExists = seminarRepository.findAll().stream()
                .anyMatch(seminar -> seminar.id().equals(seminarId));
        if (!seminarExists) {
            throw new IllegalArgumentException("Seminar tidak ditemukan.");
        }
        Participant participant = participants.stream()
                .filter(item -> item.id().equals(participantId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Profil peserta tidak ditemukan."));
        boolean duplicateRegistration = registrations.stream().anyMatch(item ->
                item.seminarId().equals(seminarId) && item.participantId().equals(participantId));
        if (duplicateRegistration) {
            throw new IllegalArgumentException("Anda sudah terdaftar pada seminar ini.");
        }
        if (registeredAt == null) {
            throw new IllegalArgumentException("Waktu pendaftaran wajib diisi.");
        }
        ParticipantRegistration registration = new ParticipantRegistration(
                UUID.randomUUID().toString(), seminarId, participant.id(),
                registeredAt, AttendanceStatus.UNCONFIRMED);
        registrations.add(registration);
        try {
            persistRegistrations();
        } catch (IllegalStateException exception) {
            registrations.remove(registration);
            throw exception;
        }
        return registration;
    }

    @Override
    public synchronized void updateRegistration(ParticipantRegistration registration) {
        for (int i = 0; i < registrations.size(); i++) {
            if (registrations.get(i).id().equals(registration.id())) {
                ParticipantRegistration previous = registrations.get(i);
                registrations.set(i, registration);
                try {
                    persistRegistrations();
                } catch (IllegalStateException exception) {
                    registrations.set(i, previous);
                    throw exception;
                }
                return;
            }
        }
        throw new IllegalArgumentException("Pendaftaran peserta tidak ditemukan: " + registration.id());
    }

    @Override
    public synchronized void deleteRegistration(String registrationId) {
        for (int i = 0; i < registrations.size(); i++) {
            if (registrations.get(i).id().equals(registrationId)) {
                ParticipantRegistration removed = registrations.remove(i);
                try {
                    persistRegistrations();
                } catch (IllegalStateException exception) {
                    registrations.add(i, removed);
                    throw exception;
                }
                return;
            }
        }
        throw new IllegalArgumentException("Pendaftaran peserta tidak ditemukan: " + registrationId);
    }

    private void load() throws IOException {
        participants.clear();
        registrations.clear();
        if (Files.exists(participantsFile)) {
            for (String line : Files.readAllLines(participantsFile, StandardCharsets.UTF_8)) {
                if (line.isBlank()) {
                    continue;
                }
                String[] values = line.split("\t", -1);
                if (values.length < 6) {
                    continue;
                }
                try {
                    participants.add(new Participant(
                            unescape(values[0]), unescape(values[1]), unescape(values[2]),
                            unescape(values[3]), unescape(values[4]), unescape(values[5])));
                } catch (RuntimeException ignored) {
                    // Ignore a malformed record so the application can continue.
                }
            }
        }
        if (Files.exists(registrationsFile)) {
            for (String line : Files.readAllLines(registrationsFile, StandardCharsets.UTF_8)) {
                if (line.isBlank()) {
                    continue;
                }
                String[] values = line.split("\t", -1);
                if (values.length < 5) {
                    continue;
                }
                try {
                    registrations.add(new ParticipantRegistration(
                            unescape(values[0]), unescape(values[1]), unescape(values[2]),
                            LocalDateTime.parse(values[3]), AttendanceStatus.valueOf(values[4])));
                } catch (RuntimeException ignored) {
                    // Ignore a malformed record so the application can continue.
                }
            }
        }
    }

    private void seedDummyParticipants() throws IOException {
        Path seedMarker = dataDirectory.resolve("dummy-participants.seeded");
        if (Files.exists(seedMarker)) {
            return;
        }
        List<Participant> dummyParticipants = List.of(
                participant("001", "Muhammad Rizky Pratama", "DEMO-NIM-260001",
                        "Fakultas Teknologi Informasi - UNHASY", "Informatika"),
                participant("002", "Siti Nurhaliza", "DEMO-NIM-260002",
                        "Fakultas Agama Islam - UNHASY", "Pendidikan Agama Islam"),
                participant("003", "Budi Santoso", "DEMO-NIM-260003",
                        "Fakultas Ekonomi dan Bisnis - UNHASY", "Manajemen"),
                participant("004", "Aisyah Rahmawati", "DEMO-NIM-260004",
                        "Fakultas Ilmu Pendidikan - UNHASY", "Pendidikan Bahasa Inggris"),
                participant("005", "Deni Wahyudi", "DEMO-NIM-260005",
                        "Universitas Negeri Surabaya (Eksternal)", "Sistem Informasi"),
                participant("006", "Nadia Putri Lestari", "DEMO-NIM-260006",
                        "Fakultas Teknik - UNHASY", "Teknik Elektro"),
                participant("007", "Ahmad Fauzan", "DEMO-NIM-260007",
                        "Fakultas Teknologi Informasi - UNHASY", "Sistem Informasi"),
                participant("008", "Intan Permatasari", "DEMO-NIM-260008",
                        "Fakultas Ekonomi dan Bisnis - UNHASY", "Akuntansi"),
                participant("009", "Fajar Maulana", "DEMO-NIM-260009",
                        "Fakultas Ilmu Pendidikan - UNHASY", "Pendidikan Matematika"),
                participant("010", "Putri Amelia", "DEMO-NIM-260010",
                        "Fakultas Agama Islam - UNHASY", "Ilmu Al-Qur'an dan Tafsir"),
                participant("011", "Rafi Kurniawan", "DEMO-NIM-260011",
                        "Fakultas Teknologi Informasi - UNHASY", "Informatika"),
                participant("012", "Dewi Anggraini", "DEMO-NIM-260012",
                        "Fakultas Teknik - UNHASY", "Teknik Industri"));
        boolean participantsChanged = false;
        for (Participant participant : dummyParticipants) {
            if (participants.stream().noneMatch(item -> item.id().equals(participant.id())
                    || item.identityNumber().equalsIgnoreCase(participant.identityNumber()))) {
                participants.add(participant);
                participantsChanged = true;
            }
        }
        if (participantsChanged) {
            persistParticipants();
        }

        Set<String> seminarIds = seminarRepository.findAll().stream()
                .map(Seminar::id)
                .collect(Collectors.toSet());
        LocalDateTime now = LocalDateTime.now();
        List<SeedRegistration> dummyRegistrations = List.of(
                new SeedRegistration("001", "DUMMY-SEM-001", "001", AttendanceStatus.UNCONFIRMED, now.minusDays(1).minusHours(1)),
                new SeedRegistration("002", "DUMMY-SEM-001", "002", AttendanceStatus.PRESENT, now.minusDays(2)),
                new SeedRegistration("003", "DUMMY-SEM-002", "003", AttendanceStatus.CANCELLED, now.minusDays(2).minusHours(4)),
                new SeedRegistration("004", "DUMMY-SEM-002", "004", AttendanceStatus.EXCUSED, now.minusDays(3)),
                new SeedRegistration("005", "DUMMY-SEM-002", "005", AttendanceStatus.ABSENT, now.minusDays(4)),
                new SeedRegistration("006", "DUMMY-SEM-003", "006", AttendanceStatus.PRESENT, now.minusDays(2).minusHours(2)),
                new SeedRegistration("007", "DUMMY-SEM-003", "007", AttendanceStatus.UNCONFIRMED, now.minusHours(5)),
                new SeedRegistration("008", "DUMMY-SEM-004", "008", AttendanceStatus.ABSENT, now.minusDays(5)),
                new SeedRegistration("009", "DUMMY-SEM-004", "009", AttendanceStatus.PRESENT, now.minusDays(6)),
                new SeedRegistration("010", "DUMMY-SEM-005", "010", AttendanceStatus.UNCONFIRMED, now.minusDays(1).minusHours(3)),
                new SeedRegistration("011", "DUMMY-SEM-005", "011", AttendanceStatus.CANCELLED, now.minusDays(6)),
                new SeedRegistration("012", "DUMMY-SEM-006", "012", AttendanceStatus.EXCUSED, now.minusDays(7)),
                new SeedRegistration("013", "DUMMY-SEM-007", "001", AttendanceStatus.PRESENT, now.minusDays(1).minusMinutes(30)));
        boolean registrationsChanged = false;
        for (SeedRegistration seed : dummyRegistrations) {
            String registrationId = "DUMMY-REG-" + seed.id();
            String participantId = "DUMMY-PART-" + seed.participantId();
            boolean participantExists = participants.stream().anyMatch(item -> item.id().equals(participantId));
            boolean registrationExists = registrations.stream().anyMatch(item ->
                    item.id().equals(registrationId)
                            || (item.seminarId().equals(seed.seminarId())
                            && item.participantId().equals(participantId)));
            if (seminarIds.contains(seed.seminarId()) && participantExists && !registrationExists) {
                registrations.add(new ParticipantRegistration(
                        registrationId, seed.seminarId(), participantId,
                        seed.registeredAt(), seed.attendanceStatus()));
                registrationsChanged = true;
            }
        }
        if (registrationsChanged) {
            persistRegistrations();
        }
        Files.write(seedMarker, List.of("v1"), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
    }

    private Participant participant(
            String suffix, String name, String identityNumber, String institution, String studyProgram) {
        return new Participant("DUMMY-PART-" + suffix, name, identityNumber, institution, studyProgram,
                "peserta" + suffix + "@example.invalid");
    }

    private void persistParticipants() {
        List<String> lines = participants.stream()
                .map(participant -> String.join("\t",
                        escape(participant.id()),
                        escape(participant.name()),
                        escape(participant.identityNumber()),
                        escape(participant.institution()),
                        escape(participant.studyProgram()),
                        escape(participant.email())))
                .toList();
        writeFile(participantsFile, lines, "Gagal menyimpan data peserta.");
    }

    private void persistRegistrations() {
        List<String> lines = registrations.stream()
                .map(registration -> String.join("\t",
                        escape(registration.id()),
                        escape(registration.seminarId()),
                        escape(registration.participantId()),
                        registration.registeredAt().toString(),
                        registration.attendanceStatus().name()))
                .toList();
        writeFile(registrationsFile, lines, "Gagal menyimpan pendaftaran peserta.");
    }

    private void writeFile(Path file, List<String> lines, String errorMessage) {
        try {
            Files.write(file, lines, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
        } catch (IOException exception) {
            throw new IllegalStateException(errorMessage, exception);
        }
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("\t", " ").replace("\r", " ").replace("\n", " ");
    }

    private String unescape(String value) {
        return value.replace("\\\\", "\\");
    }

    private record SeedRegistration(
            String id,
            String seminarId,
            String participantId,
            AttendanceStatus attendanceStatus,
            LocalDateTime registeredAt) {
    }
}
