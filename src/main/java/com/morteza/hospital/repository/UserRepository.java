package com.morteza.hospital.repository;

import com.morteza.hospital.entity.User;
import com.morteza.hospital.enums.UserRole;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByRole(UserRole role);

    long countByRoleAndEnabledTrue(UserRole role);

    @Override
    @EntityGraph(attributePaths = "doctorProfile")
    List<User> findAll();
}