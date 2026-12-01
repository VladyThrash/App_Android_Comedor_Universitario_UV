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
import com.example.comedor_universitario_uv.data.model.UsuarioCompleto
import com.example.comedor_universitario_uv.data.repository.AuthRepository
import com.example.comedor_universitario_uv.databinding.FragmentRegistroBinding
import kotlinx.coroutines.launch

class RegistroFragment : Fragment(R.layout.fragment_registro) {

    private val authRepository = AuthRepository()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentRegistroBinding.bind(view)

        listOf(
            binding.etNombreRegistro,
            binding.etCorreoRegistro,
            binding.etContrasenaRegistro,
            binding.etConfirmarRegistro
        ).forEach { campo ->
            campo.doOnTextChanged { _, _, _, _ -> binding.tvErrorRegistro.visibility = View.GONE }
        }

        binding.btnCrearCuenta.setOnClickListener {
            val nombre = binding.etNombreRegistro.text?.toString()?.trim().orEmpty()
            val correo = binding.etCorreoRegistro.text?.toString()?.trim().orEmpty()
            val pass = binding.etContrasenaRegistro.text?.toString().orEmpty()
            val confirmar = binding.etConfirmarRegistro.text?.toString().orEmpty()

            val errorValidacion = when {
                nombre.isEmpty() -> "Ingresa tu nombre completo"
                !Patterns.EMAIL_ADDRESS.matcher(correo).matches() -> "Ingresa un correo electrónico válido"
                pass.length < 6 -> "La contraseña debe tener al menos 6 caracteres"
                pass != confirmar -> "Las contraseñas no coinciden"
                else -> null
            }

            if (errorValidacion != null) {
                binding.tvErrorRegistro.text = errorValidacion
                binding.tvErrorRegistro.visibility = View.VISIBLE
                return@setOnClickListener
            }

            binding.btnCrearCuenta.isEnabled = false
            binding.pbRegistro.visibility = View.VISIBLE

            viewLifecycleOwner.lifecycleScope.launch {
                val resultado = authRepository.registrarCuenta(nombre, correo, pass)
                binding.btnCrearCuenta.isEnabled = true
                binding.pbRegistro.visibility = View.GONE

                resultado.onSuccess { usuario ->
                    val destino = if (usuario.esPersonalComedor) R.id.empleadoFragment else R.id.menuFragment
                    findNavController().navigate(
                        destino,
                        null,
                        navOptions { popUpTo(R.id.loginFragment) { inclusive = true } }
                    )
                }.onFailure { e ->
                    binding.tvErrorRegistro.text = e.message ?: "No se pudo completar el registro"
                    binding.tvErrorRegistro.visibility = View.VISIBLE
                }
            }
        }

        binding.tvIrLogin.setOnClickListener {
            findNavController().popBackStack()
        }
    }
}