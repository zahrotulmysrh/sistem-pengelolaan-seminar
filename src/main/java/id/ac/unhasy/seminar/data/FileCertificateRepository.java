package id.ac.unhasy.seminar.data;

import id.ac.unhasy.seminar.model.CertificateRecord;
import id.ac.unhasy.seminar.model.CertificateTemplate;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class FileCertificateRepository implements CertificateRepository {
    private final Path dataDirectory;
    private final Path certificatesDirectory;
    private final Path templatesDirectory;
    private final Path certificatesFile;
    private final Path templatesFile;
    private final List<CertificateRecord> certificates = new ArrayList<>();
    private final Map<String, CertificateTemplate> templates = new HashMap<>();

    public FileCertificateRepository() {
        this(defaultStorageRoot());
    }

    public FileCertificateRepository(Path storageRoot) {
        if (storageRoot == null) {
            throw new IllegalArgumentException("Lokasi penyimpanan sertifikat wajib diisi.");
        }
        dataDirectory = storageRoot.resolve("files");
        certificatesDirectory = dataDirectory.resolve("certificates");
        templatesDirectory = dataDirectory.resolve("certificate-templates");
        certificatesFile = dataDirectory.resolve("certificates.txt");
        templatesFile = dataDirectory.resolve("certificate-templates.txt");
        try {
            Files.createDirectories(certificatesDirectory);
            Files.createDirectories(templatesDirectory);
            loadCertificates();
            loadTemplates();
        } catch (IOException exception) {
            throw new IllegalStateException("Gagal membuka penyimpanan sertifikat.", exception);
        }
    }

    private static Path defaultStorageRoot() {
        String appData = System.getenv("APPDATA");
        return appData == null || appData.isBlank()
                ? Path.of(System.getProperty("user.home"), ".sistem-seminar")
                : Path.of(appData, "SistemPengelolaanSeminar");
    }

    @Override
    public synchronized List<CertificateRecord> findAll() {
        return certificates.stream()
                .sorted(Comparator.comparing(CertificateRecord::issuedAt).reversed())
                .toList();
    }

    @Override
    public synchronized Optional<CertificateRecord> findByRegistrationId(String registrationId) {
        return certificates.stream()
                .filter(certificate -> certificate.registrationId().equals(registrationId))
                .findFirst();
    }

    @Override
    public synchronized String nextCertificateNumber(int year) {
        String prefix = "CERT-UNHASY-" + year + "-";
        int nextSequence = certificates.stream()
                .filter(certificate -> certificate.certificateNumber().startsWith(prefix))
                .mapToInt(certificate -> parseSequence(certificate.certificateNumber(), prefix))
                .max()
                .orElse(0) + 1;
        return prefix + String.format("%03d", nextSequence);
    }

    @Override
    public synchronized void save(CertificateRecord certificate) {
        if (findByRegistrationId(certificate.registrationId()).isPresent()) {
            throw new IllegalStateException("Sertifikat untuk pendaftaran ini sudah diterbitkan.");
        }
        if (certificates.stream().anyMatch(existing ->
                existing.certificateNumber().equals(certificate.certificateNumber()))) {
            throw new IllegalArgumentException("Nomor sertifikat sudah digunakan.");
        }
        if (!Files.isRegularFile(Path.of(certificate.pdfPath()))) {
            throw new IllegalArgumentException("File PDF sertifikat tidak ditemukan.");
        }
        certificates.add(certificate);
        try {
            persistCertificates();
        } catch (IllegalStateException exception) {
            certificates.remove(certificate);
            throw exception;
        }
    }

    @Override
    public synchronized CertificateTemplate findTemplate(String seminarId) {
        return templates.getOrDefault(seminarId, defaultTemplate(seminarId));
    }

    @Override
    public synchronized CertificateTemplate saveTemplate(
            String seminarId, boolean useSystemTemplate, Path imageSource,
            int textXPercent, int textYPercent, int fontSize) {
        CertificateTemplate previous = templates.get(seminarId);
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
                if (imageSource.toAbsolutePath().normalize().startsWith(templatesDirectory.toAbsolutePath().normalize())) {
                    imagePath = imageSource.toAbsolutePath().normalize().toString();
                } else {
                    copiedImage = templatesDirectory.resolve(
                            "template_" + UUID.randomUUID() + extension);
                    Files.copy(imageSource, copiedImage);
                    imagePath = copiedImage.toAbsolutePath().toString();
                }
            } catch (IOException exception) {
                throw new IllegalStateException("Gagal menyimpan desain sertifikat.", exception);
            }
        }

        CertificateTemplate template = new CertificateTemplate(
                seminarId, imagePath, textXPercent, textYPercent, fontSize);
        templates.put(seminarId, template);
        try {
            persistTemplates();
        } catch (IllegalStateException exception) {
            if (previous == null) {
                templates.remove(seminarId);
            } else {
                templates.put(seminarId, previous);
            }
            deleteForRollback(copiedImage, exception);
            throw exception;
        }
        if (previous != null && previous.imagePath() != null
                && !previous.imagePath().equals(imagePath)) {
            Path previousImage = Path.of(previous.imagePath());
            if (isManagedTemplatePath(previousImage)) {
                try {
                    Files.deleteIfExists(previousImage);
                } catch (IOException exception) {
                    throw new IllegalStateException(
                            "Template tersimpan, tetapi file desain lama belum dapat dihapus.", exception);
                }
            }
        }
        return template;
    }

    @Override
    public Path getCertificatesDirectory() {
        return certificatesDirectory;
    }

    private CertificateTemplate defaultTemplate(String seminarId) {
        return new CertificateTemplate(seminarId, null, 50, 84, 16);
    }

    private void loadCertificates() throws IOException {
        if (!Files.exists(certificatesFile)) {
            return;
        }
        int lineNumber = 0;
        for (String line : Files.readAllLines(certificatesFile, StandardCharsets.UTF_8)) {
            lineNumber++;
            String[] values = line.split("\t", -1);
            if (values.length < 6) {
                throw new IOException("Data sertifikat tidak valid pada baris " + lineNumber + ".");
            }
            try {
                certificates.add(new CertificateRecord(
                        unescape(values[0]), unescape(values[1]), unescape(values[2]),
                        unescape(values[3]), java.time.LocalDateTime.parse(values[4]),
                        unescape(values[5])));
            } catch (RuntimeException exception) {
                throw new IOException("Data sertifikat tidak valid pada baris " + lineNumber + ".", exception);
            }
        }
    }

    private void loadTemplates() throws IOException {
        if (!Files.exists(templatesFile)) {
            return;
        }
        int lineNumber = 0;
        for (String line : Files.readAllLines(templatesFile, StandardCharsets.UTF_8)) {
            lineNumber++;
            String[] values = line.split("\t", -1);
            if (values.length < 5) {
                throw new IOException("Pengaturan template tidak valid pada baris " + lineNumber + ".");
            }
            try {
                CertificateTemplate template = new CertificateTemplate(
                        unescape(values[0]), emptyToNull(unescape(values[1])),
                        Integer.parseInt(values[2]), Integer.parseInt(values[3]),
                        Integer.parseInt(values[4]));
                templates.put(template.seminarId(), template);
            } catch (RuntimeException exception) {
                throw new IOException("Pengaturan template tidak valid pada baris " + lineNumber + ".", exception);
            }
        }
    }

    private void persistCertificates() {
        List<String> lines = certificates.stream()
                .map(certificate -> String.join("\t",
                        escape(certificate.certificateNumber()),
                        escape(certificate.registrationId()),
                        escape(certificate.participantId()),
                        escape(certificate.seminarId()),
                        certificate.issuedAt().toString(),
                        escape(certificate.pdfPath())))
                .toList();
        writeAtomically(certificatesFile, lines, "Gagal menyimpan data sertifikat.");
    }

    private void persistTemplates() {
        List<String> lines = templates.values().stream()
                .sorted(Comparator.comparing(CertificateTemplate::seminarId))
                .map(template -> String.join("\t",
                        escape(template.seminarId()),
                        escape(template.imagePath() == null ? "" : template.imagePath()),
                        Integer.toString(template.textXPercent()),
                        Integer.toString(template.textYPercent()),
                        Integer.toString(template.fontSize())))
                .toList();
        writeAtomically(templatesFile, lines, "Gagal menyimpan pengaturan template sertifikat.");
    }

    private void writeAtomically(Path file, List<String> lines, String errorMessage) {
        Path temporaryFile = null;
        try {
            temporaryFile = Files.createTempFile(dataDirectory, file.getFileName().toString(), ".tmp");
            Files.write(temporaryFile, lines, StandardCharsets.UTF_8,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            try {
                Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            deleteForRollback(temporaryFile, exception);
            throw new IllegalStateException(errorMessage, exception);
        }
    }

    private int parseSequence(String number, String prefix) {
        try {
            return Integer.parseInt(number.substring(prefix.length()));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private String extensionOf(Path path) {
        String filename = path.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot);
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("\t", " ").replace("\r", " ").replace("\n", " ");
    }

    private String unescape(String value) {
        return value.replace("\\\\", "\\");
    }

    private String emptyToNull(String value) {
        return value.isBlank() ? null : value;
    }

    private boolean isManagedTemplatePath(Path path) {
        return path != null && path.toAbsolutePath().normalize()
                .startsWith(templatesDirectory.toAbsolutePath().normalize());
    }

    private void deleteForRollback(Path path, Exception originalException) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException cleanupException) {
            originalException.addSuppressed(cleanupException);
        }
    }
}
