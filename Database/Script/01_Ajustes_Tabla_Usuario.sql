-- =====================================================================
-- EcoSólido · 01 · Ajustes de la tabla usuario (empresas con RUC)
-- ---------------------------------------------------------------------
-- Deja la tabla usuario como la espera UsuarioEntity:
--   1. rol pasa de ENUM a VARCHAR(20) y CIUDADANO se convierte en EMPRESA
--   2. Agrega las columnas de empresa que falten (ruc, razon_social, giro,
--      latitud, longitud, direccion_texto) y convierte giro a VARCHAR(30)
--   3. Quita la restricción UNIQUE de contrasena
--   4. Asegura UNIQUE en nombre_usuario y en ruc
--   5. puntos: NOT NULL con valor por defecto 0
--
-- Se puede ejecutar varias veces: cada paso revisa antes si hace falta.
-- Funciona en MySQL Workbench (Ctrl+Shift+Enter para ejecutar todo).
-- Recomendado: hacer una copia de seguridad antes.
-- =====================================================================

USE EcoSolido;

-- MySQL Workbench trae activado el "safe update mode", que bloquea los UPDATE
-- sin clave primaria en el WHERE (Error 1175). Se desactiva solo durante
-- este script y al final se restaura el valor que tenía.
SET @eco_safe_updates = @@SQL_SAFE_UPDATES;
SET SQL_SAFE_UPDATES = 0;

DROP PROCEDURE IF EXISTS eco_ajustar_usuario;

DELIMITER $$
CREATE PROCEDURE eco_ajustar_usuario()
BEGIN
    DECLARE v_tipo_rol   VARCHAR(255);
    DECLARE v_tipo_giro  VARCHAR(255);
    DECLARE v_indice     VARCHAR(64);
    DECLARE v_duplicados INT;

    -- 1. rol: ENUM -> VARCHAR(20), y CIUDADANO -> EMPRESA ------------------
    SELECT COLUMN_TYPE INTO v_tipo_rol
      FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario' AND COLUMN_NAME = 'rol';

    IF v_tipo_rol LIKE 'enum%' THEN
        ALTER TABLE usuario MODIFY rol VARCHAR(20) NULL;
    END IF;
    UPDATE usuario SET rol = 'EMPRESA' WHERE rol = 'CIUDADANO';

    -- 2. Columnas de empresa (solo si no existen) --------------------------
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario' AND COLUMN_NAME = 'ruc') THEN
        ALTER TABLE usuario ADD COLUMN ruc VARCHAR(11) NULL;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario' AND COLUMN_NAME = 'razon_social') THEN
        ALTER TABLE usuario ADD COLUMN razon_social VARCHAR(255) NULL;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario' AND COLUMN_NAME = 'giro') THEN
        ALTER TABLE usuario ADD COLUMN giro VARCHAR(30) NULL;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario' AND COLUMN_NAME = 'latitud') THEN
        ALTER TABLE usuario ADD COLUMN latitud DOUBLE NULL;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario' AND COLUMN_NAME = 'longitud') THEN
        ALTER TABLE usuario ADD COLUMN longitud DOUBLE NULL;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario' AND COLUMN_NAME = 'direccion_texto') THEN
        ALTER TABLE usuario ADD COLUMN direccion_texto VARCHAR(255) NULL;
    END IF;

    -- giro: si Hibernate la creó como ENUM, pasarla a VARCHAR(30)
    SELECT COLUMN_TYPE INTO v_tipo_giro
      FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario' AND COLUMN_NAME = 'giro';
    IF v_tipo_giro LIKE 'enum%' THEN
        ALTER TABLE usuario MODIFY giro VARCHAR(30) NULL;
    END IF;

    -- 3. Quitar UNIQUE de contrasena ---------------------------------------
    --    (dos usuarios pueden tener la misma contraseña; el UNIQUE además
    --     revelaba que una contraseña ya estaba en uso)
    WHILE EXISTS (SELECT 1 FROM information_schema.STATISTICS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario'
                     AND COLUMN_NAME = 'contrasena' AND NON_UNIQUE = 0) DO
        SELECT INDEX_NAME INTO v_indice
          FROM information_schema.STATISTICS
         WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario'
           AND COLUMN_NAME = 'contrasena' AND NON_UNIQUE = 0
         LIMIT 1;
        SET @sql = CONCAT('ALTER TABLE usuario DROP INDEX `', v_indice, '`');
        PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
    END WHILE;

    -- 4. UNIQUE en nombre_usuario y en ruc ---------------------------------
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario'
                      AND COLUMN_NAME = 'nombre_usuario' AND NON_UNIQUE = 0) THEN
        SELECT COUNT(*) INTO v_duplicados FROM (
            SELECT nombre_usuario FROM usuario GROUP BY nombre_usuario HAVING COUNT(*) > 1) d;
        IF v_duplicados > 0 THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
                'Hay nombres de usuario repetidos. Revise: SELECT nombre_usuario, COUNT(*) FROM usuario GROUP BY nombre_usuario HAVING COUNT(*) > 1';
        END IF;
        ALTER TABLE usuario ADD CONSTRAINT uq_usuario_nombre_usuario UNIQUE (nombre_usuario);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario'
                      AND COLUMN_NAME = 'ruc' AND NON_UNIQUE = 0) THEN
        -- Los NULL (usuarios ADMIN) no cuentan como repetidos
        SELECT COUNT(*) INTO v_duplicados FROM (
            SELECT ruc FROM usuario WHERE ruc IS NOT NULL GROUP BY ruc HAVING COUNT(*) > 1) d;
        IF v_duplicados > 0 THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
                'Hay RUC repetidos. Revise: SELECT ruc, COUNT(*) FROM usuario WHERE ruc IS NOT NULL GROUP BY ruc HAVING COUNT(*) > 1';
        END IF;
        -- Mismo nombre que genera Hibernate, para que no cree un índice duplicado
        ALTER TABLE usuario ADD CONSTRAINT UKb4ugsy9hwckmrpursgwpq9ybb UNIQUE (ruc);
    END IF;

    -- 5. puntos: NOT NULL DEFAULT 0 ----------------------------------------
    UPDATE usuario SET puntos = 0 WHERE puntos IS NULL;
    ALTER TABLE usuario MODIFY puntos INT NOT NULL DEFAULT 0;
END$$
DELIMITER ;

CALL eco_ajustar_usuario();
DROP PROCEDURE eco_ajustar_usuario;

SET SQL_SAFE_UPDATES = @eco_safe_updates;

-- Revisión: empresas a las que les falta giro o ubicación (registradas antes del cambio).
-- No bloquea nada, pero esas empresas no podrán registrar reportes hasta tener giro.
SELECT id_usuario, nombre_usuario, rol, ruc, giro, latitud, longitud
  FROM usuario
 WHERE rol = 'EMPRESA' AND (giro IS NULL OR latitud IS NULL OR longitud IS NULL OR ruc IS NULL);
