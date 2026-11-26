package id.ac.unhasy.seminar.service;

import id.ac.unhasy.seminar.model.CertificateTemplate;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.ui.common.Theme;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CertificatePdfService {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMMM yyyy", new Locale("id", "ID"));
    private static final Color INK = Theme.NAVY;
    private static final Color GOLD = Theme.GOLD;

    public byte[] createPdf(
            Participant participant,
            Seminar seminar,
            String certificateNumber,
            CertificateTemplate template) {
        PDRectangle pageSize = new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth());
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(pageSize);
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                drawBackground(content, document, pageSize, template);
                drawCertificateText(
                        content, document, participant, seminar, certificateNumber, template, pageSize);
            }
            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Gagal membuat PDF sertifikat.", exception);
        }
    }

    public BufferedImage renderPreview(byte[] pdfBytes) {
        try (PDDocument document = PDDocument.load(new ByteArrayInputStream(pdfBytes))) {
            return new PDFRenderer(document).renderImageWithDPI(0, 110, ImageType.RGB);
        } catch (IOException exception) {
            throw new IllegalStateException("Gagal menampilkan preview sertifikat.", exception);
        }
    }

    private void drawBackground(
            PDPageContentStream content, PDDocument document, PDRectangle pageSize,
            CertificateTemplate template) throws IOException {
        float width = pageSize.getWidth();
        float height = pageSize.getHeight();
        content.setNonStrokingColor(Color.WHITE);
        content.addRect(0, 0, width, height);
        content.fill();

        if (!template.usesSystemTemplate()) {
            File imageFile = new File(template.imagePath());
            if (!imageFile.isFile()) {
                throw new IOException("File desain sertifikat tidak ditemukan: " + template.imagePath());
            }
            PDImageXObject image = PDImageXObject.createFromFileByContent(imageFile, document);
            float scale = Math.min(width / image.getWidth(), height / image.getHeight());
            float imageWidth = image.getWidth() * scale;
            float imageHeight = image.getHeight() * scale;
            content.drawImage(image, (width - imageWidth) / 2, (height - imageHeight) / 2,
                    imageWidth, imageHeight);
            return;
        }

        content.setStrokingColor(Theme.NAVY);
        content.setLineWidth(3.2f);
        content.addRect(20, 20, width - 40, height - 40);
        content.stroke();
        content.setStrokingColor(Theme.GOLD);
        content.setLineWidth(1.1f);
        content.addRect(31, 31, width - 62, height - 62);
        content.stroke();
        drawCornerAccents(content, width, height);
    }

    private void drawCertificateText(
            PDPageContentStream content,
            PDDocument document,
            Participant participant,
            Seminar seminar,
            String certificateNumber,
            CertificateTemplate template,
            PDRectangle pageSize) throws IOException {
        if (template.usesSystemTemplate()) {
            drawSystemCertificateText(
                    content, document, participant, seminar, certificateNumber, template, pageSize);
            return;
        }
        drawCustomCertificateText(content, participant, seminar, certificateNumber, template, pageSize);
    }

    private void drawSystemCertificateText(
            PDPageContentStream content,
            PDDocument document,
            Participant participant,
            Seminar seminar,
            String certificateNumber,
            CertificateTemplate template,
            PDRectangle pageSize) throws IOException {
        float width = pageSize.getWidth();
        float height = pageSize.getHeight();
        float centerX = width * template.textXPercent() / 100f;
        float scale = Math.max(0.85f, Math.min(1.15f, template.fontSize() / 16f));
        float verticalOffset = (template.textYPercent() - 84) * 1.2f;
        float sideSpace = Math.min(centerX - 42, width - centerX - 42);
        float maxWidth = Math.max(100, Math.min(width - 130, sideSpace * 2));

        drawCenteredText(content, "UNIVERSITAS HASYIM ASY'ARI",
                PDType1Font.HELVETICA_BOLD, 14, INK, width / 2, height - 47, width - 110);
        drawCenteredText(content, "TEBUIRENG - JOMBANG",
                PDType1Font.HELVETICA, 8.5f, INK, width / 2, height - 63, width - 110);
        drawLogo(content, document, width / 2, height - 143);

        drawCenteredText(content, "SERTIFIKAT",
                PDType1Font.HELVETICA_BOLD, 32 * scale, INK,
                centerX, height - 190 + verticalOffset, maxWidth);
        drawRule(content, centerX - 68, centerX + 68, height - 204 + verticalOffset, GOLD, 2.2f);

        float y = height - 229 + verticalOffset;
        drawCenteredText(content, "Diberikan kepada",
                PDType1Font.HELVETICA, 12 * scale, INK, centerX, y, maxWidth);
        y -= 37 * scale;
        y = drawCenteredText(content, participant.name(),
                PDType1Font.HELVETICA_BOLD, 28 * scale, INK, centerX, y, maxWidth - 30);
        drawRule(content, centerX - 105, centerX + 105, y - 2, GOLD, 1.1f);
        y -= 20 * scale;
        y = drawCenteredText(content, "NIM/NIK: " + participant.identityNumber(),
                PDType1Font.HELVETICA, 11 * scale, INK, centerX, y, maxWidth);
        y -= 17 * scale;
        y = drawCenteredText(content, "Dengan penuh apresiasi atas partisipasinya sebagai peserta",
                PDType1Font.HELVETICA, 11 * scale, INK, centerX, y, maxWidth);
        y -= 19 * scale;
        y = drawCenteredText(content, seminar.title(),
                PDType1Font.HELVETICA_BOLD, 19 * scale, INK, centerX, y, maxWidth);
        y -= 9 * scale;
        y = drawCenteredText(content, "yang diselenggarakan pada " + seminar.date().format(DATE_FORMAT),
                PDType1Font.HELVETICA, 11 * scale, INK, centerX, y, maxWidth);
        y -= 13 * scale;
        drawCenteredText(content, "Nomor Sertifikat: " + certificateNumber,
                PDType1Font.HELVETICA_BOLD, 10.5f * scale, INK, centerX, y, maxWidth);

        float signatureCenter = width * 0.77f;
        drawCenteredText(content, "Jombang, " + seminar.date().format(DATE_FORMAT),
                PDType1Font.HELVETICA, 9, INK, signatureCenter, 100, 220);
        drawCenteredText(content, "Ketua Panitia",
                PDType1Font.HELVETICA, 10, INK, signatureCenter, 84, 220);
        drawRule(content, signatureCenter - 62, signatureCenter + 62, 65, INK, 0.8f);
        drawCenteredText(content, "Universitas Hasyim Asy'ari",
                PDType1Font.HELVETICA, 8.5f, INK, signatureCenter, 48, 220);
    }

    private void drawCustomCertificateText(
            PDPageContentStream content,
            Participant participant,
            Seminar seminar,
            String certificateNumber,
            CertificateTemplate template,
            PDRectangle pageSize) throws IOException {
        int baseSize = template.fontSize();
        List<TextLine> lines = List.of(
                new TextLine("SERTIFIKAT", PDType1Font.HELVETICA_BOLD, baseSize * 1.65f, GOLD),
                new TextLine("Universitas Hasyim Asy'ari", PDType1Font.HELVETICA, baseSize * 0.9f, INK),
                new TextLine("Dengan ini diberikan kepada", PDType1Font.HELVETICA, baseSize * 0.9f, INK),
                new TextLine(participant.name(), PDType1Font.HELVETICA_BOLD, baseSize * 1.35f, INK),
                new TextLine("NIM/NIK: " + participant.identityNumber(),
                        PDType1Font.HELVETICA, baseSize * 0.82f, INK),
                new TextLine("Atas partisipasinya dalam seminar", PDType1Font.HELVETICA, baseSize * 0.9f, INK),
                new TextLine(seminar.title(), PDType1Font.HELVETICA_BOLD, baseSize, INK),
                new TextLine("Tanggal seminar: " + seminar.date().format(DATE_FORMAT),
                        PDType1Font.HELVETICA, baseSize * 0.88f, INK),
                new TextLine("Nomor Sertifikat: " + certificateNumber,
                        PDType1Font.HELVETICA_BOLD, baseSize * 0.88f, INK));

        float width = pageSize.getWidth();
        float height = pageSize.getHeight();
        float centerX = width * template.textXPercent() / 100f;
        float sideSpace = Math.max(36, Math.min(centerX, width - centerX));
        float maxWidth = Math.min(width - 72, sideSpace * 1.8f);
        List<PlacedText> layout = new ArrayList<>();
        float y = height * template.textYPercent() / 100f;
        for (TextLine line : lines) {
            List<String> wrapped = wrap(line.text(), line.font(), line.fontSize(), maxWidth);
            for (String text : wrapped) {
                float textWidth = line.font().getStringWidth(text) * line.fontSize() / 1000f;
                layout.add(new PlacedText(text, line.font(), line.fontSize(), line.color(),
                        centerX - textWidth / 2, y));
                y -= line.fontSize() * 1.3f;
            }
            y -= baseSize * 0.18f;
        }

        float panelTop = height * template.textYPercent() / 100f + baseSize;
        float panelBottom = y + baseSize * 0.25f;
        if (panelBottom < 42) {
            float shift = 42 - panelBottom;
            for (int i = 0; i < layout.size(); i++) {
                PlacedText placed = layout.get(i);
                layout.set(i, new PlacedText(placed.text(), placed.font(), placed.fontSize(),
                        placed.color(), placed.x(), placed.y() + shift));
            }
            panelTop += shift;
            panelBottom += shift;
        }

        PDExtendedGraphicsState state = new PDExtendedGraphicsState();
        state.setNonStrokingAlphaConstant(0.9f);
        content.saveGraphicsState();
        content.setGraphicsStateParameters(state);
        content.setNonStrokingColor(Color.WHITE);
        content.addRect(
                Math.max(24, centerX - maxWidth / 2 - 16), panelBottom,
                Math.min(maxWidth + 32, width - 48), panelTop - panelBottom);
        content.fill();
        content.restoreGraphicsState();

        for (PlacedText placed : layout) {
            content.beginText();
            content.setFont(placed.font(), placed.fontSize());
            content.setNonStrokingColor(placed.color());
            content.newLineAtOffset(placed.x(), placed.y());
            content.showText(placed.text());
            content.endText();
        }
    }

    private void drawLogo(
            PDPageContentStream content, PDDocument document, float centerX, float centerY) throws IOException {
        try (InputStream logoStream = CertificatePdfService.class.getResourceAsStream("/images/logo.png")) {
            if (logoStream == null) {
                return;
            }
            PDImageXObject logo = PDImageXObject.createFromByteArray(
                    document, logoStream.readAllBytes(), "unhasy-logo");
            float size = 54;
            float scale = Math.min(size / logo.getWidth(), size / logo.getHeight());
            float imageWidth = logo.getWidth() * scale;
            float imageHeight = logo.getHeight() * scale;
            content.drawImage(logo, centerX - imageWidth / 2, centerY - imageHeight / 2,
                    imageWidth, imageHeight);
        }
    }

    private void drawCornerAccents(
            PDPageContentStream content, float width, float height) throws IOException {
        content.setStrokingColor(GOLD);
        content.setLineWidth(1.8f);
        float inset = 38;
        float length = 30;
        content.moveTo(inset, height - inset);
        content.lineTo(inset + length, height - inset);
        content.moveTo(inset, height - inset);
        content.lineTo(inset, height - inset - length);
        content.moveTo(width - inset, height - inset);
        content.lineTo(width - inset - length, height - inset);
        content.moveTo(width - inset, height - inset);
        content.lineTo(width - inset, height - inset - length);
        content.moveTo(inset, inset);
        content.lineTo(inset + length, inset);
        content.moveTo(inset, inset);
        content.lineTo(inset, inset + length);
        content.moveTo(width - inset, inset);
        content.lineTo(width - inset - length, inset);
        content.moveTo(width - inset, inset);
        content.lineTo(width - inset, inset + length);
        content.stroke();
    }

    private void drawRule(
            PDPageContentStream content, float x1, float x2, float y, Color color, float lineWidth)
            throws IOException {
        content.setStrokingColor(color);
        content.setLineWidth(lineWidth);
        content.moveTo(x1, y);
        content.lineTo(x2, y);
        content.stroke();
    }

    private float drawCenteredText(
            PDPageContentStream content,
            String text,
            PDFont font,
            float fontSize,
            Color color,
            float centerX,
            float baselineY,
            float maxWidth) throws IOException {
        List<String> lines = wrap(text, font, fontSize, maxWidth);
        float y = baselineY;
        for (String line : lines) {
            float textWidth = textWidth(font, fontSize, line);
            content.beginText();
            content.setFont(font, fontSize);
            content.setNonStrokingColor(color);
            content.newLineAtOffset(centerX - textWidth / 2, y);
            content.showText(line);
            content.endText();
            y -= fontSize * 1.3f;
        }
        return y;
    }

    private List<String> wrap(String text, PDFont font, float fontSize, float maxWidth) throws IOException {
        String normalized = toPdfText(text);
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : normalized.split("\\s+")) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (!current.isEmpty() && textWidth(font, fontSize, candidate) > maxWidth) {
                result.add(current.toString());
                current.setLength(0);
                current.append(word);
            } else {
                current.setLength(0);
                current.append(candidate);
            }
        }
        if (!current.isEmpty()) {
            result.add(current.toString());
        }
        return result.isEmpty() ? List.of("") : result;
    }

    private float textWidth(PDFont font, float fontSize, String text) throws IOException {
        return font.getStringWidth(text) * fontSize / 1000f;
    }

    private String toPdfText(String value) {
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFKD)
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

    private record TextLine(String text, PDFont font, float fontSize, Color color) {
    }

    private record PlacedText(String text, PDFont font, float fontSize, Color color, float x, float y) {
    }
}
