package mx.uv.comedor.ui.comensal

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import mx.uv.comedor.MainActivity
import mx.uv.comedor.R
import mx.uv.comedor.databinding.BottomSheetCarritoBinding
import java.util.Calendar
import java.util.Locale

/**
 * Hoja modal del carrito de compras del comensal (`bottom_sheet_carrito.xml`).
 *
 * Permite ajustar cantidades, visualizar el desglose entre subtotal, descuento por beca
 * alimentaria y total, elegir pedido `INMEDIATO` o `ANTICIPADO` (07:00 a 18:00),
 * seleccionar método de pago (incluida tarjeta guardada) y enviar la orden.
 */
class CarritoBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetCarritoBinding? = null
    private val binding get() = _binding!!

    private lateinit var itemAdapter: CarritoItemAdapter

    private val articulos = mutableListOf<CarritoItemAdapter.CarritoItemUi>()
    private var esAnticipado: Boolean = false
    private var esBecadoConSaldo: Boolean = false

    companion object {
        const val TAG = "CarritoBottomSheet"

        private val METODOS_PAGO = listOf(
            "Efectivo",
            "Tarjeta guardada",
            "Beca alimentaria"
        )
    }

    /**
     * Infla la vista del carrito mediante [BottomSheetCarritoBinding].
     *
     * @param inflater Inflador de layouts del diálogo.
     * @param container Contenedor padre en la jerarquía de vistas.
     * @param savedInstanceState Estado previo guardado si existe.
     * @return Vista raíz del carrito de compras.
     */
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetCarritoBinding.inflate(inflater, container, false)
        return binding.root
    }

    /**
     * Configura la lista de artículos, controles de pedido anticipado, selectores de pago
     * y cálculo automático de totales.
     *
     * @param view Vista raíz ya inflada.
     * @param savedInstanceState Estado previo guardado si existe.
     */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarListaArticulos()
        configurarTipoPedido()
        configurarMetodosPago()
        cargarDatosVistaPrevia()

        binding.btnCerrarCarrito.setOnClickListener { dismiss() }
        binding.btnConfirmarPedido.setOnClickListener {
            if (validarPedidoAntesDeEnviar()) {
                (activity as? MainActivity)?.mostrarMensaje(
                    "Pedido enviado a cocina correctamente",
                    MainActivity.TipoMensaje.EXITO
                )
                articulos.clear()
                (activity as? MainActivity)?.actualizarBadgeCarrito(0)
                dismiss()
            }
        }
    }

    /**
     * Libera la referencia de ViewBinding al destruir la vista.
     */
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun configurarListaArticulos() {
        itemAdapter = CarritoItemAdapter(
            onIncrementar = { item ->
                val idx = articulos.indexOfFirst { it.idPlatillo == item.idPlatillo && it.notas == item.notas }
                if (idx != -1 && articulos[idx].cantidad < 10) {
                    articulos[idx] = articulos[idx].copy(cantidad = articulos[idx].cantidad + 1)
                    refrescarVistaCarrito()
                }
            },
            onDecrementar = { item ->
                val idx = articulos.indexOfFirst { it.idPlatillo == item.idPlatillo && it.notas == item.notas }
                if (idx != -1) {
                    if (articulos[idx].cantidad > 1) {
                        articulos[idx] = articulos[idx].copy(cantidad = articulos[idx].cantidad - 1)
                    } else {
                        articulos.removeAt(idx)
                    }
                    refrescarVistaCarrito()
                }
            },
            onEliminar = { item ->
                articulos.removeAll { it.idPlatillo == item.idPlatillo && it.notas == item.notas }
                refrescarVistaCarrito()
            }
        )

        binding.rvCarritoItems.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = itemAdapter
        }
    }

    private fun configurarTipoPedido() {
        binding.toggleTipoPedido.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            esAnticipado = (checkedId == R.id.btnTipoAnticipado)
            binding.layoutCamposAnticipado.visibility = if (esAnticipado) View.VISIBLE else View.GONE
        }

        binding.etFechaRecogida.setOnClickListener { mostrarSelectorFecha() }
        binding.etHoraRecogida.setOnClickListener { mostrarSelectorHora() }
    }

    private fun configurarMetodosPago() {
        val adapterPago = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            METODOS_PAGO
        )
        binding.actvMetodoPago.setAdapter(adapterPago)
        binding.actvMetodoPago.setOnItemClickListener { _, _, position, _ ->
            val seleccion = METODOS_PAGO[position]
            binding.layoutSelectorTarjeta.visibility =
                if (seleccion == "Tarjeta guardada") View.VISIBLE else View.GONE
        }

        val tarjetasMuestra = listOf("Visa •••• 4821", "Mastercard •••• 9014")
        val adapterTarjetas = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            tarjetasMuestra
        )
        binding.actvTarjetaGuardada.setAdapter(adapterTarjetas)
    }

    private fun mostrarSelectorFecha() {
        val hoy = Calendar.getInstance()
        DatePickerDialog(
            requireContext(),
            { _, year, month, dayOfMonth ->
                val fechaFormateada = String.format(
                    Locale.US,
                    "%04d-%02d-%02d",
                    year,
                    month + 1,
                    dayOfMonth
                )
                binding.etFechaRecogida.setText(fechaFormateada)
            },
            hoy.get(Calendar.YEAR),
            hoy.get(Calendar.MONTH),
            hoy.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.minDate = hoy.timeInMillis
            show()
        }
    }

    private fun mostrarSelectorHora() {
        TimePickerDialog(
            requireContext(),
            { _, hourOfDay, minute ->
                if (hourOfDay !in 7..17 && !(hourOfDay == 18 && minute == 0)) {
                    (activity as? MainActivity)?.mostrarMensaje(
                        "El horario de recogida es de 07:00 a 18:00 hrs.",
                        MainActivity.TipoMensaje.AVISO
                    )
                    return@TimePickerDialog
                }
                val horaFormateada = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
                binding.etHoraRecogida.setText(horaFormateada)
            },
            12,
            0,
            true
        ).show()
    }

    private fun validarPedidoAntesDeEnviar(): Boolean {
        if (articulos.isEmpty()) {
            (activity as? MainActivity)?.mostrarMensaje(
                "Agrega al menos un platillo antes de confirmar.",
                MainActivity.TipoMensaje.AVISO
            )
            return false
        }

        if (esAnticipado) {
            val fecha = binding.etFechaRecogida.text?.toString()?.trim().orEmpty()
            val hora = binding.etHoraRecogida.text?.toString()?.trim().orEmpty()
            if (fecha.isEmpty() || hora.isEmpty()) {
                (activity as? MainActivity)?.mostrarMensaje(
                    "Selecciona la fecha y hora de recogida para tu pedido programado.",
                    MainActivity.TipoMensaje.AVISO
                )
                return false
            }
        }

        val metodoPago = binding.actvMetodoPago.text?.toString().orEmpty()
        if (metodoPago == "Tarjeta guardada" && binding.actvTarjetaGuardada.text.isNullOrBlank()) {
            (activity as? MainActivity)?.mostrarMensaje(
                "Selecciona una tarjeta guardada para continuar.",
                MainActivity.TipoMensaje.AVISO
            )
            return false
        }

        return true
    }

    private fun refrescarVistaCarrito() {
        val estaVacio = articulos.isEmpty()
        binding.layoutCarritoVacio.visibility = if (estaVacio) View.VISIBLE else View.GONE
        binding.rvCarritoItems.visibility = if (estaVacio) View.GONE else View.VISIBLE
        binding.layoutCarritoFooter.visibility = if (estaVacio) View.GONE else View.VISIBLE

        itemAdapter.submitList(articulos.toList())

        val totalPiezas = articulos.sumOf { it.cantidad }
        (activity as? MainActivity)?.actualizarBadgeCarrito(totalPiezas)

        val subtotal = articulos.sumOf { it.precioUnitario * it.cantidad }
        val descuentoBeca = if (esBecadoConSaldo) {
            articulos.firstOrNull { it.cubiertoPorBeca }?.precioUnitario ?: 0.0
        } else {
            0.0
        }
        val total = (subtotal - descuentoBeca).coerceAtLeast(0.0)

        binding.tvCarritoSubtotal.text = String.format(Locale.US, "$%.2f", subtotal)
        if (descuentoBeca > 0.0) {
            binding.layoutFilaDescuentoBeca.visibility = View.VISIBLE
            binding.tvCarritoDescuentoBeca.text = String.format(Locale.US, "-$%.2f", descuentoBeca)
        } else {
            binding.layoutFilaDescuentoBeca.visibility = View.GONE
        }
        binding.tvCarritoTotal.text = String.format(Locale.US, "$%.2f", total)
    }

    private fun cargarDatosVistaPrevia() {
        val rolActual = (activity as? MainActivity)?.obtenerRolActual()
        esBecadoConSaldo = (rolActual == MainActivity.ROL_BECADO)

        articulos.clear()
        articulos.add(
            CarritoItemAdapter.CarritoItemUi(
                idPlatillo = 1,
                nombre = "Chilaquiles Verdes con Pollo",
                precioUnitario = 35.0,
                cantidad = 1,
                cubiertoPorBeca = true,
                notas = "Sin cebolla"
            )
        )
        articulos.add(
            CarritoItemAdapter.CarritoItemUi(
                idPlatillo = 11,
                nombre = "Agua de Jamaica Natural 500ml",
                precioUnitario = 14.0,
                cantidad = 1,
                cubiertoPorBeca = false
            )
        )
        refrescarVistaCarrito()
    }
}