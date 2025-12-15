package com.auth.server.config;

import com.auth.server.entity.OAuth2Client;
import com.auth.server.repository.OAuth2ClientRepository;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.oidc.OidcScopes;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configuration.OAuth2AuthorizationServerConfiguration;
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configurers.OAuth2AuthorizationServerConfigurer;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Configuración del Authorization Server.
 * Define los endpoints OAuth2, los clientes registrados, y los settings de tokens.
 */
@Configuration
@RequiredArgsConstructor
@Slf4j
public class AuthorizationServerConfig {

    private final OAuth2ClientRepository oauth2ClientRepository;
    private final JWKSource<SecurityContext> jwkSource;

    /**
     * Cadena de filtros para el Authorization Server.
     * Tiene mayor prioridad (Order 1) que la cadena de seguridad por defecto.
     */
    @Bean
    @Order(1)
    public SecurityFilterChain authorizationServerSecurityFilterChain(HttpSecurity http) throws Exception {
        OAuth2AuthorizationServerConfiguration.applyDefaultSecurity(http);
        
        http.getConfigurer(OAuth2AuthorizationServerConfigurer.class)
            .oidc(Customizer.withDefaults()); // Habilita OpenID Connect 1.0

        http
            // Redirigir a la página de login cuando no esté autenticado
            .exceptionHandling(exceptions -> exceptions
                .defaultAuthenticationEntryPointFor(
                    new LoginUrlAuthenticationEntryPoint("/login"),
                    new MediaTypeRequestMatcher(MediaType.TEXT_HTML)
                )
            )
            // Habilitar Resource Server para validar Access Tokens
            .oauth2ResourceServer(resourceServer -> resourceServer
                .jwt(Customizer.withDefaults())
            );

        return http.build();
    }

    /**
     * Repositorio de clientes registrados desde la base de datos.
     */
    @Bean
    public RegisteredClientRepository registeredClientRepository() {
        return new RegisteredClientRepository() {
            @Override
            public void save(RegisteredClient registeredClient) {
                OAuth2Client entity = toEntity(registeredClient);
                oauth2ClientRepository.save(entity);
                log.info("Cliente OAuth2 guardado: {}", registeredClient.getClientId());
            }

            @Override
            public RegisteredClient findById(String id) {
                return oauth2ClientRepository.findById(id)
                        .map(this::toRegisteredClient)
                        .orElse(null);
            }

            @Override
            public RegisteredClient findByClientId(String clientId) {
                return oauth2ClientRepository.findByClientId(clientId)
                        .map(this::toRegisteredClient)
                        .orElse(null);
            }

            /**
             * Convierte la entidad de base de datos a RegisteredClient.
             */
            private RegisteredClient toRegisteredClient(OAuth2Client entity) {
                RegisteredClient.Builder builder = RegisteredClient.withId(entity.getId())
                        .clientId(entity.getClientId())
                        .clientIdIssuedAt(entity.getClientIdIssuedAt())
                        .clientSecret(entity.getClientSecret())
                        .clientSecretExpiresAt(entity.getClientSecretExpiresAt())
                        .clientName(entity.getClientName());

                // Client Authentication Methods
                if (entity.getClientAuthenticationMethods() != null) {
                    Arrays.stream(entity.getClientAuthenticationMethods().split(","))
                            .forEach(method -> builder.clientAuthenticationMethod(
                                    new ClientAuthenticationMethod(method.trim())));
                }

                // Authorization Grant Types
                if (entity.getAuthorizationGrantTypes() != null) {
                    Arrays.stream(entity.getAuthorizationGrantTypes().split(","))
                            .forEach(grantType -> builder.authorizationGrantType(
                                    new AuthorizationGrantType(grantType.trim())));
                }

                // Redirect URIs
                if (entity.getRedirectUris() != null) {
                    Arrays.stream(entity.getRedirectUris().split(","))
                            .forEach(uri -> builder.redirectUri(uri.trim()));
                }

                // Post Logout Redirect URIs
                if (entity.getPostLogoutRedirectUris() != null) {
                    Arrays.stream(entity.getPostLogoutRedirectUris().split(","))
                            .forEach(uri -> builder.postLogoutRedirectUri(uri.trim()));
                }

                // Scopes
                if (entity.getScopes() != null) {
                    Arrays.stream(entity.getScopes().split(","))
                            .forEach(scope -> builder.scope(scope.trim()));
                }

                // Client Settings (PKCE)
                builder.clientSettings(ClientSettings.builder()
                        .requireAuthorizationConsent(false)
                        .requireProofKey(true) // PKCE obligatorio
                        .build());

                // Token Settings
                builder.tokenSettings(TokenSettings.builder()
                        .accessTokenTimeToLive(Duration.ofHours(1))
                        .refreshTokenTimeToLive(Duration.ofDays(30))
                        .reuseRefreshTokens(false)
                        .idTokenSignatureAlgorithm(SignatureAlgorithm.RS256)
                        .build());

                return builder.build();
            }

            /**
             * Convierte RegisteredClient a entidad de base de datos.
             */
            private OAuth2Client toEntity(RegisteredClient registeredClient) {
                return OAuth2Client.builder()
                        .id(registeredClient.getId())
                        .clientId(registeredClient.getClientId())
                        .clientIdIssuedAt(registeredClient.getClientIdIssuedAt())
                        .clientSecret(registeredClient.getClientSecret())
                        .clientSecretExpiresAt(registeredClient.getClientSecretExpiresAt())
                        .clientName(registeredClient.getClientName())
                        .clientAuthenticationMethods(registeredClient.getClientAuthenticationMethods().stream()
                                .map(ClientAuthenticationMethod::getValue)
                                .collect(Collectors.joining(",")))
                        .authorizationGrantTypes(registeredClient.getAuthorizationGrantTypes().stream()
                                .map(AuthorizationGrantType::getValue)
                                .collect(Collectors.joining(",")))
                        .redirectUris(String.join(",", registeredClient.getRedirectUris()))
                        .postLogoutRedirectUris(String.join(",", registeredClient.getPostLogoutRedirectUris()))
                        .scopes(String.join(",", registeredClient.getScopes()))
                        .build();
            }
        };
    }

    /**
     * Configuración de los endpoints del Authorization Server.
     */
    @Bean
    public AuthorizationServerSettings authorizationServerSettings() {
        return AuthorizationServerSettings.builder()
                .issuer("http://localhost:8080")
                .build();
    }

    /**
     * Decoder de JWT para validar Access Tokens.
     */
    @Bean
    public JwtDecoder jwtDecoder() {
        return OAuth2AuthorizationServerConfiguration.jwtDecoder(jwkSource);
    }
}

