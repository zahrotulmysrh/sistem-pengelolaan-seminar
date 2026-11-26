package id.ac.unhasy.seminar.data;

import id.ac.unhasy.seminar.model.AttendanceStatus;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.ParticipantRegistration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MySqlParticipantRepository implements ParticipantRepository {
    private final SeminarRepository seminarRepository;

    public MySqlParticipantRepository(SeminarRepository seminarRepository) {
        this.seminarRepository = seminarRepository;
        importFromFilesIfEmpty();
    }

    // ---------- Peserta ----------

    @Override
    public List<Participant> findAllParticipants() {
        List<Participant> result = new ArrayList<>();
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM participant");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapParticipant(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal membaca data peserta dari database.", e);
        }
        return result;
    }

    @Override
    public void createParticipant(Participant participant) {
        try (Connection c = KoneksiDB.getConnection()) {
            if (exists(c, "SELECT 1 FROM participant WHERE id=? OR identity_number=?",
                    participant.id(), participant.identityNumber())) {
                throw new IllegalArgumentException("NIM atau identitas peserta sudah terdaftar.");
            }
            insertParticipant(c, "INSERT", participant);
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menyimpan data peserta.", e);
        }
    }

    @Override
    public void deleteParticipant(String participantId) {
        try (Connection c = KoneksiDB.getConnection()) {
            if (exists(c, "SELECT 1 FROM registration WHERE participant_id=?", participantId)) {
                throw new IllegalStateException(
                        "Profil peserta yang sudah memiliki pendaftaran tidak dapat dihapus.");
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM participant WHERE id=?")) {
                ps.setString(1, participantId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menghapus data peserta.", e);
        }
    }

    @Override
    public void updateParticipant(Participant participant) {
        try (Connection c = KoneksiDB.getConnection()) {
            if (exists(c, "SELECT 1 FROM participant WHERE identity_number=? AND id<>?",
                    participant.identityNumber(), participant.id())) {
                throw new IllegalArgumentException("NIM atau identitas peserta sudah digunakan.");
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE participant SET name=?, "
                    + "identity_number=?, institution=?, study_program=?, email=? WHERE id=?")) {
                ps.setString(1, participant.name());
                ps.setString(2, participant.identityNumber());
                ps.setString(3, participant.institution());
                ps.setString(4, participant.studyProgram());
                ps.setString(5, participant.email());
                ps.setString(6, participant.id());
                if (ps.executeUpdate() == 0) {
                    throw new IllegalArgumentException(
                            "Profil peserta tidak ditemukan: " + participant.id());
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memperbarui data peserta.", e);
        }
    }

    // ---------- Pendaftaran ----------

    @Override
    public List<ParticipantRegistration> findAllRegistrations() {
        List<ParticipantRegistration> result = new ArrayList<>();
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM registration");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new ParticipantRegistration(
                        rs.getString("id"),
                        rs.getString("seminar_id"),
                        rs.getString("participant_id"),
                        rs.getObject("registered_at", LocalDateTime.class),
                        AttendanceStatus.valueOf(rs.getString("attendance_status"))));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal membaca data pendaftaran dari database.", e);
        }
        return result;
    }

    @Override
    public ParticipantRegistration register(
            String seminarId, Participant participant, LocalDateTime registeredAt) {
        try (Connection c = KoneksiDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                if (!exists(c, "SELECT 1 FROM seminar WHERE id=?", seminarId)) {
                    throw new IllegalArgumentException("Seminar tidak ditemukan.");
                }
                Participant saved = findByIdentity(c, participant.identityNumber().trim());
                boolean newParticipant = saved == null;
                if (newParticipant) {
                    if (exists(c, "SELECT 1 FROM participant WHERE id=?", participant.id())) {
                        throw new IllegalArgumentException("ID peserta sudah digunakan.");
                    }
                    saved = participant;
                } else if (exists(c, "SELECT 1 FROM registration WHERE seminar_id=? AND participant_id=?",
                        seminarId, saved.id())) {
                    throw new IllegalArgumentException(
                            "Peserta dengan NIM/NIK tersebut sudah terdaftar pada seminar ini.");
                }
                if (registeredAt == null) {
                    throw new IllegalArgumentException("Waktu pendaftaran wajib diisi.");
                }
                if (newParticipant) {
                    insertParticipant(c, "INSERT", saved);
                }
                ParticipantRegistration registration = new ParticipantRegistration(
                        UUID.randomUUID().toString(), seminarId, saved.id(),
                        registeredAt, AttendanceStatus.UNCONFIRMED);
                insertRegistration(c, "INSERT", registration);
                c.commit();
                return registration;
            } catch (RuntimeException | SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menyimpan pendaftaran peserta.", e);
        }
    }

    @Override
    public ParticipantRegistration registerForParticipant(
            String seminarId, String participantId, LocalDateTime registeredAt) {
        try (Connection c = KoneksiDB.getConnection()) {
            if (!exists(c, "SELECT 1 FROM seminar WHERE id=?", seminarId)) {
                throw new IllegalArgumentException("Seminar tidak ditemukan.");
            }
            if (!exists(c, "SELECT 1 FROM participant WHERE id=?", participantId)) {
                throw new IllegalArgumentException("Profil peserta tidak ditemukan.");
            }
            if (exists(c, "SELECT 1 FROM registration WHERE seminar_id=? AND participant_id=?",
                    seminarId, participantId)) {
                throw new IllegalArgumentException("Anda sudah terdaftar pada seminar ini.");
            }
            if (registeredAt == null) {
                throw new IllegalArgumentException("Waktu pendaftaran wajib diisi.");
            }
            ParticipantRegistration registration = new ParticipantRegistration(
                    UUID.randomUUID().toString(), seminarId, participantId,
                    registeredAt, AttendanceStatus.UNCONFIRMED);
            insertRegistration(c, "INSERT", registration);
            return registration;
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menyimpan pendaftaran peserta.", e);
        }
    }

    @Override
    public void updateRegistration(ParticipantRegistration registration) {
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE registration SET seminar_id=?, "
                     + "participant_id=?, registered_at=?, attendance_status=? WHERE id=?")) {
            ps.setString(1, registration.seminarId());
            ps.setString(2, registration.participantId());
            ps.setObject(3, registration.registeredAt());
            ps.setString(4, registration.attendanceStatus().name());
            ps.setString(5, registration.id());
            if (ps.executeUpdate() == 0) {
                throw new IllegalArgumentException(
                        "Pendaftaran peserta tidak ditemukan: " + registration.id());
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memperbarui pendaftaran peserta.", e);
        }
    }

    @Override
    public void deleteRegistration(String registrationId) {
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM registration WHERE id=?")) {
            ps.setString(1, registrationId);
            if (ps.executeUpdate() == 0) {
                throw new IllegalArgumentException(
                        "Pendaftaran peserta tidak ditemukan: " + registrationId);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menghapus pendaftaran peserta.", e);
        }
    }

    // ---------- Fungsi bantu ----------

    private boolean exists(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Participant findByIdentity(Connection c, String identityNumber) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM participant WHERE identity_number=? LIMIT 1")) {
            ps.setString(1, identityNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapParticipant(rs) : null;
            }
        }
    }

    private Participant mapParticipant(ResultSet rs) throws SQLException {
        return new Participant(
                rs.getString("id"),
                rs.getString("name"),
                rs.getString("identity_number"),
                rs.getString("institution"),
                rs.getString("study_program"),
                rs.getString("email"));
    }

    // verb: "INSERT" untuk biasa, "INSERT IGNORE" untuk impor awal.
    private void insertParticipant(Connection c, String verb, Participant p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(verb + " INTO participant "
                + "(id, name, identity_number, institution, study_program, email) "
                + "VALUES (?,?,?,?,?,?)")) {
            ps.setString(1, p.id());
            ps.setString(2, p.name());
            ps.setString(3, p.identityNumber());
            ps.setString(4, p.institution());
            ps.setString(5, p.studyProgram());
            ps.setString(6, p.email());
            ps.executeUpdate();
        }
    }

    private void insertRegistration(Connection c, String verb, ParticipantRegistration r)
            throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(verb + " INTO registration "
                + "(id, seminar_id, participant_id, registered_at, attendance_status) "
                + "VALUES (?,?,?,?,?)")) {
            ps.setString(1, r.id());
            ps.setString(2, r.seminarId());
            ps.setString(3, r.participantId());
            ps.setObject(4, r.registeredAt());
            ps.setString(5, r.attendanceStatus().name());
            ps.executeUpdate();
        }
    }

    // Sekali jalan: kalau tabel peserta masih kosong, salin data dari file lokal.
    private void importFromFilesIfEmpty() {
        try (Connection c = KoneksiDB.getConnection()) {
            if (exists(c, "SELECT 1 FROM participant LIMIT 1")) {
                return;
            }
            FileParticipantRepository fileRepository = new FileParticipantRepository(seminarRepository);
            for (Participant participant : fileRepository.findAllParticipants()) {
                insertParticipant(c, "INSERT IGNORE", participant);
            }
            for (ParticipantRegistration registration : fileRepository.findAllRegistrations()) {
                insertRegistration(c, "INSERT IGNORE", registration);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal mengimpor data peserta ke database.", e);
        }
    }
}