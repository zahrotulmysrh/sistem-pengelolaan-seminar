package id.ac.unhasy.seminar.data;

import id.ac.unhasy.seminar.model.UserAccount;
import id.ac.unhasy.seminar.model.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FileUserAccountRepositoryTest {
    @Test
    void persistsAccountRecordsAcrossRepositoryInstances(@TempDir Path directory) {
        UserAccount expected = new UserAccount(
                "student", UserRole.STUDENT, "participant-1",
                Base64.getEncoder().encodeToString(new byte[]{1, 2, 3}),
                Base64.getEncoder().encodeToString(new byte[]{4, 5, 6}));

        new FileUserAccountRepository(directory).save(expected);

        assertEquals(expected, new FileUserAccountRepository(directory)
                .findByUsername("STUDENT").orElseThrow());
    }
}
