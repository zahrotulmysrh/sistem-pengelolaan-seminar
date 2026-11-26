package id.ac.unhasy.seminar.data;

import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.model.SeminarStatus;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MySqlSeminarRepository implements SeminarRepository {
    private static final String INSERT_SQL = "INSERT INTO seminar (id, title, theme, faculty, "
            + "seminar_date, location, registrant_count, status, poster_resource, description, "
            + "target_mode, target_faculties, start_time, end_time, registration_open, "
            + "registration_close, quota, certificate_mode, certificate_background) "
            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";

    private static final String UPDATE_SQL = "UPDATE seminar SET title=?, theme=?, faculty=?, "
            + "seminar_date=?, location=?, registrant_count=?, status=?, poster_resource=?, "
            + "description=?, target_mode=?, target_faculties=?, start_time=?, end_time=?, "
            + "registration_open=?, registration_close=?, quota=?, certificate_mode=?, "
            + "certificate_background=? WHERE id=?";

    // Dipakai untuk menyalin file gambar dan impor data awal (sementara).
    private final FileSeminarRepository fileRepository = new FileSeminarRepository();

    public MySqlSeminarRepository() {
        importFromFilesIfEmpty();
    }

    @Override
    public List<Seminar> findAll() {
        List<Seminar> result = new ArrayList<>();
        try (Connection c = KoneksiDB.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM seminar ORDER BY seminar_date")) {
            while (rs.next()) {
                result.add(map(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal membaca data seminar dari database.", e);
        }
        return result;
    }

    @Override
    public void save(Seminar s) {
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(INSERT_SQL)) {
            ps.setString(1, s.id());
            bind(ps, 2, s);
            ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException("ID seminar sudah digunakan.", e);
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menyimpan seminar.", e);
        }
    }

    @Override
    public void update(Seminar s) {
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(UPDATE_SQL)) {
            bind(ps, 1, s);
            ps.setString(19, s.id());
            if (ps.executeUpdate() == 0) {
                throw new IllegalArgumentException("Seminar tidak ditemukan: " + s.id());
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memperbarui seminar.", e);
        }
    }

    @Override
    public void deleteById(String seminarId) {
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM seminar WHERE id=?")) {
            ps.setString(1, seminarId);
            if (ps.executeUpdate() == 0) {
                throw new IllegalArgumentException("Seminar tidak ditemukan: " + seminarId);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menghapus seminar.", e);
        }
    }

    @Override
    public String copyAsset(Path source) {
        return fileRepository.copyAsset(source);
    }

    // Mengisi 18 kolom setelah id, mulai dari indeks "start".
    private void bind(PreparedStatement ps, int start, Seminar s) throws SQLException {
        int i = start;
        ps.setString(i++, s.title());
        ps.setString(i++, s.theme());
        ps.setString(i++, s.faculty());
        ps.setObject(i++, s.date());
        ps.setString(i++, s.location());
        ps.setInt(i++, s.registrantCount());
        ps.setString(i++, s.status().name());
        ps.setString(i++, s.posterResource());
        ps.setString(i++, s.description());
        ps.setString(i++, s.targetMode() == null ? "Semua Fakultas" : s.targetMode());
        ps.setString(i++, s.targetFaculties() == null ? "" : String.join("|", s.targetFaculties()));
        setTime(ps, i++, s.startTime());
        setTime(ps, i++, s.endTime());
        setDate(ps, i++, s.registrationOpen());
        setDate(ps, i++, s.registrationClose());
        ps.setInt(i++, s.quota());
        ps.setString(i++, s.certificateMode() == null ? "standard" : s.certificateMode());
        ps.setString(i, s.certificateBackground());
    }

    private void setDate(PreparedStatement ps, int index, LocalDate value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.DATE);
        } else {
            ps.setObject(index, value);
        }
    }

    private void setTime(PreparedStatement ps, int index, LocalTime value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.TIME);
        } else {
            ps.setObject(index, value);
        }
    }

    private Seminar map(ResultSet rs) throws SQLException {
        String faculties = rs.getString("target_faculties");
        return new Seminar(
                rs.getString("id"),
                rs.getString("title"),
                rs.getString("theme"),
                rs.getString("faculty"),
                rs.getObject("seminar_date", LocalDate.class),
                rs.getString("location"),
                rs.getInt("registrant_count"),
                SeminarStatus.valueOf(rs.getString("status")),
                rs.getString("poster_resource"),
                rs.getString("description"),
                rs.getString("target_mode"),
                faculties == null || faculties.isBlank() ? List.of() : Arrays.asList(faculties.split("\\|")),
                rs.getObject("start_time", LocalTime.class),
                rs.getObject("end_time", LocalTime.class),
                rs.getObject("registration_open", LocalDate.class),
                rs.getObject("registration_close", LocalDate.class),
                rs.getInt("quota"),
                rs.getString("certificate_mode"),
                rs.getString("certificate_background"));
    }

    // Sekali jalan: kalau tabel masih kosong, salin seminar yang sudah ada di file lokal.
    private void importFromFilesIfEmpty() {
        try (Connection c = KoneksiDB.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM seminar")) {
            rs.next();
            if (rs.getInt(1) > 0) {
                return;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memeriksa tabel seminar.", e);
        }
        for (Seminar seminar : fileRepository.findAll()) {
            save(seminar);
        }
    }
}