-- =============================================================
-- FUNCIONES RPC PARA CONSUMO DESDE ANDROID (supabase-kt)
-- =============================================================

-- 1. Registro o vinculación de perfil tras SignUp / SignIn en Supabase Auth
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
    v_id_usuario    BIGINT;
    v_id_estudiante BIGINT;
    v_rol_final     rol_enum := p_rol;
    v_becado_aut    RECORD;
    v_resultado     JSONB;
BEGIN
    IF v_auth_id IS NULL THEN
        RAISE EXCEPTION 'Usuario no autenticado en Supabase Auth';
    END IF;

    -- Si ya existe por email (ej. cuentas de prueba), solo vincular auth_id
    SELECT id_usuario INTO v_id_usuario
    FROM usuario WHERE LOWER(email) = LOWER(TRIM(p_email));

    IF v_id_usuario IS NOT NULL THEN
        UPDATE usuario SET auth_id = v_auth_id WHERE id_usuario = v_id_usuario;
        SELECT to_jsonb(v) INTO v_resultado FROM vista_usuarios_completa v WHERE v.id_usuario = v_id_usuario;
        RETURN v_resultado;
    END IF;

    -- Verificar si está en el padrón de becados autorizados
    IF p_rol IN ('ESTUDIANTE', 'BECADO') THEN
        SELECT * INTO v_becado_aut
        FROM becados_autorizados
        WHERE LOWER(email) = LOWER(TRIM(p_email))
          AND estado = 'PENDIENTE_REGISTRO'
          AND vigencia_hasta >= CURRENT_DATE;

        IF FOUND THEN
            v_rol_final := 'BECADO';
        ELSE
            v_rol_final := 'ESTUDIANTE';
        END IF;
    END IF;

    INSERT INTO usuario (auth_id, nombre, apellidos, email, telefono, rol)
    VALUES (v_auth_id, TRIM(p_nombre), TRIM(p_apellidos), LOWER(TRIM(p_email)), p_telefono, v_rol_final)
    RETURNING id_usuario INTO v_id_usuario;

    IF v_rol_final IN ('ESTUDIANTE', 'BECADO') THEN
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

    ELSIF v_rol_final = 'DOCENTE' THEN
        INSERT INTO docente (id_usuario, num_empleado_docente, facultad, departamento, categoria)
        VALUES (v_id_usuario, COALESCE(p_num_empleado, 'DOC-' || v_id_usuario),
                COALESCE(p_facultad, 'General'), COALESCE(p_departamento, 'Académico'), COALESCE(p_categoria, 'Docente'));

    ELSIF v_rol_final = 'EMPLEADO' THEN
        INSERT INTO empleado_cocina (id_usuario, num_empleado, turno, puesto)
        VALUES (v_id_usuario, COALESCE(p_num_empleado, 'EMP-' || v_id_usuario), p_turno, p_puesto);
    END IF;

    SELECT to_jsonb(v) INTO v_resultado FROM vista_usuarios_completa v WHERE v.id_usuario = v_id_usuario;
    RETURN v_resultado;
END;
$$;

-- 2. Creación atómica de pedido (carrito + beca + receta/inventario + pago + QR)
CREATE OR REPLACE FUNCTION crear_pedido_completo(
    p_items         JSONB,
    p_tipo          tipo_pedido_enum DEFAULT 'INMEDIATO',
    p_metodo_pago   metodo_pago_enum DEFAULT 'EFECTIVO',
    p_notas         TEXT DEFAULT NULL,
    p_programacion  JSONB DEFAULT NULL,
    p_id_dia_menu   BIGINT DEFAULT NULL
) RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_id_usuario        BIGINT;
    v_becado            RECORD;
    v_beca_aplicada     BOOLEAN := FALSE;
    v_item              JSONB;
    v_platillo          RECORD;
    v_receta            RECORD;
    v_cantidad          SMALLINT;
    v_subtotal_item     NUMERIC(10,2);
    v_descuento_item    NUMERIC(10,2);
    v_cubierto          BOOLEAN;
    v_subtotal          NUMERIC(10,2) := 0;
    v_descuento_beca    NUMERIC(10,2) := 0;
    v_total             NUMERIC(10,2) := 0;
    v_metodo_final      metodo_pago_enum := p_metodo_pago;
    v_id_pedido         BIGINT;
    v_folio             TEXT;
    v_id_pago           BIGINT;
    v_detalles_temp     JSONB := '[]'::JSONB;
BEGIN
    SELECT id_usuario INTO v_id_usuario
    FROM usuario WHERE auth_id = auth.uid() AND activo = TRUE;

    IF v_id_usuario IS NULL THEN
        RAISE EXCEPTION 'Sesión inválida o usuario inactivo';
    END IF;

    IF p_items IS NULL OR jsonb_typeof(p_items) != 'array' OR jsonb_array_length(p_items) = 0 THEN
        RAISE EXCEPTION 'El carrito no puede estar vacío';
    END IF;

    -- Verificar si el usuario tiene beca vigente y con saldo semanal
    SELECT ab.* INTO v_becado
    FROM alumno_becado ab
    JOIN estudiante e ON ab.id_estudiante = e.id_estudiante
    WHERE e.id_usuario = v_id_usuario
      AND ab.vigencia_hasta >= CURRENT_DATE
      AND ab.comidas_usadas_semana < ab.comidas_disponibles_semana;

    -- Validar cada platillo del carrito y calcular montos
    FOR v_item IN SELECT * FROM jsonb_array_elements(p_items)
    LOOP
        v_cantidad := COALESCE((v_item->>'cantidad')::SMALLINT, 1);
        IF v_cantidad <= 0 THEN
            RAISE EXCEPTION 'Cantidad inválida para platillo';
        END IF;

        SELECT * INTO v_platillo
        FROM platillo WHERE id_platillo = (v_item->>'id_platillo')::BIGINT AND disponible = TRUE;

        IF NOT FOUND THEN
            RAISE EXCEPTION 'Platillo % no disponible', v_item->>'id_platillo';
        END IF;

        -- Verificar y descontar cupo del menú del día si aplica
        IF p_id_dia_menu IS NOT NULL AND v_platillo.tipo = 'MENU' THEN
            UPDATE dia_menu_platillo
            SET vendidos = vendidos + v_cantidad
            WHERE id_dia_menu = p_id_dia_menu
              AND id_platillo = v_platillo.id_platillo
              AND (vendidos + v_cantidad) <= cantidad;

            IF NOT FOUND THEN
                RAISE EXCEPTION 'Cupo agotado hoy para %', v_platillo.nombre;
            END IF;
        END IF;

        v_subtotal_item := v_platillo.precio * v_cantidad;
        v_descuento_item := 0;
        v_cubierto := FALSE;

        -- La beca cubre 1 porción de platillo tipo MENU por pedido
        IF v_becado.id_becado IS NOT NULL AND v_platillo.tipo = 'MENU' AND NOT v_beca_aplicada THEN
            v_descuento_item := v_platillo.precio - COALESCE(v_platillo.precio_subsidiado, 0);
            v_cubierto := TRUE;
            v_beca_aplicada := TRUE;
        END IF;

        v_subtotal := v_subtotal + v_subtotal_item;
        v_descuento_beca := v_descuento_beca + v_descuento_item;

        v_detalles_temp := v_detalles_temp || jsonb_build_object(
            'id_platillo', v_platillo.id_platillo,
            'cantidad', v_cantidad,
            'precio_unitario', v_platillo.precio,
            'subtotal', v_subtotal_item,
            'cubierto_por_beca', v_cubierto,
            'personalizaciones', v_item->>'personalizaciones'
        );
    END LOOP;

    v_total := v_subtotal - v_descuento_beca;

    IF v_descuento_beca > 0 THEN
        v_metodo_final := CASE WHEN v_total > 0 THEN 'MIXTO'::metodo_pago_enum ELSE 'BECA'::metodo_pago_enum END;
    END IF;

    -- Insertar cabecera del pedido
    INSERT INTO pedido (id_usuario, folio, tipo, estado, subtotal, descuento_beca, total, notas)
    VALUES (v_id_usuario, generar_folio(), p_tipo, 'PENDIENTE', v_subtotal, v_descuento_beca, v_total, p_notas)
    RETURNING id_pedido, folio INTO v_id_pedido, v_folio;

    -- Insertar detalles y descontar ingredientes si tiene receta cargada
    FOR v_item IN SELECT * FROM jsonb_array_elements(v_detalles_temp)
    LOOP
        INSERT INTO detalle_pedido (id_pedido, id_platillo, cantidad, precio_unitario, subtotal, cubierto_por_beca, personalizaciones)
        VALUES (
            v_id_pedido,
            (v_item->>'id_platillo')::BIGINT,
            (v_item->>'cantidad')::SMALLINT,
            (v_item->>'precio_unitario')::NUMERIC,
            (v_item->>'subtotal')::NUMERIC,
            (v_item->>'cubierto_por_beca')::BOOLEAN,
            v_item->>'personalizaciones'
        );

        FOR v_receta IN
            SELECT pi.id_ingrediente, pi.cantidad, i.nombre, i.stock_actual
            FROM platillo_ingrediente pi
            JOIN ingrediente i ON pi.id_ingrediente = i.id_ingrediente
            WHERE pi.id_platillo = (v_item->>'id_platillo')::BIGINT
        LOOP
            IF v_receta.stock_actual < (v_receta.cantidad * (v_item->>'cantidad')::INT) THEN
                RAISE EXCEPTION 'Ingrediente insuficiente: %', v_receta.nombre;
            END IF;

            INSERT INTO movimiento_inventario (id_ingrediente, id_usuario, tipo, cantidad, stock_resultante, motivo)
            VALUES (
                v_receta.id_ingrediente, v_id_usuario, 'SALIDA',
                v_receta.cantidad * (v_item->>'cantidad')::INT, 0,
                'Pedido ' || v_folio
            );
        END LOOP;
    END LOOP;

    -- Programación si es pedido anticipado
    IF p_tipo = 'ANTICIPADO' AND p_programacion IS NOT NULL THEN
        INSERT INTO programacion_pedido (id_pedido, fecha_recogida, hora_recogida, lugar_recogida, minutos_anticipacion)
        VALUES (
            v_id_pedido,
            (p_programacion->>'fecha_recogida')::DATE,
            (p_programacion->>'hora_recogida')::TIME,
            COALESCE(p_programacion->>'lugar_recogida', 'Ventanilla principal'),
            COALESCE((p_programacion->>'minutos_anticipacion')::SMALLINT, 30)
        );
    END IF;

    -- Registrar pago (si total = 0 por beca completa, se aprueba automáticamente)
    INSERT INTO pago (id_pedido, id_usuario, monto, monto_beca, monto_efectivo, metodo_pago, estado)
    VALUES (v_id_pedido, v_id_usuario, v_subtotal, v_descuento_beca, v_total, v_metodo_final, 'PENDIENTE')
    RETURNING id_pago INTO v_id_pago;

    IF v_total = 0 THEN
        UPDATE pago SET estado = 'APROBADO' WHERE id_pago = v_id_pago;
    END IF;

    RETURN jsonb_build_object(
        'id_pedido', v_id_pedido,
        'folio', v_folio,
        'id_usuario', v_id_usuario,
        'estado', CASE WHEN v_total = 0 THEN 'PREPARANDO' ELSE 'PENDIENTE' END,
        'subtotal', v_subtotal,
        'descuento_beca', v_descuento_beca,
        'total', v_total,
        'metodo_pago', v_metodo_final,
        'qr_payload', FORMAT('PEDIDO_UV|id=%s|folio=%s|usuario=%s|total=%s', v_id_pedido, v_folio, v_id_usuario, v_total)
    );
END;
$$;

-- 3. Cambio de estado / Validación QR en cocina (EmpleadoPedidosFragment y ValidarPedidoFragment)
CREATE OR REPLACE FUNCTION cambiar_estado_pedido(
    p_id_pedido     BIGINT,
    p_nuevo_estado  estado_pedido_enum,
    p_comentario    TEXT DEFAULT NULL
) RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_id_empleado   BIGINT;
    v_estado_actual estado_pedido_enum;
    v_folio         TEXT;
BEGIN
    SELECT ec.id_empleado INTO v_id_empleado
    FROM empleado_cocina ec
    JOIN usuario u ON ec.id_usuario = u.id_usuario
    WHERE u.auth_id = auth.uid() AND u.activo = TRUE;

    IF v_id_empleado IS NULL THEN
        RAISE EXCEPTION 'Acceso denegado: solo el personal de cocina puede cambiar el estado';
    END IF;

    SELECT estado, folio INTO v_estado_actual, v_folio
    FROM pedido WHERE id_pedido = p_id_pedido FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Pedido % no encontrado', p_id_pedido;
    END IF;

    IF v_estado_actual IN ('ENTREGADO', 'CANCELADO') THEN
        RAISE EXCEPTION 'El pedido % ya se encuentra en estado %', v_folio, v_estado_actual;
    END IF;

    UPDATE pedido SET estado = p_nuevo_estado WHERE id_pedido = p_id_pedido;

    INSERT INTO estado_pedido_log (id_pedido, id_empleado, estado_anterior, estado_nuevo, comentario)
    VALUES (p_id_pedido, v_id_empleado, v_estado_actual, p_nuevo_estado, p_comentario);

    IF p_nuevo_estado = 'LISTO' THEN
        UPDATE programacion_pedido SET estado_prog = 'LISTO_RECOGIDA' WHERE id_pedido = p_id_pedido;
    ELSIF p_nuevo_estado = 'ENTREGADO' THEN
        UPDATE programacion_pedido SET estado_prog = 'RECOGIDO' WHERE id_pedido = p_id_pedido;
    END IF;

    RETURN jsonb_build_object(
        'id_pedido', p_id_pedido,
        'folio', v_folio,
        'estado_anterior', v_estado_actual,
        'estado_nuevo', p_nuevo_estado
    );
END;
$$;