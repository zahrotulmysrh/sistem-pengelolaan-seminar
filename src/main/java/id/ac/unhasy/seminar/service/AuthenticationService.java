package id.ac.unhasy.seminar.service;

import id.ac.unhasy.seminar.data.ParticipantRepository;
import id.ac.unhasy.seminar.data.UserAccountRepository;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.UserAccount;
import id.ac.unhasy.seminar.model.UserRole;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;

public final class AuthenticationService {
    private static final int ITERATIONS = 210_000;
    private static final int KEY_LENGTH = 256;
    private static final int SALT_LENGTH = 16;
    private static final int MINIMUM_PASSWORD_LENGTH = 8;

    private final UserAccountRepository accountRepository;
    private final ParticipantRepository participantRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthenticationService(
            UserAccountRepository accountRepository, ParticipantRepository participantRepository) {
        this.accountRepository = accountRepository;
        this.participantRepository = participantRepository;
    }

    public synchronized void createInitialAdmin(String username, char[] password) {
        if (accountRepository.findAll().stream().anyMatch(account -> account.role() == UserRole.ADMIN)) {
            throw new IllegalStateException("Akun Admin sudah tersedia.");
        }
        validateCredentials(username, password);
        String normalizedUsername = username.trim().toLowerCase(Locale.ROOT);
        boolean conflictsWithStudentIdentity = participantRepository.findAllParticipants().stream()
                .anyMatch(participant -> participant.identityNumber().equalsIgnoreCase(normalizedUsername));
        if (conflictsWithStudentIdentity) {
            throw new IllegalArgumentException("Username Admin tidak boleh sama dengan NIM peserta.");
        }
        accountRepository.save(createAccount(normalizedUsername, UserRole.ADMIN, null, password));
    }

    public synchronized void registerStudent(
            String username, String name, String nim, String faculty, String studyProgram,
            String email, char[] password) {
        validateCredentials(username, password);
        String normalizedUsername = username.trim().toLowerCase(Locale.ROOT);
        if (accountRepository.findByUsername(normalizedUsername).isPresent()) {
            throw new IllegalArgumentException("Username sudah digunakan.");
        }
        String normalizedNim = nim == null ? "" : nim.trim().toLowerCase(Locale.ROOT);
        boolean nimConflictsWithAccount = accountRepository.findAll().stream()
                .anyMatch(account -> account.username().equalsIgnoreCase(normalizedNim));
        if (nimConflictsWithAccount) {
            throw new IllegalArgumentException("NIM sudah digunakan sebagai username akun lain.");
        }

        String participantId = UUID.randomUUID().toString();
        Participant participant = new Participant(
                participantId, name.trim(), nim.trim(), faculty.trim(), studyProgram.trim(), email.trim());
        participantRepository.createParticipant(participant);
        try {
            accountRepository.save(createAccount(
                    normalizedUsername, UserRole.STUDENT, participantId, password));
        } catch (RuntimeException exception) {
            try {
                participantRepository.deleteParticipant(participantId);
            } catch (RuntimeException rollbackException) {
                exception.addSuppressed(rollbackException);
            }
            throw exception;
        }
    }

    public UserAccount authenticate(String usernameOrNim, char[] password, UserRole selectedRole) {
        if (usernameOrNim == null || usernameOrNim.isBlank()
                || password == null || password.length == 0 || selectedRole == null) {
            return null;
        }
        String login = usernameOrNim.trim().toLowerCase(Locale.ROOT);
        UserAccount account = accountRepository.findByUsername(login)
                .filter(candidate -> candidate.role() == selectedRole)
                .orElseGet(() -> selectedRole == UserRole.STUDENT
                        ? accountRepository.findAll().stream()
                                .filter(candidate -> candidate.role() == UserRole.STUDENT)
                                .filter(candidate -> participantRepository.findAllParticipants().stream()
                                        .anyMatch(participant -> participant.id().equals(candidate.participantId())
                                                && participant.identityNumber().equalsIgnoreCase(login)))
                                .findFirst().orElse(null)
                        : null);
        if (account == null) {
            return null;
        }
        byte[] expected = Base64.getDecoder().decode(account.passwordHash());
        byte[] actual = derive(password, Base64.getDecoder().decode(account.passwordSalt()));
        return MessageDigest.isEqual(expected, actual) ? account : null;
    }

    public boolean hasAdminAccount() {
        return accountRepository.findAll().stream().anyMatch(account -> account.role() == UserRole.ADMIN);
    }

    private UserAccount createAccount(
            String username, UserRole role, String participantId, char[] password) {
        byte[] salt = new byte[SALT_LENGTH];
        secureRandom.nextBytes(salt);
        byte[] hash = derive(password, salt);
        return new UserAccount(
                username.trim().toLowerCase(Locale.ROOT),
                role,
                participantId,
                Base64.getEncoder().encodeToString(salt),
                Base64.getEncoder().encodeToString(hash));
    }

    private byte[] derive(char[] password, byte[] salt) {
        PBEKeySpec specification = new PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(specification).getEncoded();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Tidak dapat memverifikasi password.", exception);
        } finally {
            specification.clearPassword();
        }
    }

    private void validateCredentials(String username, char[] password) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username wajib diisi.");
        }
        if (password == null || password.length < MINIMUM_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password harus memiliki minimal 8 karakter.");
        }
    }
}
