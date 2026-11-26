package id.ac.unhasy.seminar.service;

import id.ac.unhasy.seminar.data.FileCertificateRepository;
import id.ac.unhasy.seminar.model.AttendanceStatus;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.ParticipantRegistration;
import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.model.SeminarStatus;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CertificateIssuanceServiceTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void preIssuePreviewShowsNoOfficialNumberAndDoesNotAdvanceSequence() throws IOException {
        FileCertificateRepository repository =
                new FileCertificateRepository(temporaryDirectory.resolve("app-data"));
        CertificateIssuanceService service = new CertificateIssuanceService(repository);
        Seminar seminar = new Seminar(
                "seminar-1", "Seminar Nasional Teknologi Pendidikan", "Fakultas Teknik",
                LocalDate.of(2026, 11, 24), "Aula Utama", 1, SeminarStatus.COMPLETED, null);
        Participant participant = new Participant(
                "participant-1", "Alya", "2026001", "Fakultas Teknik",
                "Informatika", "alya@example.com");
        ParticipantRegistration presentRegistration = new ParticipantRegistration(
                "registration-1", seminar.id(), participant.id(),
                LocalDateTime.now(), AttendanceStatus.PRESENT);
        int year = Year.now().getValue();
        String expectedNextNumber = "CERT-UNHASY-" + year + "-001";

        byte[] previewPdf = service.previewPdf(presentRegistration, participant, seminar);
        try (PDDocument document = PDDocument.load(previewPdf)) {
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("BELUM DITERBITKAN"));
            assertFalse(text.contains(expectedNextNumber));
        }
        assertEquals(expectedNextNumber, repository.nextCertificateNumber(year));

        ParticipantRegistration absentRegistration = presentRegistration
                .withAttendanceStatus(AttendanceStatus.ABSENT);
        assertThrows(IllegalStateException.class,
                () -> service.previewPdf(absentRegistration, participant, seminar));
    }

    @Test
    void completedSeminarDoesNotAllowCertificateIssuanceForAbsentParticipant() {
        FileCertificateRepository repository =
                new FileCertificateRepository(temporaryDirectory.resolve("app-data"));
        CertificateIssuanceService service = new CertificateIssuanceService(repository);
        Seminar seminar = new Seminar(
                "seminar-1", "Seminar Nasional Teknologi Pendidikan", "Fakultas Teknik",
                LocalDate.of(2026, 11, 24), "Aula Utama", 1, SeminarStatus.COMPLETED, null);
        Participant participant = new Participant(
                "participant-1", "Alya", "2026001", "Fakultas Teknik",
                "Informatika", "alya@example.com");
        ParticipantRegistration absentRegistration = new ParticipantRegistration(
                "registration-1", seminar.id(), participant.id(),
                LocalDateTime.now(), AttendanceStatus.ABSENT);

        assertThrows(IllegalStateException.class,
                () -> service.issue(absentRegistration, participant, seminar));
        assertTrue(repository.findAll().isEmpty());
    }
}
