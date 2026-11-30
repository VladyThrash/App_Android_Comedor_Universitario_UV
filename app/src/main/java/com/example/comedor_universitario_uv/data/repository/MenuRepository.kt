package com.example.comedor_universitario_uv.data.repository

import com.example.comedor_universitario_uv.data.SupabaseClientProvider
import com.example.comedor_universitario_uv.data.model.PlatilloItem
import io.github.jan.supabase.postgrest.postgrest
import java.util.Calendar

class MenuRepository {
    private val supabase = SupabaseClientProvider.client

    suspend fun obtenerMenuDelDia(diaSemana: String = diaActualEnum()): Result<List<PlatilloItem>> = runCatching {
        supabase.postgrest
            .from("vista_menu_del_dia")
            .select {
                filter { eq("dia_semana", diaSemana) }
            }
            .decodeList<PlatilloItem>()
    }

    suspend fun obtenerMenuCarta(): Result<List<PlatilloItem>> = runCatching {
        supabase.postgrest
            .from("vista_menu_carta")
            .select()
            .decodeList<PlatilloItem>()
    }

    fun diaActualEnum(): String = when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> "LUNES"
        Calendar.TUESDAY -> "MARTES"
        Calendar.WEDNESDAY -> "MIERCOLES"
        Calendar.THURSDAY -> "JUEVES"
        Calendar.FRIDAY -> "VIERNES"
        else -> "LUNES" // Fines de semana muestra el menú de lunes por defecto
    }
}