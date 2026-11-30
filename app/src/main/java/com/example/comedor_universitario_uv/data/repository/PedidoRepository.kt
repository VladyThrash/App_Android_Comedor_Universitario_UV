package com.example.comedor_universitario_uv.data.repository

import com.example.comedor_universitario_uv.data.CartManager
import com.example.comedor_universitario_uv.data.SessionManager
import com.example.comedor_universitario_uv.data.SupabaseClientProvider
import com.example.comedor_universitario_uv.data.model.CambioEstadoResponse
import com.example.comedor_universitario_uv.data.model.CrearPedidoResponse
import com.example.comedor_universitario_uv.data.model.ItemCarrito
import com.example.comedor_universitario_uv.data.model.PedidoActivo
import com.example.comedor_universitario_uv.data.model.PedidoHistorial
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class PedidoRepository {
    private val supabase = SupabaseClientProvider.client

    suspend fun crearPedidoDesdeCarrito(
        items: List<ItemCarrito>,
        metodoPago: String = "EFECTIVO",
        tipoPedido: String = "INMEDIATO",
        notas: String? = null
    ): Result<CrearPedidoResponse> = runCatching {
        val itemsJson = buildJsonArray {
            items.forEach { item ->
                add(buildJsonObject {
                    put("id_platillo", item.platillo.idPlatillo)
                    put("cantidad", item.cantidad)
                    if (!item.personalizaciones.isNullOrBlank()) {
                        put("personalizaciones", item.personalizaciones)
                    }
                })
            }
        }

        val respuesta = supabase.postgrest.rpc(
            function = "crear_pedido_completo",
            parameters = buildJsonObject {
                put("p_items", itemsJson)
                put("p_tipo", tipoPedido)
                put("p_metodo_pago", metodoPago)
                if (!notas.isNullOrBlank()) put("p_notas", notas)
                CartManager.idDiaMenuActual?.let { put("p_id_dia_menu", it) }
            }
        ).decodeAs<CrearPedidoResponse>()

        CartManager.limpiar()
        respuesta
    }

    suspend fun obtenerMisPedidos(): Result<List<PedidoHistorial>> = runCatching {
        val idUsuario = SessionManager.usuarioActual.value?.idUsuario
            ?: throw IllegalStateException("Sesión no iniciada")
        supabase.postgrest
            .from("pedido")
            .select(
                columns = io.github.jan.supabase.postgrest.query.Columns.raw(
                    "*, detalle_pedido(id_platillo, cantidad, precio_unitario, personalizaciones, platillo(nombre, precio, tipo))"
                )
            ) {
                filter { eq("id_usuario", idUsuario) }
                order("fecha_creacion", Order.DESCENDING)
            }
            .decodeList<PedidoHistorial>()
    }

    suspend fun obtenerPedidosActivosCocina(): Result<List<PedidoActivo>> = runCatching {
        supabase.postgrest
            .from("vista_pedidos_activos")
            .select()
            .decodeList<PedidoActivo>()
    }

    suspend fun buscarPedidoPorFolio(folioOQr: String): Result<PedidoActivo> = runCatching {
        // Soporta tanto el folio directo ("PED-20261129-0001") como la cadena QR completa
        val folioLimpio = if (folioOQr.startsWith("PEDIDO_UV|")) {
            folioOQr.split("|")
                .firstOrNull { it.startsWith("folio=") }
                ?.removePrefix("folio=")
                ?: folioOQr
        } else {
            folioOQr.trim()
        }

        supabase.postgrest
            .from("vista_pedidos_activos")
            .select {
                filter { eq("folio", folioLimpio) }
            }
            .decodeSingleOrNull<PedidoActivo>()
            ?: throw NoSuchElementException("Pedido no encontrado o ya fue entregado/cancelado")
    }

    suspend fun cambiarEstadoPedido(
        idPedido: Long,
        nuevoEstado: String,
        comentario: String? = null
    ): Result<CambioEstadoResponse> = runCatching {
        supabase.postgrest.rpc(
            function = "cambiar_estado_pedido",
            parameters = buildJsonObject {
                put("p_id_pedido", idPedido)
                put("p_nuevo_estado", nuevoEstado)
                if (!comentario.isNullOrBlank()) put("p_comentario", comentario)
            }
        ).decodeAs<CambioEstadoResponse>()
    }
}