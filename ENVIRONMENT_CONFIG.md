# 🔧 Configuración de Variables de Entorno

Este archivo muestra las variables de entorno que se pueden configurar para el Auth Server.

## 📝 Uso

### Desarrollo Local
Las configuraciones por defecto en `application.yml` son suficientes.

### Producción
1. Copia este archivo como `.env`
2. Modifica los valores según tu entorno
3. Carga las variables antes de iniciar la aplicación

## 🗂️ Variables Disponibles

### Base de Datos PostgreSQL
```bash
POSTGRES_DB=auth_db
POSTGRES_USER=auth_user
POSTGRES_PASSWORD=change-this-password
POSTGRES_HOST=localhost
POSTGRES_PORT=5432
```

### Servidor
```bash
SERVER_PORT=8080
SERVER_ISSUER_URL=https://auth.tudominio.com
```

### Logging
```bash
LOG_LEVEL_ROOT=INFO
LOG_LEVEL_SECURITY=INFO
LOG_LEVEL_APP=INFO
```

### CORS
```bash
CORS_ALLOWED_ORIGINS=https://app.tudominio.com,https://www.tudominio.com
```

### Tokens
```bash
TOKEN_ACCESS_TTL_HOURS=1
TOKEN_REFRESH_TTL_DAYS=30
```

### Usuario Administrador Inicial
```bash
ADMIN_EMAIL=admin@tudominio.com
ADMIN_PASSWORD=SecurePassword123!
ADMIN_FIRST_NAME=Admin
ADMIN_LAST_NAME=User
```

### Cliente OAuth2 Inicial
```bash
OAUTH2_CLIENT_ID=production-client
OAUTH2_CLIENT_NAME=Production Client
OAUTH2_REDIRECT_URI=https://app.tudominio.com/callback
OAUTH2_POST_LOGOUT_REDIRECT_URI=https://app.tudominio.com
```

### Llaves RSA (Opcional para Producción)
```bash
RSA_PRIVATE_KEY_PATH=/secrets/private-key.pem
RSA_PUBLIC_KEY_PATH=/secrets/public-key.pem
```

### Spring Profile
```bash
SPRING_PROFILES_ACTIVE=prod
```

### Hibernate
```bash
HIBERNATE_DDL_AUTO=validate
HIBERNATE_SHOW_SQL=false
HIBERNATE_FORMAT_SQL=false
```

## 🔒 Seguridad en Producción

### ⚠️ IMPORTANTE
- **NUNCA** commitees archivos `.env` con valores reales al repositorio
- Usa servicios de gestión de secretos:
  - AWS Secrets Manager
  - HashiCorp Vault
  - Azure Key Vault
  - Google Cloud Secret Manager

### 📋 Checklist de Seguridad
- [ ] Cambiar contraseñas por defecto
- [ ] Usar HTTPS en producción
- [ ] Rotar llaves RSA periódicamente
- [ ] Limitar CORS a dominios específicos
- [ ] Configurar rate limiting
- [ ] Habilitar logs de auditoría
- [ ] Usar base de datos segura y respaldada
- [ ] Implementar monitoreo y alertas

## 🚀 Aplicar Variables de Entorno

### Docker Compose
```yaml
services:
  auth-server:
    environment:
      - POSTGRES_DB=${POSTGRES_DB}
      - POSTGRES_USER=${POSTGRES_USER}
      - POSTGRES_PASSWORD=${POSTGRES_PASSWORD}
```

### Kubernetes
```yaml
apiVersion: v1
kind: Secret
metadata:
  name: auth-server-secrets
type: Opaque
data:
  postgres-password: <base64-encoded>
```

### Gradle
```bash
export POSTGRES_PASSWORD=secure_password
./gradlew bootRun
```

### Línea de Comandos
```bash
java -jar auth-server.jar \
  --spring.datasource.password=secure_password \
  --spring.datasource.url=jdbc:postgresql://db.example.com:5432/auth_db
```

## 📚 Referencias

- [Spring Boot External Configuration](https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.external-config)
- [12 Factor App - Config](https://12factor.net/config)
- [OWASP Configuration Management](https://owasp.org/www-project-top-ten/)

