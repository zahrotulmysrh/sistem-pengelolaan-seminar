package id.ac.unhasy.seminar.model;

import java.time.LocalDateTime;

public record CertificateRecord(
        String certificateNumber,
        String registrationId,
        String participantId,
        String seminarId,
        LocalDateTime issuedAt,
        String pdfPath) {

    public CertificateRecord {
        requireValue(certificateNumber, "Nomor sertifikat");
        requireValue(registrationId, "ID pendaftaran");
        requireValue(participantId, "ID peserta");
        requireValue(seminarId, "ID seminar");
        requireValue(pdfPath, "Lokasi PDF");
        if (issuedAt == null) {
            throw new IllegalArgumentException("Tanggal penerbitan wajib diisi.");
        }
    }

    private static void requireValue(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " wajib diisi.");
        }
    }
}
