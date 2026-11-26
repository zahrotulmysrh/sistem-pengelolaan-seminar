package id.ac.unhasy.seminar.service;

public record ReportChartScale(int maximum, int step) {
    public static ReportChartScale forMaximum(int dataMaximum) {
        if (dataMaximum < 0) {
            throw new IllegalArgumentException("Nilai grafik tidak boleh negatif.");
        }
        if (dataMaximum == 0) {
            return new ReportChartScale(0, 0);
        }
        int step = Math.max(1, (int) Math.ceil(dataMaximum / 4d));
        int maximum = ((dataMaximum + step - 1) / step) * step;
        return new ReportChartScale(maximum, step);
    }

    public int tickCount() {
        return step == 0 ? 1 : maximum / step + 1;
    }
}
