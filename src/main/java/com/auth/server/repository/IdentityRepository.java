package com.auth.server.repository;

import com.auth.server.entity.Identity;
import com.auth.server.entity.User;
import com.auth.server.enums.IdentityProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repositorio para la entidad Identity.
 */
@Repository
public interface IdentityRepository extends JpaRepository<Identity, UUID> {
    
    /**
     * Busca una identidad por el email del usuario y el proveedor.
     * Útil para autenticación local.
     * @param email Email del usuario
     * @param provider Proveedor de identidad
     * @return Optional con la identidad si existe
     */
    @Query("SELECT i FROM Identity i JOIN FETCH i.user u LEFT JOIN FETCH u.roles WHERE u.email = :email AND i.provider = :provider")
    Optional<Identity> findByUserEmailAndProvider(@Param("email") String email, @Param("provider") IdentityProvider provider);
    
    /**
     * Busca una identidad por proveedor y ID del proveedor.
     * Útil para autenticación social (Google, Outlook).
     * @param provider Proveedor de identidad
     * @param providerId ID del usuario en el proveedor
     * @return Optional con la identidad si existe
     */
    Optional<Identity> findByProviderAndProviderId(IdentityProvider provider, String providerId);
    
    /**
     * Busca una identidad por usuario y proveedor.
     * @param user Usuario
     * @param provider Proveedor de identidad
     * @return Optional con la identidad si existe
     */
    Optional<Identity> findByUserAndProvider(User user, IdentityProvider provider);
}

