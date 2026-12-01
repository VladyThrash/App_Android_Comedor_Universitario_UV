-- =============================================================
-- PARCHE DE SEGURIDAD (db_fixes_4_seguridad.sql)
-- Ejecutar en el SQL Editor de Supabase DESPUÉS de los scripts 1, 2 y 3.
-- Después de aplicarlo, probar el flujo completo: registro, login, menú,
-- crear pedido, vista de cocina y validación de QR.
-- =============================================================

-- -------------------------------------------------------------
-- 1. Activar RLS en las tablas que quedaron sin protección.
--    Sin políticas, la API pública no puede leerlas ni escribirlas.
--    Las funciones SECURITY DEFINER (crear_pedido_completo, etc.) siguen funcionando.
-- -------------------------------------------------------------
ALTER TABLE administrador          ENABLE ROW LEVEL SECURITY;
ALTER TABLE alerta_inventario      ENABLE ROW LEVEL SECURITY;
ALTER TABLE becados_autorizados    ENABLE ROW LEVEL SECURITY;
ALTER TABLE docente                ENABLE ROW LEVEL SECURITY;
ALTER TABLE empleado_cocina        ENABLE ROW LEVEL SECURITY;
ALTER TABLE estadistica_platillo   ENABLE ROW LEVEL SECURITY;
ALTER TABLE estado_pedido_log      ENABLE ROW LEVEL SECURITY;
ALTER TABLE historial_pedido       ENABLE ROW LEVEL SECURITY;
ALTER TABLE informacion_nutricional ENABLE ROW LEVEL SECURITY;
ALTER TABLE ingrediente            ENABLE ROW LEVEL SECURITY;
ALTER TABLE movimiento_inventario  ENABLE ROW LEVEL SECURITY;
ALTER TABLE plantilla_notificacion ENABLE ROW LEVEL SECURITY;
ALTER TABLE platillo_ingrediente   ENABLE ROW LEVEL SECURITY;
ALTER TABLE registro_pago          ENABLE ROW LEVEL SECURITY;
ALTER TABLE respuesta_calificacion ENABLE ROW LEVEL SECURITY;

-- vista_usuarios_completa (security_invoker) une estas tres tablas:
-- cada usuario debe poder ver su propia fila; el personal puede ver todas.
DROP POLICY IF EXISTS "Ver propio empleado" ON empleado_cocina;
CREATE POLICY "Ver propio empleado" ON empleado_cocina FOR SELECT
    USING (id_usuario = get_my_usuario_id() OR get_my_rol() IN ('EMPLEADO', 'ADMIN'));

DROP POLICY IF EXISTS "Ver propio docente" ON docente;
CREATE POLICY "Ver propio docente" ON docente FOR SELECT
    USING (id_usuario = get_my_usuario_id() OR get_my_rol() IN ('EMPLEADO', 'ADMIN'));

DROP POLICY IF EXISTS "Ver propio administrador" ON administrador;
CREATE POLICY "Ver propio administrador" ON administrador FOR SELECT
    USING (id_usuario = get_my_usuario_id() OR get_my_rol() IN ('EMPLEADO', 'ADMIN'));

-- -------------------------------------------------------------
-- 2. Nadie puede cambiarse su propio rol, estado ni auth_id.
--    La política "Actualizar propio usuario" permitía modificar cualquier columna.
-- -------------------------------------------------------------
REVOKE UPDATE ON usuario FROM anon, authenticated;
GRANT UPDATE (nombre, apellidos, telefono, foto_perfil) ON usuario TO authenticated;

-- -------------------------------------------------------------
-- 3. Pedidos: el cliente ya no los modifica directamente.
--    La política anterior dejaba cambiar total y subtotal de un pedido propio pendiente
--    (y, por su condición, tampoco permitía cancelarlo realmente).
--    La cancelación pasa por una función que valida dueño y estado.
-- -------------------------------------------------------------
DROP POLICY IF EXISTS "Cancelar propio pedido pendiente" ON pedido;
REVOKE UPDATE ON pedido FROM anon, authenticated;

CREATE OR REPLACE FUNCTION cancelar_pedido(p_id_pedido BIGINT) RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_id_usuario BIGINT;
    v_estado     estado_pedido_enum;
    v_folio      TEXT;
BEGIN
    v_id_usuario := get_my_usuario_id();
    IF v_id_usuario IS NULL THEN
        RAISE EXCEPTION 'Sesión inválida';
    END IF;

    SELECT estado, folio INTO v_estado, v_folio
    FROM pedido
    WHERE id_pedido = p_id_pedido AND id_usuario = v_id_usuario
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Pedido no encontrado';
    END IF;

    IF v_estado <> 'PENDIENTE' THEN
        RAISE EXCEPTION 'Solo se puede cancelar un pedido pendiente';
    END IF;

    UPDATE pedido SET estado = 'CANCELADO' WHERE id_pedido = p_id_pedido;

    RETURN jsonb_build_object('id_pedido', p_id_pedido, 'folio', v_folio, 'estado', 'CANCELADO');
END;
$$;

-- -------------------------------------------------------------
-- 4. registrar_usuario_uv: el servidor ya no confía en el rol ni en el correo
--    que manda la app.
--    - El rol siempre es ESTUDIANTE (BECADO solo si el correo está en el padrón autorizado).
--      Docentes, personal de cocina y administradores se asignan manualmente.
--    - El correo se toma de la sesión (JWT), no del parámetro p_email.
--    - Un correo que ya tiene perfil no se puede reclamar desde la app; las cuentas
--      de prueba se vinculan a mano (UPDATE usuario SET auth_id = ... WHERE email = ...).
--    La firma de la función no cambia, así que la app sigue llamándola igual.
-- -------------------------------------------------------------
CREATE OR REPLACE FUNCTION registrar_usuario_uv(
    p_nombre        TEXT,
    p_apellidos     TEXT,
    p_email         TEXT,
    p_rol           rol_enum DEFAULT 'ESTUDIANTE',
    p_telefono      TEXT DEFAULT NULL,
    p_matricula     TEXT DEFAULT NULL,
    p_carrera       TEXT DEFAULT NULL,
    p_semestre      SMALLINT DEFAULT 1,
    p_num_empleado  TEXT DEFAULT NULL,
    p_facultad      TEXT DEFAULT NULL,
    p_departamento  TEXT DEFAULT NULL,
    p_categoria     TEXT DEFAULT NULL,
    p_turno         turno_enum DEFAULT 'MANANA',
    p_puesto        TEXT DEFAULT 'Cocina'
) RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_auth_id       UUID := auth.uid();
    v_email         TEXT := LOWER(TRIM(COALESCE(auth.jwt() ->> 'email', '')));
    v_id_usuario    BIGINT;
    v_id_estudiante BIGINT;
    v_rol_final     rol_enum := 'ESTUDIANTE';
    v_becado_aut    RECORD;
    v_resultado     JSONB;
BEGIN
    IF v_auth_id IS NULL THEN
        RAISE EXCEPTION 'Usuario no autenticado en Supabase Auth';
    END IF;

    IF v_email = '' THEN
        RAISE EXCEPTION 'La sesión no incluye un correo';
    END IF;

    -- Si esta cuenta ya tiene perfil, solo devolverlo
    SELECT id_usuario INTO v_id_usuario FROM usuario WHERE auth_id = v_auth_id;

    IF v_id_usuario IS NULL THEN
        IF EXISTS (SELECT 1 FROM usuario WHERE LOWER(email) = v_email) THEN
            RAISE EXCEPTION 'Ese correo ya tiene un perfil. Pide al administrador que lo vincule';
        END IF;

        -- Padrón de becados autorizados
        SELECT * INTO v_becado_aut
        FROM becados_autorizados
        WHERE LOWER(email) = v_email
          AND estado = 'PENDIENTE_REGISTRO'
          AND vigencia_hasta >= CURRENT_DATE;

        IF FOUND THEN
            v_rol_final := 'BECADO';
        END IF;

        INSERT INTO usuario (auth_id, nombre, apellidos, email, telefono, rol)
        VALUES (v_auth_id, TRIM(p_nombre), TRIM(p_apellidos), v_email, p_telefono, v_rol_final)
        RETURNING id_usuario INTO v_id_usuario;

        INSERT INTO estudiante (id_usuario, matricula, carrera, semestre)
        VALUES (v_id_usuario, COALESCE(NULLIF(TRIM(p_matricula), ''), 'S-' || v_id_usuario),
                COALESCE(NULLIF(TRIM(p_carrera), ''), 'Sin especificar'), COALESCE(p_semestre, 1))
        RETURNING id_estudiante INTO v_id_estudiante;

        IF v_becado_aut.id_becado_aut IS NOT NULL THEN
            INSERT INTO alumno_becado (id_estudiante, tipo_beca, comidas_disponibles_semana, vigencia_desde, vigencia_hasta)
            VALUES (v_id_estudiante, v_becado_aut.tipo_beca, v_becado_aut.comidas_semana,
                    v_becado_aut.vigencia_desde, v_becado_aut.vigencia_hasta);

            UPDATE becados_autorizados SET estado = 'REGISTRADO' WHERE id_becado_aut = v_becado_aut.id_becado_aut;
        END IF;
    END IF;

    SELECT to_jsonb(v) INTO v_resultado FROM vista_usuarios_completa v WHERE v.id_usuario = v_id_usuario;
    RETURN v_resultado;
END;
$$;

-- -------------------------------------------------------------
-- 5. Para dar acceso de cocina o administración (a mano, desde el SQL Editor):
--      UPDATE usuario SET rol = 'EMPLEADO' WHERE email = 'correo@comedor.uv.mx';
--      INSERT INTO empleado_cocina (id_usuario, num_empleado, turno, puesto)
--      SELECT id_usuario, 'EMP-' || id_usuario, 'MANANA', 'Cocina' FROM usuario WHERE email = 'correo@comedor.uv.mx';
--    Si el correo ya existía en el sistema, vincúlalo con:
--      UPDATE usuario SET auth_id = '<uuid del usuario en Authentication>' WHERE email = 'correo@comedor.uv.mx';
-- -------------------------------------------------------------
