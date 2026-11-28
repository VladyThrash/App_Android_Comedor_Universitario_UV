package mx.uv.comedor.ui.empleado
 
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import mx.uv.comedor.R
import mx.uv.comedor.databinding.FragmentPosTicketBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pantalla de comprobante digital generado tras completar una venta en POS (`fragment_pos_ticket.xml`).
 *
 * Muestra folio, fecha/hora de emisión, desglose de platillos, método de liquidación,
 * efectivo recibido y cambio entregado, permitiendo iniciar inmediatamente una nueva venta.
 */
class PosTicketFragment : Fragment() {

    private var _binding: FragmentPosTicketBinding? = null
    private val binding get() = _binding!!

    companion object {
        const val ARG_FOLIO = "arg_folio"
        const val ARG_TIPO_CLIENTE = "arg_tipo_cliente"
        const val ARG_DETALLE_ITEMS = "arg_detalle_items"
        const val ARG_TOTAL = "arg_total"
        const val ARG_METODO_PAGO = "arg_metodo_pago"
        const val ARG_RECIBIDO = "arg_recibido"
        const val ARG_CAMBIO = "arg_cambio"
    }

    /**
     * Infla la vista del comprobante de venta mediante ViewBinding.
     *
     * @param inflater Inflador de layouts del fragmento.
     * @param container Contenedor padre en la jerarquía de vistas.
     * @param savedInstanceState Estado previo guardado si existe.
     * @return Vista raíz del comprobante de venta.
     */
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPosTicketBinding.inflate(inflater, container, false)
        return binding.root
    }

    /**
     * Rellena los campos del comprobante con los argumentos recibidos desde el cobro POS.
     *
     * @param view Vista raíz ya inflada.
     * @param savedInstanceState Estado previo guardado si existe.
     */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val args = arguments
        val folio = args?.getString(ARG_FOLIO) ?: "POS-00000"
        val tipoCliente = args?.getString(ARG_TIPO_CLIENTE) ?: "COMUNIDAD_UV"
        val detalle = args?.getString(ARG_DETALLE_ITEMS) ?: ""
        val total = args?.getDouble(ARG_TOTAL) ?: 0.0
        val metodo = args?.getString(ARG_METODO_PAGO) ?: "EFECTIVO"
        val recibido = args?.getDouble(ARG_RECIBIDO) ?: 0.0
        val cambio = args?.getDouble(ARG_CAMBIO) ?: 0.0

        val formatoFecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "MX"))

        binding.tvTicketFolio.text = "Folio #$folio"
        binding.tvTicketFecha.text = formatoFecha.format(Date())
        binding.tvTicketTipoCliente.text = "Perfil: ${tipoCliente.replace("_", " ")}"
        binding.tvTicketDetalleItems.text = detalle
        binding.tvTicketTotal.text = String.format(Locale.US, "$%.2f", total)
        binding.tvTicketMetodoPago.text = metodo
        binding.tvTicketRecibido.text = String.format(Locale.US, "$%.2f", recibido)
        binding.tvTicketCambio.text = String.format(Locale.US, "$%.2f", cambio)

        binding.btnTicketNuevaVenta.setOnClickListener {
            findNavController().popBackStack(R.id.nav_empleado_pos, false)
        }
    }

    /**
     * Libera la referencia de ViewBinding al destruir la vista.
     */
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}