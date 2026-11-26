package id.ac.unhasy.seminar.data;

import id.ac.unhasy.seminar.model.UserAccount;
import id.ac.unhasy.seminar.model.UserRole;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class MySqlUserAccountRepository implements UserAccountRepository {

    public MySqlUserAccountRepository() {
        importFromFilesIfEmpty();
    }

    @Override
    public List<UserAccount> findAll() {
        List<UserAccount> result = new ArrayList<>();
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM user_account");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(map(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal membaca data akun dari database.", e);
        }
        return result;
    }

    @Override
    public Optional<UserAccount> findByUsername(String username) {
        if (username == null) {
            return Optional.empty();
        }
        String normalized = username.trim().toLowerCase(Locale.ROOT);
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT * FROM user_account WHERE username=?")) {
            ps.setString(1, normalized);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal membaca data akun dari database.", e);
        }
    }

    @Override
    public void save(UserAccount account) {
        if (findByUsername(account.username()).isPresent()) {
            throw new IllegalArgumentException("Username sudah digunakan.");
        }
        try (Connection c = KoneksiDB.getConnection()) {
            insert(c, "INSERT", account);
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menyimpan akun.", e);
        }
    }

    @Override
    public void deleteByUsername(String username) {
        if (username == null) {
            return;
        }
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM user_account WHERE username=?")) {
            ps.setString(1, username.trim().toLowerCase(Locale.ROOT));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menghapus akun.", e);
        }
    }

    private UserAccount map(ResultSet rs) throws SQLException {
        return new UserAccount(
                rs.getString("username"),
                UserRole.valueOf(rs.getString("role")),
                rs.getString("participant_id"),
                rs.getString("password_salt"),
                rs.getString("password_hash"));
    }

    // verb: "INSERT" untuk biasa, "INSERT IGNORE" untuk impor awal.
    private void insert(Connection c, String verb, UserAccount a) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(verb + " INTO user_account "
                + "(username, role, participant_id, password_salt, password_hash) "
                + "VALUES (?,?,?,?,?)")) {
            ps.setString(1, a.username());
            ps.setString(2, a.role().name());
            ps.setString(3, a.participantId());
            ps.setString(4, a.passwordSalt());
            ps.setString(5, a.passwordHash());
            ps.executeUpdate();
        }
    }

    // Sekali jalan: kalau tabel akun masih kosong, salin akun dari file lokal.
    // Peserta harus sudah ada di MySQL (MySqlParticipantRepository dibuat lebih dulu di Main).
    private void importFromFilesIfEmpty() {
        try (Connection c = KoneksiDB.getConnection()) {
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM user_account")) {
                rs.next();
                if (rs.getInt(1) > 0) {
                    return;
                }
            }
            for (UserAccount account : new FileUserAccountRepository().findAll()) {
                insert(c, "INSERT IGNORE", account);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal mengimpor data akun ke database.", e);
        }
    }
}
