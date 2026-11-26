package id.ac.unhasy.seminar.data;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class KoneksiDB {
    private static final String URL  = "jdbc:mysql://localhost:3306/db_seminar";
    private static final String USER = "root";
    private static final String PASS = "";   // XAMPP biasanya kosong

    private KoneksiDB() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }
}
