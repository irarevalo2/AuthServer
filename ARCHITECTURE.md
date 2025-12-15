# 📐 ARQUITECTURA DEL AUTH SERVER

## Diagrama de Componentes

```
┌─────────────────────────────────────────────────────────────────────┐
│                         React SPA (puerto 5173)                     │
│                      Cliente OAuth2: client-app                     │
└────────────────────────────┬────────────────────────────────────────┘
                             │ HTTP + PKCE
                             ▼
┌─────────────────────────────────────────────────────────────────────┐
│                    Auth Server (puerto 8080)                        │
├─────────────────────────────────────────────────────────────────────┤
│  Spring Authorization Server                                        │
│  ┌───────────────────────────────────────────────────────────────┐ │
│  │ OAuth2 Endpoints                                              │ │
│  │  • /oauth2/authorize    (Authorization Code)                 │ │
│  │  • /oauth2/token        (Access + Refresh Token)             │ │
│  │  • /oauth2/jwks         (Public Keys)                        │ │
│  │  • /oauth2/revoke       (Revoke Token)                       │ │
│  │  • /.well-known/...     (Discovery)                          │ │
│  └───────────────────────────────────────────────────────────────┘ │
│                                                                     │
│  Spring Security                                                    │
│  ┌───────────────────────────────────────────────────────────────┐ │
│  │ • Form Login (/login)                                        │ │
│  │ • CustomUserDetailsService                                   │ │
│  │ • BCrypt Password Encoder                                    │ │
│  │ • CORS Filter (localhost:5173)                               │ │
│  └───────────────────────────────────────────────────────────────┘ │
│                                                                     │
│  Business Logic                                                     │
│  ┌───────────────────────────────────────────────────────────────┐ │
│  │ Services         Repositories        Entities                │ │
│  │ ─────────        ────────────        ────────                │ │
│  │ • DataLoader  →  • UserRepo      →   • User                  │ │
│  │ • UserDetails →  • IdentityRepo  →   • Identity              │ │
│  │                  • RoleRepo      →   • UserRole              │ │
│  │                  • ClientRepo    →   • OAuth2Client          │ │
│  └───────────────────────────────────────────────────────────────┘ │
│                                                                     │
│  Configuration                                                      │
│  ┌───────────────────────────────────────────────────────────────┐ │
│  │ • JwkConfig (RSA Keys)                                       │ │
│  │ • OpenApiConfig (Swagger)                                    │ │
│  │ • SecurityConfig (CORS, BCrypt)                              │ │
│  │ • AuthorizationServerConfig (PKCE, Tokens)                   │ │
│  └───────────────────────────────────────────────────────────────┘ │
└────────────────────────────┬────────────────────────────────────────┘
                             │ JDBC
                             ▼
┌─────────────────────────────────────────────────────────────────────┐
│              PostgreSQL (Docker, puerto 5432)                       │
├─────────────────────────────────────────────────────────────────────┤
│  Database: auth_db                                                  │
│  ┌───────────────────────────────────────────────────────────────┐ │
│  │ Tables:                                                       │ │
│  │  • users          (Usuario único por email)                  │ │
│  │  • identities     (Múltiples credenciales por usuario)       │ │
│  │  • user_roles     (Roles del usuario)                        │ │
│  │  • oauth2_clients (Clientes OAuth2 registrados)              │ │
│  └───────────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────────────┘
```

## Flujo de Autenticación OAuth2 (Authorization Code + PKCE)

```
┌──────────┐                                  ┌──────────────┐
│  React   │                                  │ Auth Server  │
│   SPA    │                                  │              │
└────┬─────┘                                  └──────┬───────┘
     │                                               │
     │ 1. GET /oauth2/authorize                     │
     │    ?client_id=client-app                     │
     │    &code_challenge=xxx                       │
     │    &code_challenge_method=S256               │
     ├──────────────────────────────────────────────>
     │                                               │
     │ 2. Redirect to /login                        │
     │<──────────────────────────────────────────────┤
     │                                               │
     │ 3. POST /login                               │
     │    email=admin@example.com                   │
     │    password=admin123                         │
     ├──────────────────────────────────────────────>
     │                                               │
     │                     4. Buscar Identity LOCAL │
     │                        + Validar BCrypt      │
     │                                               │
     │ 5. Authorization Code (code=abc123)          │
     │<──────────────────────────────────────────────┤
     │                                               │
     │ 6. POST /oauth2/token                        │
     │    code=abc123                               │
     │    code_verifier=original_verifier           │
     ├──────────────────────────────────────────────>
     │                                               │
     │                     7. Validar PKCE          │
     │                        Firmar JWT con RSA    │
     │                                               │
     │ 8. Access Token + Refresh Token (JWT)        │
     │<──────────────────────────────────────────────┤
     │                                               │
     │ 9. Peticiones con Bearer Token               │
     │    Authorization: Bearer <access_token>      │
     ├──────────────────────────────────────────────>
     │                                               │
```

## Patrón Identity Broker

```
                    ┌──────────────────┐
                    │   User Entity    │
                    │ ================ │
                    │ id: UUID         │
                    │ email: String UK │
                    │ firstName        │
                    │ lastName         │
                    │ enabled: Boolean │
                    └────────┬─────────┘
                             │
                             │ OneToMany
                             │
          ┌──────────────────┼──────────────────┐
          │                  │                  │
          ▼                  ▼                  ▼
┌──────────────────┐ ┌──────────────────┐ ┌──────────────────┐
│  Identity LOCAL  │ │ Identity GOOGLE  │ │ Identity OUTLOOK │
│ ================ │ │ ================ │ │ ================ │
│ provider: LOCAL  │ │ provider: GOOGLE │ │ provider: OUTLOOK│
│ password: hash   │ │ providerId: xxx  │ │ providerId: yyy  │
│ providerId: null │ │ password: null   │ │ password: null   │
└──────────────────┘ └──────────────────┘ └──────────────────┘
   [IMPLEMENTADO]      [PREPARADO]          [PREPARADO]
```

**Ventajas:**
- ✅ Sin cambios en el esquema para agregar proveedores
- ✅ Un usuario puede tener múltiples métodos de login
- ✅ Vincular cuentas por email automáticamente
- ✅ Migración de usuarios sin perder credenciales

## Componentes Principales

### 1. AuthorizationServerConfig
```java
@Bean RegisteredClientRepository
  └─> Lee/escribe clientes desde PostgreSQL
  └─> Configura PKCE obligatorio
  └─> Define TTL de tokens (1h access, 30d refresh)
```

### 2. SecurityConfig
```java
@Bean SecurityFilterChain (Order 2)
  └─> Form Login para usuarios
  └─> CORS para React SPA
  └─> CustomUserDetailsService
  └─> BCryptPasswordEncoder
```

### 3. JwkConfig
```java
@Bean JWKSource<SecurityContext>
  └─> Genera llaves RSA (2048 bits)
  └─> Guarda en archivos PEM
  └─> Carga en siguientes inicios
  └─> Firma JWT con RS256
```

### 4. CustomUserDetailsService
```java
implements UserDetailsService
  └─> Busca Identity por email + provider LOCAL
  └─> Carga roles del usuario
  └─> Convierte a Spring Security UserDetails
```

### 5. DataLoaderService
```java
implements CommandLineRunner
  └─> Crea usuario admin@example.com
  └─> Crea cliente OAuth2 client-app
  └─> Se ejecuta al inicio de la aplicación
```

## Seguridad Implementada

| Característica | Implementación |
|----------------|----------------|
| **Password Hashing** | BCrypt (factor 10) |
| **JWT Signature** | RS256 (RSA 2048 bits) |
| **PKCE** | Obligatorio para clientes públicos |
| **CORS** | Configurado para localhost:5173 |
| **Token Expiration** | 1h access, 30d refresh |
| **Refresh Token Rotation** | Habilitado (reuseRefreshTokens=false) |

## Preparado para Producción

Para llevar a producción, considerar:

1. **Variables de Entorno**
   - Mover credenciales de BD a variables
   - Configurar issuer URL con dominio real

2. **HTTPS**
   - Habilitar SSL/TLS
   - Usar certificados válidos

3. **Base de Datos**
   - PostgreSQL en servidor dedicado
   - Backups automáticos
   - Pool de conexiones optimizado

4. **Llaves RSA**
   - Rotar periódicamente
   - Almacenar en secretos seguros (Vault, AWS Secrets)

5. **Monitoring**
   - Spring Boot Actuator
   - Logs centralizados
   - Métricas de Prometheus

6. **Rate Limiting**
   - Limitar intentos de login
   - Proteger endpoints públicos

---

**Arquitectura diseñada siguiendo mejores prácticas de OAuth2 y Spring Security** 🔒

