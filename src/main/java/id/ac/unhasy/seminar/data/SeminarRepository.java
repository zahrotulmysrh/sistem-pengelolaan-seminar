package id.ac.unhasy.seminar.data;

import id.ac.unhasy.seminar.model.Seminar;

import java.util.List;
import java.nio.file.Path;

public interface SeminarRepository {
    List<Seminar> findAll();

    void save(Seminar seminar);

    void update(Seminar seminar);

    void deleteById(String seminarId);

    default String copyAsset(Path source) {
        return null;
    }
}
