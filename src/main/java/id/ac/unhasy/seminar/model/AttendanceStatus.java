package id.ac.unhasy.seminar.model;

public enum AttendanceStatus {
    UNCONFIRMED("Belum Dikonfirmasi"),
    PRESENT("Hadir"),
    ABSENT("Tidak Hadir"),
    EXCUSED("Izin"),
    CANCELLED("Dibatalkan");

    private final String label;

    AttendanceStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
