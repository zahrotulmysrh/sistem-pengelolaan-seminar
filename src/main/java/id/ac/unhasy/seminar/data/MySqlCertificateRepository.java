package id.ac.unhasy.seminar.data;

import id.ac.unhasy.seminar.model.CertificateRecord;
import id.ac.unhasy.seminar.model.CertificateTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Data sertifikat dan pengaturan template disimpan di MySQL.
 * File PDF dan gambar desain tetap disimpan sebagai file di komputer;
 * database hanya menyimpan lokasi (path) file tersebut.
 */
public class MySqlCertificateRepository implements CertificateRepository {
    // Dipakai untuk menentukan folder penyimpanan dan impor data awal (sementara).
    private final FileCertificateRepository fileRepository = new FileCertificateRepository();
    private final Path certificatesDirectory;
    private final Path templatesDirectory;

    public MySqlCertificateRepository() {
        certificatesDirectory = fileRepository.getCertificatesDirectory();
        templatesDirectory = certificatesDirectory.resolveSibling("certificate-templates");
        try {
            Files.createDirectories(certificatesDirectory);
            Files.createDirectories(templatesDirectory);
        } catch (IOException e) {
            throw new IllegalStateException("Gagal membuka folder penyimpanan sertifikat.", e);
        }
        importFromFilesIfEmpty();
    }

    // ---------- Sertifikat ----------

    @Override
    public List<CertificateRecord> findAll() {
        List<CertificateRecord> result = new ArrayList<>();
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT * FROM certificate ORDER BY issued_at DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapCertificate(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal membaca data sertifikat dari database.", e);
        }
        return result;
    }

    @Override
    public Optional<CertificateRecord> findByRegistrationId(String registrationId) {
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT * FROM certificate WHERE registration_id=?")) {
            ps.setString(1, registrationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapCertificate(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal membaca data sertifikat dari database.", e);
        }
    }

    @Override
    public String nextCertificateNumber(int year) {
        String prefix = "CERT-UNHASY-" + year + "-";
        int maxSequence = 0;
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT certificate_number FROM certificate WHERE certificate_number LIKE ?")) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    maxSequence = Math.max(maxSequence, parseSequence(rs.getString(1), prefix));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal membuat nomor sertifikat.", e);
        }
        return prefix + String.format("%03d", maxSequence + 1);
    }

    @Override
    public void save(CertificateRecord certificate) {
        if (findByRegistrationId(certificate.registrationId()).isPresent()) {
            throw new IllegalStateException("Sertifikat untuk pendaftaran ini sudah diterbitkan.");
        }
        try (Connection c = KoneksiDB.getConnection()) {
            if (exists(c, "SELECT 1 FROM certificate WHERE certificate_number=?",
                    certificate.certificateNumber())) {
                throw new IllegalArgumentException("Nomor sertifikat sudah digunakan.");
            }
            if (!Files.isRegularFile(Path.of(certificate.pdfPath()))) {
                throw new IllegalArgumentException("File PDF sertifikat tidak ditemukan.");
            }
            insertCertificate(c, "INSERT", certificate);
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menyimpan data sertifikat.", e);
        }
    }

    // ---------- Template ----------

    @Override
    public CertificateTemplate findTemplate(String seminarId) {
        CertificateTemplate stored = findStoredTemplate(seminarId);
        return stored != null ? stored : defaultTemplate(seminarId);
    }

    @Override
    public CertificateTemplate saveTemplate(
            String seminarId, boolean useSystemTemplate, Path imageSource,
            int textXPercent, int textYPercent, int fontSize) {
        CertificateTemplate previous = findStoredTemplate(seminarId);
        Path copiedImage = null;
        String imagePath = null;
        if (!useSystemTemplate) {
            if (imageSource == null || !Files.isRegularFile(imageSource)) {
                throw new IllegalArgumentException("Pilih file desain sertifikat PNG atau JPG/JPEG.");
            }
            String extension = extensionOf(imageSource);
            if (!List.of(".png", ".jpg", ".jpeg").contains(extension)) {
                throw new IllegalArgumentException("Format desain harus PNG, JPG, atau JPEG.");
            }
            try {
                if (imageSource.toAbsolutePath().normalize()
                        .startsWith(templatesDirectory.toAbsolutePath().normalize())) {
                    imagePath = imageSource.toAbsolutePath().normalize().toString();
                } else {
                    copiedImage = templatesDirectory.resolve("template_" + UUID.randomUUID() + extension);
                    Files.copy(imageSource, copiedImage);
                    imagePath = copiedImage.toAbsolutePath().toString();
                }
            } catch (IOException e) {
                throw new IllegalStateException("Gagal menyimpan desain sertifikat.", e);
            }
        }

        CertificateTemplate template = new CertificateTemplate(
                seminarId, imagePath, textXPercent, textYPercent, fontSize);
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO certificate_template "
                             + "(seminar_id, image_path, text_x_percent, text_y_percent, font_size) "
                             + "VALUES (?,?,?,?,?) "
                             + "ON DUPLICATE KEY UPDATE image_path=VALUES(image_path), "
                             + "text_x_percent=VALUES(text_x_percent), "
                             + "text_y_percent=VALUES(text_y_percent), font_size=VALUES(font_size)")) {
            ps.setString(1, template.seminarId());
            ps.setString(2, template.imagePath());
            ps.setInt(3, template.textXPercent());
            ps.setInt(4, template.textYPercent());
            ps.setInt(5, template.fontSize());
            ps.executeUpdate();
        } catch (SQLException e) {
            deleteQuietly(copiedImage);
            throw new IllegalStateException("Gagal menyimpan pengaturan template sertifikat.", e);
        }

        if (previous != null && previous.imagePath() != null
                && !previous.imagePath().equals(imagePath)) {
            Path previousImage = Path.of(previous.imagePath());
            if (previousImage.toAbsolutePath().normalize()
                    .startsWith(templatesDirectory.toAbsolutePath().normalize())) {
                try {
                    Files.deleteIfExists(previousImage);
                } catch (IOException e) {
                    throw new IllegalStateException(
                            "Template tersimpan, tetapi file desain lama belum dapat dihapus.", e);
                }
            }
        }
        return template;
    }

    @Override
    public Path getCertificatesDirectory() {
        return certificatesDirectory;
    }

    // ---------- Fungsi bantu ----------

    private CertificateTemplate findStoredTemplate(String seminarId) {
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT * FROM certificate_template WHERE seminar_id=?")) {
            ps.setString(1, seminarId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String image = rs.getString("image_path");
                return new CertificateTemplate(
                        rs.getString("seminar_id"),
                        image == null || image.isBlank() ? null : image,
                        rs.getInt("text_x_percent"),
                        rs.getInt("text_y_percent"),
                        rs.getInt("font_size"));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal membaca template sertifikat dari database.", e);
        }
    }

    private CertificateTemplate defaultTemplate(String seminarId) {
        return new CertificateTemplate(seminarId, null, 50, 84, 16);
    }

    private CertificateRecord mapCertificate(ResultSet rs) throws SQLException {
        return new CertificateRecord(
                rs.getString("certificate_number"),
                rs.getString("registration_id"),
                rs.getString("participant_id"),
                rs.getString("seminar_id"),
                rs.getObject("issued_at", LocalDateTime.class),
                rs.getString("pdf_path"));
    }

    // verb: "INSERT" untuk biasa, "INSERT IGNORE" untuk impor awal.
    private void insertCertificate(Connection c, String verb, CertificateRecord r) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(verb + " INTO certificate "
                + "(certificate_number, registration_id, participant_id, seminar_id, issued_at, pdf_path) "
                + "VALUES (?,?,?,?,?,?)")) {
            ps.setString(1, r.certificateNumber());
            ps.setString(2, r.registrationId());
            ps.setString(3, r.participantId());
            ps.setString(4, r.seminarId());
            ps.setObject(5, r.issuedAt());
            ps.setString(6, r.pdfPath());
            ps.executeUpdate();
        }
    }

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

    private int parseSequence(String number, String prefix) {
        try {
            return Integer.parseInt(number.substring(prefix.length()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String extensionOf(Path path) {
        String filename = path.getFileName().toString().toLowerCase(Locale.ROOT);
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot);
    }

    private void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // Tidak masalah kalau file sementara gagal dihapus.
        }
    }

    // Sekali jalan: kalau tabel sertifikat dan template masih kosong, salin data dari file lokal.
    private void importFromFilesIfEmpty() {
        try (Connection c = KoneksiDB.getConnection()) {
            if (exists(c, "SELECT 1 FROM certificate LIMIT 1")
                    || exists(c, "SELECT 1 FROM certificate_template LIMIT 1")) {
                return;
            }
            for (CertificateRecord certificate : fileRepository.findAll()) {
                insertCertificate(c, "INSERT IGNORE", certificate);
            }
            List<String> seminarIds = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement("SELECT id FROM seminar");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    seminarIds.add(rs.getString(1));
                }
            }
            for (String seminarId : seminarIds) {
                CertificateTemplate template = fileRepository.findTemplate(seminarId);
                boolean isDefault = template.imagePath() == null
                        && template.textXPercent() == 50
                        && template.textYPercent() == 84
                        && template.fontSize() == 16;
                if (isDefault) {
                    continue;
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT IGNORE INTO certificate_template "
                                + "(seminar_id, image_path, text_x_percent, text_y_percent, font_size) "
                                + "VALUES (?,?,?,?,?)")) {
                    ps.setString(1, template.seminarId());
                    ps.setString(2, template.imagePath());
                    ps.setInt(3, template.textXPercent());
                    ps.setInt(4, template.textYPercent());
                    ps.setInt(5, template.fontSize());
                    ps.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal mengimpor data sertifikat ke database.", e);
        }
    }
}