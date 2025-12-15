# 🔗 Integración con React - Ejemplo Completo

Este documento muestra cómo integrar el Auth Server con una aplicación React/SPA usando OAuth2 + PKCE.

## 📦 Instalación de Dependencias

```bash
npm install
```

**Opción 1: Usar librería especializada (Recomendado)**
```bash
npm install react-oauth2-pkce
```

**Opción 2: Implementación manual (para aprender)**
Solo necesitas crypto del navegador (ya incluido).

## 🔧 Configuración

### authConfig.js
```javascript
export const authConfig = {
  clientId: 'client-app',
  authorizationEndpoint: 'http://localhost:8080/oauth2/authorize',
  tokenEndpoint: 'http://localhost:8080/oauth2/token',
  redirectUri: 'http://localhost:5173/callback',
  scope: 'openid profile email',
  autoRefresh: true,
};
```

## 🛠️ Implementación Manual de PKCE

### utils/pkce.js
```javascript
/**
 * Genera un string aleatorio para el code_verifier
 */
export function generateCodeVerifier() {
  const array = new Uint8Array(32);
  window.crypto.getRandomValues(array);
  return base64UrlEncode(array);
}

/**
 * Genera el code_challenge desde el verifier usando SHA-256
 */
export async function generateCodeChallenge(verifier) {
  const encoder = new TextEncoder();
  const data = encoder.encode(verifier);
  const hash = await window.crypto.subtle.digest('SHA-256', data);
  return base64UrlEncode(new Uint8Array(hash));
}

/**
 * Codifica en Base64 URL-safe (sin padding)
 */
function base64UrlEncode(array) {
  return btoa(String.fromCharCode.apply(null, array))
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=+$/, '');
}

/**
 * Genera un state aleatorio para prevenir CSRF
 */
export function generateState() {
  const array = new Uint8Array(16);
  window.crypto.getRandomValues(array);
  return base64UrlEncode(array);
}
```

### services/AuthService.js
```javascript
import { authConfig } from '../config/authConfig';
import { 
  generateCodeVerifier, 
  generateCodeChallenge, 
  generateState 
} from '../utils/pkce';

class AuthService {
  constructor() {
    this.config = authConfig;
  }

  /**
   * Inicia el flujo de autorización OAuth2
   */
  async login() {
    // Generar PKCE
    const codeVerifier = generateCodeVerifier();
    const codeChallenge = await generateCodeChallenge(codeVerifier);
    const state = generateState();

    // Guardar en sessionStorage para usar después
    sessionStorage.setItem('code_verifier', codeVerifier);
    sessionStorage.setItem('oauth_state', state);

    // Construir URL de autorización
    const params = new URLSearchParams({
      response_type: 'code',
      client_id: this.config.clientId,
      redirect_uri: this.config.redirectUri,
      scope: this.config.scope,
      state: state,
      code_challenge: codeChallenge,
      code_challenge_method: 'S256',
    });

    // Redirigir al Authorization Server
    window.location.href = `${this.config.authorizationEndpoint}?${params}`;
  }

  /**
   * Maneja el callback después de la autorización
   */
  async handleCallback() {
    const urlParams = new URLSearchParams(window.location.search);
    const code = urlParams.get('code');
    const state = urlParams.get('state');
    const error = urlParams.get('error');

    // Verificar errores
    if (error) {
      throw new Error(`OAuth Error: ${error}`);
    }

    // Verificar state para prevenir CSRF
    const savedState = sessionStorage.getItem('oauth_state');
    if (state !== savedState) {
      throw new Error('Invalid state parameter');
    }

    // Recuperar code_verifier
    const codeVerifier = sessionStorage.getItem('code_verifier');
    if (!codeVerifier) {
      throw new Error('Code verifier not found');
    }

    // Intercambiar código por tokens
    const tokens = await this.exchangeCodeForTokens(code, codeVerifier);

    // Limpiar sessionStorage
    sessionStorage.removeItem('code_verifier');
    sessionStorage.removeItem('oauth_state');

    // Guardar tokens
    this.saveTokens(tokens);

    return tokens;
  }

  /**
   * Intercambia el authorization code por tokens
   */
  async exchangeCodeForTokens(code, codeVerifier) {
    const params = new URLSearchParams({
      grant_type: 'authorization_code',
      code: code,
      redirect_uri: this.config.redirectUri,
      client_id: this.config.clientId,
      code_verifier: codeVerifier,
    });

    const response = await fetch(this.config.tokenEndpoint, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/x-www-form-urlencoded',
      },
      body: params,
    });

    if (!response.ok) {
      const error = await response.json();
      throw new Error(`Token exchange failed: ${error.error_description}`);
    }

    return await response.json();
  }

  /**
   * Guarda los tokens en localStorage
   */
  saveTokens(tokens) {
    localStorage.setItem('access_token', tokens.access_token);
    localStorage.setItem('refresh_token', tokens.refresh_token);
    localStorage.setItem('id_token', tokens.id_token);
    localStorage.setItem('token_expiry', Date.now() + tokens.expires_in * 1000);
  }

  /**
   * Obtiene el access token
   */
  getAccessToken() {
    return localStorage.getItem('access_token');
  }

  /**
   * Verifica si el usuario está autenticado
   */
  isAuthenticated() {
    const token = this.getAccessToken();
    const expiry = localStorage.getItem('token_expiry');
    
    if (!token || !expiry) {
      return false;
    }

    return Date.now() < parseInt(expiry);
  }

  /**
   * Refresca el access token usando el refresh token
   */
  async refreshAccessToken() {
    const refreshToken = localStorage.getItem('refresh_token');
    
    if (!refreshToken) {
      throw new Error('No refresh token available');
    }

    const params = new URLSearchParams({
      grant_type: 'refresh_token',
      refresh_token: refreshToken,
      client_id: this.config.clientId,
    });

    const response = await fetch(this.config.tokenEndpoint, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/x-www-form-urlencoded',
      },
      body: params,
    });

    if (!response.ok) {
      this.logout();
      throw new Error('Token refresh failed');
    }

    const tokens = await response.json();
    this.saveTokens(tokens);
    
    return tokens;
  }

  /**
   * Decodifica el JWT para obtener el payload
   */
  decodeToken(token) {
    try {
      const base64Url = token.split('.')[1];
      const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
      const jsonPayload = decodeURIComponent(
        atob(base64)
          .split('')
          .map(c => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
          .join('')
      );
      return JSON.parse(jsonPayload);
    } catch (e) {
      return null;
    }
  }

  /**
   * Obtiene información del usuario desde el ID token
   */
  getUserInfo() {
    const idToken = localStorage.getItem('id_token');
    if (!idToken) return null;
    
    return this.decodeToken(idToken);
  }

  /**
   * Cierra sesión
   */
  logout() {
    localStorage.removeItem('access_token');
    localStorage.removeItem('refresh_token');
    localStorage.removeItem('id_token');
    localStorage.removeItem('token_expiry');
  }
}

export default new AuthService();
```

## 📄 Componentes React

### App.jsx
```javascript
import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import Login from './components/Login';
import Callback from './components/Callback';
import Dashboard from './components/Dashboard';
import PrivateRoute from './components/PrivateRoute';

function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/callback" element={<Callback />} />
        <Route 
          path="/dashboard" 
          element={
            <PrivateRoute>
              <Dashboard />
            </PrivateRoute>
          } 
        />
        <Route path="/" element={<Navigate to="/dashboard" />} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;
```

### components/Login.jsx
```javascript
import React from 'react';
import authService from '../services/AuthService';

function Login() {
  const handleLogin = () => {
    authService.login();
  };

  return (
    <div className="login-container">
      <h1>Auth Server Demo</h1>
      <button onClick={handleLogin}>
        Iniciar Sesión con OAuth2
      </button>
    </div>
  );
}

export default Login;
```

### components/Callback.jsx
```javascript
import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import authService from '../services/AuthService';

function Callback() {
  const navigate = useNavigate();
  const [error, setError] = useState(null);

  useEffect(() => {
    const handleAuth = async () => {
      try {
        await authService.handleCallback();
        navigate('/dashboard');
      } catch (err) {
        console.error('Authentication error:', err);
        setError(err.message);
      }
    };

    handleAuth();
  }, [navigate]);

  if (error) {
    return (
      <div className="error-container">
        <h2>Error de Autenticación</h2>
        <p>{error}</p>
        <button onClick={() => navigate('/login')}>
          Volver al Login
        </button>
      </div>
    );
  }

  return (
    <div className="callback-container">
      <h2>Autenticando...</h2>
      <p>Por favor espera mientras procesamos tu login.</p>
    </div>
  );
}

export default Callback;
```

### components/Dashboard.jsx
```javascript
import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import authService from '../services/AuthService';

function Dashboard() {
  const navigate = useNavigate();
  const [userInfo, setUserInfo] = useState(null);

  useEffect(() => {
    const user = authService.getUserInfo();
    setUserInfo(user);
  }, []);

  const handleLogout = () => {
    authService.logout();
    navigate('/login');
  };

  return (
    <div className="dashboard-container">
      <h1>Dashboard</h1>
      
      {userInfo && (
        <div className="user-info">
          <h2>Información del Usuario</h2>
          <p><strong>Email:</strong> {userInfo.sub}</p>
          <p><strong>Roles:</strong> {userInfo.authorities?.join(', ')}</p>
          <p><strong>Exp:</strong> {new Date(userInfo.exp * 1000).toLocaleString()}</p>
        </div>
      )}

      <button onClick={handleLogout}>
        Cerrar Sesión
      </button>
    </div>
  );
}

export default Dashboard;
```

### components/PrivateRoute.jsx
```javascript
import React from 'react';
import { Navigate } from 'react-router-dom';
import authService from '../services/AuthService';

function PrivateRoute({ children }) {
  const isAuthenticated = authService.isAuthenticated();

  return isAuthenticated ? children : <Navigate to="/login" />;
}

export default PrivateRoute;
```

## 🔒 HTTP Client con Tokens

### utils/httpClient.js
```javascript
import authService from '../services/AuthService';

/**
 * Cliente HTTP que automáticamente agrega el Bearer token
 */
async function fetchWithAuth(url, options = {}) {
  let accessToken = authService.getAccessToken();

  // Verificar si el token expiró
  if (!authService.isAuthenticated()) {
    try {
      // Intentar refrescar el token
      await authService.refreshAccessToken();
      accessToken = authService.getAccessToken();
    } catch (error) {
      // Si falla el refresh, redirigir al login
      authService.logout();
      window.location.href = '/login';
      throw error;
    }
  }

  // Agregar Authorization header
  const headers = {
    ...options.headers,
    'Authorization': `Bearer ${accessToken}`,
  };

  const response = await fetch(url, {
    ...options,
    headers,
  });

  // Si recibimos 401, el token es inválido
  if (response.status === 401) {
    authService.logout();
    window.location.href = '/login';
    throw new Error('Unauthorized');
  }

  return response;
}

export default fetchWithAuth;
```

### Uso del httpClient
```javascript
import fetchWithAuth from '../utils/httpClient';

// Ejemplo: llamar a una API protegida
async function getUserProfile() {
  const response = await fetchWithAuth('http://localhost:8080/api/profile');
  return await response.json();
}
```

## 🎨 Estilos CSS Básicos

### styles.css
```css
.login-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.login-container h1 {
  color: white;
  margin-bottom: 2rem;
}

.login-container button {
  padding: 1rem 2rem;
  font-size: 1.1rem;
  background: white;
  color: #667eea;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  transition: transform 0.2s;
}

.login-container button:hover {
  transform: scale(1.05);
}

.dashboard-container {
  max-width: 800px;
  margin: 2rem auto;
  padding: 2rem;
}

.user-info {
  background: #f5f5f5;
  padding: 1.5rem;
  border-radius: 8px;
  margin: 1rem 0;
}
```

## 🧪 Probar la Integración

### 1. Iniciar Auth Server
```bash
cd AuthServer
docker-compose up -d
.\gradlew.bat bootRun
```

### 2. Iniciar React App
```bash
cd react-app
npm install
npm run dev
```

### 3. Abrir Navegador
```
http://localhost:5173
```

### 4. Flujo de Prueba
1. Click en "Iniciar Sesión con OAuth2"
2. Redirige a http://localhost:8080/login
3. Ingresar credenciales:
   - Email: admin@example.com
   - Password: admin123
4. Redirige a http://localhost:5173/callback
5. Procesa tokens y redirige a /dashboard
6. Muestra información del usuario

## 🔍 Debugging

### Ver Tokens en Console
```javascript
// En cualquier componente
console.log('Access Token:', authService.getAccessToken());
console.log('User Info:', authService.getUserInfo());
```

### Ver Network Requests
1. Abrir DevTools (F12)
2. Pestaña Network
3. Ver peticiones a /oauth2/authorize y /oauth2/token

### Logs del Auth Server
```bash
# Ver logs en tiempo real
.\gradlew.bat bootRun --console=plain
```

## 📚 Recursos Adicionales

- [RFC 7636 - PKCE](https://datatracker.ietf.org/doc/html/rfc7636)
- [OAuth 2.0 para Apps Nativas](https://datatracker.ietf.org/doc/html/rfc8252)
- [OpenID Connect](https://openid.net/connect/)

---

**¡Listo! Tu React app está integrada con el Auth Server** 🎉

