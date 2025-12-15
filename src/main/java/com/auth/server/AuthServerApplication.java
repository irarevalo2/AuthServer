package com.auth.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Clase principal del Auth Server.
 * 
 * Servidor de Autenticación OAuth2 con Spring Authorization Server.
 * Implementa el patrón Identity Broker para soportar múltiples proveedores
 * de identidad (Local, Google, Outlook).
 * 
 * Características:
 * - OAuth2 Authorization Server con PKCE obligatorio
 * - Autenticación local con usuario/contraseña
 * - Preparado para Social Login (Google, Outlook)
 * - JWT firmados con RSA
 * - OpenID Connect 1.0
 * - Documentación OpenAPI/Swagger
 * 
 * Endpoints principales:
 * - GET /oauth2/authorize - Iniciar flujo OAuth2
 * - POST /oauth2/token - Obtener tokens
 * - GET /oauth2/jwks - Llaves públicas JWK
 * - GET /.well-known/oauth-authorization-server - Discovery
 * - GET /swagger-ui.html - Documentación Swagger
 * 
 * Usuario de prueba:
 * - Email: admin@example.com
 * - Password: admin123
 * 
 * Cliente OAuth2:
 * - Client ID: client-app
 * - Redirect URI: http://localhost:5173/callback
 * - PKCE: Obligatorio
 * 
 * @author Auth Server Team
 * @version 1.0.0
 */
@SpringBootApplication
public class AuthServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthServerApplication.class, args);
    }
}

