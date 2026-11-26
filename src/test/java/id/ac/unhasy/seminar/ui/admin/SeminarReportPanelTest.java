package id.ac.unhasy.seminar.ui.admin;

import id.ac.unhasy.seminar.data.CertificateRepository;
import id.ac.unhasy.seminar.data.ParticipantRepository;
import id.ac.unhasy.seminar.data.SeminarRepository;
import id.ac.unhasy.seminar.model.CertificateRecord;
import id.ac.unhasy.seminar.model.CertificateTemplate;
import id.ac.unhasy.seminar.model.AttendanceStatus;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.ParticipantRegistration;
import id.ac.unhasy.seminar.model.Seminar;
import id.ac.unhasy.seminar.model.SeminarStatus;
import id.ac.unhasy.seminar.service.SeminarReportService.ReportSnapshot;
import org.junit.jupiter.api.Test;

import javax.swing.JPanel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeminarReportPanelTest {
    @Test
    void switchesToCompactLayoutWithoutClippingFiltersChartsOrTable() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SeminarReportPanel panel = new SeminarReportPanel(
                    new TestSeminarRepository(),
                    new TestParticipantRepository(),
                    new TestCertificateRepository());
            panel.updateResponsiveLayout(820);
            panel.setSize(820, 700);
            panel.doLayout();

            JScrollPane pageScroll = (JScrollPane) panel.getComponent(0);
            JPanel content = (JPanel) pageScroll.getViewport().getView();
            content.setSize(820, 1400);
            content.doLayout();
            for (Component component : content.getComponents()) {
                Rectangle bounds = component.getBounds();
                assertTrue(bounds.x >= 28 && bounds.x + bounds.width <= 792,
                        "Komponen halaman harus berada dalam lebar viewport 820px.");
            }
            assertInstanceOf(Scrollable.class, content);
            assertTrue(((Scrollable) content).getScrollableTracksViewportWidth());

            JPanel header = (JPanel) content.getComponent(0);
            BorderLayout headerLayout = (BorderLayout) header.getLayout();
            assertEquals(BorderLayout.SOUTH, headerLayout.getConstraints(header.getComponent(1)));

            JPanel cards = field(panel, "summaryCards", JPanel.class);
            GridLayout cardsLayout = (GridLayout) cards.getLayout();
            assertEquals(2, cardsLayout.getRows());
            assertEquals(2, cardsLayout.getColumns());

            JPanel filterCard = field(panel, "filterCard", JPanel.class);
            JPanel filterControls = field(panel, "filterControls", JPanel.class);
            filterCard.doLayout();
            filterControls.doLayout();
            assertTrue(filterControls.getWidth() <= filterCard.getWidth());
            for (Component component : filterControls.getComponents()) {
                Rectangle bounds = component.getBounds();
                assertTrue(bounds.x >= 0 && bounds.x + bounds.width <= filterControls.getWidth(),
                        "Kontrol filter tidak boleh terpotong di mode compact.");
            }

            JPanel charts = field(panel, "charts", JPanel.class);
            GridLayout chartsLayout = (GridLayout) charts.getLayout();
            assertEquals(2, chartsLayout.getRows());
            assertEquals(1, chartsLayout.getColumns());

            JTable table = field(panel, "table", JTable.class);
            int preferredTableWidth = 0;
            for (int index = 0; index < table.getColumnModel().getColumnCount(); index++) {
                preferredTableWidth += table.getColumnModel().getColumn(index).getPreferredWidth();
            }
            assertTrue(preferredTableWidth <= 735,
                    "Kolom mode compact harus muat pada ruang laporan 764px.");
            assertEquals(JTable.AUTO_RESIZE_ALL_COLUMNS, table.getAutoResizeMode());

            panel.updateResponsiveLayout(1100);
            assertEquals(4, ((GridLayout) cards.getLayout()).getColumns());
            assertTrue(charts.getLayout() instanceof java.awt.GridBagLayout);
            assertEquals(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS, table.getAutoResizeMode());
            assertEquals(BorderLayout.EAST,
                    ((BorderLayout) header.getLayout()).getConstraints(header.getComponent(1)));
        });
    }

    @Test
    void applyingFiltersUpdatesCardsChartsAndTableFromTheSameData() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SeminarReportPanel panel = new SeminarReportPanel(
                    new TestSeminarRepository(),
                    new TestParticipantRepository(),
                    new TestCertificateRepository());
            JComboBox<?> seminarFilter = field(panel, "seminarFilter", JComboBox.class);
            JComboBox<?> facultyFilter = field(panel, "facultyFilter", JComboBox.class);
            JComboBox<?> monthFilter = field(panel, "monthFilter", JComboBox.class);
            JComboBox<?> yearFilter = field(panel, "yearFilter", JComboBox.class);
            JButton applyButton = field(panel, "applyFilterButton", JButton.class);
            assertEquals(0, monthFilter.getSelectedIndex());
            assertEquals(0, yearFilter.getSelectedIndex());
            ReportSnapshot initialReport = field(panel, "currentReport", ReportSnapshot.class);
            assertEquals(2, initialReport.rows().size());
            assertEquals(3, initialReport.totalRegistrants());
            seminarFilter.setSelectedIndex(0);
            facultyFilter.setSelectedIndex(0);
            monthFilter.setSelectedIndex(0);
            yearFilter.setSelectedIndex(0);
            applyButton.doClick();

            ReportSnapshot allSeminars = field(panel, "currentReport", ReportSnapshot.class);
            assertEquals(2, allSeminars.rows().size());
            assertEquals(3, allSeminars.totalRegistrants());
            assertEquals(2, allSeminars.totalAttended());
            assertEquals(1, allSeminars.certificatesIssued());
            assertEquals("2", field(panel, "seminarCount", JLabel.class).getText());
            assertEquals(2, field(panel, "table", JTable.class).getRowCount());

            seminarFilter.setSelectedIndex(2);
            applyButton.doClick();

            ReportSnapshot oneSeminar = field(panel, "currentReport", ReportSnapshot.class);
            assertEquals(1, oneSeminar.rows().size());
            assertEquals(2, oneSeminar.totalRegistrants());
            assertEquals(1, oneSeminar.totalAttended());
            assertEquals(1, oneSeminar.certificatesIssued());
            assertEquals("1", field(panel, "seminarCount", JLabel.class).getText());
            assertEquals("2", field(panel, "registrantCount", JLabel.class).getText());
            assertEquals("50,0%", field(panel, "attendanceRate", JLabel.class).getText());
            assertEquals("1", field(panel, "certificateCount", JLabel.class).getText());
            assertEquals(1, field(panel, "table", JTable.class).getRowCount());

            Object barChart = field(panel, "barChart", Object.class);
            assertEquals(oneSeminar.facultyStats(), field(barChart, "stats", List.class));
            Object donutChart = field(panel, "donutChart", Object.class);
            assertEquals(oneSeminar.attendanceSegments(), field(donutChart, "segments", List.class));
        });
    }

    private <T> T field(Object instance, String name, Class<T> type) {
        try {
            java.lang.reflect.Field field = instance.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return type.cast(field.get(instance));
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Field laporan tidak ditemukan: " + name, exception);
        }
    }

    private static final class TestSeminarRepository implements SeminarRepository {
        private final List<Seminar> seminars = List.of(
                new Seminar("seminar-1", "Seminar Teknologi", "Fakultas Teknologi Informasi",
                        LocalDate.of(2026, 11, 25), "Aula", 0, SeminarStatus.COMPLETED, null),
                new Seminar("seminar-2", "Seminar Agama", "Fakultas Agama Islam",
                        LocalDate.of(2026, 12, 3), "Aula", 0, SeminarStatus.COMPLETED, null));

        @Override
        public List<Seminar> findAll() {
            return seminars;
        }

        @Override
        public void save(Seminar seminar) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void update(Seminar seminar) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void deleteById(String seminarId) {
            throw new UnsupportedOperationException();
        }
    }

    private static final class TestParticipantRepository implements ParticipantRepository {
        private final List<Participant> participants = List.of(
                new Participant("p1", "Peserta Satu", "NIM-1", "Fakultas Teknologi Informasi",
                        "Informatika", "p1@example.invalid"),
                new Participant("p2", "Peserta Dua", "NIM-2", "Fakultas Teknologi Informasi",
                        "Informatika", "p2@example.invalid"),
                new Participant("p3", "Peserta Tiga", "NIM-3", "Fakultas Agama Islam",
                        "PAI", "p3@example.invalid"));
        private final List<ParticipantRegistration> registrations = List.of(
                new ParticipantRegistration("r1", "seminar-1", "p1",
                        LocalDateTime.of(2026, 11, 1, 9, 0), AttendanceStatus.PRESENT),
                new ParticipantRegistration("r2", "seminar-1", "p2",
                        LocalDateTime.of(2026, 11, 2, 9, 0), AttendanceStatus.ABSENT),
                new ParticipantRegistration("r3", "seminar-2", "p3",
                        LocalDateTime.of(2026, 11, 3, 9, 0), AttendanceStatus.PRESENT));

        @Override
        public List<Participant> findAllParticipants() {
            return participants;
        }

        @Override
        public List<ParticipantRegistration> findAllRegistrations() {
            return registrations;
        }

        @Override
        public void createParticipant(Participant participant) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void deleteParticipant(String participantId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public ParticipantRegistration register(String seminarId, Participant participant, LocalDateTime time) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void updateRegistration(ParticipantRegistration registration) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void deleteRegistration(String registrationId) {
            throw new UnsupportedOperationException();
        }
    }

    private static final class TestCertificateRepository implements CertificateRepository {
        private final List<CertificateRecord> certificates = List.of(new CertificateRecord(
                "CERT-TEST-001", "r1", "p1", "seminar-1",
                LocalDateTime.of(2026, 11, 25, 12, 0), "certificate.pdf"));

        @Override
        public List<CertificateRecord> findAll() {
            return certificates;
        }

        @Override
        public Optional<CertificateRecord> findByRegistrationId(String registrationId) {
            return Optional.empty();
        }

        @Override
        public String nextCertificateNumber(int year) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void save(CertificateRecord certificate) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CertificateTemplate findTemplate(String seminarId) {
            return new CertificateTemplate(seminarId, null, 50, 84, 16);
        }

        @Override
        public CertificateTemplate saveTemplate(
                String seminarId, boolean useSystemTemplate, Path imageSource,
                int textXPercent, int textYPercent, int fontSize) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Path getCertificatesDirectory() {
            return Path.of(".");
        }
    }
}
