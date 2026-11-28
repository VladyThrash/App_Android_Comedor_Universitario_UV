package mx.uv.comedor.ui.comensal

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import mx.uv.comedor.MainActivity
import mx.uv.comedor.R
import mx.uv.comedor.databinding.FragmentCalificarBinding

/**
 * Pantalla de evaluación de platillos de un pedido entregado (`fragment_calificar.xml`).
 *
 * Permite asignar una puntuación de 1 a 5 estrellas y comentarios opcionales a cada platillo
 * consumido, retornando al historial de pedidos con confirmación tras el envío.
 */
class CalificarPedidoFragment : Fragment() {

    private var _binding: FragmentCalificarBinding? = null
    private val binding get() = _binding!!

    private lateinit var calificarAdapter: CalificarPlatilloAdapter

    companion object {
        const val ARG_ID_PEDIDO = "arg_id_pedido"
        const val ARG_FOLIO = "arg_folio"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCalificarBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val folio = arguments?.getString(ARG_FOLIO) ?: "UV-2026-0098"
        binding.tvCalificarSubtitulo.text =
            "Pedido $folio — Cuéntanos qué te pareció cada platillo"

        calificarAdapter = CalificarPlatilloAdapter()
        binding.rvCalificarPlatillos.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = calificarAdapter
        }

        binding.btnVolverPedidoCalificar.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnCancelarCalificar.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnEnviarResenas.setOnClickListener {
            enviarResenas(folio)
        }

        cargarPlatillosVistaPrevia()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    /**
     * Carga la lista de platillos calificables del pedido y actualiza la visibilidad de estado vacío.
     *
     * @param platillos Lista de platillos entregados pendientes de reseña.
     */
    fun mostrarPlatillosParaCalificar(platillos: List<CalificarPlatilloAdapter.PlatilloCalificableUi>) {
        if (platillos.isEmpty()) {
            binding.tvCalificarSinPlatillos.visibility = View.VISIBLE
            binding.rvCalificarPlatillos.visibility = View.GONE
            binding.layoutCalificarAcciones.visibility = View.GONE
        } else {
            binding.tvCalificarSinPlatillos.visibility = View.GONE
            binding.rvCalificarPlatillos.visibility = View.VISIBLE
            binding.layoutCalificarAcciones.visibility = View.VISIBLE
            calificarAdapter.submitList(platillos)
        }
    }

    private fun enviarResenas(folio: String) {
        val evaluaciones = calificarAdapter.obtenerEvaluaciones()
        if (evaluaciones.isEmpty()) {
            (activity as? MainActivity)?.mostrarMensaje(
                "No hay platillos para calificar en este pedido.",
                MainActivity.TipoMensaje.AVISO
            )
            return
        }

        val args = Bundle().apply {
            putString(
                PedidoHistorialFragment.ARG_MENSAJE_ALERTA,
                "¡Gracias por tu opinión! Se registraron ${evaluaciones.size} reseña(s) para el pedido $folio."
            )
            putBoolean(PedidoHistorialFragment.ARG_ES_ERROR_ALERTA, false)
        }

        (activity as? MainActivity)?.mostrarMensaje(
            "Reseñas enviadas correctamente",
            MainActivity.TipoMensaje.EXITO
        )
        findNavController().navigate(R.id.nav_pedido_historial, args)
    }

    private fun cargarPlatillosVistaPrevia() {
        val muestra = listOf(
            CalificarPlatilloAdapter.PlatilloCalificableUi(
                idPlatillo = 2,
                nombre = "Enfrijoladas Vegetarianas",
                descripcion = "Tortillas de maíz rellenas de panela y espinaca con salsa de frijol negro."
            )
        )
        mostrarPlatillosParaCalificar(muestra)
    }
}