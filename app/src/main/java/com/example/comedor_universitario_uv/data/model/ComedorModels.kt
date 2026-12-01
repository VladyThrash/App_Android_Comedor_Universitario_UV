package com.example.comedor_universitario_uv.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DetallePedidoHistorial(
    @SerialName("id_platillo") val idPlatillo: Long,
    val cantidad: Int,
    @SerialName("precio_unitario") val precioUnitario: Double,
    val personalizaciones: String? = null,
    val platillo: PlatilloNombreRef? = null
)

@Serializable
data class PlatilloNombreRef(
    val nombre: String,
    val precio: Double = 0.0,
    val tipo: String = "MENU"
)

@Serializable
data class UsuarioCompleto(
    @SerialName("id_usuario") val idUsuario: Long,
    @SerialName("auth_id") val authId: String? = null,
    val nombre: String,
    val apellidos: String,
    val email: String,
    val telefono: String? = null,
    @SerialName("foto_perfil") val fotoPerfil: String? = null,
    val activo: Boolean = true,
    val rol: String, // ADMIN, ESTUDIANTE, EMPLEADO, BECADO, DOCENTE
    // Estudiante
    @SerialName("id_estudiante") val idEstudiante: Long? = null,
    val matricula: String? = null,
    val carrera: String? = null,
    val semestre: Int? = null,
    // Becado
    @SerialName("id_becado") val idBecado: Long? = null,
    @SerialName("tipo_beca") val tipoBeca: String? = null,
    @SerialName("comidas_disponibles_semana") val comidasDisponiblesSemana: Int? = null,
    @SerialName("comidas_usadas_semana") val comidasUsadasSemana: Int? = null,
    @SerialName("vigencia_desde") val vigenciaDesde: String? = null,
    @SerialName("vigencia_hasta") val vigenciaHasta: String? = null,
    // Empleado
    @SerialName("id_empleado") val idEmpleado: Long? = null,
    @SerialName("num_empleado") val numEmpleado: String? = null,
    val turno: String? = null,
    val puesto: String? = null,
    // Docente
    @SerialName("id_docente") val idDocente: Long? = null,
    @SerialName("num_empleado_docente") val numEmpleadoDocente: String? = null,
    val facultad: String? = null,
    val departamento: String? = null,
    val categoria: String? = null
) {
    val nombreCompleto: String get() = "$nombre $apellidos".trim()
    val comidasRestantesBeca: Int
        get() = ((comidasDisponiblesSemana ?: 0) - (comidasUsadasSemana ?: 0)).coerceAtLeast(0)
    val tieneBecaActiva: Boolean
        get() = rol == "BECADO" && comidasRestantesBeca > 0
    val esPersonalComedor: Boolean
        get() = rol == "EMPLEADO" || rol == "ADMIN"
}

@Serializable
data class PlatilloItem(
    @SerialName("id_platillo") val idPlatillo: Long,
    @SerialName("nombre_platillo") val nombrePlatillo: String,
    val descripcion: String? = null,
    val precio: Double,
    @SerialName("precio_subsidiado") val precioSubsidiado: Double? = null,
    val imagen: String? = null,
    val tipo: String = "MENU", // MENU o CARTA
    @SerialName("categoria_platillo") val categoriaPlatillo: String = "OTRO",
    @SerialName("tiempo_prep") val tiempoPrep: Int = 15,
    @SerialName("promedio_calif") val promedioCalif: Double = 0.0,
    @SerialName("total_calif") val totalCalif: Int = 0,
    // Campos de vista_menu_del_dia
    @SerialName("id_dia_menu") val idDiaMenu: Long? = null,
    @SerialName("dia_semana") val diaSemana: String? = null,
    @SerialName("turno_menu") val turnoMenu: String? = null,
    @SerialName("disponibles_platillo") val disponiblesPlatillo: Int? = null,
    // Información nutricional
    val calorias: Double? = null,
    val proteinas: Double? = null,
    val carbohidratos: Double? = null,
    val grasas: Double? = null,
    @SerialName("huella_carbono_kg") val huellaCarbonoKg: Double? = null,
    @SerialName("nivel_huella") val nivelHuella: String? = null,
    @SerialName("es_vegetariano") val esVegetariano: Boolean = false,
    @SerialName("es_vegano") val esVegano: Boolean = false,
    @SerialName("es_gluten_free") val esGlutenFree: Boolean = false,
    val alergenos: String? = null
)

data class ItemCarrito(
    val platillo: PlatilloItem,
    var cantidad: Int = 1,
    var personalizaciones: String? = null
) {
    val subtotal: Double get() = platillo.precio * cantidad
}

@Serializable
data class CrearPedidoResponse(
    @SerialName("id_pedido") val idPedido: Long,
    val folio: String,
    @SerialName("id_usuario") val idUsuario: Long,
    val estado: String,
    val subtotal: Double,
    @SerialName("descuento_beca") val descuentoBeca: Double,
    val total: Double,
    @SerialName("metodo_pago") val metodoPago: String,
    @SerialName("qr_payload") val qrPayload: String
)

@Serializable
data class PedidoHistorial(
    @SerialName("id_pedido") val idPedido: Long,
    @SerialName("id_usuario") val idUsuario: Long,
    val folio: String,
    @SerialName("fecha_creacion") val fechaCreacion: String,
    val tipo: String,
    val estado: String,
    val subtotal: Double,
    @SerialName("descuento_beca") val descuentoBeca: Double,
    val total: Double,
    val notas: String? = null,
    @SerialName("detalle_pedido") val detalles: List<DetallePedidoHistorial> = emptyList()
) {
    val resumenPlatillos: String
        get() = detalles.joinToString(", ") { "${it.cantidad} x ${it.platillo?.nombre ?: "Platillo"}" }
            .ifEmpty { "Pedido #$folio" }

    val resumenMultilinea: String
        get() = detalles.joinToString("\n") { "${it.cantidad} x ${it.platillo?.nombre ?: "Platillo"}" }
            .ifEmpty { "Pedido #$folio" }

    val qrPayload: String
        get() = "PEDIDO_UV|id=$idPedido|folio=$folio|usuario=$idUsuario|total=$total"
}

@Serializable
data class PedidoActivo(
    @SerialName("id_pedido") val idPedido: Long,
    @SerialName("id_usuario") val idUsuario: Long,
    val folio: String,
    @SerialName("fecha_creacion") val fechaCreacion: String,
    val tipo: String,
    val estado: String,
    val subtotal: Double,
    @SerialName("descuento_beca") val descuentoBeca: Double,
    val total: Double,
    val notas: String? = null,
    @SerialName("nombre_cliente") val nombreCliente: String,
    @SerialName("rol_cliente") val rolCliente: String,
    @SerialName("hora_recogida") val horaRecogida: String? = null,
    @SerialName("fecha_recogida") val fechaRecogida: String? = null,
    @SerialName("lugar_recogida") val lugarRecogida: String? = null,
    @SerialName("estado_prog") val estadoProg: String? = null,
    @SerialName("resumen_platillos") val resumenPlatillos: String = ""
)

@Serializable
data class CambioEstadoResponse(
    @SerialName("id_pedido") val idPedido: Long,
    val folio: String,
    @SerialName("estado_anterior") val estadoAnterior: String,
    @SerialName("estado_nuevo") val estadoNuevo: String
)