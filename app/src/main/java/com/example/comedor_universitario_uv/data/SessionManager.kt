package com.example.comedor_universitario_uv.data

import com.example.comedor_universitario_uv.data.model.UsuarioCompleto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SessionManager {
    private val _usuarioActual = MutableStateFlow<UsuarioCompleto?>(null)
    val usuarioActual: StateFlow<UsuarioCompleto?> = _usuarioActual.asStateFlow()

    fun setUsuario(usuario: UsuarioCompleto?) {
        _usuarioActual.value = usuario
    }

    fun limpiar() {
        _usuarioActual.value = null
        CartManager.limpiar()
    }
}