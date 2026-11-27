package com.civicrise.login.repository;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.civicrise.login.model.UserAccount;
public interface UserAccountRepository extends MongoRepository<UserAccount,String> {
 Optional<UserAccount> findByEmail(String email);
 boolean existsByEmail(String email);
}
