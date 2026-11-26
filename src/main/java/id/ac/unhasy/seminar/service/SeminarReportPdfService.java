package id.ac.unhasy.seminar.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import java.awt.Color;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public final class SeminarReportPdfService {
    private static final PDRectangle PAGE_SIZE =
            new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth());
    private static final float MARGIN = 36;
    private static final float[] TABLE_COLUMNS = {30, 310, 90, 80, 75, 95, 90};
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy", new Locale("id", "ID"));
    private static final Color NAVY = new Color(16, 52, 84);
    private static final Color BLUE = new Color(65, 139, 223);
    private static final Color PALE_BLUE = new Color(231, 240, 248);
    private static final Color GOLD = new Color(213, 161, 59);
    private static final Color GREEN = new Color(76, 158, 118);
    private static final Color GRAY = new Color(170, 184, 197);

    public void writePdf(SeminarReportService.ReportSnapshot report, Path outputFile) throws IOException {
        if (report == null) {
            throw new IllegalArgumentException("Data laporan wajib diisi.");
        }
        if (outputFile == null) {
            throw new IllegalArgumentException("Lokasi file PDF wajib diisi.");
        }
        Path destination = outputFile.toAbsolutePath().normalize();
        Path parent = destination.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        try (PDDocument document = new PDDocument()) {
            int rowIndex = 0;
            boolean firstPage = true;
            int pageNumber = 1;
            do {
                PDPage page = new PDPage(PAGE_SIZE);
                document.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    float tableTop;
                    if (firstPage) {
                        drawSummaryPage(content, document, report);
                        tableTop = 204;
                    } else {
                        drawContinuationHeader(content, report);
                        tableTop = PAGE_SIZE.getHeight() - 88;
                    }
                    rowIndex = drawTablePage(content, report.rows(), rowIndex, tableTop, pageNumber);
                }
                firstPage = false;
                pageNumber++;
            } while (rowIndex < report.rows().size());
            document.save(destination.toFile());
        }
    }

    private void drawSummaryPage(
            PDPageContentStream content,
            PDDocument document,
            SeminarReportService.ReportSnapshot report) throws IOException {
        drawIdentity(content, document, "Laporan Seminar & Kehadiran");
        drawText(content, "Universitas Hasyim Asy'ari  |  Tebuireng - Jombang",
                PDType1Font.HELVETICA, 10, NAVY, 94, PAGE_SIZE.getHeight() - 60);
        drawText(content, "Rekapitulasi data pendaftaran, kehadiran, dan penerbitan sertifikat.",
                PDType1Font.HELVETICA, 9, Color.DARK_GRAY, 94, PAGE_SIZE.getHeight() - 76);
        drawText(content, clipText("Periode: " + periodLabel(report.filter())
                        + "    Seminar: " + seminarFilterLabel(report)
                        + "    Fakultas: " + facultyFilterLabel(report.filter()), 770),
                PDType1Font.HELVETICA_BOLD, 9, NAVY, MARGIN, PAGE_SIZE.getHeight() - 103);
        drawMetricCards(content, report);

        float chartY = PAGE_SIZE.getHeight() - 340;
        drawBarChart(content, report.facultyStats(), MARGIN, chartY, 468, 160);
        drawDonutChart(content, report.attendanceSegments(), 516, chartY, 290, 160);

        drawText(content, "Tabel Ringkasan Laporan Seminar",
                PDType1Font.HELVETICA_BOLD, 12, NAVY, MARGIN, 231);
        drawText(content, "Tingkat hadir dihitung dari pendaftar aktif; pendaftaran yang dibatalkan tidak disertakan.",
                PDType1Font.HELVETICA, 8, Color.DARK_GRAY, MARGIN, 219);
    }

    private void drawIdentity(PDPageContentStream content, PDDocument document, String title)
            throws IOException {
        drawText(content, title, PDType1Font.HELVETICA_BOLD, 19, NAVY, 94,
                PAGE_SIZE.getHeight() - 43);
        try (var logoStream = SeminarReportPdfService.class.getResourceAsStream("/images/logo.png")) {
            if (logoStream == null) {
                return;
            }
            PDImageXObject logo = PDImageXObject.createFromByteArray(
                    document, logoStream.readAllBytes(), "unhasy-logo");
            float scale = Math.min(42 / (float) logo.getWidth(), 42 / (float) logo.getHeight());
            content.drawImage(logo, MARGIN, PAGE_SIZE.getHeight() - 70,
                    logo.getWidth() * scale, logo.getHeight() * scale);
        }
    }

    private void drawContinuationHeader(
            PDPageContentStream content, SeminarReportService.ReportSnapshot report) throws IOException {
        drawText(content, "Laporan Seminar & Kehadiran (Lanjutan)",
                PDType1Font.HELVETICA_BOLD, 15, NAVY, MARGIN, PAGE_SIZE.getHeight() - 40);
        drawText(content, "Universitas Hasyim Asy'ari  |  Periode: " + periodLabel(report.filter()),
                PDType1Font.HELVETICA, 9, Color.DARK_GRAY, MARGIN, PAGE_SIZE.getHeight() - 58);
    }

    private void drawMetricCards(
            PDPageContentStream content, SeminarReportService.ReportSnapshot report) throws IOException {
        float gap = 10;
        float width = (PAGE_SIZE.getWidth() - MARGIN * 2 - gap * 3) / 4;
        float y = PAGE_SIZE.getHeight() - 158;
        drawMetricCard(content, MARGIN, y, width, "Total Seminar", report.rows().size());
        drawMetricCard(content, MARGIN + width + gap, y, width, "Total Pendaftar", report.totalRegistrants());
        drawMetricCard(content, MARGIN + (width + gap) * 2, y, width, "Rata-rata Kehadiran",
                String.format(Locale.ROOT, "%.1f%%", report.averageAttendanceRate()));
        drawMetricCard(content, MARGIN + (width + gap) * 3, y, width, "Sertifikat Terbit",
                report.certificatesIssued());
    }

    private void drawMetricCard(
            PDPageContentStream content, float x, float y, float width, String label, Object value)
            throws IOException {
        content.setNonStrokingColor(new Color(248, 250, 252));
        content.addRect(x, y, width, 48);
        content.fill();
        content.setStrokingColor(new Color(207, 220, 230));
        content.setLineWidth(0.7f);
        content.addRect(x, y, width, 48);
        content.stroke();
        drawText(content, label, PDType1Font.HELVETICA, 8.5f, NAVY, x + 10, y + 32);
        drawText(content, value.toString(), PDType1Font.HELVETICA_BOLD, 17, NAVY, x + 10, y + 11);
    }

    private void drawBarChart(
            PDPageContentStream content,
            List<SeminarReportService.FacultyStats> values,
            float x,
            float y,
            float width,
            float height) throws IOException {
        drawChartFrame(content, x, y, width, height, "Pendaftaran vs Kehadiran per Fakultas");
        if (values.isEmpty()) {
            drawText(content, "Tidak ada data pada filter ini.", PDType1Font.HELVETICA,
                    9, Color.DARK_GRAY, x + 16, y + height / 2);
            return;
        }
        int dataMaximum = values.stream()
                .mapToInt(SeminarReportService.FacultyStats::registrants).max().orElse(0);
        if (dataMaximum == 0) {
            drawText(content, "Belum ada pendaftar.", PDType1Font.HELVETICA,
                    9, Color.DARK_GRAY, x + 16, y + height / 2);
            return;
        }
        ReportChartScale scale = ReportChartScale.forMaximum(dataMaximum);
        float left = x + 42;
        float bottom = y + 48;
        float plotWidth = width - 55;
        float plotHeight = height - 80;
        for (int tick = 0; tick < scale.tickCount(); tick++) {
            int tickValue = tick * scale.step();
            float lineY = bottom + plotHeight * tickValue / scale.maximum();
            content.setStrokingColor(new Color(226, 232, 237));
            content.setLineWidth(0.5f);
            content.moveTo(left, lineY);
            content.lineTo(left + plotWidth, lineY);
            content.stroke();
            drawText(content, Integer.toString(tickValue), PDType1Font.HELVETICA,
                    6.5f, Color.DARK_GRAY, x + 5, lineY - 2);
        }
        float groupWidth = plotWidth / values.size();
        float barWidth = Math.max(5, Math.min(18, groupWidth * 0.28f));
        for (int index = 0; index < values.size(); index++) {
            SeminarReportService.FacultyStats value = values.get(index);
            float center = left + groupWidth * (index + 0.5f);
            float registrantsHeight = plotHeight * value.registrants() / scale.maximum();
            float attendedHeight = plotHeight * value.attended() / scale.maximum();
            content.setNonStrokingColor(BLUE);
            content.addRect(center - barWidth - 2, bottom, barWidth, registrantsHeight);
            content.fill();
            content.setNonStrokingColor(NAVY);
            content.addRect(center + 2, bottom, barWidth, attendedHeight);
            content.fill();
            drawCenteredText(content, Integer.toString(value.registrants()), PDType1Font.HELVETICA,
                    6, Color.DARK_GRAY, center - barWidth / 2 - 1,
                    bottom + registrantsHeight + 3);
            drawCenteredText(content, Integer.toString(value.attended()), PDType1Font.HELVETICA,
                    6, Color.DARK_GRAY, center + 2 + barWidth / 2, bottom + attendedHeight + 3);
            List<String> labelLines = wrapText(value.faculty(), PDType1Font.HELVETICA, 6.3f,
                    Math.max(30, groupWidth - 4));
            float labelY = y + 30;
            for (String line : labelLines) {
                drawCenteredText(content, line, PDType1Font.HELVETICA, 6.3f,
                        Color.DARK_GRAY, center, labelY);
                labelY -= 7;
            }
        }
        drawLegendItem(content, "Pendaftar", BLUE, x + width - 132, y + height - 17);
        drawLegendItem(content, "Hadir", NAVY, x + width - 72, y + height - 17);
    }

    private void drawDonutChart(
            PDPageContentStream content,
            List<SeminarReportService.AttendanceSegment> segments,
            float x,
            float y,
            float width,
            float height) throws IOException {
        drawChartFrame(content, x, y, width, height, "Status Kehadiran & Sertifikat");
        int total = segments.stream().mapToInt(SeminarReportService.AttendanceSegment::count).sum();
        float centerX = x + 92;
        float centerY = y + 81;
        float radius = 52;
        Color[] colors = {NAVY, BLUE, new Color(232, 211, 154), GRAY};
        if (total == 0) {
            content.setStrokingColor(GRAY);
            content.setLineWidth(16);
            drawCircle(content, centerX, centerY, radius);
            content.stroke();
            drawText(content, "0", PDType1Font.HELVETICA_BOLD, 13, NAVY, centerX - 4, centerY - 4);
        } else {
            float startAngle = 90;
            for (int index = 0; index < segments.size(); index++) {
                SeminarReportService.AttendanceSegment segment = segments.get(index);
                if (segment.count() == 0) {
                    continue;
                }
                float sweep = segment.count() * 360f / total;
                drawPieSlice(content, centerX, centerY, radius, startAngle, sweep, colors[index]);
                startAngle += sweep;
            }
            content.setNonStrokingColor(Color.WHITE);
            drawCircle(content, centerX, centerY, 29);
            content.fill();
            drawText(content, Integer.toString(total), PDType1Font.HELVETICA_BOLD,
                    12, NAVY, centerX - 10, centerY - 4);
            drawText(content, "Total", PDType1Font.HELVETICA, 7, Color.DARK_GRAY, centerX - 10, centerY - 15);
        }
        float legendY = y + 107;
        for (int index = 0; index < segments.size(); index++) {
            SeminarReportService.AttendanceSegment segment = segments.get(index);
            content.setNonStrokingColor(colors[index]);
            content.addRect(x + 164, legendY - 3, 7, 7);
            content.fill();
            drawText(content, clipText(segment.label() + " (" + segment.count() + ")", 105),
                    PDType1Font.HELVETICA, 7.5f, Color.DARK_GRAY, x + 177, legendY - 1);
            legendY -= 25;
        }
    }

    private void drawChartFrame(
            PDPageContentStream content, float x, float y, float width, float height, String title)
            throws IOException {
        content.setNonStrokingColor(Color.WHITE);
        content.addRect(x, y, width, height);
        content.fill();
        content.setStrokingColor(new Color(207, 220, 230));
        content.setLineWidth(0.7f);
        content.addRect(x, y, width, height);
        content.stroke();
        drawText(content, title, PDType1Font.HELVETICA_BOLD, 9, NAVY, x + 10, y + height - 16);
    }

    private void drawPieSlice(
            PDPageContentStream content, float centerX, float centerY, float radius,
            float startDegrees, float sweepDegrees, Color color) throws IOException {
        content.setNonStrokingColor(color);
        content.moveTo(centerX, centerY);
        double start = Math.toRadians(startDegrees);
        content.lineTo(centerX + radius * (float) Math.cos(start),
                centerY + radius * (float) Math.sin(start));
        int pieces = Math.max(1, (int) Math.ceil(sweepDegrees / 90));
        float pieceSweep = sweepDegrees / pieces;
        for (int piece = 0; piece < pieces; piece++) {
            double a0 = Math.toRadians(startDegrees + piece * pieceSweep);
            double a1 = Math.toRadians(startDegrees + (piece + 1) * pieceSweep);
            double k = 4d / 3d * Math.tan((a1 - a0) / 4d);
            float x0 = centerX + radius * (float) Math.cos(a0);
            float y0 = centerY + radius * (float) Math.sin(a0);
            float x1 = centerX + radius * (float) Math.cos(a1);
            float y1 = centerY + radius * (float) Math.sin(a1);
            float c1x = x0 - (float) (k * radius * Math.sin(a0));
            float c1y = y0 + (float) (k * radius * Math.cos(a0));
            float c2x = x1 + (float) (k * radius * Math.sin(a1));
            float c2y = y1 - (float) (k * radius * Math.cos(a1));
            content.curveTo(c1x, c1y, c2x, c2y, x1, y1);
        }
        content.closePath();
        content.fill();
    }

    private void drawCircle(PDPageContentStream content, float centerX, float centerY, float radius)
            throws IOException {
        float control = radius * 0.5522848f;
        content.moveTo(centerX + radius, centerY);
        content.curveTo(centerX + radius, centerY + control,
                centerX + control, centerY + radius, centerX, centerY + radius);
        content.curveTo(centerX - control, centerY + radius,
                centerX - radius, centerY + control, centerX - radius, centerY);
        content.curveTo(centerX - radius, centerY - control,
                centerX - control, centerY - radius, centerX, centerY - radius);
        content.curveTo(centerX + control, centerY - radius,
                centerX + radius, centerY - control, centerX + radius, centerY);
        content.closePath();
    }

    private void drawTableHeader(PDPageContentStream content, float top) throws IOException {
        float x = MARGIN;
        float rowHeight = 18;
        content.setNonStrokingColor(PALE_BLUE);
        content.addRect(MARGIN, top - rowHeight, pageTableWidth(), rowHeight);
        content.fill();
        String[] labels = {"No.", "Nama Seminar & Fakultas", "Tanggal", "Pendaftar",
                "Hadir", "Tingkat Hadir", "Sertifikat Terbit"};
        for (int index = 0; index < labels.length; index++) {
            drawText(content, labels[index], PDType1Font.HELVETICA_BOLD, 8, NAVY,
                    x + 5, top - 12);
            x += TABLE_COLUMNS[index];
        }
        content.setStrokingColor(new Color(207, 220, 230));
        content.setLineWidth(0.6f);
        content.moveTo(MARGIN, top - rowHeight);
        content.lineTo(MARGIN + pageTableWidth(), top - rowHeight);
        content.stroke();
    }

    private int drawTablePage(
            PDPageContentStream content,
            List<SeminarReportService.SeminarRow> rows,
            int startIndex,
            float tableTop,
            int pageNumber) throws IOException {
        drawTableHeader(content, tableTop);
        float rowTop = tableTop - 18;
        float rowHeight = 22;
        int index = startIndex;
        int rowNumber = startIndex + 1;
        while (index < rows.size() && rowTop - rowHeight >= 34) {
            SeminarReportService.SeminarRow row = rows.get(index);
            float rowBottom = rowTop - rowHeight;
            if ((index & 1) == 1) {
                content.setNonStrokingColor(new Color(249, 251, 253));
                content.addRect(MARGIN, rowBottom, pageTableWidth(), rowHeight);
                content.fill();
            }
            float x = MARGIN;
            drawText(content, Integer.toString(rowNumber), PDType1Font.HELVETICA, 8,
                    Color.DARK_GRAY, x + 5, rowBottom + 8);
            x += TABLE_COLUMNS[0];
            drawText(content, clipText(row.seminar().title(), TABLE_COLUMNS[1] - 10),
                    PDType1Font.HELVETICA_BOLD, 7.5f, NAVY, x + 5, rowBottom + 12);
            drawText(content, clipText(row.seminar().faculty(), TABLE_COLUMNS[1] - 10),
                    PDType1Font.HELVETICA, 7, Color.DARK_GRAY, x + 5, rowBottom + 3);
            x += TABLE_COLUMNS[1];
            drawText(content, row.seminar().date().format(DATE_FORMAT), PDType1Font.HELVETICA,
                    7.5f, Color.DARK_GRAY, x + 5, rowBottom + 8);
            x += TABLE_COLUMNS[2];
            drawText(content, Integer.toString(row.registrants()), PDType1Font.HELVETICA,
                    8, Color.DARK_GRAY, x + 5, rowBottom + 8);
            x += TABLE_COLUMNS[3];
            drawText(content, Integer.toString(row.attended()), PDType1Font.HELVETICA,
                    8, Color.DARK_GRAY, x + 5, rowBottom + 8);
            x += TABLE_COLUMNS[4];
            drawText(content, String.format(Locale.ROOT, "%.1f%%", row.attendanceRate()),
                    PDType1Font.HELVETICA, 8, Color.DARK_GRAY, x + 5, rowBottom + 8);
            x += TABLE_COLUMNS[5];
            drawText(content, Integer.toString(row.certificatesIssued()), PDType1Font.HELVETICA,
                    8, Color.DARK_GRAY, x + 5, rowBottom + 8);

            content.setStrokingColor(new Color(226, 232, 237));
            content.setLineWidth(0.45f);
            content.moveTo(MARGIN, rowBottom);
            content.lineTo(MARGIN + pageTableWidth(), rowBottom);
            content.stroke();
            rowTop = rowBottom;
            index++;
            rowNumber++;
        }
        if (rows.isEmpty()) {
            drawText(content, "Tidak ada data seminar sesuai filter yang diterapkan.",
                    PDType1Font.HELVETICA, 9, Color.DARK_GRAY, MARGIN + 8, rowTop - 16);
        }
        drawText(content, "Halaman " + pageNumber,
                PDType1Font.HELVETICA, 7, Color.DARK_GRAY, MARGIN, 20);
        return index;
    }

    private void drawLegendItem(
            PDPageContentStream content, String label, Color color, float x, float y) throws IOException {
        content.setNonStrokingColor(color);
        content.addRect(x, y - 2, 7, 7);
        content.fill();
        drawText(content, label, PDType1Font.HELVETICA, 7, Color.DARK_GRAY, x + 10, y - 1);
    }

    private void drawText(
            PDPageContentStream content, String value, PDFont font, float size,
            Color color, float x, float y) throws IOException {
        content.beginText();
        content.setFont(font, size);
        content.setNonStrokingColor(color);
        content.newLineAtOffset(x, y);
        content.showText(toPdfText(value));
        content.endText();
    }

    private void drawCenteredText(
            PDPageContentStream content, String text, PDFont font, float size,
            Color color, float centerX, float baselineY) throws IOException {
        float textWidth = font.getStringWidth(toPdfText(text)) * size / 1000f;
        drawText(content, text, font, size, color, centerX - textWidth / 2, baselineY);
    }

    private List<String> wrapText(String value, PDFont font, float size, float maxWidth)
            throws IOException {
        List<String> lines = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : toPdfText(value).split("\\s+")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            float textWidth = font.getStringWidth(candidate) * size / 1000f;
            if (!line.isEmpty() && textWidth > maxWidth) {
                lines.add(line.toString());
                line.setLength(0);
                line.append(word);
            } else {
                line.setLength(0);
                line.append(candidate);
            }
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }

    private String clipText(String value, float maxWidth) throws IOException {
        String text = toPdfText(value);
        PDFont font = PDType1Font.HELVETICA;
        float size = 8;
        while (!text.isEmpty() && font.getStringWidth(text) * size / 1000f > maxWidth) {
            text = text.substring(0, text.length() - 1);
        }
        return text.equals(toPdfText(value)) ? text : text + "...";
    }

    private String periodLabel(SeminarReportService.ReportFilter filter) {
        String month = filter.month() == null ? "Semua Bulan"
                : Month.of(filter.month()).getDisplayName(java.time.format.TextStyle.FULL, new Locale("id", "ID"));
        String year = filter.year() == null ? "Semua Tahun" : filter.year().toString();
        return month + " " + year;
    }

    private String seminarFilterLabel(SeminarReportService.ReportSnapshot report) {
        return report.seminarFilterName() == null ? "Semua Seminar" : report.seminarFilterName();
    }

    private String facultyFilterLabel(SeminarReportService.ReportFilter filter) {
        return filter.faculty() == null ? "Semua Fakultas" : filter.faculty();
    }

    private float pageTableWidth() {
        float width = 0;
        for (float column : TABLE_COLUMNS) {
            width += column;
        }
        return width;
    }

    private String toPdfText(String value) {
        String normalized = Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFKD)
                .replaceAll("\\p{M}", "");
        StringBuilder result = new StringBuilder();
        for (int index = 0; index < normalized.length(); index++) {
            char character = normalized.charAt(index);
            if (character >= 32 && character <= 126) {
                result.append(character);
            } else if (Character.isWhitespace(character)) {
                result.append(' ');
            } else {
                result.append('?');
            }
        }
        return result.toString().trim();
    }
}
