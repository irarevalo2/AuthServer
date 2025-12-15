package com.auth.server.entity;

import com.auth.server.enums.IdentityProvider;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidad que representa una identidad/credencial de un usuario.
 * Un usuario puede tener múltiples identidades de diferentes proveedores.
 * Por ejemplo: una identidad LOCAL con password, y otra GOOGLE sin password.
 * Esta es la clave del patrón Identity Broker para soportar múltiples proveedores.
 */
@Entity
@Table(
    name = "identities",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"provider", "provider_id"}),
        @UniqueConstraint(columnNames = {"provider", "user_id"})
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Identity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private IdentityProvider provider;

    /**
     * ID del usuario en el proveedor externo (ej: Google user ID).
     * Para LOCAL, este campo puede ser null o igual al email.
     */
    @Column(name = "provider_id", length = 255)
    private String providerId;

    /**
     * Password encriptado con BCrypt.
     * Solo se usa para provider LOCAL. Debe ser null para otros proveedores.
     */
    @Column(length = 255)
    private String password;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}

