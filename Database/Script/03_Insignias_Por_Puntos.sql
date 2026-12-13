-- =====================================================================
-- 03 · Insignias por puntos
-- Reemplaza las 5 insignias por incidencias por 6 insignias por puntos
-- (500, 1000, 1500, 2000, 2500 y 3000) y recalcula los puntos de cada
-- empresa a partir de sus reportes VALIDADOS:
--   20 pts/kg: papel, cartón, botellas PET, plástico duro y Tetra Pak
--   50 pts/kg: vidrio, latas y envases metálicos
-- Se puede ejecutar más de una vez. Ejecutar con el backend APAGADO.
-- =====================================================================
USE EcoSolido;

SET @eco_safe_updates = @@SQL_SAFE_UPDATES;
SET SQL_SAFE_UPDATES = 0;

DROP PROCEDURE IF EXISTS eco_insignias_por_puntos;
DELIMITER $$
CREATE PROCEDURE eco_insignias_por_puntos()
BEGIN
    -- 1. insignia: requisito_incidencias -> requisito_puntos
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'insignia'
                     AND COLUMN_NAME = 'requisito_puntos') THEN
        ALTER TABLE insignia ADD COLUMN requisito_puntos INT NOT NULL DEFAULT 0;
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'insignia'
                 AND COLUMN_NAME = 'requisito_incidencias') THEN
        ALTER TABLE insignia DROP COLUMN requisito_incidencias;
    END IF;

    -- 2. reporte_valorizacion: puntos que recibió la empresa al validarse
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reporte_valorizacion'
                     AND COLUMN_NAME = 'puntos_otorgados') THEN
        ALTER TABLE reporte_valorizacion ADD COLUMN puntos_otorgados INT NULL;
    END IF;
END$$
DELIMITER ;

CALL eco_insignias_por_puntos();
DROP PROCEDURE eco_insignias_por_puntos;

-- 3. Las 6 insignias nuevas (se borran las anteriores y quién las tenía)
DELETE FROM usuario_insignia;
DELETE FROM insignia;
ALTER TABLE insignia AUTO_INCREMENT = 1;

INSERT INTO insignia (nombre, icono, requisito_puntos, descripcion, recompensa) VALUES
('Primer Aporte', '🌱', 500,
 'Tu empresa alcanzó 500 puntos con sus primeras entregas validadas de residuos reciclables.',
 'Constancia digital de participación en el Programa RECICLA.'),
('Aliado del Reciclaje', '♻️', 1000,
 'Tu empresa alcanzó 1000 puntos. Sus entregas ya aportan de forma constante a la meta del distrito.',
 'Mención como empresa aliada en la web y redes sociales de la municipalidad.'),
('Empresa Comprometida', '🤝', 1500,
 'Tu empresa alcanzó 1500 puntos. Su compromiso con la valorización de residuos es notable.',
 'Distintivo físico "Empresa Recicladora" para exhibir en el local.'),
('Guardián Ambiental', '🛡️', 2000,
 'Tu empresa alcanzó 2000 puntos. Es un referente de buenas prácticas ambientales en Carabayllo.',
 'Propuesta: 5% de descuento en arbitrios municipales.'),
('Líder Verde', '🏆', 2500,
 'Tu empresa alcanzó 2500 puntos. Lidera la valorización de residuos entre las empresas del distrito.',
 'Propuesta: 10% de descuento en arbitrios + prioridad en capacitaciones ambientales.'),
('Embajador EcoSólido', '🌍', 3000,
 'Tu empresa alcanzó 3000 puntos. Es embajadora del reciclaje y un ejemplo para la comunidad.',
 'Propuesta: 15% de descuento en arbitrios + certificado de Embajador Ambiental.');

-- 4. Puntos de cada reporte VALIDADO (las fracciones de punto se descartan)
UPDATE reporte_valorizacion
SET puntos_otorgados = FLOOR(peso_kg * CASE WHEN tipo_residuo IN ('VIDRIO', 'METAL_ENVASES') THEN 50 ELSE 20 END)
WHERE estado = 'VALIDADO';

UPDATE reporte_valorizacion SET puntos_otorgados = NULL WHERE estado <> 'VALIDADO';

-- 5. Puntos de cada usuario = suma de sus reportes validados
--    (los puntos que venían de las incidencias se descartan)
UPDATE usuario u
SET u.puntos = COALESCE((SELECT SUM(r.puntos_otorgados)
                         FROM reporte_valorizacion r
                         WHERE r.id_empresa = u.id_usuario AND r.estado = 'VALIDADO'), 0);

-- 6. Insignias que ya corresponden con esos puntos
INSERT INTO usuario_insignia (id_usuario, id_insignia, fecha_desbloqueo)
SELECT u.id_usuario, i.id_insignia, NOW()
FROM usuario u
JOIN insignia i ON u.puntos >= i.requisito_puntos;

SET SQL_SAFE_UPDATES = @eco_safe_updates;

-- Revisión
SELECT id_insignia, icono, nombre, requisito_puntos FROM insignia ORDER BY requisito_puntos;
SELECT u.nombre_usuario, u.razon_social, u.puntos, COUNT(ui.id_insignia) AS insignias
FROM usuario u LEFT JOIN usuario_insignia ui ON ui.id_usuario = u.id_usuario
WHERE u.rol = 'EMPRESA'
GROUP BY u.id_usuario, u.nombre_usuario, u.razon_social, u.puntos
ORDER BY u.puntos DESC;
