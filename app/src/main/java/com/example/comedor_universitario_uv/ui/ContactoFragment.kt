package com.example.comedor_universitario_uv.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.comedor_universitario_uv.R
import com.example.comedor_universitario_uv.databinding.FragmentContactoBinding

class ContactoFragment : Fragment(R.layout.fragment_contacto) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentContactoBinding.bind(view)

        binding.btnEnviarCorreo.setOnClickListener {
            val mensaje = binding.etMensajeContacto.text?.toString()?.trim().orEmpty()
            if (mensaje.isEmpty()) {
                binding.tilMensajeContacto.error = "Escribe un mensaje antes de enviar"
                return@setOnClickListener
            }
            binding.tilMensajeContacto.error = null
            val asunto = when (binding.chipGroupTipoMensaje.checkedChipId) {
                R.id.chipProblema -> "Reporte de problema - App Comedor UV"
                R.id.chipSugerencia -> "Sugerencia - App Comedor UV"
                else -> "Comentario - App Comedor UV"
            }
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:comedor@uv.mx")
                putExtra(Intent.EXTRA_SUBJECT, asunto)
                putExtra(Intent.EXTRA_TEXT, mensaje)
            }
            runCatching { startActivity(intent) }
                .onFailure { Toast.makeText(requireContext(), "No hay app de correo instalada", Toast.LENGTH_SHORT).show() }
        }

        binding.btnEnviarCalificacion.setOnClickListener {
            if (binding.ratingApp.rating <= 0f) {
                Toast.makeText(requireContext(), "Selecciona al menos 1 estrella", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            Toast.makeText(requireContext(), "¡Gracias por calificar la app!", Toast.LENGTH_SHORT).show()
            binding.ratingApp.rating = 0f
        }
    }
}