package id.ac.unhasy.seminar.ui.admin;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.Dimension;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CertificateManagementPanelTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void prefersDownloadsAndFallsBackToDocumentsOrDefaultFolder() throws Exception {
        Path home = Files.createDirectory(temporaryDirectory.resolve("home"));
        Path documents = Files.createDirectory(home.resolve("Documents"));
        Path downloads = Files.createDirectory(home.resolve("Downloads"));
        Path defaultDirectory = Files.createDirectory(temporaryDirectory.resolve("default"));

        assertEquals(downloads,
                CertificateManagementPanel.resolveInitialTemplateDirectory(home, defaultDirectory));

        Files.delete(downloads);
        assertEquals(documents,
                CertificateManagementPanel.resolveInitialTemplateDirectory(home, defaultDirectory));

        Files.delete(documents);
        assertEquals(defaultDirectory,
                CertificateManagementPanel.resolveInitialTemplateDirectory(home, defaultDirectory));
    }

    @Test
    void fitsLandscapePreviewWithoutCroppingOrDistortingItsRatio() {
        Dimension scaled = CertificateManagementPanel.fitPreviewImage(
                new Dimension(1280, 905), new Dimension(800, 500));

        assertTrue(scaled.width <= 800);
        assertTrue(scaled.height <= 500);
        assertTrue(Math.abs(scaled.width / (double) scaled.height - 1280d / 905d) < 0.002);

        Dimension unchanged = CertificateManagementPanel.fitPreviewImage(
                new Dimension(800, 566), new Dimension(1200, 900));
        assertEquals(new Dimension(800, 566), unchanged);
    }

    @Test
    void rejectsInvalidPreviewDimensions() {
        assertThrows(IllegalArgumentException.class, () ->
                CertificateManagementPanel.fitPreviewImage(
                        new Dimension(0, 100), new Dimension(800, 500)));
    }
}
