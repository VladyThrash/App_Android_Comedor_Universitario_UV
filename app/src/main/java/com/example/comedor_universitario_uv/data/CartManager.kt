package com.example.comedor_universitario_uv.data

import com.example.comedor_universitario_uv.data.model.ItemCarrito
import com.example.comedor_universitario_uv.data.model.PlatilloItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object CartManager {
    private val _items = MutableStateFlow<List<ItemCarrito>>(emptyList())
    val items: StateFlow<List<ItemCarrito>> = _items.asStateFlow()

    var idDiaMenuActual: Long? = null

    fun agregar(platillo: PlatilloItem, cantidad: Int = 1, personalizaciones: String? = null) {
        if (platillo.idDiaMenu != null) {
            idDiaMenuActual = platillo.idDiaMenu
        }
        val listaActual = _items.value.toMutableList()
        val index = listaActual.indexOfFirst {
            it.platillo.idPlatillo == platillo.idPlatillo && it.personalizaciones == personalizaciones
        }
        if (index >= 0) {
            val existente = listaActual[index]
            listaActual[index] = existente.copy(cantidad = existente.cantidad + cantidad)
        } else {
            listaActual.add(ItemCarrito(platillo, cantidad, personalizaciones))
        }
        _items.value = listaActual
    }

    fun actualizarCantidad(idPlatillo: Long, nuevaCantidad: Int) {
        val listaActual = _items.value.toMutableList()
        if (nuevaCantidad <= 0) {
            listaActual.removeAll { it.platillo.idPlatillo == idPlatillo }
        } else {
            val idx = listaActual.indexOfFirst { it.platillo.idPlatillo == idPlatillo }
            if (idx >= 0) listaActual[idx] = listaActual[idx].copy(cantidad = nuevaCantidad)
        }
        _items.value = listaActual
    }

    fun limpiar() {
        _items.value = emptyList()
        idDiaMenuActual = null
    }

    fun calcularSubtotal(): Double = _items.value.sumOf { it.subtotal }

    /** Estimación visual para CarritoFragment (el cálculo oficial lo blinda PostgreSQL). */
    fun calcularDescuentoBecaEstimado(): Double {
        val usuario = SessionManager.usuarioActual.value ?: return 0.0
        if (!usuario.tieneBecaActiva) return 0.0
        val platilloMenu = _items.value.firstOrNull { it.platillo.tipo == "MENU" }?.platillo ?: return 0.0
        return (platilloMenu.precio - (platilloMenu.precioSubsidiado ?: 0.0)).coerceAtLeast(0.0)
    }
}