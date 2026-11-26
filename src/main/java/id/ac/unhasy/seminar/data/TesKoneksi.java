package id.ac.unhasy.seminar.data;

import java.sql.Connection;

public class TesKoneksi {
    public static void main(String[] args) {
        try (Connection c = KoneksiDB.getConnection()) {
            System.out.println("BERHASIL tersambung ke: " + c.getCatalog());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}