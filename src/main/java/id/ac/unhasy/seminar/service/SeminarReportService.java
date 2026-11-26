package id.ac.unhasy.seminar.service;

import id.ac.unhasy.seminar.model.AttendanceStatus;
import id.ac.unhasy.seminar.model.CertificateRecord;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.ParticipantRegistration;
import id.ac.unhasy.seminar.model.Seminar;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class SeminarReportService {
    public ReportSnapshot createReport(
            List<Seminar> seminars,
            List<ParticipantRegistration> registrations,
            List<Participant> participants,
            List<CertificateRecord> certificates,
            ReportFilter filter) {
        Objects.requireNonNull(seminars, "Data seminar wajib diisi.");
        Objects.requireNonNull(registrations, "Data pendaftaran wajib diisi.");
        Objects.requireNonNull(participants, "Data peserta wajib diisi.");
        Objects.requireNonNull(certificates, "Data sertifikat wajib diisi.");
        Objects.requireNonNull(filter, "Filter laporan wajib diisi.");

        Map<String, Seminar> seminarById = seminars.stream()
                .collect(Collectors.toMap(Seminar::id, seminar -> seminar, (first, ignored) -> first));
        Set<String> participantIds = participants.stream()
                .map(Participant::id)
                .collect(Collectors.toSet());
        Map<String, ParticipantRegistration> uniqueRegistrationsById = new LinkedHashMap<>();
        for (ParticipantRegistration registration : registrations) {
            if (participantIds.contains(registration.participantId())
                    && seminarById.containsKey(registration.seminarId())) {
                uniqueRegistrationsById.putIfAbsent(registration.id(), registration);
            }
        }
        List<Seminar> matchingSeminars = seminars.stream()
                .filter(seminar -> filter.seminarId() == null || filter.seminarId().equals(seminar.id()))
                .filter(seminar -> filter.faculty() == null || filter.faculty().equals(seminar.faculty()))
                .filter(seminar -> filter.matchesPeriod(seminar))
                .sorted(Comparator.comparing(Seminar::date).reversed().thenComparing(Seminar::title))
                .toList();
        Set<String> matchingSeminarIds = matchingSeminars.stream()
                .map(Seminar::id)
                .collect(Collectors.toSet());
        List<ParticipantRegistration> matchingRegistrations = uniqueRegistrationsById.values().stream()
                .filter(registration -> matchingSeminarIds.contains(registration.seminarId()))
                .toList();

        Set<String> issuedRegistrationIds = new HashSet<>();
        for (CertificateRecord certificate : certificates) {
            ParticipantRegistration registration = uniqueRegistrationsById.get(certificate.registrationId());
            if (registration != null
                    && matchingSeminarIds.contains(registration.seminarId())
                    && registration.seminarId().equals(certificate.seminarId())
                    && registration.participantId().equals(certificate.participantId())) {
                issuedRegistrationIds.add(registration.id());
            }
        }

        Map<String, List<ParticipantRegistration>> registrationsBySeminar = matchingRegistrations.stream()
                .collect(Collectors.groupingBy(ParticipantRegistration::seminarId));
        List<SeminarRow> rows = new ArrayList<>();
        for (Seminar seminar : matchingSeminars) {
            List<ParticipantRegistration> seminarRegistrations =
                    registrationsBySeminar.getOrDefault(seminar.id(), List.of());
            int present = (int) seminarRegistrations.stream()
                    .filter(registration -> registration.attendanceStatus() == AttendanceStatus.PRESENT)
                    .count();
            int issued = (int) seminarRegistrations.stream()
                    .filter(registration -> issuedRegistrationIds.contains(registration.id()))
                    .count();
            rows.add(new SeminarRow(seminar, seminarRegistrations.size(), present, issued));
        }

        List<FacultyStats> facultyStats = rows.stream()
                .collect(Collectors.groupingBy(row -> row.seminar().faculty()))
                .entrySet().stream()
                .map(entry -> new FacultyStats(
                        entry.getKey(),
                        entry.getValue().stream().mapToInt(SeminarRow::registrants).sum(),
                        entry.getValue().stream().mapToInt(SeminarRow::attended).sum()))
                .sorted(Comparator.comparing(FacultyStats::faculty, String.CASE_INSENSITIVE_ORDER))
                .toList();

        int registrantTotal = matchingRegistrations.size();
        int attendedTotal = (int) matchingRegistrations.stream()
                .filter(registration -> registration.attendanceStatus() == AttendanceStatus.PRESENT)
                .count();
        int issuedTotal = (int) matchingRegistrations.stream()
                .filter(registration -> issuedRegistrationIds.contains(registration.id()))
                .count();
        int presentAndIssued = (int) matchingRegistrations.stream()
                .filter(registration -> registration.attendanceStatus() == AttendanceStatus.PRESENT
                        && issuedRegistrationIds.contains(registration.id()))
                .count();
        int presentNotIssued = attendedTotal - presentAndIssued;
        int notPresent = (int) matchingRegistrations.stream()
                .filter(registration -> registration.attendanceStatus() != AttendanceStatus.PRESENT
                        && registration.attendanceStatus() != AttendanceStatus.CANCELLED)
                .count();
        int cancelled = (int) matchingRegistrations.stream()
                .filter(registration -> registration.attendanceStatus() == AttendanceStatus.CANCELLED)
                .count();
        double attendanceRate = registrantTotal == 0 ? 0 : attendedTotal * 100d / registrantTotal;

        return new ReportSnapshot(
                filter,
                filter.seminarId() == null ? null : seminars.stream()
                        .filter(seminar -> seminar.id().equals(filter.seminarId()))
                        .map(Seminar::title)
                        .findFirst()
                        .orElse(filter.seminarId()),
                List.copyOf(rows),
                registrantTotal,
                attendedTotal,
                attendanceRate,
                issuedTotal,
                List.copyOf(facultyStats),
                List.of(
                        new AttendanceSegment("Hadir & Bersertifikat", presentAndIssued),
                        new AttendanceSegment("Hadir Belum Bersertifikat", presentNotIssued),
                        new AttendanceSegment("Tidak Hadir / Izin / Belum Konfirmasi", notPresent),
                        new AttendanceSegment("Dibatalkan", cancelled)));
    }

    public record ReportFilter(String seminarId, String faculty, Integer month, Integer year) {
        public ReportFilter {
            if (month != null && (month < 1 || month > 12)) {
                throw new IllegalArgumentException("Bulan filter harus bernilai 1 sampai 12.");
            }
            if (year != null && year < 1) {
                throw new IllegalArgumentException("Tahun filter harus bernilai positif.");
            }
            seminarId = emptyToNull(seminarId);
            faculty = emptyToNull(faculty);
        }

        public boolean matchesPeriod(Seminar seminar) {
            YearMonth period = YearMonth.from(seminar.date());
            return (month == null || period.getMonthValue() == month)
                    && (year == null || period.getYear() == year);
        }

        private static String emptyToNull(String value) {
            return value == null || value.isBlank() ? null : value;
        }
    }

    public record SeminarRow(Seminar seminar, int registrants, int attended, int certificatesIssued) {
        public double attendanceRate() {
            return registrants == 0 ? 0 : attended * 100d / registrants;
        }
    }

    public record FacultyStats(String faculty, int registrants, int attended) {
    }

    public record AttendanceSegment(String label, int count) {
    }

    public record ReportSnapshot(
            ReportFilter filter,
            String seminarFilterName,
            List<SeminarRow> rows,
            int totalRegistrants,
            int totalAttended,
            double averageAttendanceRate,
            int certificatesIssued,
            List<FacultyStats> facultyStats,
            List<AttendanceSegment> attendanceSegments) {
    }

}
