package id.ac.unhasy.seminar.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record Seminar(
        String id,
        String title,
        String theme,
        String faculty,
        LocalDate date,
        String location,
        int registrantCount,
        SeminarStatus status,
        String posterResource,
        String description,
        String targetMode,
        List<String> targetFaculties,
        LocalTime startTime,
        LocalTime endTime,
        LocalDate registrationOpen,
        LocalDate registrationClose,
        int quota,
        String certificateMode,
        String certificateBackground) {

    public Seminar(String id, String title, String faculty, LocalDate date, String location,
                   int registrantCount, SeminarStatus status, String posterResource) {
        this(id, title, "", faculty, date, location, registrantCount, status, posterResource,
                "", "Semua Fakultas", List.of(), null, null, null, null, registrantCount,
                "standard", null);
    }

    public Seminar {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ID seminar wajib diisi.");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Nama seminar wajib diisi.");
        }
        if (faculty == null || faculty.isBlank()) {
            throw new IllegalArgumentException("Fakultas wajib diisi.");
        }
        if (date == null) {
            throw new IllegalArgumentException("Tanggal seminar wajib diisi.");
        }
        if (location == null || location.isBlank()) {
            throw new IllegalArgumentException("Lokasi seminar wajib diisi.");
        }
        if (registrantCount < 0) {
            throw new IllegalArgumentException("Jumlah pendaftar tidak boleh negatif.");
        }
        if (status == null) {
            throw new IllegalArgumentException("Status seminar wajib diisi.");
        }
    }
}
