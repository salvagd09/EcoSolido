import React, { useState, useEffect, useCallback, createContext, useContext } from 'react';

/**
 * Context para manejar la autenticación y permisos de forma global
 */
const AuthContext = createContext(null);

/**
 * Provider que envuelve la aplicación y comparte el estado de autenticación
 */
export function AuthProvider({ children }) {
  const API_BASE = import.meta.env.VITE_API_URL|| 'http://localhost:8080';
  const [isAuthenticated, setIsAuthenticated] = useState(false);
  const [user, setUser] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [permissions, setPermissions] = useState({
    canRegister: false,
    canTrack: false,
    canAccessEducation: false,
    isAdmin: false
  });

  // Verificar autenticación al montar el componente
  useEffect(() => {
    const token = localStorage.getItem('token');
    const nombreUsuario = localStorage.getItem('nombreUsuario');
    const puntos = parseInt(localStorage.getItem('puntos') || '0', 10);
    const savedPermissions = localStorage.getItem('permissions');
    const rol = localStorage.getItem('rol');
    const giro = localStorage.getItem('giro');
    if (token && nombreUsuario) {
      setIsAuthenticated(true);
      setUser({ nombreUsuario, puntos, rol, giro });
      if (savedPermissions) {
        setPermissions(JSON.parse(savedPermissions));
      } else {
        setPermissions({
          canRegister: true,
          canTrack: true,
          canAccessEducation: true,
          isAdmin: false
        });
      }
    }
    setIsLoading(false);
  }, []);

  // Guarda la sesión que devuelve el backend (login normal o acceso demo)
  const guardarSesion = useCallback((data, esDemo) => {
      // Guardar token y usuario
      localStorage.setItem('token', data.token);
      localStorage.setItem('nombreUsuario', data.nombreUsuario);
      localStorage.setItem('puntos', 0);
      localStorage.setItem('rol', data.rol);
      if (data.giro) {
       localStorage.setItem('giro', data.giro);
      } else {
       localStorage.removeItem('giro');
      }
      // Guardar permisos (pueden venir del backend o ser por defecto)
      const userPermissions = data.permissions || {
        canRegister: true,
        canTrack: true,
        canAccessEducation: true,
        isAdmin: false
      };
      localStorage.setItem('permissions', JSON.stringify(userPermissions));
      
      if (esDemo) {
        localStorage.setItem('modoDemo', 'true');
      } else {
        localStorage.removeItem('modoDemo');
      }

      setIsAuthenticated(true);
      setUser({ nombreUsuario: data.nombreUsuario, puntos: 0, rol: data.rol, giro: data.giro ?? null });
      setPermissions(userPermissions);
  }, []);

  // Llama al backend y guarda la sesión; devuelve { success, rol } o { success: false, error }
  const iniciarSesion = useCallback(async (url, opciones, esDemo) => {
    try {
      const respuesta = await fetch(url, opciones);

      if (!respuesta.ok) {
        const errorText = await respuesta.text();
        throw new Error(errorText);
      }

      const data = await respuesta.json();
      guardarSesion(data, esDemo);
      return { success: true, rol: data.rol };
    } catch (error) {
      return { success: false, error: error.message==="Failed to fetch" ? "Error en el servidor.Vuelva a ingresar más tarde.":error.message };
    }
  }, [guardarSesion]);

  // Función de login
  const login = useCallback((nombreUsuario, contrasena) => iniciarSesion(
    `${API_BASE}/usuario/autenticar`,
    {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ nombreUsuario, contrasena })
    },
    false
  ), [API_BASE, iniciarSesion]);

  // Acceso directo a la demo (solo si el backend tiene DEMO_HABILITADA=true). rol: 'empresa' | 'admin'
  const entrarDemo = useCallback((rol) => iniciarSesion(
    `${API_BASE}/demo/entrar/${rol}`,
    { method: 'POST' },
    true
  ), [API_BASE, iniciarSesion]);

  // Función de logout
  const logout = useCallback(() => {
    localStorage.removeItem('token');
    localStorage.removeItem('nombreUsuario');
    localStorage.removeItem('puntos');
    localStorage.removeItem('permissions');
    localStorage.removeItem('rol');
  localStorage.removeItem('giro');
    localStorage.removeItem('modoDemo');
    setIsAuthenticated(false);
    setUser(null);
    setPermissions({
      canRegister: false,
      canTrack: false,
      canAccessEducation: false,
      isAdmin: false
    });
  }, []);

  // Verificar si tiene permiso para un módulo específico
 const hasPermission = useCallback((module) => {
  if (!isAuthenticated || !user?.rol) return false;

  const modulePermissions = {
    registro: ['EMPRESA'],
    seguimiento: ['EMPRESA'],
    educacion: ['EMPRESA'],
    insignias: ['EMPRESA'],
    gestion: ['ADMIN'],
    dashboard: ['ADMIN'],
  };

  return modulePermissions[module]?.includes(user.rol) ?? false;
}, [isAuthenticated, user]);

  // Verificar si es administrador
  const isAdmin = useCallback(() => {
    return isAuthenticated && user?.rol === 'ADMIN';
  }, [isAuthenticated, user]);

  // Actualizar puntos del usuario
  const updatePuntos = useCallback((nuevosPuntos) => {
    localStorage.setItem('puntos', nuevosPuntos);
    setUser((prev) => ({ ...prev, puntos: nuevosPuntos }));
  }, []);

  const value = {
    isAuthenticated,
    user,
    isLoading,
    permissions,
    login,
    entrarDemo,
    logout,
    hasPermission,
    isAdmin,
    updatePuntos
  };

  return React.createElement(AuthContext.Provider, { value }, children);
}

/**
 * Hook personalizado para manejar la autenticación y permisos
 * @returns {Object} Estado de autenticación y funciones relacionadas
 */
export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth debe ser usado dentro de un AuthProvider');
  }
  return context;
}

/**
 * Hook para verificar permisos en componentes específicos
 * @param {string} module - Nombre del módulo a verificar
 * @returns {boolean} True si el usuario tiene permiso
 */
export function useModulePermission(module) {
  const { isAuthenticated, hasPermission, isLoading } = useAuth();
  
  if (isLoading) return null; // Still loading
  if (!isAuthenticated) return false;
  
  return hasPermission(module);
}
