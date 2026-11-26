package id.ac.unhasy.seminar.service;

import id.ac.unhasy.seminar.data.CertificateRepository;
import id.ac.unhasy.seminar.model.AttendanceStatus;
import id.ac.unhasy.seminar.model.CertificateRecord;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.ParticipantRegistration;
import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.model.SeminarStatus;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;

public final class CertificateIssuanceService {
    private final CertificateRepository certificateRepository;
    private final CertificatePdfService pdfService;

    public CertificateIssuanceService(CertificateRepository certificateRepository) {
        this(certificateRepository, new CertificatePdfService());
    }

    CertificateIssuanceService(
            CertificateRepository certificateRepository, CertificatePdfService pdfService) {
        this.certificateRepository = certificateRepository;
        this.pdfService = pdfService;
    }

    public synchronized CertificateRecord issue(
            ParticipantRegistration registration, Participant participant, Seminar seminar) {
        validateEligibility(registration, participant, seminar);
        if (certificateRepository.findByRegistrationId(registration.id()).isPresent()) {
            throw new IllegalStateException("Sertifikat untuk peserta ini sudah diterbitkan.");
        }

        LocalDateTime issuedAt = LocalDateTime.now();
        String number = certificateRepository.nextCertificateNumber(issuedAt.getYear());
        byte[] pdf = pdfService.createPdf(
                participant, seminar, number, certificateRepository.findTemplate(seminar.id()));
        Path target = certificateRepository.getCertificatesDirectory().resolve(number + ".pdf");
        try {
            Files.write(target, pdf, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (IOException exception) {
            throw new IllegalStateException("Gagal menyimpan file PDF sertifikat.", exception);
        }

        CertificateRecord record = new CertificateRecord(
                number, registration.id(), participant.id(), seminar.id(), issuedAt,
                target.toAbsolutePath().toString());
        try {
            certificateRepository.save(record);
        } catch (RuntimeException exception) {
            try {
                Files.deleteIfExists(target);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
        return record;
    }

    public BufferedImage preview(
            ParticipantRegistration registration, Participant participant, Seminar seminar) {
        return pdfService.renderPreview(previewPdf(registration, participant, seminar));
    }

    byte[] previewPdf(
            ParticipantRegistration registration, Participant participant, Seminar seminar) {
        byte[] pdf;
        var existing = certificateRepository.findByRegistrationId(registration.id());
        if (existing.isPresent()) {
            try {
                pdf = Files.readAllBytes(Path.of(existing.get().pdfPath()));
            } catch (IOException exception) {
                throw new IllegalStateException("File sertifikat yang telah terbit tidak dapat dibaca.", exception);
            }
        } else {
            validateEligibility(registration, participant, seminar);
            pdf = pdfService.createPdf(
                    participant, seminar, "BELUM DITERBITKAN",
                    certificateRepository.findTemplate(seminar.id()));
        }
        return pdf;
    }

    private void validateEligibility(
            ParticipantRegistration registration, Participant participant, Seminar seminar) {
        if (registration == null || participant == null || seminar == null) {
            throw new IllegalArgumentException("Data pendaftaran sertifikat tidak lengkap.");
        }
        if (!registration.participantId().equals(participant.id())
                || !registration.seminarId().equals(seminar.id())) {
            throw new IllegalArgumentException("Data peserta atau seminar tidak sesuai dengan pendaftaran.");
        }
        if (seminar.status() != SeminarStatus.COMPLETED) {
            throw new IllegalStateException("Sertifikat hanya dapat diterbitkan untuk seminar yang selesai.");
        }
        if (registration.attendanceStatus() != AttendanceStatus.PRESENT) {
            throw new IllegalStateException("Peserta harus berstatus Hadir untuk menerima sertifikat.");
        }
    }
}
