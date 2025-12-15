# 🚀 INICIO RÁPIDO - Auth Server

## ¿Qué se ha implementado?

✅ **Infraestructura Docker**: PostgreSQL 16 configurado y listo
✅ **Configuración Gradle**: Build system con todas las dependencias
✅ **Modelo de Datos**: Patrón Identity Broker con entidades User, Identity, UserRole, OAuth2Client
✅ **Repositorios JPA**: Acceso a base de datos optimizado
✅ **Spring Security**: Configuración completa con CORS para React SPA
✅ **Spring Authorization Server**: OAuth2 con PKCE obligatorio
✅ **Llaves RSA**: Generación automática para firmar JWT
✅ **OpenAPI/Swagger**: Documentación interactiva de la API
✅ **Datos Semilla**: Usuario admin y cliente OAuth2 precargados

## 🎯 Pasos para Ejecutar

### 1️⃣ Levantar Base de Datos
```bash
docker-compose up -d
```

### 2️⃣ Iniciar Aplicación
**Windows:**
```bash
.\gradlew.bat bootRun
```

**Linux/Mac:**
```bash
./gradlew bootRun
```

### 3️⃣ Verificar que Funciona

Abre en tu navegador:
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **Discovery**: http://localhost:8080/.well-known/oauth-authorization-server

## 🔐 Credenciales de Prueba

```
Usuario: admin@example.com
Password: admin123
```

## 🎨 Cliente OAuth2 para React

```
Client ID: client-app
Redirect URI: http://localhost:5173/callback
PKCE: Obligatorio
Scopes: openid, profile, email
```

## 📋 Endpoints Principales

| Endpoint | Descripción |
|----------|-------------|
| `/oauth2/authorize` | Iniciar flujo OAuth2 |
| `/oauth2/token` | Obtener tokens |
| `/oauth2/jwks` | Llaves públicas JWK |
| `/swagger-ui.html` | Documentación Swagger |

## 🏗️ Arquitectura Identity Broker

El sistema está **preparado para agregar Google/Outlook** sin cambiar el esquema:

```
User (admin@example.com)
├── Identity (LOCAL) → password: "admin123"
├── Identity (GOOGLE) → providerId: "google-123" [FUTURO]
└── Identity (OUTLOOK) → providerId: "outlook-456" [FUTURO]
```

## 📊 Estructura de Base de Datos

```sql
-- Usuario único por email
users (id, email, first_name, last_name, enabled)

-- Múltiples identidades por usuario
identities (id, user_id, provider, provider_id, password)

-- Roles del usuario
user_roles (id, user_id, role)

-- Clientes OAuth2 registrados
oauth2_clients (id, client_id, redirect_uris, scopes, ...)
```

## 🔍 Verificación Post-Inicio

Después de iniciar la aplicación, deberías ver en los logs:

```
✓ Usuario administrador creado exitosamente
  Email: admin@example.com
  Password: admin123
  Role: ADMIN

✓ Cliente OAuth2 creado exitosamente
  Client ID: client-app
  PKCE: Obligatorio
  Redirect URI: http://localhost:5173/callback
```

## 🐛 Solución de Problemas

### Error: "Connection refused" a PostgreSQL
```bash
# Verificar que Docker esté corriendo
docker-compose ps

# Si no está levantado:
docker-compose up -d
```

### Error: Puerto 8080 en uso
Edita `src/main/resources/application.yml` y cambia:
```yaml
server:
  port: 8081  # Cambiar a otro puerto
```

### Error: Java no encontrado
Verifica tu versión de Java:
```bash
java -version  # Debe ser 17 o superior
```

## 📚 Siguiente Paso: Integrar con React

1. Instala una librería OAuth2 en React:
   ```bash
   npm install react-oauth2-pkce
   ```

2. Configura el cliente:
   ```javascript
   const authConfig = {
     clientId: 'client-app',
     authorizationEndpoint: 'http://localhost:8080/oauth2/authorize',
     tokenEndpoint: 'http://localhost:8080/oauth2/token',
     redirectUri: 'http://localhost:5173/callback',
     scope: 'openid profile email',
   };
   ```

3. Implementa el flujo PKCE (ver documentación completa en README.md)

## 💡 Características Destacadas

- ✅ **PKCE Obligatorio**: Seguridad para aplicaciones públicas (SPA)
- ✅ **JWT Firmados con RSA**: Tokens verificables sin base de datos
- ✅ **CORS Configurado**: Listo para React en localhost:5173
- ✅ **Refresh Tokens**: Sesiones de larga duración (30 días)
- ✅ **OpenID Connect**: Flujo estándar compatible
- ✅ **Documentación Automática**: Swagger UI incluido
- ✅ **Logs Detallados**: DEBUG en Spring Security para troubleshooting

## 📖 Documentación Completa

Para más detalles, consulta el archivo **README.md** principal.

---

**¡Tu Auth Server está listo para usarse!** 🎉

