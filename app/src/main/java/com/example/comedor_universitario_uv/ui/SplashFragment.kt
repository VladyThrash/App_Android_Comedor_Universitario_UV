package com.example.comedor_universitario_uv.ui

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import com.example.comedor_universitario_uv.R
import com.example.comedor_universitario_uv.data.model.UsuarioCompleto
import com.example.comedor_universitario_uv.data.repository.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashFragment : Fragment(R.layout.fragment_splash) {

    private val authRepository = AuthRepository()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            delay(1200L)
            val usuario = runCatching { authRepository.cargarPerfilActivo() }.getOrNull()
            val destino = when {
                usuario == null -> R.id.loginFragment
                usuario.esPersonalComedor -> R.id.empleadoFragment
                else -> R.id.menuFragment
            }
            findNavController().navigate(
                destino,
                null,
                navOptions { popUpTo(R.id.splashFragment) { inclusive = true } }
            )
        }
    }
}