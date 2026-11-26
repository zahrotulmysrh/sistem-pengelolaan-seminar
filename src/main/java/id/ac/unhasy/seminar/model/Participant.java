package id.ac.unhasy.seminar.model;

public record Participant(
        String id,
        String name,
        String identityNumber,
        String institution,
        String studyProgram,
        String email) {

    public Participant {
        requireValue(id, "ID peserta");
        requireValue(name, "Nama peserta");
        requireValue(identityNumber, "NIM/NIK");
        requireValue(institution, "Fakultas atau instansi");
        requireValue(studyProgram, "Program studi");
        requireValue(email, "Email");
    }

    private static void requireValue(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " wajib diisi.");
        }
    }
}
