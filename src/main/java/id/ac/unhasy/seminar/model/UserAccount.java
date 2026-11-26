package id.ac.unhasy.seminar.model;

public record UserAccount(
        String username,
        UserRole role,
        String participantId,
        String passwordSalt,
        String passwordHash) {

    public UserAccount {
        requireValue(username, "Username");
        if (role == null) {
            throw new IllegalArgumentException("Peran akun wajib diisi.");
        }
        if (role == UserRole.STUDENT) {
            requireValue(participantId, "ID peserta");
        }
        requireValue(passwordSalt, "Salt password");
        requireValue(passwordHash, "Hash password");
    }

    private static void requireValue(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " wajib diisi.");
        }
    }
}
