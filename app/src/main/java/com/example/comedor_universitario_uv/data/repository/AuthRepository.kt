package com.example.comedor_universitario_uv.data.repository

import com.example.comedor_universitario_uv.data.SessionManager
import com.example.comedor_universitario_uv.data.SupabaseClientProvider
import com.example.comedor_universitario_uv.data.model.UsuarioCompleto
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class AuthRepository {
    private val supabase = SupabaseClientProvider.client

    suspend fun iniciarSesion(correo: String, contrasena: String): Result<UsuarioCompleto> = runCatching {
        val emailLimpio = correo.trim().lowercase()
        supabase.auth.signInWith(Email) {
            email = emailLimpio
            password = contrasena
        }
        cargarPerfilActivo() ?: completarPerfilFaltante(emailLimpio)
    }

    private suspend fun completarPerfilFaltante(emailLimpio: String): UsuarioCompleto {
        val nombreDefault = emailLimpio.substringBefore("@").ifEmpty { "Usuario" }
        val (rolInferido, matriculaInferida) = inferirRolYMatricula(emailLimpio)
        val perfil = supabase.postgrest.rpc(
            function = "registrar_usuario_uv",
            parameters = buildJsonObject {
                put("p_nombre", nombreDefault)
                put("p_apellidos", "UV")
                put("p_email", emailLimpio)
                put("p_rol", rolInferido)
                if (matriculaInferida != null) put("p_matricula", matriculaInferida)
            }
        ).decodeAs<UsuarioCompleto>()
        SessionManager.setUsuario(perfil)
        return perfil
    }

    /**
     * Crea el usuario en Supabase Auth y vincula su perfil UV en PostgreSQL.
     * Infiere el rol y matrícula a partir del dominio institucional del correo.
     */
    suspend fun registrarCuenta(
        nombreCompleto: String,
        correo: String,
        contrasena: String
    ): Result<UsuarioCompleto> = runCatching {
        val emailLimpio = correo.trim().lowercase()
        val partesNombre = nombreCompleto.trim().split("\\s+".toRegex())
        val nombre = partesNombre.firstOrNull().orEmpty()
        val apellidos = partesNombre.drop(1).joinToString(" ").ifEmpty { "UV" }

        val (rolInferido, matriculaInferida) = inferirRolYMatricula(emailLimpio)

        supabase.auth.signUpWith(Email) {
            email = emailLimpio
            password = contrasena
        }

        val perfil = supabase.postgrest.rpc(
            function = "registrar_usuario_uv",
            parameters = buildJsonObject {
                put("p_nombre", nombre)
                put("p_apellidos", apellidos)
                put("p_email", emailLimpio)
                put("p_rol", rolInferido)
                if (matriculaInferida != null) put("p_matricula", matriculaInferida)
            }
        ).decodeAs<UsuarioCompleto>()

        SessionManager.setUsuario(perfil)
        perfil
    }

    suspend fun cargarPerfilActivo(): UsuarioCompleto? {
        supabase.auth.awaitInitialization()
        val user = supabase.auth.currentUserOrNull() ?: return null
        val perfil = supabase.postgrest
            .from("vista_usuarios_completa")
            .select {
                filter { eq("auth_id", user.id) }
            }
            .decodeSingleOrNull<UsuarioCompleto>()
        SessionManager.setUsuario(perfil)
        return perfil
    }

    suspend fun cerrarSesion() {
        runCatching { supabase.auth.signOut() }
        SessionManager.limpiar()
    }

    private fun inferirRolYMatricula(email: String): Pair<String, String?> {
        val localPart = email.substringBefore("@")
        return when {
            email.endsWith("@estudiantes.uv.mx") -> "ESTUDIANTE" to localPart
            email.endsWith("@comedor.uv.mx") -> "EMPLEADO" to null
            email.endsWith("@uv.mx") -> "DOCENTE" to null
            else -> "ESTUDIANTE" to null
        }
    }
}