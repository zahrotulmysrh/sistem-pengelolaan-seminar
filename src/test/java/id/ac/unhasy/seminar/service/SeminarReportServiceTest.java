package id.ac.unhasy.seminar.service;

import id.ac.unhasy.seminar.model.AttendanceStatus;
import id.ac.unhasy.seminar.model.CertificateRecord;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.ParticipantRegistration;
import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.model.SeminarStatus;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeminarReportServiceTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void appliesFiltersCountsEachRegistrationAndDeduplicatesRepeatedIdsAndCertificates() {
        Seminar november = seminar("sem-1", "Seminar November", "Fakultas Teknologi Informasi",
                LocalDate.of(2026, 11, 25));
        Seminar december = seminar("sem-2", "Seminar Desember", "Fakultas Agama Islam",
                LocalDate.of(2026, 12, 2));
        List<Participant> participants = List.of(
                participant("p1", "Peserta Satu"),
                participant("p2", "Peserta Dua"),
                participant("p3", "Peserta Batal"));
        ParticipantRegistration oldRegistration = registration(
                "r-old", november.id(), "p1", LocalDateTime.of(2026, 11, 1, 9, 0), AttendanceStatus.ABSENT);
        ParticipantRegistration latestRegistration = registration(
                "r-new", november.id(), "p1", LocalDateTime.of(2026, 11, 2, 9, 0), AttendanceStatus.PRESENT);
        ParticipantRegistration absentRegistration = registration(
                "r-absent", november.id(), "p2", LocalDateTime.of(2026, 11, 3, 9, 0), AttendanceStatus.ABSENT);
        ParticipantRegistration cancelledRegistration = registration(
                "r-cancelled", november.id(), "p3", LocalDateTime.of(2026, 11, 4, 9, 0),
                AttendanceStatus.CANCELLED);
        ParticipantRegistration nextMonthRegistration = registration(
                "r-december", december.id(), "p2", LocalDateTime.of(2026, 11, 5, 9, 0),
                AttendanceStatus.PRESENT);
        CertificateRecord certificate = certificate("c-1", latestRegistration);
        CertificateRecord duplicateCertificate = certificate("c-duplicate", latestRegistration);

        SeminarReportService.ReportSnapshot report = new SeminarReportService().createReport(
                List.of(november, december),
                List.of(oldRegistration, latestRegistration, latestRegistration,
                        absentRegistration, cancelledRegistration, nextMonthRegistration),
                participants,
                List.of(certificate, duplicateCertificate),
                new SeminarReportService.ReportFilter(null, november.faculty(), 11, 2026));

        assertEquals(1, report.rows().size());
        assertEquals(4, report.totalRegistrants());
        assertEquals(1, report.totalAttended());
        assertEquals(25d, report.averageAttendanceRate(), 0.001);
        assertEquals(1, report.certificatesIssued());
        assertEquals(1, report.rows().get(0).certificatesIssued());
        assertEquals(List.of(1, 0, 2, 1), report.attendanceSegments().stream()
                .map(SeminarReportService.AttendanceSegment::count).toList());
    }

    @Test
    void countsOneParticipantRegistrationSeparatelyForEachSeminar() {
        Seminar firstSeminar = seminar("sem-a", "Seminar A", "Fakultas Teknologi Informasi",
                LocalDate.of(2026, 11, 25));
        Seminar secondSeminar = seminar("sem-b", "Seminar B", "Fakultas Agama Islam",
                LocalDate.of(2026, 12, 2));
        Participant participant = participant("p1", "Peserta Satu");
        List<ParticipantRegistration> registrations = List.of(
                registration("r-a", firstSeminar.id(), participant.id(),
                        LocalDateTime.of(2026, 11, 1, 9, 0), AttendanceStatus.PRESENT),
                registration("r-b", secondSeminar.id(), participant.id(),
                        LocalDateTime.of(2026, 11, 2, 9, 0), AttendanceStatus.PRESENT));

        SeminarReportService.ReportSnapshot report = new SeminarReportService().createReport(
                List.of(firstSeminar, secondSeminar), registrations, List.of(participant), List.of(),
                new SeminarReportService.ReportFilter(null, null, null, null));

        assertEquals(2, report.rows().size());
        assertEquals(2, report.totalRegistrants());
        assertEquals(2, report.totalAttended());
        assertEquals(100d, report.averageAttendanceRate(), 0.001);
        assertEquals(2, report.facultyStats().stream()
                .mapToInt(SeminarReportService.FacultyStats::registrants).sum());
    }

    @Test
    void writesOpenablePdfWithFilteredSummaryChartsAndPagedTable() throws Exception {
        List<Seminar> seminars = new ArrayList<>();
        List<Participant> participants = new ArrayList<>();
        List<ParticipantRegistration> registrations = new ArrayList<>();
        for (int index = 0; index < 10; index++) {
            String seminarId = "seminar-" + index;
            String participantId = "participant-" + index;
            Seminar seminar = seminar(seminarId, "Seminar Literasi Digital " + index,
                    "Fakultas Teknologi Informasi", LocalDate.of(2026, 11, 20 + index % 8));
            seminars.add(seminar);
            participants.add(participant(participantId, "Peserta " + index));
            registrations.add(registration("registration-" + index, seminarId, participantId,
                    LocalDateTime.of(2026, 11, 1, 9, 0), AttendanceStatus.PRESENT));
        }
        SeminarReportService.ReportSnapshot report = new SeminarReportService().createReport(
                seminars, registrations, participants, List.of(),
                new SeminarReportService.ReportFilter(null, null, 11, 2026));
        Path output = temporaryDirectory.resolve("laporan-seminar.pdf");

        new SeminarReportPdfService().writePdf(report, output);

        assertTrue(Files.size(output) > 0);
        try (PDDocument document = PDDocument.load(output.toFile())) {
            assertEquals(2, document.getNumberOfPages());
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("Universitas Hasyim Asy'ari"));
            assertTrue(text.contains("Periode: November 2026"));
            assertTrue(text.contains("Total Pendaftar"));
            assertTrue(text.contains("Pendaftaran vs Kehadiran per Fakultas"));
            assertTrue(text.contains("12"));
            assertTrue(text.contains("Seminar Literasi Digital 9"));
        }
    }

    @Test
    void writesPdfForAFilterWithNoMatchingSeminars() throws Exception {
        SeminarReportService.ReportSnapshot report = new SeminarReportService().createReport(
                List.of(), List.of(), List.of(), List.of(),
                new SeminarReportService.ReportFilter(null, null, 11, 2026));
        Path output = temporaryDirectory.resolve("laporan-kosong.pdf");

        new SeminarReportPdfService().writePdf(report, output);

        try (PDDocument document = PDDocument.load(output.toFile())) {
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("Tidak ada data seminar sesuai filter"));
            assertEquals(0, report.totalRegistrants());
            assertEquals(0, report.certificatesIssued());
        }
    }

    private Seminar seminar(String id, String title, String faculty, LocalDate date) {
        return new Seminar(id, title, faculty, date, "Aula Unhasy", 0, SeminarStatus.COMPLETED, null);
    }

    private Participant participant(String id, String name) {
        return new Participant(id, name, "NIM-" + id, "Fakultas Teknologi Informasi",
                "Informatika", id + "@example.invalid");
    }

    private ParticipantRegistration registration(
            String id, String seminarId, String participantId, LocalDateTime registeredAt,
            AttendanceStatus status) {
        return new ParticipantRegistration(id, seminarId, participantId, registeredAt, status);
    }

    private CertificateRecord certificate(String number, ParticipantRegistration registration) {
        return new CertificateRecord(number, registration.id(), registration.participantId(),
                registration.seminarId(), LocalDateTime.of(2026, 11, 5, 10, 0),
                temporaryDirectory.resolve(number + ".pdf").toString());
    }
}
