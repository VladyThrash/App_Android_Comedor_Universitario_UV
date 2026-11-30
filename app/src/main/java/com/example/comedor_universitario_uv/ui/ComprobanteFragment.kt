package com.example.comedor_universitario_uv.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.comedor_universitario_uv.R
import com.example.comedor_universitario_uv.databinding.FragmentComprobanteBinding
import com.example.comedor_universitario_uv.util.QrHelper
import java.util.Locale

class ComprobanteFragment : Fragment(R.layout.fragment_comprobante) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentComprobanteBinding.bind(view)

        val folio = arguments?.getString("folio") ?: "SIN-FOLIO"
        val estado = arguments?.getString("estado") ?: "PENDIENTE"
        val qrPayload = arguments?.getString("qr_payload") ?: folio
        val resumen = arguments?.getString("resumen") ?: ""
        val fecha = arguments?.getString("fecha") ?: ""
        val metodoPago = arguments?.getString("metodo_pago") ?: "EFECTIVO"
        val total = arguments?.getDouble("total") ?: 0.0

        binding.tvFolio.text = "Folio: $folio"
        binding.tvEstadoComprobante.text = estado
        binding.tvResumenProductos.text = resumen
        binding.tvFechaComprobante.text = fecha
        binding.tvMetodoPagoComprobante.text = metodoPago
        binding.tvTotalComprobante.text = String.format(Locale.US, "$%.2f", total)

        val colorCard = when (estado) {
            "LISTO", "ENTREGADO" -> R.color.uv_success
            "CANCELADO" -> R.color.uv_error
            else -> R.color.uv_primary
        }
        binding.cardEstado.setCardBackgroundColor(ContextCompat.getColor(requireContext(), colorCard))

        QrHelper.generarBitmap(qrPayload)?.let { bitmap ->
            binding.ivQr.setImageBitmap(bitmap)
        }

        binding.btnCompartirComprobante.setOnClickListener {
            val textoCompartir = "Comedor Universitario UV\nFolio: $folio\nEstado: $estado\nTotal: $${String.format(Locale.US, "%.2f", total)}\n\n$resumen"
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, textoCompartir)
            }
            startActivity(Intent.createChooser(intent, "Compartir comprobante"))
        }

        binding.btnVolverMenu.setOnClickListener {
            findNavController().navigate(R.id.menuFragment)
        }
    }
}