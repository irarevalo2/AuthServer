package com.auth.server.enums;

/**
 * Enum que representa los diferentes proveedores de identidad soportados.
 * Este enum es parte del patrón Identity Broker que permite a un usuario
 * tener múltiples identidades de diferentes proveedores.
 */
public enum IdentityProvider {
    /**
     * Autenticación local con usuario y contraseña
     */
    LOCAL,
    
    /**
     * Autenticación mediante Google OAuth2
     */
    GOOGLE,
    
    /**
     * Autenticación mediante Microsoft/Outlook OAuth2
     */
    OUTLOOK
}

