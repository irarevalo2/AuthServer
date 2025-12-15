package com.auth.server.repository;

import com.auth.server.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/**
 * Repositorio para la entidad UserRole.
 */
@Repository
public interface UserRoleRepository extends JpaRepository<UserRole, UUID> {
}

