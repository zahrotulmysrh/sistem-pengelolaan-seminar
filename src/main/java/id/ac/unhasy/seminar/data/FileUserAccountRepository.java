package id.ac.unhasy.seminar.data;

import id.ac.unhasy.seminar.model.UserAccount;
import id.ac.unhasy.seminar.model.UserRole;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

public final class FileUserAccountRepository implements UserAccountRepository {
    private final Path accountsFile;
    private final List<UserAccount> accounts = new ArrayList<>();

    public FileUserAccountRepository() {
        String appData = System.getenv("APPDATA");
        Path base = appData == null || appData.isBlank()
                ? Path.of(System.getProperty("user.home"), ".sistem-seminar")
                : Path.of(appData, "SistemPengelolaanSeminar");
        accountsFile = base.resolve("files").resolve("accounts.txt");
        initialize(base.resolve("files"));
    }

    FileUserAccountRepository(Path dataDirectory) {
        accountsFile = dataDirectory.resolve("accounts.txt");
        initialize(dataDirectory);
    }

    private void initialize(Path dataDirectory) {
        try {
            Files.createDirectories(dataDirectory);
            load();
        } catch (IOException exception) {
            throw new IllegalStateException("Gagal membuka penyimpanan akun.", exception);
        }
    }

    @Override
    public synchronized List<UserAccount> findAll() {
        return List.copyOf(accounts);
    }

    @Override
    public synchronized Optional<UserAccount> findByUsername(String username) {
        if (username == null) {
            return Optional.empty();
        }
        String normalized = username.trim().toLowerCase(java.util.Locale.ROOT);
        return accounts.stream()
                .filter(account -> account.username().equalsIgnoreCase(normalized))
                .findFirst();
    }

    @Override
    public synchronized void save(UserAccount account) {
        if (findByUsername(account.username()).isPresent()) {
            throw new IllegalArgumentException("Username sudah digunakan.");
        }
        accounts.add(account);
        try {
            persist();
        } catch (IllegalStateException exception) {
            accounts.remove(account);
            throw exception;
        }
    }

    @Override
    public synchronized void deleteByUsername(String username) {
        Optional<UserAccount> existing = findByUsername(username);
        if (existing.isEmpty()) {
            return;
        }
        accounts.remove(existing.get());
        try {
            persist();
        } catch (IllegalStateException exception) {
            accounts.add(existing.get());
            throw exception;
        }
    }

    private void load() throws IOException {
        if (!Files.exists(accountsFile)) {
            return;
        }
        for (String line : Files.readAllLines(accountsFile, StandardCharsets.UTF_8)) {
            if (line.isBlank()) {
                continue;
            }
            String[] values = line.split("\t", -1);
            if (values.length != 5) {
                throw new IOException("Format data akun tidak valid.");
            }
            try {
                accounts.add(new UserAccount(
                        decode(values[0]),
                        UserRole.valueOf(values[1]),
                        values[2].isEmpty() ? null : decode(values[2]),
                        values[3],
                        values[4]));
            } catch (RuntimeException exception) {
                throw new IOException("Data akun tersimpan tidak valid.", exception);
            }
        }
    }

    private void persist() {
        List<String> lines = accounts.stream()
                .map(account -> String.join("\t",
                        encode(account.username()),
                        account.role().name(),
                        account.participantId() == null ? "" : encode(account.participantId()),
                        account.passwordSalt(),
                        account.passwordHash()))
                .toList();
        try {
            Files.write(accountsFile, lines, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE);
        } catch (IOException exception) {
            throw new IllegalStateException("Gagal menyimpan akun.", exception);
        }
    }

    private String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private String decode(String value) {
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }
}
