# Auth Server - Microservicio de Autenticación OAuth2

Servidor de autenticación completo utilizando **Spring Boot 3** y **Spring Authorization Server**. Implementa el patrón **Identity Broker** para soportar múltiples proveedores de identidad (Local, Google, Outlook) sin necesidad de modificar el esquema de base de datos.

## 🏗️ Arquitectura

### Patrón Identity Broker

El sistema separa la identidad del usuario de sus credenciales mediante dos entidades principales:

- **User**: Representa un usuario único identificado por email
- **Identity**: Almacena las credenciales por proveedor (LOCAL, GOOGLE, OUTLOOK)

Un usuario puede tener múltiples identidades, permitiendo autenticación local y social login simultáneamente.

## 🚀 Stack Tecnológico

- **Java 17+**
- **Spring Boot 3.2.1**
- **Spring Authorization Server** (OAuth2)
- **Spring Data JPA**
- **PostgreSQL 16**
- **Docker & Docker Compose**
- **Gradle 8.5**
- **SpringDoc OpenAPI** (Swagger)
- **Lombok**

## 📋 Prerrequisitos

- Java 17 o superior
- Docker y Docker Compose
- Git (opcional)

> **Nota**: No necesitas instalar Gradle, el proyecto incluye Gradle Wrapper.

## 🔧 Instalación y Configuración

### 1. Clonar el Repositorio

```bash
git clone <repository-url>
cd AuthServer
```

### 2. Levantar la Base de Datos

```bash
docker-compose up -d
```

Esto iniciará PostgreSQL en el puerto 5432 con:
- Base de datos: `auth_db`
- Usuario: `auth_user`
- Contraseña: `auth_password`

### 3. Verificar que PostgreSQL esté Corriendo

```bash
docker-compose ps
```

### 4. Iniciar la Aplicación

**En Windows:**
```bash
.\gradlew.bat bootRun
```

**En Linux/Mac:**
```bash
./gradlew bootRun
```

La aplicación se iniciará en `http://localhost:8080`

## 📚 Endpoints Principales

### OAuth2 Endpoints

- `GET /oauth2/authorize` - Iniciar flujo de autorización OAuth2
- `POST /oauth2/token` - Obtener access token y refresh token
- `POST /oauth2/revoke` - Revocar un token
- `GET /oauth2/jwks` - Llaves públicas JWK para validar JWT
- `GET /.well-known/oauth-authorization-server` - Discovery endpoint

### Documentación

- `GET /swagger-ui.html` - Interfaz Swagger UI interactiva
- `GET /v3/api-docs` - Especificación OpenAPI en JSON
- `GET /v3/api-docs.yaml` - Especificación OpenAPI en YAML

## 🔐 Credenciales de Prueba

El sistema crea automáticamente un usuario administrador al iniciar:

```
Email: admin@example.com
Password: admin123
Role: ADMIN
```

## 🎯 Cliente OAuth2 Preconfigurado

Se registra automáticamente un cliente para aplicaciones React/SPA:

```
Client ID: client-app
Grant Types: authorization_code, refresh_token
Redirect URI: http://localhost:5173/callback
PKCE: Obligatorio (requerido)
Scopes: openid, profile, email
```

## 🧪 Probar el Servidor

### 1. Verificar que el servidor esté corriendo

```bash
curl http://localhost:8080/.well-known/oauth-authorization-server
```

### 2. Abrir Swagger UI

Navega a: `http://localhost:8080/swagger-ui.html`

### 3. Flujo OAuth2 Authorization Code + PKCE

Para probar el flujo completo desde una aplicación React/SPA, necesitarás:

1. Generar un `code_verifier` y `code_challenge` (PKCE)
2. Redirigir al usuario a `/oauth2/authorize` con el challenge
3. El usuario ingresa credenciales (admin@example.com / admin123)
4. Intercambiar el código de autorización por tokens en `/oauth2/token`

Ejemplo con JavaScript:

```javascript
// Generar PKCE
function generateCodeVerifier() {
  const array = new Uint8Array(32);
  crypto.getRandomValues(array);
  return base64UrlEncode(array);
}

async function generateCodeChallenge(verifier) {
  const encoder = new TextEncoder();
  const data = encoder.encode(verifier);
  const hash = await crypto.subtle.digest('SHA-256', data);
  return base64UrlEncode(new Uint8Array(hash));
}

// Iniciar flujo
const verifier = generateCodeVerifier();
const challenge = await generateCodeChallenge(verifier);

window.location.href = 
  `http://localhost:8080/oauth2/authorize?` +
  `response_type=code&` +
  `client_id=client-app&` +
  `redirect_uri=http://localhost:5173/callback&` +
  `scope=openid profile email&` +
  `code_challenge=${challenge}&` +
  `code_challenge_method=S256`;
```

## 📊 Modelo de Datos

### Entidades Principales

#### User
```
id: UUID (PK)
email: String (UK)
firstName: String
lastName: String
enabled: Boolean
createdAt: Timestamp
updatedAt: Timestamp
```

#### Identity
```
id: UUID (PK)
userId: UUID (FK)
provider: Enum (LOCAL, GOOGLE, OUTLOOK)
providerId: String (nullable)
password: String (nullable, solo LOCAL)
createdAt: Timestamp
```

#### UserRole
```
id: UUID (PK)
userId: UUID (FK)
role: Enum (ADMIN, USER)
```

## 🔮 Preparado para Social Login

Para agregar autenticación con Google/Outlook en el futuro:

1. El esquema de base de datos **no requiere cambios**
2. Implementar `OAuth2UserService` personalizado
3. Agregar nuevas identidades con `provider=GOOGLE` o `OUTLOOK`
4. Vincular cuentas por email automáticamente

Ejemplo:
```java
// Usuario existente con LOCAL
User user = userRepository.findByEmail("user@example.com");

// Agregar identidad de Google
Identity googleIdentity = Identity.builder()
    .user(user)
    .provider(IdentityProvider.GOOGLE)
    .providerId("google-user-id-12345")
    .build();
    
identityRepository.save(googleIdentity);
```

## 🛠️ Comandos Útiles

### Gradle

```bash
# Compilar el proyecto
./gradlew build

# Ejecutar tests
./gradlew test

# Limpiar build
./gradlew clean

# Ver dependencias
./gradlew dependencies
```

### Docker

```bash
# Levantar servicios
docker-compose up -d

# Detener servicios
docker-compose down

# Ver logs de PostgreSQL
docker-compose logs -f postgres

# Acceder a PostgreSQL
docker-compose exec postgres psql -U auth_user -d auth_db
```

## 📁 Estructura del Proyecto

```
AuthServer/
├── src/main/
│   ├── java/com/auth/server/
│   │   ├── AuthServerApplication.java
│   │   ├── config/
│   │   │   ├── AuthorizationServerConfig.java
│   │   │   ├── JwkConfig.java
│   │   │   ├── OpenApiConfig.java
│   │   │   └── SecurityConfig.java
│   │   ├── entity/
│   │   │   ├── Identity.java
│   │   │   ├── OAuth2Client.java
│   │   │   ├── User.java
│   │   │   └── UserRole.java
│   │   ├── enums/
│   │   │   ├── IdentityProvider.java
│   │   │   └── RoleType.java
│   │   ├── repository/
│   │   │   ├── IdentityRepository.java
│   │   │   ├── OAuth2ClientRepository.java
│   │   │   ├── UserRepository.java
│   │   │   └── UserRoleRepository.java
│   │   └── service/
│   │       ├── CustomUserDetailsService.java
│   │       └── DataLoaderService.java
│   └── resources/
│       ├── application.yml
│       └── keys/
│           ├── private-key.pem (generado automáticamente)
│           └── public-key.pem (generado automáticamente)
├── docker-compose.yml
├── build.gradle
├── settings.gradle
└── README.md
```

## 🔒 Configuración de Seguridad

### CORS

El servidor está configurado para aceptar peticiones desde:
- `http://localhost:5173` (Vite/React dev server)

Para agregar más orígenes, editar `SecurityConfig.java`:

```java
configuration.setAllowedOrigins(List.of(
    "http://localhost:5173",
    "http://localhost:3000"  // Agregar más aquí
));
```

### Token TTL

Configurado en `AuthorizationServerConfig.java`:
- Access Token: 1 hora
- Refresh Token: 30 días

## 🐛 Troubleshooting

### Error de Conexión a Base de Datos

Verifica que PostgreSQL esté corriendo:
```bash
docker-compose ps
```

Si no está corriendo, reinicia:
```bash
docker-compose down
docker-compose up -d
```

### Puerto 8080 en Uso

Cambiar el puerto en `application.yml`:
```yaml
server:
  port: 8081
```

### Llaves RSA no se Generan

Las llaves se generan automáticamente en el primer inicio. Si hay problemas:
1. Verifica que el directorio `src/main/resources/keys/` exista
2. Verifica permisos de escritura
3. Revisa los logs de la aplicación

## 📝 Licencia

Este proyecto está bajo la licencia Apache 2.0.

## 👥 Autor

Auth Server Team - Microservicio de Autenticación OAuth2

## 📮 Soporte

Para reportar bugs o sugerencias, por favor crea un issue en el repositorio.
