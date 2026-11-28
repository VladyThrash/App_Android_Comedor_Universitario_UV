package mx.uv.comedor.ui.comensal

import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import mx.uv.comedor.MainActivity
import mx.uv.comedor.R
import mx.uv.comedor.databinding.FragmentPedidoDetalleBinding
import java.util.Locale

/**
 * Pantalla de detalle y comprobante QR de un pedido (`fragment_pedido_detalle.xml`).
 *
 * Muestra banners contextuales (pedido recién confirmado o invitación a calificar),
 * estado actual, comprobante PDF, información de recogida anticipada, código QR de entrega,
 * desglose de platillos y resumen financiero.
 */
class PedidoDetalleFragment : Fragment() {

    private var _binding: FragmentPedidoDetalleBinding? = null
    private val binding get() = _binding!!

    private lateinit var platillosAdapter: PedidoDetallePlatilloAdapter

    companion object {
        const val ARG_ID_PEDIDO = "arg_id_pedido"
        const val ARG_FOLIO = "arg_folio"
        const val ARG_RECIEN_CREADO = "arg_recien_creado"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPedidoDetalleBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        platillosAdapter = PedidoDetallePlatilloAdapter()
        binding.rvDetallePlatillos.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = platillosAdapter
        }

        val idPedido = arguments?.getInt(ARG_ID_PEDIDO, 104) ?: 104
        val folio = arguments?.getString(ARG_FOLIO) ?: "UV-2026-0104"
        val recienCreado = arguments?.getBoolean(ARG_RECIEN_CREADO, false) ?: false

        binding.btnVolverHistorial.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnDescargarComprobantePdf.setOnClickListener {
            (activity as? MainActivity)?.mostrarMensaje(
                "Descargando comprobante PDF ($folio)...",
                MainActivity.TipoMensaje.INFO
            )
        }

        binding.btnIrACalificar.setOnClickListener {
            val args = Bundle().apply {
                putInt(ARG_ID_PEDIDO, idPedido)
                putString(ARG_FOLIO, folio)
            }
            findNavController().navigate(R.id.nav_calificar, args)
        }

        cargarDetalleVistaPrevia(idPedido, folio, recienCreado)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun cargarDetalleVistaPrevia(idPedido: Int, folio: String, recienCreado: Boolean) {
        val esPedidoEntregado = (idPedido == 98 || idPedido == 85)
        val yaCalificado = (idPedido == 85)
        val esAnticipado = (idPedido == 98)
        val estado = when {
            esPedidoEntregado -> "ENTREGADO"
            else -> "LISTO"
        }

        binding.layoutBannerPedidoCreado.visibility = if (recienCreado) View.VISIBLE else View.GONE
        binding.layoutBannerCalificar.visibility =
            if (esPedidoEntregado && !yaCalificado) View.VISIBLE else View.GONE
        binding.tvBannerYaCalificado.visibility =
            if (esPedidoEntregado && yaCalificado) View.VISIBLE else View.GONE

        binding.tvDetalleFolio.text = "Pedido $folio"
        binding.tvDetalleEstadoBadge.text = estado
        binding.tvDetalleFechaCreacion.text = "• 27/11/2026 13:15"

        val (fondoEstado, textoEstado) = when (estado) {
            "ENTREGADO", "LISTO" -> R.color.uv_verde_light to R.color.uv_verde_dark
            "CANCELADO" -> R.color.uv_rojo_light to R.color.uv_rojo_dark
            else -> R.color.uv_amarillo_light to R.color.uv_amarillo_texto
        }
        binding.tvDetalleEstadoBadge.backgroundTintList =
            ColorStateList.valueOf(ContextCompat.getColor(requireContext(), fondoEstado))
        binding.tvDetalleEstadoBadge.setTextColor(ContextCompat.getColor(requireContext(), textoEstado))

        if (esAnticipado) {
            binding.layoutDetalleAnticipado.visibility = View.VISIBLE
            binding.tvDetalleProgramacionInfo.text =
                "Recoger el 28/11/2026 a las 14:00 en Barra Principal"
        } else {
            binding.layoutDetalleAnticipado.visibility = View.GONE
        }

        binding.tvDetalleMetodoPago.text = "Beca alimentaria + Efectivo"
        binding.ivDetalleCodigoQr.setImageBitmap(generarBitmapQrSimulado(folio))

        val partidas = listOf(
            PedidoDetallePlatilloAdapter.DetallePlatilloUi(
                idPlatillo = 1,
                nombre = "Chilaquiles Verdes con Pollo",
                descripcion = "Sin cebolla, salsa verde tradicional",
                cantidad = 1,
                precioUnitario = 35.0,
                cubiertoPorBeca = true
            ),
            PedidoDetallePlatilloAdapter.DetallePlatilloUi(
                idPlatillo = 11,
                nombre = "Agua de Jamaica Natural 500ml",
                descripcion = "Infusión natural sin azúcar añadida",
                cantidad = 1,
                precioUnitario = 14.0,
                cubiertoPorBeca = false
            )
        )
        platillosAdapter.submitList(partidas)

        val subtotal = partidas.sumOf { it.cantidad * it.precioUnitario }
        val descuentoBeca = partidas.filter { it.cubiertoPorBeca }.sumOf { it.precioUnitario }
        val total = (subtotal - descuentoBeca).coerceAtLeast(0.0)

        binding.tvDetalleSubtotal.text = String.format(Locale.US, "$%.2f", subtotal)
        if (descuentoBeca > 0.0) {
            binding.layoutDetalleDescuentoBeca.visibility = View.VISIBLE
            binding.tvDetalleDescuentoBeca.text = String.format(Locale.US, "-$%.2f", descuentoBeca)
        } else {
            binding.layoutDetalleDescuentoBeca.visibility = View.GONE
        }
        binding.tvDetalleTotal.text = String.format(Locale.US, "$%.2f", total)

        binding.tvDetalleCliente.text = "Cliente: Comensal Universitario UV"
        binding.tvDetalleTipoPedido.text = if (esAnticipado) "Tipo: ANTICIPADO" else "Tipo: INMEDIATO"
        binding.tvDetalleEstadoTexto.text = "Estado: $estado"
    }

    private fun generarBitmapQrSimulado(contenido: String): Bitmap {
        val size = 25
        val scale = 8
        val bitmap = Bitmap.createBitmap(size * scale, size * scale, Bitmap.Config.ARGB_8888)
        val seed = contenido.hashCode()

        for (y in 0 until size) {
            for (x in 0 until size) {
                val enEsquinaSupIzq = x < 7 && y < 7
                val enEsquinaSupDer = x >= size - 7 && y < 7
                val enEsquinaInfIzq = x < 7 && y >= size - 7

                val esNegro = when {
                    enEsquinaSupIzq -> patronFinder(x, y)
                    enEsquinaSupDer -> patronFinder(x - (size - 7), y)
                    enEsquinaInfIzq -> patronFinder(x, y - (size - 7))
                    else -> ((seed xor (x * 31 + y * 17)) and 1) == 0
                }
                val color = if (esNegro) Color.BLACK else Color.WHITE
                for (dy in 0 until scale) {
                    for (dx in 0 until scale) {
                        bitmap.setPixel(x * scale + dx, y * scale + dy, color)
                    }
                }
            }
        }
        return bitmap
    }

    private fun patronFinder(localX: Int, localY: Int): Boolean {
        if (localX == 0 || localX == 6 || localY == 0 || localY == 6) return true
        if (localX in 2..4 && localY in 2..4) return true
        return false
    }
}