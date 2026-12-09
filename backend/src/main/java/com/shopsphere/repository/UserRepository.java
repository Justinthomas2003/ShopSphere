package com.shopsphere.repository;
import com.shopsphere.entity.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByEmail(String email);
    @Query("select count(distinct u) from UserAccount u join u.roles r where r in ('ROLE_USER','ROLE_CUSTOMER')")
    long countCustomers();
}
