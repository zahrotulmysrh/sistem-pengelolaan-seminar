package id.ac.unhasy.seminar.data;

import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.model.SeminarStatus;

import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;

public class InMemorySeminarRepository implements SeminarRepository {
    private final List<Seminar> seminars = new ArrayList<>(List.of(
            new Seminar("SEM-001", "Seminar Teknologi Informasi", "Fakultas Teknik",
                    LocalDate.of(2026, 12, 20), "Aula Unhasy", 42, SeminarStatus.UPCOMING, null),
            new Seminar("SEM-002", "Seminar Kewirausahaan", "Fakultas Ekonomi",
                    LocalDate.of(2026, 12, 15), "Ruang 2.1", 28, SeminarStatus.ACTIVE, null),
            new Seminar("SEM-003", "Seminar Literasi Digital", "Fakultas Ilmu Pendidikan",
                    LocalDate.of(2026, 11, 10), "Aula Utama", 35, SeminarStatus.COMPLETED, null),
            new Seminar("SEM-004", "Seminar Etika Profesi", "Fakultas Agama Islam",
                    LocalDate.of(2026, 11, 25), "Auditorium Unhasy", 18, SeminarStatus.ACTIVE, null)));

    @Override
    public List<Seminar> findAll() {
        return List.copyOf(seminars);
    }

    @Override
    public void save(Seminar seminar) {
        boolean duplicate = seminars.stream().anyMatch(item -> item.id().equals(seminar.id()));
        if (duplicate) {
            throw new IllegalArgumentException("ID seminar sudah digunakan.");
        }
        seminars.add(seminar);
    }

    @Override
    public void update(Seminar seminar) {
        for (int i = 0; i < seminars.size(); i++) {
            if (seminars.get(i).id().equals(seminar.id())) {
                seminars.set(i, seminar);
                return;
            }
        }
        throw new IllegalArgumentException("Seminar tidak ditemukan: " + seminar.id());
    }

    @Override
    public void deleteById(String seminarId) {
        boolean removed = seminars.removeIf(seminar -> seminar.id().equals(seminarId));
        if (!removed) {
            throw new IllegalArgumentException("Seminar tidak ditemukan: " + seminarId);
        }
    }
}
