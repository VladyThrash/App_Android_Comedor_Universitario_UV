package mx.uv.comedor.ui.comensal

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import mx.uv.comedor.MainActivity
import mx.uv.comedor.R
import mx.uv.comedor.databinding.FragmentPedidoHistorialBinding

/**
 * Pantalla del historial de pedidos del comensal (`fragment_pedido_historial.xml`).
 */
class PedidoHistorialFragment : Fragment() {

    private var _binding: FragmentPedidoHistorialBinding? = null
    private val binding get() = _binding!!

    private lateinit var historialAdapter: PedidoHistorialAdapter
    private val listaPedidos = mutableListOf<PedidoHistorialAdapter.PedidoHistorialUi>()

    companion object {
        const val ARG_MENSAJE_ALERTA = "arg_mensaje_alerta"
        const val ARG_ES_ERROR_ALERTA = "arg_es_error_alerta"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPedidoHistorialBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarRecyclerView()

        val mensajePrevio = arguments?.getString(ARG_MENSAJE_ALERTA)
        val esError = arguments?.getBoolean(ARG_ES_ERROR_ALERTA, false) ?: false
        if (!mensajePrevio.isNullOrBlank()) {
            mostrarAlerta(mensajePrevio, esError)
        }

        binding.btnNuevoPedidoHistorial.setOnClickListener {
            findNavController().navigate(R.id.nav_menu)
        }

        binding.btnVerMenuDesdeHistorial.setOnClickListener {
            findNavController().navigate(R.id.nav_menu)
        }

        cargarDatosVistaPrevia()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun mostrarAlerta(mensaje: String, esError: Boolean = false) {
        val fondoRes = if (esError) R.drawable.bg_alert_error else R.drawable.bg_alert_exito
        val textoRes = if (esError) R.color.uv_rojo_dark else R.color.uv_verde_dark
        binding.tvHistorialAlerta.setBackgroundResource(fondoRes)
        binding.tvHistorialAlerta.setTextColor(ContextCompat.getColor(requireContext(), textoRes))
        binding.tvHistorialAlerta.text = mensaje
        binding.tvHistorialAlerta.visibility = View.VISIBLE
    }

    private fun configurarRecyclerView() {
        historialAdapter = PedidoHistorialAdapter(
            onVerDetalle = { pedido ->
                val args = Bundle().apply {
                    putInt("arg_id_pedido", pedido.idPedido)
                    putString("arg_folio", pedido.folio)
                }
                findNavController().navigate(R.id.nav_pedido_detalle, args)
            },
            onDescargarPdf = { pedido ->
                (activity as? MainActivity)?.mostrarMensaje(
                    "Generando comprobante PDF del pedido ${pedido.folio}...",
                    MainActivity.TipoMensaje.INFO
                )
            },
            onCancelarPedido = { pedido ->
                confirmarCancelacion(pedido)
            },
            onCalificarPedido = { pedido ->
                val args = Bundle().apply {
                    putInt("arg_id_pedido", pedido.idPedido)
                    putString("arg_folio", pedido.folio)
                }
                findNavController().navigate(R.id.nav_calificar, args)
            }
        )

        binding.rvPedidosHistorial.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = historialAdapter
        }
    }

    private fun confirmarCancelacion(pedido: PedidoHistorialAdapter.PedidoHistorialUi) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Cancelar pedido ${pedido.folio}")
            .setMessage("¿Seguro que deseas cancelar este pedido? Si aplicaste beca semanal, tu comida disponible será restaurada.")
            .setNegativeButton("Volver", null)
            .setPositiveButton("Sí, cancelar") { _, _ ->
                val idx = listaPedidos.indexOfFirst { it.idPedido == pedido.idPedido }
                if (idx != -1) {
                    listaPedidos[idx] = listaPedidos[idx].copy(estado = "CANCELADO")
                    refrescarLista()
                    mostrarAlerta("Pedido ${pedido.folio} cancelado correctamente.", esError = false)
                    (activity as? MainActivity)?.mostrarMensaje(
                        "Pedido ${pedido.folio} cancelado",
                        MainActivity.TipoMensaje.INFO
                    )
                }
            }
            .show()
    }

    private fun refrescarLista() {
        val total = listaPedidos.size
        binding.tvHistorialSubtitulo.text = if (total == 1) "1 pedido registrado" else "$total pedidos registrados"

        if (listaPedidos.isEmpty()) {
            binding.layoutHistorialVacio.visibility = View.VISIBLE
            binding.rvPedidosHistorial.visibility = View.GONE
        } else {
            binding.layoutHistorialVacio.visibility = View.GONE
            binding.rvPedidosHistorial.visibility = View.VISIBLE
            historialAdapter.submitList(listaPedidos.toList())
        }
    }

    private fun cargarDatosVistaPrevia() {
        listaPedidos.clear()
        listaPedidos.addAll(
            listOf(
                PedidoHistorialAdapter.PedidoHistorialUi(
                    idPedido = 104,
                    folio = "UV-2026-0104",
                    estado = "PENDIENTE",
                    fechaTexto = "27/11/2026 13:15",
                    tipoPedido = "INMEDIATO",
                    resumenPlatillos = "1x Chilaquiles Verdes [Beca] — Gratis\n1x Agua de Jamaica 500ml — $14.00",
                    total = 14.0,
                    descuentoBeca = 35.0
                ),
                PedidoHistorialAdapter.PedidoHistorialUi(
                    idPedido = 98,
                    folio = "UV-2026-0098",
                    estado = "ENTREGADO",
                    fechaTexto = "26/11/2026 14:20",
                    tipoPedido = "ANTICIPADO",
                    fechaHoraRecogida = "26/11/2026 15:00",
                    resumenPlatillos = "1x Enfrijoladas Vegetarianas [Beca] — Gratis",
                    total = 0.0,
                    descuentoBeca = 38.0,
                    yaCalificado = false
                ),
                PedidoHistorialAdapter.PedidoHistorialUi(
                    idPedido = 85,
                    folio = "UV-2026-0085",
                    estado = "ENTREGADO",
                    fechaTexto = "24/11/2026 09:40",
                    tipoPedido = "INMEDIATO",
                    resumenPlatillos = "1x Club Sándwich Universitario — $48.00",
                    total = 48.0,
                    descuentoBeca = 0.0,
                    yaCalificado = true
                )
            )
        )
        refrescarLista()
    }
}