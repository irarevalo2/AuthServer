package com.auth.server.repository;

import com.auth.server.entity.OAuth2Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repositorio para la entidad OAuth2Client.
 */
@Repository
public interface OAuth2ClientRepository extends JpaRepository<OAuth2Client, String> {
    
    /**
     * Busca un cliente OAuth2 por su clientId.
     * @param clientId ID del cliente
     * @return Optional con el cliente si existe
     */
    Optional<OAuth2Client> findByClientId(String clientId);
}

