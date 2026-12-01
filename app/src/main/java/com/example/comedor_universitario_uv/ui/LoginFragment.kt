package com.example.comedor_universitario_uv.ui

import android.os.Bundle
import android.util.Patterns
import android.view.View
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import com.example.comedor_universitario_uv.R
import com.example.comedor_universitario_uv.data.repository.AuthRepository
import com.example.comedor_universitario_uv.databinding.FragmentLoginBinding
import kotlinx.coroutines.launch

class LoginFragment : Fragment(R.layout.fragment_login) {

    private val authRepository = AuthRepository()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentLoginBinding.bind(view)

        binding.etCorreo.doOnTextChanged { _, _, _, _ ->
            binding.tilCorreo.error = null
            binding.tvError.visibility = View.GONE
        }
        binding.etContrasena.doOnTextChanged { _, _, _, _ ->
            binding.tilContrasena.error = null
            binding.tvError.visibility = View.GONE
        }

        binding.btnIniciarSesion.setOnClickListener {
            val correo = binding.etCorreo.text?.toString()?.trim().orEmpty()
            val contrasena = binding.etContrasena.text?.toString().orEmpty()

            if (!datosValidos(binding, correo, contrasena)) return@setOnClickListener

            binding.btnIniciarSesion.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                val resultado = authRepository.iniciarSesion(correo, contrasena)
                binding.btnIniciarSesion.isEnabled = true

                resultado.onSuccess { usuario ->
                    val destino = if (usuario.esPersonalComedor) R.id.empleadoFragment else R.id.menuFragment
                    findNavController().navigate(
                        destino,
                        null,
                        navOptions { popUpTo(R.id.loginFragment) { inclusive = true } }
                    )
                }.onFailure { e ->
                    val msg = e.message.orEmpty()
                    binding.tvError.text = when {
                        msg.contains("Invalid login credentials", ignoreCase = true) ->
                            getString(R.string.login_error_credenciales)
                        msg.contains("Email not confirmed", ignoreCase = true) ->
                            "Correo sin confirmar en Supabase Auth"
                        else -> msg.ifBlank { getString(R.string.login_error_credenciales) }
                    }
                    binding.tvError.visibility = View.VISIBLE
                }
            }
        }

        binding.tvRegistrate.setOnClickListener {
            findNavController().navigate(R.id.registroFragment)
        }
    }

    private fun datosValidos(binding: FragmentLoginBinding, correo: String, contrasena: String): Boolean {
        var valido = true
        if (correo.isEmpty()) {
            binding.tilCorreo.error = getString(R.string.login_error_correo_vacio)
            valido = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            binding.tilCorreo.error = getString(R.string.login_error_correo_invalido)
            valido = false
        }
        if (contrasena.isEmpty()) {
            binding.tilContrasena.error = getString(R.string.login_error_contrasena_vacia)
            valido = false
        }
        return valido
    }
}