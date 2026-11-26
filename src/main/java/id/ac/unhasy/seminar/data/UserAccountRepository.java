package id.ac.unhasy.seminar.data;

import id.ac.unhasy.seminar.model.UserAccount;

import java.util.List;
import java.util.Optional;

public interface UserAccountRepository {
    List<UserAccount> findAll();

    Optional<UserAccount> findByUsername(String username);

    void save(UserAccount account);

    void deleteByUsername(String username);
}
