package mx.uv.comedor.ui.empleado

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import mx.uv.comedor.MainActivity
import mx.uv.comedor.R
import mx.uv.comedor.databinding.BottomSheetPosCarritoBinding
import mx.uv.comedor.databinding.DialogPosCobroBinding
import mx.uv.comedor.ui.comensal.CarritoItemAdapter
import java.util.Locale

/**
 * Hoja modal de gestión y cobro de la venta actual en el Punto de Venta (`bottom_sheet_pos_carrito.xml`).
 *
 * Permite asociar opcionalmente a un cliente UV (por matrícula o correo institucional),
 * modificar cantidades o eliminar partidas, seleccionar método de pago (`Efectivo` o `Tarjeta`)
 * y confirmar el cobro mediante `dialog_pos_cobro.xml`.
 */
class PosCarritoBottomSheet : BottomSheetDialogFragment() {

    /**
     * Contrato de comunicación con [EmpleadoPosFragment] para sincronizar la venta en curso.
     */
    interface PosVentaHost {
        fun obtenerArticulosVenta(): MutableList<CarritoItemAdapter.CarritoItemUi>
        fun obtenerClienteAsociado(): ClientePosUi?
        fun establecerClienteAsociado(cliente: ClientePosUi?)
        fun notificarCambioEnVenta()
        fun finalizarVentaPos(metodoPago: String, totalCobrado: Double)
    }

    /**
     * Modelo de cliente universitario localizado en mostrador.
     */
    data class ClientePosUi(
        val idUsuario: Int,
        val iniciales: String,
        val nombreCompleto: String,
        val detalleCuenta: String,
        val tieneBecaActiva: Boolean
    )

    private var _binding: BottomSheetPosCarritoBinding? = null
    private val binding get() = _binding!!

    private lateinit var cartAdapter: CarritoItemAdapter

    companion object {
        const val TAG = "PosCarritoBottomSheet"
    }

    private fun host(): PosVentaHost? = parentFragment as? PosVentaHost

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetPosCarritoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarListaArticulos()
        configurarBusquedaCliente()
        refrescarVistaVenta()

        binding.btnCerrarPosCarrito.setOnClickListener { dismiss() }
        binding.btnPosAbrirCobro.setOnClickListener { mostrarModalConfirmarCobro() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun configurarListaArticulos() {
        cartAdapter = CarritoItemAdapter(
            onIncrementar = { item ->
                val lista = host()?.obtenerArticulosVenta() ?: return@CarritoItemAdapter
                val idx = lista.indexOfFirst { it.idPlatillo == item.idPlatillo }
                if (idx != -1 && lista[idx].cantidad < 15) {
                    lista[idx] = lista[idx].copy(cantidad = lista[idx].cantidad + 1)
                    host()?.notificarCambioEnVenta()
                    refrescarVistaVenta()
                }
            },
            onDecrementar = { item ->
                val lista = host()?.obtenerArticulosVenta() ?: return@CarritoItemAdapter
                val idx = lista.indexOfFirst { it.idPlatillo == item.idPlatillo }
                if (idx != -1) {
                    if (lista[idx].cantidad > 1) {
                        lista[idx] = lista[idx].copy(cantidad = lista[idx].cantidad - 1)
                    } else {
                        lista.removeAt(idx)
                    }
                    host()?.notificarCambioEnVenta()
                    refrescarVistaVenta()
                }
            },
            onEliminar = { item ->
                val lista = host()?.obtenerArticulosVenta() ?: return@CarritoItemAdapter
                lista.removeAll { it.idPlatillo == item.idPlatillo }
                host()?.notificarCambioEnVenta()
                refrescarVistaVenta()
            }
        )

        binding.rvPosCartItems.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = cartAdapter
        }
    }

    private fun configurarBusquedaCliente() {
        binding.btnPosBuscarCliente.setOnClickListener {
            val consulta = binding.etPosBuscarCliente.text?.toString()?.trim().orEmpty()
            if (consulta.isEmpty()) {
                (activity as? MainActivity)?.mostrarMensaje(
                    "Ingresa una matrícula o correo institucional para buscar.",
                    MainActivity.TipoMensaje.AVISO
                )
                return@setOnClickListener
            }

            val clienteEncontrado = if (
                consulta.contains("22000000", ignoreCase = true) ||
                consulta.contains("vladimir", ignoreCase = true) ||
                consulta.contains("uv.mx", ignoreCase = true)
            ) {
                ClientePosUi(
                    idUsuario = 1,
                    iniciales = "VY",
                    nombreCompleto = "Vladimir Yepez Contreras",
                    detalleCuenta = "zs22000000@estudiantes.uv.mx · BECADO · 3 comidas",
                    tieneBecaActiva = true
                )
            } else {
                ClientePosUi(
                    idUsuario = 2,
                    iniciales = "EU",
                    nombreCompleto = "Estudiante UV (${consulta.uppercase()})",
                    detalleCuenta = "Comensal general · Sin beca activa",
                    tieneBecaActiva = false
                )
            }

            host()?.establecerClienteAsociado(clienteEncontrado)
            binding.etPosBuscarCliente.text?.clear()
            refrescarClienteAsociado()
        }

        binding.btnPosLimpiarCliente.setOnClickListener {
            host()?.establecerClienteAsociado(null)
            refrescarClienteAsociado()
        }
    }

    private fun refrescarClienteAsociado() {
        val cliente = host()?.obtenerClienteAsociado()
        if (cliente == null) {
            binding.layoutPosClienteInfo.visibility = View.GONE
        } else {
            binding.layoutPosClienteInfo.visibility = View.VISIBLE
            binding.tvPosClienteIniciales.text = cliente.iniciales
            binding.tvPosClienteNombre.text = cliente.nombreCompleto
            binding.tvPosClienteDetalle.text = cliente.detalleCuenta
        }
    }

    private fun refrescarVistaVenta() {
        refrescarClienteAsociado()

        val lista = host()?.obtenerArticulosVenta().orEmpty()
        val estaVacio = lista.isEmpty()

        binding.tvPosCartVacio.visibility = if (estaVacio) View.VISIBLE else View.GONE
        binding.rvPosCartItems.visibility = if (estaVacio) View.GONE else View.VISIBLE
        binding.btnPosAbrirCobro.isEnabled = !estaVacio

        cartAdapter.submitList(lista.toList())

        val total = lista.sumOf { it.precioUnitario * it.cantidad }
        binding.tvPosCarritoTotal.text = String.format(Locale.US, "$%.2f", total)
    }

    private fun mostrarModalConfirmarCobro() {
        val lista = host()?.obtenerArticulosVenta().orEmpty()
        if (lista.isEmpty()) return

        val total = lista.sumOf { it.precioUnitario * it.cantidad }
        val esEfectivo = binding.togglePosMetodoPago.checkedButtonId == R.id.btnPosMetodoEfectivo

        val cobroBinding = DialogPosCobroBinding.inflate(layoutInflater)
        cobroBinding.tvModalCobroTotal.text = String.format(Locale.US, "$%.2f", total)

        if (esEfectivo) {
            cobroBinding.layoutModalCobroEfectivo.visibility = View.VISIBLE
            cobroBinding.tvModalCobroCambio.visibility = View.GONE

            cobroBinding.etModalCobroPagaCon.doAfterTextChanged { editable ->
                cobroBinding.etModalCobroPagaCon.error = null
                val pagado = editable?.toString()?.toDoubleOrNull()
                if (pagado != null && pagado >= total) {
                    val cambio = pagado - total
                    cobroBinding.tvModalCobroCambio.visibility = View.VISIBLE
                    cobroBinding.tvModalCobroCambio.text =
                        String.format(Locale.US, "Cambio: $%.2f", cambio)
                } else {
                    cobroBinding.tvModalCobroCambio.visibility = View.GONE
                }
            }
        } else {
            cobroBinding.layoutModalCobroEfectivo.visibility = View.GONE
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(cobroBinding.root)
            .create()

        cobroBinding.btnModalCobroCancelar.setOnClickListener {
            dialog.dismiss()
        }

        cobroBinding.btnModalCobroConfirmar.setOnClickListener {
            if (esEfectivo) {
                val pagado = cobroBinding.etModalCobroPagaCon.text?.toString()?.toDoubleOrNull() ?: 0.0
                if (pagado < total) {
                    cobroBinding.etModalCobroPagaCon.error =
                        String.format(Locale.US, "Ingresa al menos $%.2f", total)
                    return@setOnClickListener
                }
                val cambio = pagado - total
                host()?.finalizarVentaPos("EFECTIVO", total)
                (activity as? MainActivity)?.mostrarMensaje(
                    String.format(Locale.US, "Venta registrada · Cambio: $%.2f", cambio),
                    MainActivity.TipoMensaje.EXITO
                )
            } else {
                host()?.finalizarVentaPos("TARJETA", total)
            }

            dialog.dismiss()
            dismiss()
        }

        dialog.show()
    }
}