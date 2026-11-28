package mx.uv.comedor.ui.empleado

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import mx.uv.comedor.MainActivity
import mx.uv.comedor.R
import mx.uv.comedor.databinding.BottomSheetPosCobroBinding
import java.util.Locale

/**
 * Modal de liquidación de venta y cálculo de cambio en caja (`bottom_sheet_pos_cobro.xml`).
 *
 * Valida que el efectivo recibido cubra el total a pagar, calcula el cambio exacto en tiempo real
 * o registra la liquidación mediante terminal bancaria o cobertura total por beca.
 */
class PosCobroBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetPosCobroBinding? = null
    private val binding get() = _binding!!

    private var totalACobrar: Double = 0.0
    private var esBecado100: Boolean = false
    private var onVentaConfirmada: ((String, String, Double, Double) -> Unit)? = null

    companion object {
        const val TAG = "PosCobroBottomSheet"
        const val METODO_EFECTIVO = "EFECTIVO"
        const val METODO_TARJETA = "TARJETA"
        const val METODO_BECA = "BECA_100"

        /**
         * Crea una instancia configurada con el importe total a liquidar en ventanilla.
         *
         * @param totalACobrar Monto neto a cobrar tras aplicar descuentos de beca.
         * @param esBecado100 Indica si el pedido queda cubierto al 100% sin saldo a pagar.
         * @param onVentaConfirmada Callback ejecutado al emitir el ticket de venta.
         * @return Nueva instancia de [PosCobroBottomSheet].
         */
        fun newInstance(
            totalACobrar: Double,
            esBecado100: Boolean,
            onVentaConfirmada: (String, String, Double, Double) -> Unit
        ): PosCobroBottomSheet {
            return PosCobroBottomSheet().apply {
                this.totalACobrar = totalACobrar
                this.esBecado100 = esBecado100
                this.onVentaConfirmada = onVentaConfirmada
            }
        }
    }

    /**
     * Infla la vista de cobro del POS mediante ViewBinding.
     *
     * @param inflater Inflador de layouts del diálogo.
     * @param container Contenedor padre en la jerarquía de vistas.
     * @param savedInstanceState Estado previo guardado si existe.
     * @return Vista raíz del modal de cobro.
     */
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetPosCobroBinding.inflate(inflater, container, false)
        return binding.root
    }

    /**
     * Configura los controles de efectivo, botones rápidos de denominación y confirmación de venta.
     *
     * @param view Vista raíz ya inflada.
     * @param savedInstanceState Estado previo guardado si existe.
     */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvCobroTotalPagar.text = String.format(Locale.US, "$%.2f", totalACobrar)

        if (esBecado100) {
            binding.layoutCobroEfectivo.visibility = View.GONE
            binding.rgCobroMetodo.visibility = View.GONE
        }

        binding.rgCobroMetodo.setOnCheckedChangeListener { _, checkedId ->
            val esEfectivo = checkedId == R.id.rbCobroEfectivo
            binding.layoutCobroEfectivo.visibility = if (esEfectivo) View.VISIBLE else View.GONE
        }

        binding.etCobroEfectivoRecibido.doAfterTextChanged {
            actualizarCalculoCambio()
        }

        binding.btnCobroExacto.setOnClickListener {
            binding.etCobroEfectivoRecibido.setText(String.format(Locale.US, "%.2f", totalACobrar))
        }
        binding.btnCobroBillete50.setOnClickListener {
            binding.etCobroEfectivoRecibido.setText("50.00")
        }
        binding.btnCobroBillete100.setOnClickListener {
            binding.etCobroEfectivoRecibido.setText("100.00")
        }
        binding.btnCobroBillete200.setOnClickListener {
            binding.etCobroEfectivoRecibido.setText("200.00")
        }

        binding.btnCobroConfirmarVenta.setOnClickListener {
            procesarLiquidacionCaja()
        }

        actualizarCalculoCambio()
    }

    /**
     * Libera la referencia de ViewBinding al cerrar el modal.
     */
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun actualizarCalculoCambio() {
        val recibido = binding.etCobroEfectivoRecibido.text?.toString()?.toDoubleOrNull() ?: 0.0
        val cambio = (recibido - totalACobrar).coerceAtLeast(0.0)
        binding.tvCobroCambio.text = String.format(Locale.US, "$%.2f", cambio)
    }

    private fun procesarLiquidacionCaja() {
        val folioGenerado = "POS-${System.currentTimeMillis().toString().takeLast(5)}"

        if (esBecado100) {
            dismiss()
            onVentaConfirmada?.invoke(folioGenerado, METODO_BECA, 0.0, 0.0)
            return
        }

        val esEfectivo = binding.rgCobroMetodo.checkedRadioButtonId == R.id.rbCobroEfectivo
        if (!esEfectivo) {
            dismiss()
            onVentaConfirmada?.invoke(folioGenerado, METODO_TARJETA, totalACobrar, 0.0)
            return
        }

        val recibido = binding.etCobroEfectivoRecibido.text?.toString()?.toDoubleOrNull() ?: 0.0
        // No se permite cerrar una venta en efectivo si el monto entregado es menor al total
        if (recibido < totalACobrar) {
            (activity as? MainActivity)?.mostrarMensaje(
                "El efectivo recibido es menor al total a pagar",
                MainActivity.TipoMensaje.ERROR
            )
            return
        }

        val cambio = recibido - totalACobrar
        dismiss()
        onVentaConfirmada?.invoke(folioGenerado, METODO_EFECTIVO, recibido, cambio)
    }
}