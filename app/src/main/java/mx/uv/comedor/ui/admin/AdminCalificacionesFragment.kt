package mx.uv.comedor.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import mx.uv.comedor.databinding.FragmentAdminCalificacionesBinding
import java.util.Locale

/**
 * Pantalla administrativa de monitoreo de calificaciones y reseñas de platillos
 * (`fragment_admin_calificaciones.xml`).
 *
 * Calcula automáticamente el total de evaluaciones recibidas y el promedio general
 * en estrellas para desplegarlo en `tvCalificacionesSubtitulo` (ej. `42 calificaciones recibidas — Promedio: 4.7 ★`),
 * alternando entre el estado vacío (`layoutCalificacionesVacio`) y la tarjeta de reseñas
 * (`cardListaCalificaciones` / `rvAdminCalificaciones`).
 */
class AdminCalificacionesFragment : Fragment() {

    // Referencia nullable al binding de la vista; se nulifica en onDestroyView para evitar memory leaks
    private var _binding: FragmentAdminCalificacionesBinding? = null
    private val binding get() = _binding!!

    // Adaptador del RecyclerView de calificaciones y colección en memoria
    private lateinit var calificacionAdapter: AdminCalificacionAdapter
    private val listaCalificaciones = mutableListOf<AdminCalificacionAdapter.CalificacionAdminUi>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflar el layout XML `fragment_admin_calificaciones.xml` mediante ViewBinding
        _binding = FragmentAdminCalificacionesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Inicializar RecyclerView de reseñas
        configurarListaCalificaciones()

        // 2. Poblar la pantalla con datos semilla temporales de previsualización
        cargarCalificacionesVistaPrevia()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Liberar la referencia al binding cuando se destruye la vista
        _binding = null
    }

    /**
     * Configura [AdminCalificacionAdapter] y el [LinearLayoutManager] sobre `rvAdminCalificaciones`.
     */
    private fun configurarListaCalificaciones() {
        calificacionAdapter = AdminCalificacionAdapter()

        binding.rvAdminCalificaciones.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = calificacionAdapter
        }
    }

    /**
     * Actualiza el subtítulo con el conteo total y promedio de estrellas, y alterna la visibilidad
     * entre `layoutCalificacionesVacio` y `cardListaCalificaciones`.
     *
     * @param calificaciones Lista actualizada de evaluaciones emitidas por los comensales.
     */
    fun actualizarCalificaciones(
        calificaciones: List<AdminCalificacionAdapter.CalificacionAdminUi>
    ) {
        listaCalificaciones.clear()
        listaCalificaciones.addAll(calificaciones)

        if (listaCalificaciones.isEmpty()) {
            binding.tvCalificacionesSubtitulo.text = "0 calificaciones recibidas — Promedio: 0.0 ★"
            binding.layoutCalificacionesVacio.visibility = View.VISIBLE
            binding.cardListaCalificaciones.visibility = View.GONE
        } else {
            val total = listaCalificaciones.size
            val promedio = listaCalificaciones.map { it.puntuacion.toDouble() }.average()

            binding.tvCalificacionesSubtitulo.text = String.format(
                Locale.US,
                "%d %s recibidas — Promedio: %.1f ★",
                total,
                if (total == 1) "calificación" else "calificaciones",
                promedio
            )

            binding.layoutCalificacionesVacio.visibility = View.GONE
            binding.cardListaCalificaciones.visibility = View.VISIBLE
            calificacionAdapter.submitList(listaCalificaciones.toList())
        }
    }

    /**
     * Carga datos semilla temporales para validar visualmente el resumen y las tarjetas de opinión.
     * En producción se reemplazará por la observación del ViewModel conectado a base de datos.
     */
    private fun cargarCalificacionesVistaPrevia() {
        val muestra = listOf(
            AdminCalificacionAdapter.CalificacionAdminUi(
                idCalificacion = 1,
                nombrePlatillo = "Enchiladas Suizas",
                nombreUsuario = "Juan Pablo Salas González",
                fecha = "2026-11-27",
                puntuacion = 5.0f,
                comentario = "Excelente sazón, llegaron calientitas y con muy buena porción."
            ),
            AdminCalificacionAdapter.CalificacionAdminUi(
                idCalificacion = 2,
                nombrePlatillo = "Chilaquiles Verdes con Pollo",
                nombreUsuario = "Mariana Ríos Castellanos",
                fecha = "2026-11-26",
                puntuacion = 4.5f,
                comentario = "Muy ricos, aunque me gustaría un poco más de salsa verde."
            ),
            AdminCalificacionAdapter.CalificacionAdminUi(
                idCalificacion = 3,
                nombrePlatillo = "Mole Poblano con Arroz Rojo",
                nombreUsuario = "Dr. Carlos Mendoza Hernández",
                fecha = "2026-11-25",
                puntuacion = 5.0f,
                comentario = "Gran relación calidad-precio para el comedor universitario."
            ),
            AdminCalificacionAdapter.CalificacionAdminUi(
                idCalificacion = 4,
                nombrePlatillo = "Enfrijoladas Vegetarianas",
                nombreUsuario = "Alejandro Torres Aguilar",
                fecha = "2026-11-24",
                puntuacion = 4.0f,
                comentario = null
            )
        )
        actualizarCalificaciones(muestra)
    }
}