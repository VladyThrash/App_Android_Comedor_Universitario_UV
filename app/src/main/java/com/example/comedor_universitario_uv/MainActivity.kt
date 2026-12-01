package com.example.comedor_universitario_uv

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.comedor_universitario_uv.data.SessionManager
import com.example.comedor_universitario_uv.data.model.UsuarioCompleto
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val navHost = supportFragmentManager.findFragmentById(R.id.navHostFragment) as NavHostFragment
        val navController = navHost.navController
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)
        bottomNav.setupWithNavController(navController)

        // Muestra la pestaña de cocina únicamente si el rol es EMPLEADO o ADMIN
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                SessionManager.usuarioActual.collect { usuario ->
                    bottomNav.menu.findItem(R.id.empleadoFragment)?.isVisible =
                        usuario?.esPersonalComedor == true
                }
            }
        }

        val destinosConBarra = setOf(
            R.id.menuFragment,
            R.id.carritoFragment,
            R.id.pedidosFragment,
            R.id.perfilFragment,
            R.id.empleadoFragment
        )
        navController.addOnDestinationChangedListener { _, destino, _ ->
            bottomNav.visibility = if (destino.id in destinosConBarra) View.VISIBLE else View.GONE
        }
    }
}