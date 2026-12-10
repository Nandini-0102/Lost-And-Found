package com.campus.lostandfound.repository;
import com.campus.lostandfound.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByRollNumber(String rollNumber);
    boolean existsByRollNumber(String rollNumber);
    long countByRole(com.campus.lostandfound.model.UserRole role);
    long countByRoleAndEnabledTrue(com.campus.lostandfound.model.UserRole role);
}