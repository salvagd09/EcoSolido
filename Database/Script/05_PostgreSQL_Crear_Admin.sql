-- =====================================================================
-- PostgreSQL (producción en Neon / Supabase)
--
-- Las tablas, los receptores autorizados y las insignias se crean solos
-- al arrancar el backend. Este script solo convierte en ADMIN a un usuario
-- que ya se registró desde la app (Registrarse).
--
-- Uso: cambia 'nombre_del_admin' por su nombre de usuario y ejecútalo en el
-- editor SQL de Neon o Supabase.
-- =====================================================================

UPDATE usuario
SET rol = 'ADMIN'
WHERE nombre_usuario = 'nombre_del_admin';

-- Revisión: debe aparecer con rol ADMIN
SELECT id_usuario, nombre_usuario, rol FROM usuario WHERE rol = 'ADMIN';
