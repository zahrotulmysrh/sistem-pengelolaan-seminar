package id.ac.unhasy.seminar.model;

public enum SeminarStatus {
    DRAFT("Draft"),
    PUBLISHED("Dipublikasikan"),
    ACTIVE("Aktif"),
    UPCOMING("Akan Datang"),
    COMPLETED("Selesai");

    private final String label;

    SeminarStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
