-- =============================================================
-- COMEDOR UNIVERSITARIO UV — ESQUEMA CONSOLIDADO PARA SUPABASE
-- =============================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- -------------------------------------------------------------
-- 1. TIPOS ENUM
-- -------------------------------------------------------------
CREATE TYPE rol_enum AS ENUM ('ADMIN', 'ESTUDIANTE', 'EMPLEADO', 'BECADO', 'DOCENTE');
CREATE TYPE turno_enum AS ENUM ('MANANA', 'TARDE');
CREATE TYPE tipo_comida_enum AS ENUM ('DESAYUNO', 'COMIDA', 'AMBOS');
CREATE TYPE est_solicitud_enum AS ENUM ('PENDIENTE', 'CONFIRMADA', 'CANCELADA', 'EXPIRADA');

CREATE TYPE tipo_plat_enum AS ENUM ('MENU', 'CARTA');
CREATE TYPE cat_menu_enum AS ENUM ('DESAYUNO', 'COMIDA', 'CENA');
CREATE TYPE dia_enum AS ENUM ('LUNES', 'MARTES', 'MIERCOLES', 'JUEVES', 'VIERNES');
CREATE TYPE nivel_huella_enum AS ENUM ('BAJO', 'MEDIO', 'ALTO');
CREATE TYPE categoria_plat_enum AS ENUM (
    'PRINCIPAL', 'BEBIDA', 'POSTRE', 'SANDWICH_TORTA', 'EXTRA', 'SUGERENCIA_CHEF', 'OTRO'
);

CREATE TYPE tipo_pedido_enum AS ENUM ('INMEDIATO', 'ANTICIPADO');
CREATE TYPE estado_pedido_enum AS ENUM ('PENDIENTE', 'PREPARANDO', 'LISTO', 'ENTREGADO', 'CANCELADO');
CREATE TYPE metodo_pago_enum AS ENUM ('EFECTIVO', 'TARJETA', 'BECA', 'MIXTO');
CREATE TYPE est_pago_enum AS ENUM ('PENDIENTE', 'APROBADO', 'RECHAZADO');
CREATE TYPE est_prog_enum AS ENUM ('PENDIENTE', 'EN_PREPARACION', 'LISTO_RECOGIDA', 'RECOGIDO', 'EXPIRADO');

CREATE TYPE tipo_mov_inv_enum AS ENUM ('ENTRADA', 'SALIDA', 'MERMA', 'AJUSTE');
CREATE TYPE est_compra_enum AS ENUM ('PROGRAMADA', 'ENVIADA', 'RECIBIDA', 'CANCELADA');
CREATE TYPE tipo_alerta_enum AS ENUM ('STOCK_BAJO', 'VENCIMIENTO', 'AGOTADO');
CREATE TYPE nivel_alerta_enum AS ENUM ('INFO', 'WARNING', 'CRITICO');

CREATE TYPE tipo_notif_enum AS ENUM (
    'PEDIDO_LISTO', 'PEDIDO_CANCELADO', 'SALDO_BAJO', 'BECA_AGOTADA', 'MENU_NUEVO', 'ALERTA_STOCK'
);
CREATE TYPE canal_notif_enum AS ENUM ('WEB', 'EMAIL', 'PUSH');

-- -------------------------------------------------------------
-- 2. MÓDULO USUARIOS, ROLES Y BECAS
-- -------------------------------------------------------------
CREATE TABLE usuario (
    id_usuario      BIGSERIAL       PRIMARY KEY,
    auth_id         UUID            UNIQUE REFERENCES auth.users(id) ON DELETE SET NULL,
    nombre          VARCHAR(100)    NOT NULL,
    apellidos       VARCHAR(150)    NOT NULL,
    email           VARCHAR(200)    NOT NULL UNIQUE,
    password_hash   VARCHAR(255)    NOT NULL DEFAULT 'SUPABASE_AUTH',
    telefono        VARCHAR(20),
    foto_perfil     VARCHAR(500),
    activo          BOOLEAN         NOT NULL DEFAULT TRUE,
    fecha_registro  TIMESTAMP       NOT NULL DEFAULT NOW(),
    rol             rol_enum        NOT NULL,
    CONSTRAINT chk_email_formato
        CHECK (email ~* '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$')
);

CREATE INDEX idx_usuario_auth   ON usuario(auth_id);
CREATE INDEX idx_usuario_email  ON usuario(email);
CREATE INDEX idx_usuario_rol    ON usuario(rol);

CREATE TABLE estudiante (
    id_estudiante   BIGSERIAL       PRIMARY KEY,
    id_usuario      BIGINT          NOT NULL UNIQUE REFERENCES usuario(id_usuario) ON DELETE CASCADE ON UPDATE CASCADE,
    matricula       VARCHAR(20)     NOT NULL UNIQUE,
    carrera         VARCHAR(200)    NOT NULL,
    semestre        SMALLINT        NOT NULL CHECK (semestre BETWEEN 1 AND 12)
);

CREATE TABLE administrador (
    id_admin        BIGSERIAL       PRIMARY KEY,
    id_usuario      BIGINT          NOT NULL UNIQUE REFERENCES usuario(id_usuario) ON DELETE CASCADE ON UPDATE CASCADE,
    nivel_acceso    SMALLINT        NOT NULL DEFAULT 1 CHECK (nivel_acceso BETWEEN 1 AND 3),
    departamento    VARCHAR(200)    NOT NULL
);

CREATE TABLE empleado_cocina (
    id_empleado     BIGSERIAL       PRIMARY KEY,
    id_usuario      BIGINT          NOT NULL UNIQUE REFERENCES usuario(id_usuario) ON DELETE CASCADE ON UPDATE CASCADE,
    num_empleado    VARCHAR(20)     NOT NULL UNIQUE,
    turno           turno_enum      NOT NULL,
    puesto          VARCHAR(100)    NOT NULL
);

CREATE TABLE docente (
    id_docente              BIGSERIAL       PRIMARY KEY,
    id_usuario              BIGINT          NOT NULL UNIQUE REFERENCES usuario(id_usuario) ON DELETE CASCADE ON UPDATE CASCADE,
    num_empleado_docente    VARCHAR(20)     NOT NULL UNIQUE,
    facultad                VARCHAR(200)    NOT NULL,
    departamento            VARCHAR(200)    NOT NULL,
    categoria               VARCHAR(100)    NOT NULL
);

CREATE TABLE alumno_becado (
    id_becado                   BIGSERIAL    PRIMARY KEY,
    id_estudiante               BIGINT       NOT NULL UNIQUE REFERENCES estudiante(id_estudiante) ON DELETE CASCADE ON UPDATE CASCADE,
    tipo_beca                   VARCHAR(100) NOT NULL,
    comidas_disponibles_semana  SMALLINT     NOT NULL DEFAULT 0 CHECK (comidas_disponibles_semana >= 0),
    comidas_usadas_semana       SMALLINT     NOT NULL DEFAULT 0 CHECK (comidas_usadas_semana >= 0),
    vigencia_desde              DATE         NOT NULL,
    vigencia_hasta              DATE         NOT NULL,
    aplica_solo                 VARCHAR(10)  NOT NULL DEFAULT 'MENU',
    CONSTRAINT chk_vigencia       CHECK (vigencia_hasta > vigencia_desde),
    CONSTRAINT chk_comidas_usadas CHECK (comidas_usadas_semana <= comidas_disponibles_semana),
    CONSTRAINT chk_aplica_solo    CHECK (aplica_solo = 'MENU')
);

CREATE TABLE becados_autorizados (
    id_becado_aut    BIGSERIAL    PRIMARY KEY,
    email            VARCHAR(120) UNIQUE NOT NULL,
    matricula        VARCHAR(20)  UNIQUE NOT NULL,
    nombre_completo  VARCHAR(120) NOT NULL,
    tipo_beca        VARCHAR(50)  NOT NULL DEFAULT 'COMPLETA',
    comidas_semana   INT          NOT NULL DEFAULT 10 CHECK (comidas_semana BETWEEN 1 AND 14),
    vigencia_desde   DATE         NOT NULL DEFAULT CURRENT_DATE,
    vigencia_hasta   DATE         NOT NULL,
    estado           VARCHAR(20)  NOT NULL DEFAULT 'PENDIENTE_REGISTRO'
                       CHECK (estado IN ('PENDIENTE_REGISTRO','REGISTRADO','VENCIDO','CANCELADO')),
    fecha_carga      TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    id_admin_carga   BIGINT       REFERENCES administrador(id_admin),
    notas            TEXT
);

-- Versión final consolidada de apartado_becado (Script 06)
CREATE TABLE apartado_becado (
    id_apartado         BIGSERIAL   PRIMARY KEY,
    id_becado           BIGINT      NOT NULL REFERENCES alumno_becado(id_becado) ON DELETE CASCADE,
    fecha_consumo       DATE        NOT NULL,
    tipo_comida         VARCHAR(20) NOT NULL CHECK (tipo_comida IN ('DESAYUNO','COMIDA')),
    estado              VARCHAR(20) NOT NULL DEFAULT 'APARTADO'
                          CHECK (estado IN ('APARTADO','CONSUMIDO','CANCELADO','NO_RECOGIDO')),
    fecha_creacion      TIMESTAMP   DEFAULT CURRENT_TIMESTAMP,
    fecha_consumo_real  TIMESTAMP,
    notas               TEXT,
    UNIQUE (id_becado, fecha_consumo, tipo_comida)
);

CREATE TABLE tarjeta_usuario (
    id_tarjeta        BIGSERIAL    PRIMARY KEY,
    id_usuario        BIGINT       NOT NULL REFERENCES usuario(id_usuario) ON DELETE CASCADE,
    alias             VARCHAR(50)  NOT NULL,
    marca             VARCHAR(20)  NOT NULL CHECK (marca IN ('VISA','MASTERCARD','AMEX','OTRA')),
    ultimos_4         CHAR(4)      NOT NULL CHECK (ultimos_4 ~ '^[0-9]{4}$'),
    nombre_titular    VARCHAR(120) NOT NULL,
    mes_vencimiento   INT          NOT NULL CHECK (mes_vencimiento BETWEEN 1 AND 12),
    anio_vencimiento  INT          NOT NULL CHECK (anio_vencimiento BETWEEN 2024 AND 2050),
    es_predeterminada BOOLEAN      NOT NULL DEFAULT FALSE,
    fecha_registro    TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    activa            BOOLEAN      NOT NULL DEFAULT TRUE
);

-- -------------------------------------------------------------
-- 3. MÓDULO MENÚ Y PLATILLOS
-- -------------------------------------------------------------
CREATE TABLE platillo (
    id_platillo         BIGSERIAL           PRIMARY KEY,
    nombre              VARCHAR(200)        NOT NULL,
    descripcion         TEXT,
    precio              NUMERIC(8,2)        NOT NULL CHECK (precio > 0),
    precio_subsidiado   NUMERIC(8,2)        CHECK (precio_subsidiado >= 0),
    imagen              VARCHAR(500),
    disponible          BOOLEAN             NOT NULL DEFAULT TRUE,
    tipo                tipo_plat_enum      NOT NULL,
    categoria           categoria_plat_enum NOT NULL DEFAULT 'OTRO',
    tiempo_prep         SMALLINT            NOT NULL DEFAULT 15 CHECK (tiempo_prep > 0),
    CONSTRAINT chk_precio_subsidiado
        CHECK (precio_subsidiado IS NULL OR precio_subsidiado <= precio)
);

CREATE INDEX idx_platillo_tipo       ON platillo(tipo);
CREATE INDEX idx_platillo_categoria  ON platillo(categoria);
CREATE INDEX idx_platillo_disponible ON platillo(disponible);

CREATE TABLE informacion_nutricional (
    id_nutricional      BIGSERIAL       PRIMARY KEY,
    id_platillo         BIGINT          NOT NULL UNIQUE REFERENCES platillo(id_platillo) ON DELETE CASCADE ON UPDATE CASCADE,
    calorias            NUMERIC(7,2)    CHECK (calorias >= 0),
    proteinas           NUMERIC(6,2)    CHECK (proteinas >= 0),
    carbohidratos       NUMERIC(6,2)    CHECK (carbohidratos >= 0),
    grasas              NUMERIC(6,2)    CHECK (grasas >= 0),
    fibra               NUMERIC(6,2)    CHECK (fibra >= 0),
    sodio               NUMERIC(7,2)    CHECK (sodio >= 0),
    azucar              NUMERIC(6,2)    CHECK (azucar >= 0),
    alergenos           VARCHAR(500),
    es_vegetariano      BOOLEAN         NOT NULL DEFAULT FALSE,
    es_vegano           BOOLEAN         NOT NULL DEFAULT FALSE,
    es_gluten_free      BOOLEAN         NOT NULL DEFAULT FALSE,
    huella_carbono_kg   NUMERIC(6,3)    CHECK (huella_carbono_kg >= 0),
    nivel_huella        nivel_huella_enum
);

CREATE TABLE menu_semanal (
    id_menu         BIGSERIAL   PRIMARY KEY,
    id_admin        BIGINT      NOT NULL REFERENCES administrador(id_admin) ON DELETE RESTRICT ON UPDATE CASCADE,
    semana          SMALLINT    NOT NULL CHECK (semana BETWEEN 1 AND 53),
    anio            SMALLINT    NOT NULL CHECK (anio >= 2024),
    fecha_inicio    DATE        NOT NULL,
    fecha_fin       DATE        NOT NULL,
    activo          BOOLEAN     NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_menu_semana_anio UNIQUE (semana, anio),
    CONSTRAINT chk_menu_fechas     CHECK (fecha_fin > fecha_inicio)
);

CREATE TABLE dia_menu (
    id_dia_menu             BIGSERIAL   PRIMARY KEY,
    id_menu                 BIGINT      NOT NULL REFERENCES menu_semanal(id_menu) ON DELETE CASCADE ON UPDATE CASCADE,
    dia_semana              dia_enum    NOT NULL,
    disponible              BOOLEAN     NOT NULL DEFAULT TRUE,
    cupo_total              SMALLINT    NOT NULL DEFAULT 110 CHECK (cupo_total BETWEEN 1 AND 500),
    cupo_apartado_becados   SMALLINT    NOT NULL DEFAULT 0 CHECK (cupo_apartado_becados >= 0),
    cupo_venta_general      SMALLINT    GENERATED ALWAYS AS (cupo_total - cupo_apartado_becados) STORED,
    cupo_restante           SMALLINT    NOT NULL DEFAULT 110,
    CONSTRAINT uq_dia_menu_semana UNIQUE (id_menu, dia_semana),
    CONSTRAINT chk_cupo_apartado  CHECK (cupo_apartado_becados <= cupo_total),
    CONSTRAINT chk_cupo_restante  CHECK (cupo_restante >= 0 AND cupo_restante <= cupo_total)
);

CREATE TABLE dia_menu_platillo (
    id_dia_menu_platillo    BIGSERIAL       PRIMARY KEY,
    id_dia_menu             BIGINT          NOT NULL REFERENCES dia_menu(id_dia_menu) ON DELETE CASCADE ON UPDATE CASCADE,
    id_platillo             BIGINT          NOT NULL REFERENCES platillo(id_platillo) ON DELETE RESTRICT ON UPDATE CASCADE,
    categoria               cat_menu_enum   NOT NULL,
    cantidad                SMALLINT        NOT NULL DEFAULT 50 CHECK (cantidad > 0),
    vendidos                SMALLINT        NOT NULL DEFAULT 0 CHECK (vendidos >= 0),
    CONSTRAINT uq_dmp_dia_platillo_cat UNIQUE (id_dia_menu, id_platillo, categoria)
);

CREATE TABLE menu_carta (
    id_menu_carta       BIGSERIAL    PRIMARY KEY,
    id_platillo         BIGINT       NOT NULL UNIQUE REFERENCES platillo(id_platillo) ON DELETE CASCADE ON UPDATE CASCADE,
    nombre              VARCHAR(200) NOT NULL,
    descripcion         TEXT,
    disponible_desde    TIME         NOT NULL DEFAULT '07:00:00',
    disponible_hasta    TIME         NOT NULL DEFAULT '18:00:00',
    dias_disponibles    VARCHAR(100) NOT NULL DEFAULT 'LUNES,MARTES,MIERCOLES,JUEVES,VIERNES',
    activo              BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_carta_horario CHECK (disponible_hasta > disponible_desde)
);

CREATE TABLE ingrediente (
    id_ingrediente      BIGSERIAL       PRIMARY KEY,
    nombre              VARCHAR(200)    NOT NULL UNIQUE,
    descripcion         TEXT,
    unidad_medida       VARCHAR(20)     NOT NULL,
    stock_actual        NUMERIC(10,3)   NOT NULL DEFAULT 0 CHECK (stock_actual >= 0),
    stock_minimo        NUMERIC(10,3)   NOT NULL DEFAULT 0 CHECK (stock_minimo >= 0),
    stock_maximo        NUMERIC(10,3)   CHECK (stock_maximo > 0),
    precio_unitario     NUMERIC(10,2)   NOT NULL CHECK (precio_unitario > 0),
    proveedor           VARCHAR(200),
    categoria           VARCHAR(100),
    activo              BOOLEAN         NOT NULL DEFAULT TRUE
);

CREATE TABLE platillo_ingrediente (
    id_rel          BIGSERIAL       PRIMARY KEY,
    id_platillo     BIGINT          NOT NULL REFERENCES platillo(id_platillo) ON DELETE CASCADE ON UPDATE CASCADE,
    id_ingrediente  BIGINT          NOT NULL REFERENCES ingrediente(id_ingrediente) ON DELETE RESTRICT ON UPDATE CASCADE,
    cantidad        NUMERIC(10,3)   NOT NULL CHECK (cantidad > 0),
    unidad          VARCHAR(20)     NOT NULL,
    CONSTRAINT uq_pi_platillo_ingrediente UNIQUE (id_platillo, id_ingrediente)
);

-- -------------------------------------------------------------
-- 4. MÓDULO PEDIDOS Y PAGOS
-- -------------------------------------------------------------
CREATE SEQUENCE IF NOT EXISTS seq_folio_pedido START 1;

CREATE TABLE pedido (
    id_pedido       BIGSERIAL           PRIMARY KEY,
    id_usuario      BIGINT              NOT NULL REFERENCES usuario(id_usuario),
    folio           VARCHAR(20)         NOT NULL UNIQUE,
    fecha_creacion  TIMESTAMP           NOT NULL DEFAULT NOW(),
    tipo            tipo_pedido_enum    NOT NULL DEFAULT 'INMEDIATO',
    estado          estado_pedido_enum  NOT NULL DEFAULT 'PENDIENTE',
    subtotal        NUMERIC(10,2)       NOT NULL DEFAULT 0 CHECK (subtotal >= 0),
    descuento_beca  NUMERIC(10,2)       NOT NULL DEFAULT 0 CHECK (descuento_beca >= 0),
    total           NUMERIC(10,2)       NOT NULL DEFAULT 0 CHECK (total >= 0),
    notas           TEXT,
    CONSTRAINT chk_total_pedido CHECK (total = subtotal - descuento_beca)
);

CREATE INDEX idx_pedido_usuario ON pedido(id_usuario);
CREATE INDEX idx_pedido_estado  ON pedido(estado);
CREATE INDEX idx_pedido_fecha   ON pedido(fecha_creacion DESC);

CREATE OR REPLACE FUNCTION generar_folio() RETURNS TEXT AS $$
BEGIN
    RETURN 'PED-' || TO_CHAR(NOW(), 'YYYYMMDD') || '-' || LPAD(nextval('seq_folio_pedido')::TEXT, 4, '0');
END;
$$ LANGUAGE plpgsql;

CREATE TABLE detalle_pedido (
    id_detalle          BIGSERIAL     PRIMARY KEY,
    id_pedido           BIGINT        NOT NULL REFERENCES pedido(id_pedido) ON DELETE CASCADE,
    id_platillo         BIGINT        NOT NULL REFERENCES platillo(id_platillo) ON DELETE RESTRICT,
    cantidad            SMALLINT      NOT NULL DEFAULT 1 CHECK (cantidad > 0),
    precio_unitario     NUMERIC(10,2) NOT NULL CHECK (precio_unitario >= 0),
    subtotal            NUMERIC(10,2) NOT NULL CHECK (subtotal >= 0),
    cubierto_por_beca   BOOLEAN       NOT NULL DEFAULT FALSE,
    personalizaciones   TEXT,
    CONSTRAINT chk_subtotal_detalle CHECK (subtotal = precio_unitario * cantidad)
);

CREATE TABLE programacion_pedido (
    id_programacion      BIGSERIAL     PRIMARY KEY,
    id_pedido            BIGINT        NOT NULL UNIQUE REFERENCES pedido(id_pedido) ON DELETE CASCADE,
    fecha_recogida       DATE          NOT NULL,
    hora_recogida        TIME          NOT NULL,
    lugar_recogida       VARCHAR(200)  NOT NULL DEFAULT 'Ventanilla principal',
    recordatorio_enviado BOOLEAN       NOT NULL DEFAULT FALSE,
    minutos_anticipacion SMALLINT      NOT NULL DEFAULT 30,
    estado_prog          est_prog_enum NOT NULL DEFAULT 'PENDIENTE',
    CONSTRAINT chk_hora_recogida CHECK (hora_recogida BETWEEN '07:00:00' AND '18:00:00')
);

CREATE TABLE pago (
    id_pago         BIGSERIAL        PRIMARY KEY,
    id_pedido       BIGINT           NOT NULL UNIQUE REFERENCES pedido(id_pedido),
    id_usuario      BIGINT           NOT NULL REFERENCES usuario(id_usuario),
    monto           NUMERIC(10,2)    NOT NULL CHECK (monto >= 0),
    monto_beca      NUMERIC(10,2)    NOT NULL DEFAULT 0,
    monto_efectivo  NUMERIC(10,2)    NOT NULL DEFAULT 0,
    metodo_pago     metodo_pago_enum NOT NULL,
    estado          est_pago_enum    NOT NULL DEFAULT 'PENDIENTE',
    fecha_pago      TIMESTAMP        NOT NULL DEFAULT NOW(),
    referencia      VARCHAR(100),
    comprobante     VARCHAR(500),
    CONSTRAINT chk_monto_total CHECK (monto = monto_beca + monto_efectivo)
);

CREATE TABLE registro_pago (
    id_registro  BIGSERIAL        PRIMARY KEY,
    id_pago      BIGINT           NOT NULL REFERENCES pago(id_pago) ON DELETE CASCADE,
    id_usuario   BIGINT           NOT NULL REFERENCES usuario(id_usuario),
    metodo_pago  metodo_pago_enum NOT NULL,
    monto        NUMERIC(10,2)    NOT NULL,
    monto_beca   NUMERIC(10,2)    NOT NULL DEFAULT 0,
    descripcion  VARCHAR(300),
    fecha        TIMESTAMP        NOT NULL DEFAULT NOW()
);

CREATE TABLE estado_pedido_log (
    id_log          BIGSERIAL          PRIMARY KEY,
    id_pedido       BIGINT             NOT NULL REFERENCES pedido(id_pedido) ON DELETE CASCADE,
    id_empleado     BIGINT             NOT NULL REFERENCES empleado_cocina(id_empleado),
    estado_anterior estado_pedido_enum,
    estado_nuevo    estado_pedido_enum NOT NULL,
    fecha_cambio    TIMESTAMP          NOT NULL DEFAULT NOW(),
    comentario      TEXT
);

CREATE TABLE historial_pedido (
    id_historial BIGSERIAL PRIMARY KEY,
    id_usuario   BIGINT    NOT NULL REFERENCES usuario(id_usuario) ON DELETE CASCADE,
    id_pedido    BIGINT    NOT NULL UNIQUE REFERENCES pedido(id_pedido) ON DELETE CASCADE,
    resumen      TEXT,
    calificado   BOOLEAN   NOT NULL DEFAULT FALSE,
    fecha        DATE      NOT NULL DEFAULT CURRENT_DATE
);

-- -------------------------------------------------------------
-- 5. MÓDULO INVENTARIO, CALIFICACIONES Y NOTIFICACIONES
-- -------------------------------------------------------------
CREATE TABLE movimiento_inventario (
    id_mov           BIGSERIAL         PRIMARY KEY,
    id_ingrediente   BIGINT            NOT NULL REFERENCES ingrediente(id_ingrediente) ON DELETE RESTRICT ON UPDATE CASCADE,
    id_usuario       BIGINT            NOT NULL REFERENCES usuario(id_usuario) ON DELETE RESTRICT ON UPDATE CASCADE,
    tipo             tipo_mov_inv_enum NOT NULL,
    cantidad         NUMERIC(10,3)     NOT NULL CHECK (cantidad > 0),
    stock_resultante NUMERIC(10,3)     NOT NULL CHECK (stock_resultante >= 0),
    motivo           VARCHAR(300),
    fecha            TIMESTAMP         NOT NULL DEFAULT NOW()
);

CREATE TABLE alerta_inventario (
    id_alerta       BIGSERIAL         PRIMARY KEY,
    id_ingrediente  BIGINT            NOT NULL REFERENCES ingrediente(id_ingrediente) ON DELETE CASCADE ON UPDATE CASCADE,
    id_admin        BIGINT            REFERENCES administrador(id_admin) ON DELETE SET NULL ON UPDATE CASCADE,
    tipo            tipo_alerta_enum  NOT NULL,
    mensaje         VARCHAR(500)      NOT NULL,
    nivel           nivel_alerta_enum NOT NULL,
    fecha_generada  TIMESTAMP         NOT NULL DEFAULT NOW(),
    atendida        BOOLEAN           NOT NULL DEFAULT FALSE
);

CREATE TABLE calificacion (
    id_calificacion BIGSERIAL   PRIMARY KEY,
    id_usuario      BIGINT      NOT NULL REFERENCES usuario(id_usuario) ON DELETE CASCADE ON UPDATE CASCADE,
    id_platillo     BIGINT      NOT NULL REFERENCES platillo(id_platillo) ON DELETE CASCADE ON UPDATE CASCADE,
    id_pedido       BIGINT      NOT NULL UNIQUE REFERENCES pedido(id_pedido) ON DELETE CASCADE ON UPDATE CASCADE,
    puntuacion      SMALLINT    NOT NULL CHECK (puntuacion BETWEEN 1 AND 5),
    comentario      TEXT,
    fecha           TIMESTAMP   NOT NULL DEFAULT NOW(),
    aprobada        BOOLEAN     NOT NULL DEFAULT TRUE
);

CREATE TABLE respuesta_calificacion (
    id_respuesta    BIGSERIAL   PRIMARY KEY,
    id_calificacion BIGINT      NOT NULL UNIQUE REFERENCES calificacion(id_calificacion) ON DELETE CASCADE ON UPDATE CASCADE,
    id_admin        BIGINT      NOT NULL REFERENCES administrador(id_admin) ON DELETE RESTRICT ON UPDATE CASCADE,
    respuesta       TEXT        NOT NULL,
    fecha           TIMESTAMP   NOT NULL DEFAULT NOW()
);

CREATE TABLE estadistica_platillo (
    id_est                  BIGSERIAL       PRIMARY KEY,
    id_platillo             BIGINT          NOT NULL UNIQUE REFERENCES platillo(id_platillo) ON DELETE CASCADE ON UPDATE CASCADE,
    promedio_calif          NUMERIC(3,2)    NOT NULL DEFAULT 0 CHECK (promedio_calif BETWEEN 0 AND 5),
    total_calif             INTEGER         NOT NULL DEFAULT 0,
    total_pedidos           INTEGER         NOT NULL DEFAULT 0,
    ingreso_total           NUMERIC(12,2)   NOT NULL DEFAULT 0,
    ultima_actualizacion    TIMESTAMP       NOT NULL DEFAULT NOW()
);

CREATE TABLE plantilla_notificacion (
    id_plantilla    BIGSERIAL           PRIMARY KEY,
    tipo            tipo_notif_enum     NOT NULL UNIQUE,
    asunto          VARCHAR(200)        NOT NULL,
    cuerpo_html     TEXT                NOT NULL,
    activa          BOOLEAN             NOT NULL DEFAULT TRUE
);

CREATE TABLE notificacion (
    id_notificacion     BIGSERIAL           PRIMARY KEY,
    id_usuario          BIGINT              NOT NULL REFERENCES usuario(id_usuario) ON DELETE CASCADE ON UPDATE CASCADE,
    titulo              VARCHAR(200)        NOT NULL,
    mensaje             TEXT                NOT NULL,
    tipo                tipo_notif_enum     NOT NULL,
    leida               BOOLEAN             NOT NULL DEFAULT FALSE,
    fecha_envio         TIMESTAMP           NOT NULL DEFAULT NOW(),
    fecha_lectura       TIMESTAMP,
    canal               canal_notif_enum    NOT NULL DEFAULT 'PUSH',
    id_referencia       BIGINT,
    modulo_referencia   VARCHAR(50)
);

-- -------------------------------------------------------------
-- 6. FUNCIONES Y TRIGGERS AUTOMÁTICOS DE BD
-- -------------------------------------------------------------
CREATE OR REPLACE FUNCTION validar_rol_usuario() RETURNS TRIGGER AS $$
DECLARE v_rol rol_enum;
BEGIN
    SELECT rol INTO v_rol FROM usuario WHERE id_usuario = NEW.id_usuario;
    IF TG_TABLE_NAME = 'estudiante' AND v_rol NOT IN ('ESTUDIANTE', 'BECADO') THEN
        RAISE EXCEPTION 'El usuario % tiene rol %, no puede ser Estudiante', NEW.id_usuario, v_rol;
    ELSIF TG_TABLE_NAME = 'administrador' AND v_rol != 'ADMIN' THEN
        RAISE EXCEPTION 'El usuario % tiene rol %, no puede ser Administrador', NEW.id_usuario, v_rol;
    ELSIF TG_TABLE_NAME = 'empleado_cocina' AND v_rol != 'EMPLEADO' THEN
        RAISE EXCEPTION 'El usuario % tiene rol %, no puede ser EmpleadoCocina', NEW.id_usuario, v_rol;
    ELSIF TG_TABLE_NAME = 'docente' AND v_rol != 'DOCENTE' THEN
        RAISE EXCEPTION 'El usuario % tiene rol %, no puede ser Docente', NEW.id_usuario, v_rol;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_validar_rol_estudiante BEFORE INSERT OR UPDATE ON estudiante FOR EACH ROW EXECUTE FUNCTION validar_rol_usuario();
CREATE TRIGGER trg_validar_rol_admin BEFORE INSERT OR UPDATE ON administrador FOR EACH ROW EXECUTE FUNCTION validar_rol_usuario();
CREATE TRIGGER trg_validar_rol_empleado BEFORE INSERT OR UPDATE ON empleado_cocina FOR EACH ROW EXECUTE FUNCTION validar_rol_usuario();
CREATE TRIGGER trg_validar_rol_docente BEFORE INSERT OR UPDATE ON docente FOR EACH ROW EXECUTE FUNCTION validar_rol_usuario();

CREATE OR REPLACE FUNCTION validar_menu_activo() RETURNS TRIGGER AS $$
BEGIN
    IF NEW.activo = TRUE THEN
        UPDATE menu_semanal SET activo = FALSE WHERE id_menu != NEW.id_menu AND activo = TRUE;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_menu_activo BEFORE INSERT OR UPDATE ON menu_semanal FOR EACH ROW EXECUTE FUNCTION validar_menu_activo();

CREATE OR REPLACE FUNCTION validar_tipo_platillo_carta() RETURNS TRIGGER AS $$
BEGIN
    IF (SELECT tipo FROM platillo WHERE id_platillo = NEW.id_platillo) != 'CARTA' THEN
        RAISE EXCEPTION 'El platillo % no es de tipo CARTA', NEW.id_platillo;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_validar_tipo_carta BEFORE INSERT OR UPDATE ON menu_carta FOR EACH ROW EXECUTE FUNCTION validar_tipo_platillo_carta();

CREATE OR REPLACE FUNCTION calcular_nivel_huella() RETURNS TRIGGER AS $$
BEGIN
    IF NEW.huella_carbono_kg IS NOT NULL THEN
        NEW.nivel_huella := CASE
            WHEN NEW.huella_carbono_kg < 1.0  THEN 'BAJO'::nivel_huella_enum
            WHEN NEW.huella_carbono_kg <= 3.0 THEN 'MEDIO'::nivel_huella_enum
            ELSE 'ALTO'::nivel_huella_enum
        END;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_nivel_huella BEFORE INSERT OR UPDATE ON informacion_nutricional FOR EACH ROW EXECUTE FUNCTION calcular_nivel_huella();

CREATE OR REPLACE FUNCTION crear_estadistica_platillo() RETURNS TRIGGER AS $$
BEGIN
    INSERT INTO estadistica_platillo (id_platillo) VALUES (NEW.id_platillo) ON CONFLICT (id_platillo) DO NOTHING;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_crear_estadistica AFTER INSERT ON platillo FOR EACH ROW EXECUTE FUNCTION crear_estadistica_platillo();

CREATE OR REPLACE FUNCTION actualizar_stock_ingrediente() RETURNS TRIGGER AS $$
BEGIN
    IF NEW.tipo = 'ENTRADA' THEN
        UPDATE ingrediente SET stock_actual = stock_actual + NEW.cantidad WHERE id_ingrediente = NEW.id_ingrediente;
    ELSIF NEW.tipo IN ('SALIDA', 'MERMA') THEN
        UPDATE ingrediente SET stock_actual = GREATEST(stock_actual - NEW.cantidad, 0) WHERE id_ingrediente = NEW.id_ingrediente;
    ELSIF NEW.tipo = 'AJUSTE' THEN
        UPDATE ingrediente SET stock_actual = NEW.cantidad WHERE id_ingrediente = NEW.id_ingrediente;
    END IF;

    UPDATE movimiento_inventario
    SET stock_resultante = (SELECT stock_actual FROM ingrediente WHERE id_ingrediente = NEW.id_ingrediente)
    WHERE id_mov = NEW.id_mov;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_actualizar_stock AFTER INSERT ON movimiento_inventario FOR EACH ROW EXECUTE FUNCTION actualizar_stock_ingrediente();

CREATE OR REPLACE FUNCTION verificar_stock_minimo() RETURNS TRIGGER AS $$
DECLARE
    v_nivel nivel_alerta_enum;
    v_tipo  tipo_alerta_enum;
    v_msg   VARCHAR;
BEGIN
    IF NEW.stock_actual = 0 THEN
        v_tipo := 'AGOTADO'; v_nivel := 'CRITICO';
        v_msg := 'AGOTADO: ' || NEW.nombre || ' — stock en 0';
    ELSIF NEW.stock_actual < NEW.stock_minimo THEN
        v_tipo := 'STOCK_BAJO';
        v_nivel := CASE WHEN NEW.stock_actual < NEW.stock_minimo * 0.5 THEN 'CRITICO'::nivel_alerta_enum ELSE 'WARNING'::nivel_alerta_enum END;
        v_msg := 'Stock bajo: ' || NEW.nombre || ' — actual: ' || NEW.stock_actual || ', mínimo: ' || NEW.stock_minimo;
    ELSE
        RETURN NEW;
    END IF;

    INSERT INTO alerta_inventario (id_ingrediente, tipo, mensaje, nivel)
    SELECT NEW.id_ingrediente, v_tipo, v_msg, v_nivel
    WHERE NOT EXISTS (
        SELECT 1 FROM alerta_inventario WHERE id_ingrediente = NEW.id_ingrediente AND tipo = v_tipo AND atendida = FALSE
    );
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_verificar_stock AFTER UPDATE OF stock_actual ON ingrediente FOR EACH ROW EXECUTE FUNCTION verificar_stock_minimo();

CREATE OR REPLACE FUNCTION al_entregar_pedido() RETURNS TRIGGER AS $$
DECLARE v_resumen TEXT;
BEGIN
    IF NEW.estado = 'ENTREGADO' AND OLD.estado != 'ENTREGADO' THEN
        SELECT STRING_AGG(p.nombre || ' x' || dp.cantidad, ', ') INTO v_resumen
        FROM detalle_pedido dp JOIN platillo p ON dp.id_platillo = p.id_platillo
        WHERE dp.id_pedido = NEW.id_pedido;

        INSERT INTO historial_pedido (id_usuario, id_pedido, resumen, fecha)
        VALUES (NEW.id_usuario, NEW.id_pedido, v_resumen, CURRENT_DATE)
        ON CONFLICT (id_pedido) DO NOTHING;

        IF EXISTS (SELECT 1 FROM detalle_pedido WHERE id_pedido = NEW.id_pedido AND cubierto_por_beca = TRUE) THEN
            UPDATE alumno_becado ab
            SET comidas_usadas_semana = LEAST(comidas_usadas_semana + 1, comidas_disponibles_semana)
            FROM estudiante e
            WHERE ab.id_estudiante = e.id_estudiante AND e.id_usuario = NEW.id_usuario;
        END IF;

        UPDATE estadistica_platillo ep
        SET total_pedidos = total_pedidos + 1,
            ingreso_total = ingreso_total + dp.subtotal,
            ultima_actualizacion = NOW()
        FROM detalle_pedido dp
        WHERE dp.id_pedido = NEW.id_pedido AND dp.id_platillo = ep.id_platillo;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_al_entregar_pedido AFTER UPDATE ON pedido FOR EACH ROW EXECUTE FUNCTION al_entregar_pedido();

CREATE OR REPLACE FUNCTION al_confirmar_pago() RETURNS TRIGGER AS $$
BEGIN
    IF NEW.estado = 'APROBADO' AND OLD.estado = 'PENDIENTE' THEN
        UPDATE pedido SET estado = 'PREPARANDO' WHERE id_pedido = NEW.id_pedido AND estado = 'PENDIENTE';
        INSERT INTO registro_pago (id_pago, id_usuario, metodo_pago, monto, monto_beca, descripcion)
        VALUES (NEW.id_pago, NEW.id_usuario, NEW.metodo_pago, NEW.monto, NEW.monto_beca,
                'Pago confirmado pedido ' || (SELECT folio FROM pedido WHERE id_pedido = NEW.id_pedido));
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_al_confirmar_pago AFTER UPDATE ON pago FOR EACH ROW EXECUTE FUNCTION al_confirmar_pago();

CREATE OR REPLACE FUNCTION enviar_notificacion(
    p_id_usuario BIGINT, p_tipo tipo_notif_enum, p_id_referencia BIGINT DEFAULT NULL, p_modulo VARCHAR DEFAULT NULL
) RETURNS VOID AS $$
DECLARE v_plantilla RECORD; v_titulo VARCHAR; v_mensaje TEXT;
BEGIN
    SELECT asunto, cuerpo_html INTO v_plantilla FROM plantilla_notificacion WHERE tipo = p_tipo AND activa = TRUE;
    IF NOT FOUND THEN
        v_titulo := p_tipo::TEXT; v_mensaje := 'Tienes una nueva notificación.';
    ELSE
        v_titulo := v_plantilla.asunto; v_mensaje := v_plantilla.cuerpo_html;
    END IF;
    INSERT INTO notificacion (id_usuario, titulo, mensaje, tipo, canal, id_referencia, modulo_referencia)
    VALUES (p_id_usuario, v_titulo, v_mensaje, p_tipo, 'PUSH', p_id_referencia, p_modulo);
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION notificar_cambio_estado() RETURNS TRIGGER AS $$
DECLARE v_ya_existe BOOLEAN;
BEGIN
    IF NEW.estado = 'LISTO' AND OLD.estado != 'LISTO' THEN
        SELECT EXISTS(SELECT 1 FROM notificacion WHERE id_usuario = NEW.id_usuario AND tipo = 'PEDIDO_LISTO' AND id_referencia = NEW.id_pedido AND leida = FALSE) INTO v_ya_existe;
        IF NOT v_ya_existe THEN PERFORM enviar_notificacion(NEW.id_usuario, 'PEDIDO_LISTO', NEW.id_pedido, 'PEDIDO'); END IF;
    ELSIF NEW.estado = 'CANCELADO' AND OLD.estado != 'CANCELADO' THEN
        SELECT EXISTS(SELECT 1 FROM notificacion WHERE id_usuario = NEW.id_usuario AND tipo = 'PEDIDO_CANCELADO' AND id_referencia = NEW.id_pedido AND leida = FALSE) INTO v_ya_existe;
        IF NOT v_ya_existe THEN PERFORM enviar_notificacion(NEW.id_usuario, 'PEDIDO_CANCELADO', NEW.id_pedido, 'PEDIDO'); END IF;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_notificar_estado AFTER UPDATE ON pedido FOR EACH ROW EXECUTE FUNCTION notificar_cambio_estado();

CREATE OR REPLACE FUNCTION notificar_beca_agotada() RETURNS TRIGGER AS $$
DECLARE v_id_usuario BIGINT;
BEGIN
    IF NEW.comidas_usadas_semana >= NEW.comidas_disponibles_semana AND OLD.comidas_usadas_semana < OLD.comidas_disponibles_semana THEN
        SELECT e.id_usuario INTO v_id_usuario FROM estudiante e WHERE e.id_estudiante = NEW.id_estudiante;
        PERFORM enviar_notificacion(v_id_usuario, 'BECA_AGOTADA', NEW.id_becado, 'BECA');
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_notificar_beca AFTER UPDATE ON alumno_becado FOR EACH ROW EXECUTE FUNCTION notificar_beca_agotada();

CREATE OR REPLACE FUNCTION validar_pedido_entregado() RETURNS TRIGGER AS $$
BEGIN
    IF (SELECT estado FROM pedido WHERE id_pedido = NEW.id_pedido) != 'ENTREGADO' THEN
        RAISE EXCEPTION 'Solo se puede calificar un pedido con estado ENTREGADO. Pedido %', NEW.id_pedido;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_validar_pedido_entregado BEFORE INSERT ON calificacion FOR EACH ROW EXECUTE FUNCTION validar_pedido_entregado();

CREATE OR REPLACE FUNCTION recalcular_estadistica() RETURNS TRIGGER AS $$
BEGIN
    UPDATE estadistica_platillo
    SET promedio_calif = (SELECT ROUND(AVG(puntuacion)::NUMERIC, 2) FROM calificacion WHERE id_platillo = NEW.id_platillo AND aprobada = TRUE),
        total_calif = (SELECT COUNT(*) FROM calificacion WHERE id_platillo = NEW.id_platillo AND aprobada = TRUE),
        ultima_actualizacion = NOW()
    WHERE id_platillo = NEW.id_platillo;
    UPDATE historial_pedido SET calificado = TRUE WHERE id_pedido = NEW.id_pedido;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_recalcular_estadistica AFTER INSERT OR UPDATE ON calificacion FOR EACH ROW EXECUTE FUNCTION recalcular_estadistica();

-- -------------------------------------------------------------
-- 7. VISTAS PARA LA APP ANDROID
-- -------------------------------------------------------------
CREATE OR REPLACE VIEW vista_usuarios_completa WITH (security_invoker = true) AS
SELECT
    u.id_usuario, u.auth_id, u.nombre, u.apellidos, u.email, u.telefono, u.foto_perfil, u.activo, u.fecha_registro, u.rol,
    e.id_estudiante, e.matricula, e.carrera, e.semestre,
    b.id_becado, b.tipo_beca, b.comidas_disponibles_semana, b.comidas_usadas_semana, b.vigencia_desde, b.vigencia_hasta,
    ec.id_empleado, ec.num_empleado, ec.turno, ec.puesto,
    d.id_docente, d.num_empleado_docente, d.facultad, d.departamento, d.categoria,
    a.id_admin, a.nivel_acceso
FROM usuario u
LEFT JOIN estudiante      e  ON u.id_usuario = e.id_usuario
LEFT JOIN alumno_becado   b  ON e.id_estudiante = b.id_estudiante
LEFT JOIN empleado_cocina ec ON u.id_usuario = ec.id_usuario
LEFT JOIN docente         d  ON u.id_usuario = d.id_usuario
LEFT JOIN administrador   a  ON u.id_usuario = a.id_usuario;

CREATE OR REPLACE VIEW vista_menu_del_dia AS
SELECT
    ms.id_menu, ms.semana, ms.anio,
    dm.id_dia_menu, dm.dia_semana, dm.cupo_total, dm.cupo_restante, dm.cupo_apartado_becados,
    dmp.id_dia_menu_platillo, dmp.categoria AS turno_menu, dmp.cantidad AS cupo_platillo, dmp.vendidos AS vendidos_platillo,
    (dmp.cantidad - dmp.vendidos) AS disponibles_platillo,
    p.id_platillo, p.nombre AS nombre_platillo, p.descripcion, p.precio, p.precio_subsidiado,
    p.imagen, p.tipo, p.categoria AS categoria_platillo, p.tiempo_prep,
    COALESCE(ep.promedio_calif, 0) AS promedio_calif, COALESCE(ep.total_calif, 0) AS total_calif,
    n.calorias, n.proteinas, n.carbohidratos, n.grasas, n.fibra, n.sodio, n.azucar,
    n.huella_carbono_kg, n.nivel_huella, n.es_vegetariano, n.es_vegano, n.es_gluten_free, n.alergenos
FROM menu_semanal ms
JOIN dia_menu          dm  ON ms.id_menu = dm.id_menu
JOIN dia_menu_platillo dmp ON dm.id_dia_menu = dmp.id_dia_menu
JOIN platillo          p   ON dmp.id_platillo = p.id_platillo
LEFT JOIN informacion_nutricional n  ON p.id_platillo = n.id_platillo
LEFT JOIN estadistica_platillo    ep ON p.id_platillo = ep.id_platillo
WHERE ms.activo = TRUE AND dm.disponible = TRUE AND p.disponible = TRUE;

CREATE OR REPLACE VIEW vista_menu_carta AS
SELECT
    mc.id_menu_carta, mc.disponible_desde, mc.disponible_hasta, mc.dias_disponibles,
    p.id_platillo, p.nombre AS nombre_platillo, p.descripcion, p.precio, p.precio_subsidiado,
    p.imagen, p.tipo, p.categoria AS categoria_platillo, p.tiempo_prep,
    COALESCE(ep.promedio_calif, 0) AS promedio_calif, COALESCE(ep.total_calif, 0) AS total_calif,
    n.calorias, n.proteinas, n.carbohidratos, n.grasas, n.huella_carbono_kg, n.nivel_huella,
    n.es_vegetariano, n.es_vegano, n.es_gluten_free, n.alergenos
FROM menu_carta mc
JOIN platillo p ON mc.id_platillo = p.id_platillo
LEFT JOIN informacion_nutricional n  ON p.id_platillo = n.id_platillo
LEFT JOIN estadistica_platillo    ep ON p.id_platillo = ep.id_platillo
WHERE mc.activo = TRUE AND p.disponible = TRUE;

CREATE OR REPLACE VIEW vista_pedidos_activos WITH (security_invoker = true) AS
SELECT
    p.id_pedido, p.id_usuario, p.folio, p.fecha_creacion, p.tipo, p.estado, p.subtotal, p.descuento_beca, p.total, p.notas,
    u.nombre || ' ' || u.apellidos AS nombre_cliente, u.rol AS rol_cliente,
    prog.hora_recogida, prog.fecha_recogida, prog.lugar_recogida, prog.estado_prog,
    STRING_AGG(pl.nombre || ' x' || dp.cantidad, ' | ' ORDER BY pl.nombre) AS resumen_platillos
FROM pedido p
JOIN usuario u ON p.id_usuario = u.id_usuario
JOIN detalle_pedido dp ON p.id_pedido = dp.id_pedido
JOIN platillo pl ON dp.id_platillo = pl.id_platillo
LEFT JOIN programacion_pedido prog ON p.id_pedido = prog.id_pedido
WHERE p.estado IN ('PENDIENTE', 'PREPARANDO', 'LISTO')
GROUP BY p.id_pedido, p.id_usuario, p.folio, p.fecha_creacion, p.tipo, p.estado, p.subtotal, p.descuento_beca, p.total, p.notas,
         u.nombre, u.apellidos, u.rol, prog.hora_recogida, prog.fecha_recogida, prog.lugar_recogida, prog.estado_prog
ORDER BY CASE p.tipo WHEN 'ANTICIPADO' THEN 0 ELSE 1 END, prog.hora_recogida ASC NULLS LAST, p.fecha_creacion ASC;

CREATE OR REPLACE VIEW vista_calificaciones AS
SELECT
    c.id_calificacion, c.id_platillo, c.puntuacion, c.comentario, c.fecha, c.aprobada,
    u.nombre || ' ' || u.apellidos AS nombre_usuario, u.rol AS rol_usuario,
    p.nombre AS nombre_platillo, p.tipo AS tipo_platillo,
    r.respuesta, r.fecha AS fecha_respuesta, ua.nombre || ' ' || ua.apellidos AS nombre_admin
FROM calificacion c
JOIN usuario u ON c.id_usuario = u.id_usuario
JOIN platillo p ON c.id_platillo = p.id_platillo
LEFT JOIN respuesta_calificacion r ON c.id_calificacion = r.id_calificacion
LEFT JOIN administrador a ON r.id_admin = a.id_admin
LEFT JOIN usuario ua ON a.id_usuario = ua.id_usuario
WHERE c.aprobada = TRUE
ORDER BY c.fecha DESC;

-- -------------------------------------------------------------
-- 8. DATOS INICIALES DE PRUEBA
-- -------------------------------------------------------------
INSERT INTO usuario (nombre, apellidos, email, rol) VALUES
    ('Admin', 'Sistema', 'admin@comedor.uv.mx', 'ADMIN'),
    ('María', 'García López', 'zS21013456@estudiantes.uv.mx', 'ESTUDIANTE'),
    ('Carlos', 'Martínez Ruiz', 'zS20008821@estudiantes.uv.mx', 'BECADO'),
    ('Rosa', 'Pérez Domínguez', 'rperez@comedor.uv.mx', 'EMPLEADO'),
    ('Dr. Juan', 'Hernández Vega', 'jhernandez@uv.mx', 'DOCENTE');

INSERT INTO administrador (id_usuario, nivel_acceso, departamento) VALUES (1, 3, 'Dirección de Servicios Universitarios');
INSERT INTO estudiante (id_usuario, matricula, carrera, semestre) VALUES
    (2, 'zS21013456', 'Ingeniería en Sistemas Computacionales', 5),
    (3, 'zS20008821', 'Ingeniería en Sistemas Computacionales', 7);
INSERT INTO alumno_becado (id_estudiante, tipo_beca, comidas_disponibles_semana, vigencia_desde, vigencia_hasta)
VALUES (2, 'Beca Alimentaria UV', 10, CURRENT_DATE - INTERVAL '1 month', CURRENT_DATE + INTERVAL '6 months');
INSERT INTO empleado_cocina (id_usuario, num_empleado, turno, puesto) VALUES (4, 'EMP-001', 'MANANA', 'Cocinera');
INSERT INTO docente (id_usuario, num_empleado_docente, facultad, departamento, categoria)
VALUES (5, 'DOC-0042', 'Ingeniería', 'Sistemas Computacionales', 'Profesor de Tiempo Completo');

INSERT INTO becados_autorizados (email, matricula, nombre_completo, tipo_beca, comidas_semana, vigencia_hasta) VALUES
    ('zS21000111@estudiantes.uv.mx', 'zS21000111', 'Maria Lopez Rivera', 'COMPLETA', 10, CURRENT_DATE + INTERVAL '1 year'),
    ('zS21000222@estudiantes.uv.mx', 'zS21000222', 'Carlos Diaz Mendez', 'COMPLETA', 10, CURRENT_DATE + INTERVAL '1 year'),
    ('zS21000333@estudiantes.uv.mx', 'zS21000333', 'Ana Garcia Vasquez', 'SOLO_COMIDA', 5, CURRENT_DATE + INTERVAL '1 year'),
    ('zS21000444@estudiantes.uv.mx', 'zS21000444', 'Pedro Sanchez Cruz', 'COMPLETA', 10, CURRENT_DATE + INTERVAL '6 months')
ON CONFLICT (email) DO NOTHING;

INSERT INTO platillo (nombre, descripcion, precio, precio_subsidiado, tipo, categoria, tiempo_prep) VALUES
    ('Arroz con pollo', 'Arroz con pieza de pollo y verduras', 45.00, 0.00, 'MENU', 'PRINCIPAL', 15),
    ('Sopa de fideo', 'Sopa de fideo con caldillo de jitomate', 30.00, 0.00, 'MENU', 'PRINCIPAL', 10),
    ('Enchiladas verdes', 'Enchiladas con salsa verde y crema', 50.00, 0.00, 'MENU', 'PRINCIPAL', 20),
    ('Huevos rancheros', 'Huevos con salsa ranchera y frijoles', 40.00, 0.00, 'MENU', 'PRINCIPAL', 12),
    ('Torta de jamón', 'Torta en bolillo con jamón y queso', 35.00, NULL, 'CARTA', 'SANDWICH_TORTA', 5),
    ('Agua de jamaica', 'Vaso de agua fresca de jamaica', 15.00, NULL, 'CARTA', 'BEBIDA', 2),
    ('Refresco 600ml', 'Refresco de lata 600ml', 20.00, NULL, 'CARTA', 'BEBIDA', 1),
    ('Ensalada César', 'Ensalada César con crutones', 55.00, NULL, 'CARTA', 'PRINCIPAL', 8);

INSERT INTO informacion_nutricional (id_platillo, calorias, proteinas, carbohidratos, grasas, fibra, sodio, azucar, es_vegetariano, huella_carbono_kg)
VALUES (1, 480.00, 32.00, 45.00, 14.00, 3.50, 620.00, 2.00, FALSE, 2.40);

INSERT INTO menu_semanal (id_admin, semana, anio, fecha_inicio, fecha_fin, activo)
VALUES (1, EXTRACT(WEEK FROM CURRENT_DATE)::SMALLINT, EXTRACT(YEAR FROM CURRENT_DATE)::SMALLINT,
        DATE_TRUNC('week', CURRENT_DATE)::DATE, (DATE_TRUNC('week', CURRENT_DATE) + INTERVAL '4 days')::DATE, TRUE);

INSERT INTO dia_menu (id_menu, dia_semana, cupo_total, cupo_restante) VALUES
    (1, 'LUNES', 110, 110), (1, 'MARTES', 110, 110), (1, 'MIERCOLES', 110, 110), (1, 'JUEVES', 110, 110), (1, 'VIERNES', 100, 100);

INSERT INTO dia_menu_platillo (id_dia_menu, id_platillo, categoria) VALUES
    (1, 2, 'DESAYUNO'), (1, 1, 'COMIDA'),
    (2, 4, 'DESAYUNO'), (2, 3, 'COMIDA'),
    (3, 2, 'DESAYUNO'), (3, 1, 'COMIDA'),
    (4, 4, 'DESAYUNO'), (4, 3, 'COMIDA'),
    (5, 2, 'DESAYUNO'), (5, 1, 'COMIDA');

INSERT INTO menu_carta (id_platillo, nombre, descripcion) VALUES
    (5, 'Torta de jamón', 'Torta en bolillo con jamón y queso'),
    (6, 'Agua de jamaica', 'Vaso de agua fresca de jamaica'),
    (7, 'Refresco 600ml', 'Refresco de lata 600ml'),
    (8, 'Ensalada César', 'Ensalada César con crutones');

INSERT INTO plantilla_notificacion (tipo, asunto, cuerpo_html) VALUES
    ('PEDIDO_LISTO', 'Tu pedido está listo', 'Tu pedido ya está listo para que pases a recogerlo en la ventanilla.'),
    ('PEDIDO_CANCELADO', 'Tu pedido fue cancelado', 'Tu pedido ha sido cancelado. Acércate a la ventanilla para más información.'),
    ('BECA_AGOTADA', 'Has agotado tus comidas de beca esta semana', 'Has utilizado todas tus comidas de beca disponibles. El contador se reiniciará el próximo lunes.'),
    ('MENU_NUEVO', 'Ya está disponible el menú de la próxima semana', 'Ya puedes consultar el menú de la próxima semana.'),
    ('ALERTA_STOCK', 'Alerta de inventario', 'Se ha generado una nueva alerta de inventario.');