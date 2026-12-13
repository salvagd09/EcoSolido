-- =====================================================================
-- 04 · Quitar los CHECK que Hibernate creó para los enums
--
-- Al crear las tablas, Hibernate (con MySQL) agrega reglas como
--   CHECK (estado IN ('PENDIENTE','VALIDADO','OBSERVADO'))
-- con los valores que tenía el enum en ese momento. Cuando el enum crece
-- (ej.: el estado EN_PROCESO), ddl-auto=update NO actualiza la regla y
-- MySQL rechaza el valor nuevo:
--   "Check constraint 'reporte_valorizacion_chk_1' is violated"
--
-- Este script borra esos CHECK de las columnas que guardan enums. Los
-- valores ya los valida Java (los enums ReporteEstados, TipoResiduo, etc.).
-- Se puede ejecutar más de una vez.
-- =====================================================================
USE EcoSolido;

DROP PROCEDURE IF EXISTS eco_quitar_checks_enums;
DELIMITER $$
CREATE PROCEDURE eco_quitar_checks_enums()
BEGIN
    DECLARE v_tabla VARCHAR(64);
    DECLARE v_nombre VARCHAR(64);
    DECLARE v_fin INT DEFAULT 0;

    DECLARE c_checks CURSOR FOR
        SELECT tc.TABLE_NAME, tc.CONSTRAINT_NAME
        FROM information_schema.TABLE_CONSTRAINTS tc
        JOIN information_schema.CHECK_CONSTRAINTS cc
          ON cc.CONSTRAINT_SCHEMA = tc.CONSTRAINT_SCHEMA
         AND cc.CONSTRAINT_NAME = tc.CONSTRAINT_NAME
        WHERE tc.CONSTRAINT_SCHEMA = DATABASE()
          AND tc.CONSTRAINT_TYPE = 'CHECK'
          AND tc.TABLE_NAME IN ('reporte_valorizacion', 'receptor', 'usuario')
          AND (cc.CHECK_CLAUSE LIKE '%estado%'
            OR cc.CHECK_CLAUSE LIKE '%tipo_residuo%'
            OR cc.CHECK_CLAUSE LIKE '%tipo_comprobante%'
            OR cc.CHECK_CLAUSE LIKE '%tipo%'
            OR cc.CHECK_CLAUSE LIKE '%rol%'
            OR cc.CHECK_CLAUSE LIKE '%giro%');
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_fin = 1;

    OPEN c_checks;
    bucle: LOOP
        FETCH c_checks INTO v_tabla, v_nombre;
        IF v_fin = 1 THEN
            LEAVE bucle;
        END IF;
        SET @eco_sql = CONCAT('ALTER TABLE `', v_tabla, '` DROP CONSTRAINT `', v_nombre, '`');
        PREPARE stmt FROM @eco_sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
        SELECT CONCAT('Eliminado: ', v_tabla, '.', v_nombre) AS resultado;
    END LOOP;
    CLOSE c_checks;
END$$
DELIMITER ;

CALL eco_quitar_checks_enums();
DROP PROCEDURE eco_quitar_checks_enums;

-- Revisión: CHECK que quedan en esas tablas (ninguno debería mencionar estado, tipo_*, rol ni giro)
SELECT tc.TABLE_NAME, tc.CONSTRAINT_NAME, cc.CHECK_CLAUSE
FROM information_schema.TABLE_CONSTRAINTS tc
JOIN information_schema.CHECK_CONSTRAINTS cc
  ON cc.CONSTRAINT_SCHEMA = tc.CONSTRAINT_SCHEMA
 AND cc.CONSTRAINT_NAME = tc.CONSTRAINT_NAME
WHERE tc.CONSTRAINT_SCHEMA = DATABASE()
  AND tc.CONSTRAINT_TYPE = 'CHECK'
  AND tc.TABLE_NAME IN ('reporte_valorizacion', 'receptor', 'usuario');
