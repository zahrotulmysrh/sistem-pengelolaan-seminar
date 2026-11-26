package id.ac.unhasy.seminar.service;

import id.ac.unhasy.seminar.data.ParticipantRepository;
import id.ac.unhasy.seminar.data.UserAccountRepository;
import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.ParticipantRegistration;
import id.ac.unhasy.seminar.model.UserAccount;
import id.ac.unhasy.seminar.model.UserRole;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthenticationServiceTest {
    @Test
    void createsRoleSpecificAccountsAndAuthenticatesStudentByUsernameOrNim() {
        InMemoryAccounts accounts = new InMemoryAccounts();
        InMemoryParticipants participants = new InMemoryParticipants();
        AuthenticationService service = new AuthenticationService(accounts, participants);

        service.createInitialAdmin("admin", "admin-password".toCharArray());
        service.registerStudent("student01", "Mahasiswa Contoh", "NIM-001",
                "Fakultas Sains", "Informatika", "student@example.invalid",
                "student-password".toCharArray());

        UserAccount student = service.authenticate(
                "NIM-001", "student-password".toCharArray(), UserRole.STUDENT);
        assertTrue(service.hasAdminAccount());
        assertEquals(UserRole.STUDENT, student.role());
        assertEquals("student01", service.authenticate(
                "student01", "student-password".toCharArray(), UserRole.STUDENT).username());
        assertEquals(UserRole.ADMIN, service.authenticate(
                "admin", "admin-password".toCharArray(), UserRole.ADMIN).role());
        assertNull(service.authenticate("admin", "admin-password".toCharArray(), UserRole.STUDENT));
        assertNull(service.authenticate("student01", "wrong-password".toCharArray(), UserRole.STUDENT));

        Participant linkedProfile = participants.findAllParticipants().get(0);
        assertEquals(student.participantId(), linkedProfile.id());
        assertNotEquals("student-password", accounts.findByUsername("student01").orElseThrow().passwordHash());
    }

    @Test
    void rejectsDuplicateNimAndDoesNotCreateAnAccountForIt() {
        InMemoryAccounts accounts = new InMemoryAccounts();
        InMemoryParticipants participants = new InMemoryParticipants();
        AuthenticationService service = new AuthenticationService(accounts, participants);
        service.registerStudent("first", "Mahasiswa Satu", "NIM-001",
                "Fakultas Sains", "Informatika", "first@example.invalid",
                "first-password".toCharArray());

        assertThrows(IllegalArgumentException.class, () -> service.registerStudent(
                "second", "Mahasiswa Dua", "NIM-001", "Fakultas Sains",
                "Informatika", "second@example.invalid", "second-password".toCharArray()));
        assertTrue(accounts.findByUsername("second").isEmpty());
        assertEquals(1, participants.findAllParticipants().size());
    }

    private static final class InMemoryAccounts implements UserAccountRepository {
        private final List<UserAccount> accounts = new ArrayList<>();

        @Override
        public List<UserAccount> findAll() {
            return List.copyOf(accounts);
        }

        @Override
        public Optional<UserAccount> findByUsername(String username) {
            return accounts.stream()
                    .filter(account -> account.username().equalsIgnoreCase(username))
                    .findFirst();
        }

        @Override
        public void save(UserAccount account) {
            if (findByUsername(account.username()).isPresent()) {
                throw new IllegalArgumentException("Username sudah digunakan.");
            }
            accounts.add(account);
        }

        @Override
        public void deleteByUsername(String username) {
            accounts.removeIf(account -> account.username().equalsIgnoreCase(username));
        }
    }

    private static final class InMemoryParticipants implements ParticipantRepository {
        private final List<Participant> participants = new ArrayList<>();

        @Override
        public List<Participant> findAllParticipants() {
            return List.copyOf(participants);
        }

        @Override
        public List<ParticipantRegistration> findAllRegistrations() {
            return List.of();
        }

        @Override
        public void createParticipant(Participant participant) {
            if (participants.stream().anyMatch(existing ->
                    existing.identityNumber().equalsIgnoreCase(participant.identityNumber()))) {
                throw new IllegalArgumentException("NIM sudah digunakan.");
            }
            participants.add(participant);
        }

        @Override
        public void deleteParticipant(String participantId) {
            participants.removeIf(participant -> participant.id().equals(participantId));
        }

        @Override
        public ParticipantRegistration register(
                String seminarId, Participant participant, LocalDateTime registeredAt) {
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
}
