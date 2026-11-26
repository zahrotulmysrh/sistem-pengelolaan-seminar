package id.ac.unhasy.seminar.ui.admin;

import id.ac.unhasy.seminar.model.Seminar;

import javax.swing.table.AbstractTableModel;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.List;

public class SeminarTableModel extends AbstractTableModel {
    private static final String[] COLUMNS = {
            "No", "Poster", "Nama Seminar", "Tanggal & Waktu", "Lokasi", "Status", "Aksi"
    };
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.forLanguageTag("id-ID"));
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private List<Seminar> seminars = List.of();

    public void setSeminars(List<Seminar> seminars) {
        this.seminars = List.copyOf(seminars);
        fireTableDataChanged();
    }

    public Seminar getSeminarAt(int row) {
        return seminars.get(row);
    }

    @Override
    public int getRowCount() {
        return seminars.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return columnIndex == 1 ? Seminar.class : Object.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Seminar seminar = seminars.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> rowIndex + 1;
            case 1 -> seminar;
            case 2 -> seminar.title();
            case 3 -> formatDateAndTime(seminar);
            case 4 -> seminar.location();
            case 5 -> seminar.status().getLabel();
            case 6 -> seminar;
            default -> throw new IndexOutOfBoundsException("Kolom tidak valid: " + columnIndex);
        };
    }

    private String formatDateAndTime(Seminar seminar) {
        String dateAndTime = DATE_FORMAT.format(seminar.date());
        if (seminar.startTime() != null) {
            dateAndTime += ", " + TIME_FORMAT.format(seminar.startTime());
            if (seminar.endTime() != null) {
                dateAndTime += " - " + TIME_FORMAT.format(seminar.endTime());
            }
        }
        return dateAndTime;
    }
}
