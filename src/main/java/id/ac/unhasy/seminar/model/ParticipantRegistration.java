package id.ac.unhasy.seminar.model;

import java.time.LocalDateTime;

public record ParticipantRegistration(
        String id,
        String seminarId,
        String participantId,
        LocalDateTime registeredAt,
        AttendanceStatus attendanceStatus) {

    public ParticipantRegistration {
        requireValue(id, "ID pendaftaran");
        requireValue(seminarId, "ID seminar");
        requireValue(participantId, "ID peserta");
        if (registeredAt == null) {
            throw new IllegalArgumentException("Waktu pendaftaran wajib diisi.");
        }
        if (attendanceStatus == null) {
            throw new IllegalArgumentException("Status kehadiran wajib diisi.");
        }
    }

    public ParticipantRegistration withAttendanceStatus(AttendanceStatus status) {
        return new ParticipantRegistration(id, seminarId, participantId, registeredAt, status);
    }

    private static void requireValue(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " wajib diisi.");
        }
    }
}
