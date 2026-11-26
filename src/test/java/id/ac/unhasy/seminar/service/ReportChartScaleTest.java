package id.ac.unhasy.seminar.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReportChartScaleTest {
    @Test
    void selectsReadableIntegerTicksForSmallAndLargeParticipantCounts() {
        assertEquals(new ReportChartScale(1, 1), ReportChartScale.forMaximum(1));
        assertEquals(new ReportChartScale(3, 1), ReportChartScale.forMaximum(3));
        assertEquals(new ReportChartScale(16, 4), ReportChartScale.forMaximum(15));
        assertEquals(new ReportChartScale(100, 25), ReportChartScale.forMaximum(100));
        assertEquals(new ReportChartScale(0, 0), ReportChartScale.forMaximum(0));
        assertThrows(IllegalArgumentException.class, () -> ReportChartScale.forMaximum(-1));
    }
}
