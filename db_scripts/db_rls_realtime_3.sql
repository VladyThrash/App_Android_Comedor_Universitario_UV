-- =============================================================
-- POLÍTICAS ROW LEVEL SECURITY (RLS) Y REALTIME
-- =============================================================

CREATE OR REPLACE FUNCTION get_my_usuario_id() RETURNS BIGINT
LANGUAGE sql STABLE SECURITY DEFINER SET search_path = public AS $$
    SELECT id_usuario FROM usuario WHERE auth_id = auth.uid() LIMIT 1;
$$;

CREATE OR REPLACE FUNCTION get_my_rol() RETURNS rol_enum
LANGUAGE sql STABLE SECURITY DEFINER SET search_path = public AS $$
    SELECT rol FROM usuario WHERE auth_id = auth.uid() LIMIT 1;
$$;

-- Activar RLS en tablas principales
ALTER TABLE usuario               ENABLE ROW LEVEL SECURITY;
ALTER TABLE estudiante            ENABLE ROW LEVEL SECURITY;
ALTER TABLE alumno_becado         ENABLE ROW LEVEL SECURITY;
ALTER TABLE apartado_becado       ENABLE ROW LEVEL SECURITY;
ALTER TABLE tarjeta_usuario       ENABLE ROW LEVEL SECURITY;
ALTER TABLE pedido                ENABLE ROW LEVEL SECURITY;
ALTER TABLE detalle_pedido        ENABLE ROW LEVEL SECURITY;
ALTER TABLE programacion_pedido   ENABLE ROW LEVEL SECURITY;
ALTER TABLE pago                  ENABLE ROW LEVEL SECURITY;
ALTER TABLE calificacion          ENABLE ROW LEVEL SECURITY;
ALTER TABLE notificacion          ENABLE ROW LEVEL SECURITY;
ALTER TABLE platillo              ENABLE ROW LEVEL SECURITY;
ALTER TABLE menu_semanal          ENABLE ROW LEVEL SECURITY;
ALTER TABLE dia_menu              ENABLE ROW LEVEL SECURITY;
ALTER TABLE dia_menu_platillo     ENABLE ROW LEVEL SECURITY;
ALTER TABLE menu_carta            ENABLE ROW LEVEL SECURITY;

-- Catálogo de menú (lectura pública/autenticada)
CREATE POLICY "Menu visible para todos" ON platillo FOR SELECT USING (true);
CREATE POLICY "Menu semanal visible" ON menu_semanal FOR SELECT USING (true);
CREATE POLICY "Dia menu visible" ON dia_menu FOR SELECT USING (true);
CREATE POLICY "Dia menu platillo visible" ON dia_menu_platillo FOR SELECT USING (true);
CREATE POLICY "Menu carta visible" ON menu_carta FOR SELECT USING (true);

-- Perfil y datos personales
CREATE POLICY "Ver propio usuario o cocina" ON usuario FOR SELECT
    USING (id_usuario = get_my_usuario_id() OR get_my_rol() IN ('EMPLEADO', 'ADMIN'));
CREATE POLICY "Actualizar propio usuario" ON usuario FOR UPDATE
    USING (id_usuario = get_my_usuario_id());

CREATE POLICY "Ver propio estudiante" ON estudiante FOR SELECT
    USING (id_usuario = get_my_usuario_id() OR get_my_rol() IN ('EMPLEADO', 'ADMIN'));

CREATE POLICY "Ver propia beca" ON alumno_becado FOR SELECT
    USING (id_estudiante IN (SELECT id_estudiante FROM estudiante WHERE id_usuario = get_my_usuario_id())
           OR get_my_rol() IN ('EMPLEADO', 'ADMIN'));

CREATE POLICY "Gestionar propios apartados" ON apartado_becado FOR ALL
    USING (id_becado IN (
        SELECT ab.id_becado FROM alumno_becado ab
        JOIN estudiante e ON ab.id_estudiante = e.id_estudiante
        WHERE e.id_usuario = get_my_usuario_id()
    ));

CREATE POLICY "Gestionar propias tarjetas" ON tarjeta_usuario FOR ALL
    USING (id_usuario = get_my_usuario_id());

-- Pedidos (comensal ve los suyos; cocina y admin ven todos)
CREATE POLICY "Ver pedidos propios o cocina" ON pedido FOR SELECT
    USING (id_usuario = get_my_usuario_id() OR get_my_rol() IN ('EMPLEADO', 'ADMIN'));
CREATE POLICY "Cancelar propio pedido pendiente" ON pedido FOR UPDATE
    USING (id_usuario = get_my_usuario_id() AND estado = 'PENDIENTE');

CREATE POLICY "Ver detalles de pedidos visibles" ON detalle_pedido FOR SELECT
    USING (id_pedido IN (SELECT id_pedido FROM pedido));

CREATE POLICY "Ver programacion de pedidos visibles" ON programacion_pedido FOR SELECT
    USING (id_pedido IN (SELECT id_pedido FROM pedido));

CREATE POLICY "Ver pagos propios o cocina" ON pago FOR SELECT
    USING (id_usuario = get_my_usuario_id() OR get_my_rol() IN ('EMPLEADO', 'ADMIN'));

-- Calificaciones y notificaciones
CREATE POLICY "Calificaciones aprobadas visibles" ON calificacion FOR SELECT USING (aprobada = TRUE OR id_usuario = get_my_usuario_id());
CREATE POLICY "Insertar propia calificacion" ON calificacion FOR INSERT WITH CHECK (id_usuario = get_my_usuario_id());

CREATE POLICY "Gestionar propias notificaciones" ON notificacion FOR ALL
    USING (id_usuario = get_my_usuario_id());

-- Habilitar Realtime en Supabase para actualizaciones en vivo
ALTER PUBLICATION supabase_realtime ADD TABLE pedido;
ALTER PUBLICATION supabase_realtime ADD TABLE notificacion;