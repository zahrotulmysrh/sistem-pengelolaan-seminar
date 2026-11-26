package id.ac.unhasy.seminar.data;

import id.ac.unhasy.seminar.model.AttendanceStatus;
import id.ac.unhasy.seminar.model.CertificateRecord;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.ParticipantRegistration;
import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.model.SeminarStatus;
import id.ac.unhasy.seminar.service.CertificateIssuanceService;
import id.ac.unhasy.seminar.service.CertificatePdfService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileCertificateRepositoryTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void acceptsPngJpgAndJpegTemplateDesigns() throws IOException {
        FileCertificateRepository repository =
                new FileCertificateRepository(temporaryDirectory.resolve("app-data"));
        BufferedImage design = new BufferedImage(100, 60, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = design.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, design.getWidth(), design.getHeight());
        graphics.dispose();

        for (String format : List.of("png", "jpg", "jpeg")) {
            Path source = temporaryDirectory.resolve("design." + format);
            assertTrue(ImageIO.write(design, format, source.toFile()));
            assertNotNull(ImageIO.read(source.toFile()));
            var template = repository.saveTemplate(
                    "seminar-" + format, false, source, 50, 84, 16);
            assertTrue(Files.isRegularFile(Path.of(template.imagePath())));
        }
    }

    @Test
    void previewsWithoutOfficialNumberAndPersistsIssuedPdfsAcrossRestarts() throws IOException {
        Path storageRoot = temporaryDirectory.resolve("app-data");
        FileCertificateRepository repository = new FileCertificateRepository(storageRoot);
        CertificateIssuanceService issuanceService = new CertificateIssuanceService(repository);
        CertificatePdfService pdfService = new CertificatePdfService();
        Seminar seminar = sampleSeminar();
        Participant firstParticipant = sampleParticipant("participant-1", "Alya");
        Participant secondParticipant = sampleParticipant("participant-2", "Bima");
        ParticipantRegistration firstRegistration = registration("registration-1", firstParticipant);
        ParticipantRegistration secondRegistration = registration("registration-2", secondParticipant);
        int year = Year.now().getValue();
        String firstNumber = "CERT-UNHASY-" + year + "-001";

        assertEquals(firstNumber, repository.nextCertificateNumber(year));
        BufferedImage preview = issuanceService.preview(firstRegistration, firstParticipant, seminar);
        assertTrue(preview.getWidth() > preview.getHeight());
        assertEquals(firstNumber, repository.nextCertificateNumber(year));

        byte[] provisionalPdf = pdfService.createPdf(
                firstParticipant, seminar, "BELUM DITERBITKAN", repository.findTemplate(seminar.id()));
        try (PDDocument document = PDDocument.load(provisionalPdf)) {
            assertTrue(document.getPage(0).getMediaBox().getWidth()
                    > document.getPage(0).getMediaBox().getHeight());
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("BELUM DITERBITKAN"));
            assertTrue(text.contains(firstParticipant.name()));
            assertTrue(text.contains(firstParticipant.identityNumber()));
            assertTrue(text.contains(seminar.title()));
            assertTrue(text.contains("24 November 2026"));
            assertTrue(text.contains("Universitas Hasyim Asy'ari"));
            assertTrue(text.contains("Ketua Panitia"));
            assertTrue(hasImage(document));
        }

        CertificateRecord firstCertificate =
                issuanceService.issue(firstRegistration, firstParticipant, seminar);
        assertEquals(firstNumber, firstCertificate.certificateNumber());
        assertTrue(Files.isRegularFile(Path.of(firstCertificate.pdfPath())));
        byte[] originalPdf = Files.readAllBytes(Path.of(firstCertificate.pdfPath()));
        try (PDDocument document = PDDocument.load(originalPdf)) {
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains(firstCertificate.certificateNumber()));
            assertFalse(text.contains("BELUM DITERBITKAN"));
        }
        assertThrows(IllegalStateException.class,
                () -> issuanceService.issue(firstRegistration, firstParticipant, seminar));

        Path customDesign = temporaryDirectory.resolve("custom-design.png");
        BufferedImage designImage = new BufferedImage(600, 400, BufferedImage.TYPE_INT_RGB);
        Graphics2D designGraphics = designImage.createGraphics();
        designGraphics.setColor(new Color(235, 242, 248));
        designGraphics.fillRect(0, 0, designImage.getWidth(), designImage.getHeight());
        designGraphics.dispose();
        ImageIO.write(designImage, "png", customDesign.toFile());
        repository.saveTemplate(seminar.id(), false, customDesign, 50, 84, 16);
        assertArrayEquals(originalPdf, Files.readAllBytes(Path.of(firstCertificate.pdfPath())));

        CertificateRecord secondCertificate =
                issuanceService.issue(secondRegistration, secondParticipant, seminar);
        assertEquals("CERT-UNHASY-" + year + "-002", secondCertificate.certificateNumber());
        assertTrue(Files.isRegularFile(Path.of(secondCertificate.pdfPath())));
        try (PDDocument document = PDDocument.load(Path.of(secondCertificate.pdfPath()).toFile())) {
            assertTrue(hasImage(document));
        }

        FileCertificateRepository reopenedRepository = new FileCertificateRepository(storageRoot);
        CertificateRecord reopenedCertificate = reopenedRepository
                .findByRegistrationId(firstRegistration.id()).orElseThrow();
        assertEquals(firstCertificate.certificateNumber(), reopenedCertificate.certificateNumber());
        assertEquals(firstCertificate.pdfPath(), reopenedCertificate.pdfPath());
        assertTrue(Files.isRegularFile(Path.of(reopenedCertificate.pdfPath())));
        assertEquals("CERT-UNHASY-" + year + "-003", reopenedRepository.nextCertificateNumber(year));
        assertFalse(reopenedRepository.findTemplate(seminar.id()).usesSystemTemplate());
        assertTrue(Files.isRegularFile(Path.of(reopenedRepository.findTemplate(seminar.id()).imagePath())));
        assertNotNull(new CertificateIssuanceService(reopenedRepository)
                .preview(firstRegistration, firstParticipant, seminar));

        ParticipantRegistration absentRegistration = new ParticipantRegistration(
                "registration-absent", seminar.id(), "participant-absent",
                LocalDateTime.now(), AttendanceStatus.ABSENT);
        assertThrows(IllegalStateException.class,
                () -> new CertificateIssuanceService(reopenedRepository)
                        .preview(absentRegistration, sampleParticipant("participant-absent", "Citra"), seminar));
    }

    private static boolean hasImage(PDDocument document) throws IOException {
        for (var name : document.getPage(0).getResources().getXObjectNames()) {
            PDXObject object = document.getPage(0).getResources().getXObject(name);
            if (object instanceof PDImageXObject) {
                return true;
            }
        }
        return false;
    }

    private static Seminar sampleSeminar() {
        return new Seminar(
                "seminar-1", "Seminar Nasional Teknologi Pendidikan", "Fakultas Teknik",
                LocalDate.of(2026, 11, 24), "Aula Utama", 2, SeminarStatus.COMPLETED, null);
    }

    private static Participant sampleParticipant(String id, String name) {
        return new Participant(
                id, name, "2026001", "Fakultas Teknik", "Informatika", name.toLowerCase() + "@example.com");
    }

    private static ParticipantRegistration registration(String id, Participant participant) {
        return new ParticipantRegistration(
                id, "seminar-1", participant.id(), LocalDateTime.now(), AttendanceStatus.PRESENT);
    }
}
