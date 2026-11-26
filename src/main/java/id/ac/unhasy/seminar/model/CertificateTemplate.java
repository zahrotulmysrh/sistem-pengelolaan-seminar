package id.ac.unhasy.seminar.model;

public record CertificateTemplate(
        String seminarId,
        String imagePath,
        int textXPercent,
        int textYPercent,
        int fontSize) {

    public CertificateTemplate {
        if (seminarId == null || seminarId.isBlank()) {
            throw new IllegalArgumentException("ID seminar wajib diisi.");
        }
        if (textXPercent < 25 || textXPercent > 75) {
            throw new IllegalArgumentException("Posisi horizontal harus antara 25% dan 75%.");
        }
        if (textYPercent < 55 || textYPercent > 90) {
            throw new IllegalArgumentException("Posisi vertikal harus antara 55% dan 90%.");
        }
        if (fontSize < 12 || fontSize > 36) {
            throw new IllegalArgumentException("Ukuran tulisan harus antara 12 dan 36.");
        }
    }

    public boolean usesSystemTemplate() {
        return imagePath == null || imagePath.isBlank();
    }
}
