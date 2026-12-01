package com.example.comedor_universitario_uv.ui

import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import com.example.comedor_universitario_uv.R
import com.example.comedor_universitario_uv.data.SessionManager
import com.example.comedor_universitario_uv.data.model.UsuarioCompleto
import com.example.comedor_universitario_uv.data.SupabaseClientProvider
import com.example.comedor_universitario_uv.data.repository.AuthRepository
import com.example.comedor_universitario_uv.databinding.FragmentPerfilBinding
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.launch

class PerfilFragment : Fragment(R.layout.fragment_perfil) {

    private val authRepository = AuthRepository()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentPerfilBinding.bind(view)
        val usuario = SessionManager.usuarioActual.value

        if (usuario != null) {
            val iniciales = "${usuario.nombre.firstOrNull() ?: ""}${usuario.apellidos.firstOrNull() ?: ""}".uppercase()
            binding.tvIniciales.text = iniciales.ifEmpty { "UV" }
            binding.tvNombrePerfil.text = usuario.nombreCompleto
            binding.tvCorreoPerfil.text = usuario.email
            binding.chipRol.text = usuario.rol
            binding.etNombrePerfil.setText(usuario.nombreCompleto)

            if (usuario.rol == "BECADO") {
                binding.tvBeca.visibility = View.VISIBLE
                binding.tvBeca.text = "Beca activa · ${usuario.comidasRestantesBeca}/${usuario.comidasDisponiblesSemana ?: 0} comidas disponibles"
            }
        }

        binding.btnGuardarPerfil.setOnClickListener {
            val u = SessionManager.usuarioActual.value ?: return@setOnClickListener
            val nuevoTexto = binding.etNombrePerfil.text?.toString()?.trim().orEmpty()
            if (nuevoTexto.isEmpty()) return@setOnClickListener

            val partes = nuevoTexto.split("\\s+".toRegex())
            val nuevoNombre = partes.first()
            val nuevosApellidos = partes.drop(1).joinToString(" ").ifEmpty { u.apellidos }

            viewLifecycleOwner.lifecycleScope.launch {
                runCatching {
                    SupabaseClientProvider.client.postgrest.from("usuario").update({
                        set("nombre", nuevoNombre)
                        set("apellidos", nuevosApellidos)
                    }) {
                        filter { eq("id_usuario", u.idUsuario) }
                    }
                    authRepository.cargarPerfilActivo()
                }.onSuccess { actualizado ->
                    binding.tvNombrePerfil.text = actualizado?.nombreCompleto ?: nuevoTexto
                    Toast.makeText(requireContext(), "Perfil actualizado", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(requireContext(), "No se pudo actualizar el perfil", Toast.LENGTH_SHORT).show()
                }
            }
        }

        binding.btnCambiarContrasena.setOnClickListener {
            val input = EditText(requireContext()).apply {
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                hint = "Nueva contraseña (mínimo 6 caracteres)"
            }
            AlertDialog.Builder(requireContext())
                .setTitle("Cambiar contraseña")
                .setView(input)
                .setPositiveButton("Guardar") { _, _ ->
                    val nuevaPass = input.text.toString()
                    if (nuevaPass.length < 6) {
                        Toast.makeText(requireContext(), "Mínimo 6 caracteres", Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }
                    viewLifecycleOwner.lifecycleScope.launch {
                        runCatching {
                            SupabaseClientProvider.client.auth.updateUser { password = nuevaPass }
                        }.onSuccess {
                            Toast.makeText(requireContext(), "Contraseña actualizada", Toast.LENGTH_SHORT).show()
                        }.onFailure {
                            Toast.makeText(requireContext(), "Error al cambiar contraseña", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        binding.btnContacto.setOnClickListener {
            findNavController().navigate(R.id.contactoFragment)
        }

        binding.btnCerrarSesion.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                authRepository.cerrarSesion()
                findNavController().navigate(
                    R.id.loginFragment,
                    null,
                    navOptions { popUpTo(R.id.nav_graph) { inclusive = true } }
                )
            }
        }
    }
}