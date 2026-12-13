-- =====================================================================
-- EcoSólido · 02 · Tablas del reporte de valorización
-- ---------------------------------------------------------------------
-- Crea las tablas que usan ReceptorEntity, ReporteValorizacionEntity y
-- ReporteFotoEntity, y carga los receptores de prueba:
--   receptor              asociaciones de recicladores y EO-RS con convenio
--   reporte_valorizacion  una entrega de residuos de una empresa a un receptor
--   reporte_foto          fotos del comprobante de cada reporte
--
-- Hibernate (ddl-auto=update) también crea estas tablas al arrancar, pero
-- este script las deja con los mismos nombres de índices y claves que él
-- usa, y además ajusta id_empresa al tipo exacto de usuario.id_usuario
-- (si no coinciden, MySQL rechaza la clave foránea).
--
-- Requiere haber ejecutado antes 01_Ajustes_Tabla_Usuario.sql.
-- Se puede ejecutar varias veces.
-- =====================================================================

USE EcoSolido;

-- receptor --------------------------------------------------------------
CREATE TABLE IF NOT EXISTS receptor (
    id_receptor   INT          NOT NULL AUTO_INCREMENT,
    ruc           VARCHAR(11)  NOT NULL,
    razon_social  VARCHAR(255) NOT NULL,
    tipo          VARCHAR(30)  NOT NULL,          -- ASOCIACION_RECICLADORES | EO_RS
    direccion     VARCHAR(255) NULL,
    distrito      VARCHAR(60)  NULL,
    latitud       DOUBLE       NULL,
    longitud      DOUBLE       NULL,
    activo        BIT(1)       NOT NULL DEFAULT b'1',
    PRIMARY KEY (id_receptor),
    CONSTRAINT UKibnwg7tfbyipvrups0bc135dd UNIQUE (ruc)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

DROP PROCEDURE IF EXISTS eco_crear_tablas_reportes;

DELIMITER $$
CREATE PROCEDURE eco_crear_tablas_reportes()
BEGIN
    DECLARE v_tipo_id_usuario VARCHAR(64);
    DECLARE v_tipo_id_empresa VARCHAR(64);

    -- Tipo exacto de usuario.id_usuario (INT o BIGINT según cómo se creó la tabla)
    SELECT COLUMN_TYPE INTO v_tipo_id_usuario
      FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario' AND COLUMN_NAME = 'id_usuario';

    IF v_tipo_id_usuario IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'No existe la tabla usuario (o su columna id_usuario).';
    END IF;

    -- reporte_valorizacion ----------------------------------------------
    SET @sql = CONCAT(
        'CREATE TABLE IF NOT EXISTS reporte_valorizacion (',
        '  id_reporte          INT            NOT NULL AUTO_INCREMENT,',
        '  id_empresa          ', v_tipo_id_usuario, ' NOT NULL,',
        '  id_receptor         INT            NOT NULL,',
        '  fecha_entrega       DATE           NOT NULL,',
        '  tipo_residuo        VARCHAR(30)    NOT NULL,',
        '  peso_kg             DECIMAL(10,2)  NOT NULL,',
        '  tipo_comprobante    VARCHAR(20)    NOT NULL,',
        '  serie               VARCHAR(4)     NOT NULL,',
        '  numero              VARCHAR(8)     NOT NULL,',
        '  observaciones       VARCHAR(300)   NULL,',
        '  declara_no_proceso  BIT(1)         NOT NULL DEFAULT b''0'',',
        '  estado              VARCHAR(20)    NOT NULL DEFAULT ''PENDIENTE'',',
        '  motivo_observacion  VARCHAR(300)   NULL,',
        '  fecha_registro      DATETIME(6)    NOT NULL,',
        '  PRIMARY KEY (id_reporte),',
        '  CONSTRAINT uq_reporte_comprobante UNIQUE (id_receptor, tipo_comprobante, serie, numero),',
        '  KEY FKo3hqicr2n0h2cqlix0m3vr503 (id_empresa),',
        '  KEY idx_reporte_estado_fecha (estado, fecha_entrega)',
        ') ENGINE = InnoDB DEFAULT CHARSET = utf8mb4');
    PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

    -- Si la tabla ya existía con otro tipo en id_empresa, igualarlo
    SELECT COLUMN_TYPE INTO v_tipo_id_empresa
      FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reporte_valorizacion' AND COLUMN_NAME = 'id_empresa';
    IF v_tipo_id_empresa <> v_tipo_id_usuario THEN
        SET @sql = CONCAT('ALTER TABLE reporte_valorizacion MODIFY id_empresa ', v_tipo_id_usuario, ' NOT NULL');
        PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
    END IF;

    -- Claves foráneas (solo si faltan)
    IF NOT EXISTS (SELECT 1 FROM information_schema.KEY_COLUMN_USAGE
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reporte_valorizacion'
                      AND COLUMN_NAME = 'id_empresa' AND REFERENCED_TABLE_NAME = 'usuario') THEN
        ALTER TABLE reporte_valorizacion
            ADD CONSTRAINT FKo3hqicr2n0h2cqlix0m3vr503 FOREIGN KEY (id_empresa) REFERENCES usuario (id_usuario);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.KEY_COLUMN_USAGE
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reporte_valorizacion'
                      AND COLUMN_NAME = 'id_receptor' AND REFERENCED_TABLE_NAME = 'receptor') THEN
        ALTER TABLE reporte_valorizacion
            ADD CONSTRAINT FKdq6frs9l6yvr35ig8oh86kn0u FOREIGN KEY (id_receptor) REFERENCES receptor (id_receptor);
    END IF;

    -- Índice para el dashboard y la validación del ADMIN (estado + fecha)
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reporte_valorizacion'
                      AND INDEX_NAME = 'idx_reporte_estado_fecha') THEN
        CREATE INDEX idx_reporte_estado_fecha ON reporte_valorizacion (estado, fecha_entrega);
    END IF;
END$$
DELIMITER ;

CALL eco_crear_tablas_reportes();
DROP PROCEDURE eco_crear_tablas_reportes;

-- reporte_foto ------------------------------------------------------------
-- ON DELETE CASCADE: si se borra un reporte, se borran sus fotos
CREATE TABLE IF NOT EXISTS reporte_foto (
    id_foto     INT          NOT NULL AUTO_INCREMENT,
    id_reporte  INT          NOT NULL,
    url_foto    VARCHAR(500) NOT NULL,
    public_id   VARCHAR(200) NULL,
    PRIMARY KEY (id_foto),
    KEY FKgcs3o6xpc6mf18ao1tu2n5kbe (id_reporte),
    CONSTRAINT FKgcs3o6xpc6mf18ao1tu2n5kbe FOREIGN KEY (id_reporte)
        REFERENCES reporte_valorizacion (id_reporte) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Receptores de prueba ---------------------------------------------------
-- Datos ficticios (RUC con dígito verificador válido). Solo se insertan si no existen.
INSERT INTO receptor (ruc, razon_social, tipo, direccion, distrito, latitud, longitud, activo)
SELECT '20600000064', 'ASOCIACION DE RECICLADORES DEMO CARABAYLLO', 'ASOCIACION_RECICLADORES',
       'AV. TUPAC AMARU KM 18', 'CARABAYLLO', -11.8650, -77.0350, b'1'
 WHERE NOT EXISTS (SELECT 1 FROM receptor WHERE ruc = '20600000064');

INSERT INTO receptor (ruc, razon_social, tipo, direccion, distrito, latitud, longitud, activo)
SELECT '20600000072', 'EO-RS DEMO NORTE S.A.C.', 'EO_RS',
       'AV. UNIVERSITARIA 9000', 'CARABAYLLO', -11.8900, -77.0450, b'1'
 WHERE NOT EXISTS (SELECT 1 FROM receptor WHERE ruc = '20600000072');
-- Revisión
SELECT id_receptor, ruc, razon_social, tipo, distrito, activo FROM receptor;
Select * from reporte_valorizacion;
Select * from reporte;