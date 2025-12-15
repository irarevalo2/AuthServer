package com.auth.server.service;

import com.auth.server.entity.Identity;
import com.auth.server.entity.User;
import com.auth.server.entity.UserRole;
import com.auth.server.enums.IdentityProvider;
import com.auth.server.enums.RoleType;
import com.auth.server.repository.IdentityRepository;
import com.auth.server.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.oidc.OidcScopes;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.UUID;

/**
 * Servicio que carga datos iniciales en la base de datos.
 * Crea un usuario administrador y un cliente OAuth2 para testing.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DataLoaderService implements CommandLineRunner {

    private final UserRepository userRepository;
    private final IdentityRepository identityRepository;
    private final PasswordEncoder passwordEncoder;
    private final RegisteredClientRepository registeredClientRepository;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        log.info("Iniciando carga de datos semilla...");

        // Crear usuario administrador si no existe
        createAdminUser();

        // Crear cliente OAuth2 si no existe
        createOAuth2Client();

        log.info("Carga de datos semilla completada exitosamente");
    }

    /**
     * Crea un usuario administrador inicial con identidad LOCAL.
     */
    private void createAdminUser() {
        String adminEmail = "admin@example.com";
        
        if (userRepository.existsByEmail(adminEmail)) {
            log.info("Usuario administrador ya existe: {}", adminEmail);
            return;
        }

        // Crear usuario
        User adminUser = User.builder()
                .email(adminEmail)
                .firstName("Admin")
                .lastName("User")
                .enabled(true)
                .build();

        // Agregar rol de administrador
        UserRole adminRole = UserRole.builder()
                .role(RoleType.ADMIN)
                .build();
        adminUser.addRole(adminRole);

        // Agregar identidad LOCAL con contraseña
        Identity localIdentity = Identity.builder()
                .provider(IdentityProvider.LOCAL)
                .providerId(adminEmail)
                .password(passwordEncoder.encode("admin123"))
                .build();
        adminUser.addIdentity(localIdentity);

        // Guardar en base de datos
        userRepository.save(adminUser);

        log.info("Usuario administrador creado exitosamente:");
        log.info("  Email: {}", adminEmail);
        log.info("  Password: admin123");
        log.info("  Role: ADMIN");
    }

    /**
     * Crea un cliente OAuth2 público para la aplicación React.
     */
    private void createOAuth2Client() {
        String clientId = "client-app";

        if (registeredClientRepository.findByClientId(clientId) != null) {
            log.info("Cliente OAuth2 ya existe: {}", clientId);
            return;
        }

        RegisteredClient registeredClient = RegisteredClient.withId(UUID.randomUUID().toString())
                .clientId(clientId)
                .clientName("React SPA Client")
                // Cliente público (sin secret) para SPA
                .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
                // Grant types soportados
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                // Redirect URI del frontend React (Vite)
                .redirectUri("http://localhost:5173/callback")
                // Post logout redirect URI
                .postLogoutRedirectUri("http://localhost:5173")
                // Scopes OpenID Connect
                .scope(OidcScopes.OPENID)
                .scope(OidcScopes.PROFILE)
                .scope(OidcScopes.EMAIL)
                // Client settings con PKCE obligatorio
                .clientSettings(ClientSettings.builder()
                        .requireAuthorizationConsent(false)
                        .requireProofKey(true) // PKCE obligatorio
                        .build())
                // Token settings
                .tokenSettings(TokenSettings.builder()
                        .accessTokenTimeToLive(Duration.ofHours(1))
                        .refreshTokenTimeToLive(Duration.ofDays(30))
                        .reuseRefreshTokens(false)
                        .build())
                .build();

        registeredClientRepository.save(registeredClient);

        log.info("Cliente OAuth2 creado exitosamente:");
        log.info("  Client ID: {}", clientId);
        log.info("  Grant Types: authorization_code, refresh_token");
        log.info("  Redirect URI: http://localhost:5173/callback");
        log.info("  PKCE: Obligatorio");
        log.info("  Scopes: openid, profile, email");
    }
}

