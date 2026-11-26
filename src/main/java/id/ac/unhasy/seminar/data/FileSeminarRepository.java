package id.ac.unhasy.seminar.data;

import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.model.SeminarStatus;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FileSeminarRepository implements SeminarRepository {
    private final Path dataDirectory;
    private final Path dataFile;
    private final List<Seminar> seminars = new ArrayList<>();

    public FileSeminarRepository() {
        String appData = System.getenv("APPDATA");
        Path base = appData == null || appData.isBlank()
                ? Path.of(System.getProperty("user.home"), ".sistem-seminar")
                : Path.of(appData, "SistemPengelolaanSeminar");
        dataDirectory = base.resolve("files");
        dataFile = base.resolve("seminars.txt");
        try {
            Files.createDirectories(dataDirectory);
            load();
            seedInitialSeminars();
        } catch (IOException exception) {
            throw new IllegalStateException("Gagal membuka penyimpanan seminar.", exception);
        }
    }

    @Override
    public synchronized List<Seminar> findAll() {
        return List.copyOf(seminars);
    }

    @Override
    public synchronized void save(Seminar seminar) {
        if (seminars.stream().anyMatch(item -> item.id().equals(seminar.id()))) {
            throw new IllegalArgumentException("ID seminar sudah digunakan.");
        }
        seminars.add(seminar);
        persist();
    }

    @Override
    public synchronized void update(Seminar seminar) {
        for (int i = 0; i < seminars.size(); i++) {
            if (seminars.get(i).id().equals(seminar.id())) {
                seminars.set(i, seminar);
                persist();
                return;
            }
        }
        throw new IllegalArgumentException("Seminar tidak ditemukan: " + seminar.id());
    }

    @Override
    public synchronized void deleteById(String seminarId) {
        boolean removed = seminars.removeIf(seminar -> seminar.id().equals(seminarId));
        if (!removed) {
            throw new IllegalArgumentException("Seminar tidak ditemukan: " + seminarId);
        }
        persist();
    }

    @Override
    public String copyAsset(Path source) {
        if (source == null) {
            return null;
        }
        try {
            String extension = getExtension(source);
            Path target = dataDirectory.resolve("asset_" + System.currentTimeMillis()
                    + "_" + (int) (Math.random() * 100000) + extension);
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            return target.toAbsolutePath().toString();
        } catch (IOException exception) {
            throw new IllegalStateException("Gagal menyimpan file gambar.", exception);
        }
    }

    private String getExtension(Path source) {
        String name = source.getFileName().toString().toLowerCase();
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot) : "";
    }

    private void load() throws IOException {
        seminars.clear();
        if (!Files.exists(dataFile)) {
            return;
        }
        for (String line : Files.readAllLines(dataFile, StandardCharsets.UTF_8)) {
            if (line.isBlank()) {
                continue;
            }
            String[] values = line.split("\t", -1);
            if (values.length < 19) {
                continue;
            }
            try {
                seminars.add(new Seminar(
                        unescape(values[0]), unescape(values[1]), unescape(values[2]),
                        unescape(values[3]), parseDate(values[4]), unescape(values[5]),
                        parseInt(values[6]), SeminarStatus.valueOf(values[7]),
                        emptyToNull(unescape(values[8])), unescape(values[9]),
                        unescape(values[10]),
                        values[11].isBlank() ? List.of() : Arrays.asList(values[11].split("\\|")),
                        parseTime(values[12]), parseTime(values[13]),
                        parseDate(values[14]), parseDate(values[15]), parseInt(values[16]),
                        unescape(values[17]), emptyToNull(unescape(values[18]))));
            } catch (RuntimeException ignored) {
                // Ignore a malformed record so the application can continue.
            }
        }
    }

    private void seedInitialSeminars() throws IOException {
        Path seedMarker = dataDirectory.resolve("dummy-seminars.seeded");
        if (Files.exists(seedMarker)) {
            return;
        }

        LocalDate today = LocalDate.now();
        List<Seminar> initialSeminars = List.of(
                new Seminar("DUMMY-SEM-001",
                        "Seminar Teknologi Artificial Intelligence dalam Dunia Pendidikan",
                        "Pemanfaatan AI yang Etis dan Efektif untuk Pembelajaran",
                        "Fakultas Ilmu Pendidikan", today.plusDays(32), "Aula Utama Unhasy", 0,
                        SeminarStatus.PUBLISHED, copyBundledAsset("/seminar-posters/ai-education.png"),
                        "Membahas penerapan kecerdasan buatan untuk mendukung pembelajaran, "
                                + "termasuk peluang, batasan, dan etika penggunaannya di lingkungan kampus.",
                        "Semua Fakultas", List.of(), LocalTime.of(9, 0), LocalTime.of(12, 0),
                        today.minusDays(7), today.plusDays(30), 150, "standard", null),
                new Seminar("DUMMY-SEM-002",
                        "Seminar Nasional Transformasi Digital di Era Modern",
                        "Inovasi dan Adaptasi Digital untuk Organisasi Masa Kini",
                        "Fakultas Teknologi Informasi", today.plusDays(8), "Auditorium Al Hikam", 0,
                        SeminarStatus.PUBLISHED, copyBundledAsset("/seminar-posters/digital-transformation.png"),
                        "Forum nasional mengenai transformasi digital, pemanfaatan teknologi, "
                                + "dan kesiapan sumber daya manusia menghadapi perubahan.",
                        "Semua Fakultas", List.of(), LocalTime.of(8, 30), LocalTime.of(12, 0),
                        today.minusDays(5), today.plusDays(6), 200, "standard", null),
                new Seminar("DUMMY-SEM-003",
                        "Workshop UI/UX Design untuk Pemula",
                        "Dasar Riset Pengguna, Wireframe, dan Prototipe",
                        "Fakultas Teknologi Informasi", today.plusDays(14), "Laboratorium Komputer 1", 0,
                        SeminarStatus.PUBLISHED, copyBundledAsset("/seminar-posters/ui-ux-design.png"),
                        "Workshop praktik merancang antarmuka yang mudah digunakan, mulai dari "
                                + "memahami kebutuhan pengguna hingga membuat prototipe awal.",
                        "Semua Fakultas", List.of(), LocalTime.of(9, 0), LocalTime.of(15, 0),
                        today.minusDays(3), today.plusDays(12), 40, "standard", null),
                new Seminar("DUMMY-SEM-004",
                        "Seminar Kewirausahaan dan Pengembangan Bisnis Digital",
                        "Validasi Ide, Strategi Produk, dan Pemasaran Digital",
                        "Fakultas Ekonomi dan Bisnis", today.plusDays(23), "Ruang Seminar FEB", 0,
                        SeminarStatus.PUBLISHED, copyBundledAsset("/seminar-posters/digital-business.png"),
                        "Mengenalkan strategi membangun bisnis digital, menguji ide usaha, "
                                + "mengembangkan produk, dan menjangkau pelanggan secara daring.",
                        "Semua Fakultas", List.of(), LocalTime.of(10, 0), LocalTime.of(13, 0),
                        today.minusDays(2), today.plusDays(21), 120, "standard", null),
                new Seminar("DUMMY-SEM-005",
                        "Workshop Keamanan Siber dan Perlindungan Data",
                        "Praktik Dasar Keamanan Akun dan Privasi Digital",
                        "Fakultas Teknik", today.minusDays(30), "Laboratorium Jaringan", 0,
                        SeminarStatus.COMPLETED, copyBundledAsset("/seminar-posters/cyber-security.png"),
                        "Pengenalan ancaman siber umum dan langkah perlindungan data pribadi "
                                + "serta akun digital dalam aktivitas akademik.",
                        "Semua Fakultas", List.of(), LocalTime.of(9, 0), LocalTime.of(12, 0),
                        today.minusDays(60), today.minusDays(32), 60, "standard", null),
                new Seminar("DUMMY-SEM-006",
                        "Seminar Pengembangan Karier di Bidang Teknologi Informasi",
                        "Kompetensi, Portofolio, dan Persiapan Memasuki Industri TI",
                        "Fakultas Teknologi Informasi", today.minusDays(15), "Aula Fakultas Teknik", 0,
                        SeminarStatus.COMPLETED, copyBundledAsset("/seminar-posters/it-career.png"),
                        "Berbagi wawasan mengenai jalur karier teknologi informasi, "
                                + "kompetensi yang dibutuhkan, dan cara menyiapkan portofolio.",
                        "Semua Fakultas", List.of(), LocalTime.of(13, 0), LocalTime.of(16, 0),
                        today.minusDays(45), today.minusDays(17), 100, "standard", null),
                new Seminar("DUMMY-SEM-007",
                        "Seminar Literasi Digital bagi Mahasiswa",
                        "Berpikir Kritis, Aman, dan Bertanggung Jawab di Ruang Digital",
                        "Fakultas Agama Islam", today.plusDays(50), "Gedung Kuliah Bersama", 0,
                        SeminarStatus.DRAFT, copyBundledAsset("/seminar-posters/digital-literacy.png"),
                        "Mendorong mahasiswa memahami etika bermedia, memeriksa informasi, "
                                + "dan menjaga keamanan diri saat menggunakan layanan digital.",
                        "Semua Fakultas", List.of(), LocalTime.of(9, 0), LocalTime.of(11, 30),
                        today.plusDays(7), today.plusDays(48), 180, "standard", null));

        boolean addedSeminar = false;
        for (Seminar seminar : initialSeminars) {
            boolean alreadyExists = seminars.stream().anyMatch(existing -> existing.id().equals(seminar.id()));
            if (!alreadyExists) {
                seminars.add(seminar);
                addedSeminar = true;
            }
        }
        if (addedSeminar) {
            persist();
        }
        Files.write(seedMarker, List.of("v1"), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
    }

    private String copyBundledAsset(String resourcePath) throws IOException {
        String fileName = resourcePath.substring(resourcePath.lastIndexOf('/') + 1);
        Path target = dataDirectory.resolve(fileName);
        try (InputStream source = FileSeminarRepository.class.getResourceAsStream(resourcePath)) {
            if (source == null) {
                throw new IOException("Poster seminar bawaan tidak ditemukan: " + resourcePath);
            }
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
        return target.toAbsolutePath().toString();
    }

    private void persist() {
        List<String> lines = new ArrayList<>();
        for (Seminar seminar : seminars) {
            lines.add(String.join("\t",
                    escape(seminar.id()),
                    escape(seminar.title()),
                    escape(seminar.theme()),
                    escape(seminar.faculty()),
                    seminar.date() == null ? "" : seminar.date().toString(),
                    escape(seminar.location()),
                    Integer.toString(seminar.registrantCount()),
                    seminar.status().name(),
                    escape(seminar.posterResource()),
                    escape(seminar.description()),
                    escape(seminar.targetMode()),
                    String.join("|", seminar.targetFaculties()),
                    seminar.startTime() == null ? "" : seminar.startTime().toString(),
                    seminar.endTime() == null ? "" : seminar.endTime().toString(),
                    seminar.registrationOpen() == null ? "" : seminar.registrationOpen().toString(),
                    seminar.registrationClose() == null ? "" : seminar.registrationClose().toString(),
                    Integer.toString(seminar.quota()),
                    escape(seminar.certificateMode()),
                    escape(seminar.certificateBackground())));
        }
        try {
            Files.createDirectories(dataFile.getParent());
            Files.write(dataFile, lines, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
        } catch (IOException exception) {
            throw new IllegalStateException("Gagal menyimpan data seminar.", exception);
        }
    }

    private String escape(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\t", " ");
    }

    private String unescape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\\\", "\\");
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private LocalDate parseDate(String value) {
        return value == null || value.isBlank() ? null : LocalDate.parse(value);
    }

    private LocalTime parseTime(String value) {
        return value == null || value.isBlank() ? null : LocalTime.parse(value);
    }

    private int parseInt(String value) {
        return value == null || value.isBlank() ? 0 : Integer.parseInt(value);
    }
}
