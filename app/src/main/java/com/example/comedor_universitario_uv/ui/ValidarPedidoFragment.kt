package com.example.comedor_universitario_uv.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.comedor_universitario_uv.R
import com.example.comedor_universitario_uv.data.model.PedidoActivo
import com.example.comedor_universitario_uv.data.repository.PedidoRepository
import com.example.comedor_universitario_uv.databinding.FragmentValidarPedidoBinding
import kotlinx.coroutines.launch
import java.util.Locale

class ValidarPedidoFragment : Fragment(R.layout.fragment_validar_pedido) {

    private val pedidoRepository = PedidoRepository()
    private var pedidoActual: PedidoActivo? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentValidarPedidoBinding.bind(view)
        val qrRaw = arguments?.getString("qr_raw").orEmpty()

        if (qrRaw.isBlank()) {
            mostrarInvalido(binding, "No se recibió ningún código QR")
        } else {
            consultarPedido(binding, qrRaw)
        }

        binding.btnMarcarEntregado.setOnClickListener {
            val pedido = pedidoActual ?: return@setOnClickListener
            binding.btnMarcarEntregado.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                pedidoRepository.cambiarEstadoPedido(pedido.idPedido, "ENTREGADO", "Validado por QR")
                    .onSuccess {
                        Toast.makeText(requireContext(), "Pedido ${pedido.folio} entregado", Toast.LENGTH_SHORT).show()
                        findNavController().popBackStack()
                    }
                    .onFailure { e ->
                        binding.btnMarcarEntregado.isEnabled = true
                        Toast.makeText(requireContext(), e.message ?: "Error al entregar", Toast.LENGTH_LONG).show()
                    }
            }
        }

        binding.btnEscanearOtro.setOnClickListener { findNavController().popBackStack() }
        binding.btnVolverLista.setOnClickListener { findNavController().popBackStack() }
    }

    private fun consultarPedido(binding: FragmentValidarPedidoBinding, qrRaw: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            pedidoRepository.buscarPedidoPorFolio(qrRaw)
                .onSuccess { pedido ->
                    pedidoActual = pedido
                    binding.cardResultado.setCardBackgroundColor(
                        ContextCompat.getColor(requireContext(), R.color.uv_success)
                    )
                    binding.tvResultado.setText(R.string.validar_valido)
                    binding.tvMensajeValidacion.text = "Listo para entregar"
                    binding.tvFolioValidar.text = "Pedido ${pedido.folio}"
                    binding.tvClienteValidar.text = "${pedido.nombreCliente} · ${pedido.rolCliente}"
                    binding.tvEstadoValidar.text = "Estado: ${pedido.estado}"
                    binding.tvProductosValidar.text = pedido.resumenPlatillos.replace(" | ", "\n")
                    binding.tvTotalValidar.text = String.format(Locale.US, "$%.2f", pedido.total)
                    binding.btnMarcarEntregado.visibility = View.VISIBLE
                }
                .onFailure {
                    mostrarInvalido(binding, "El pedido no existe, ya fue entregado o está cancelado")
                }
        }
    }

    private fun mostrarInvalido(binding: FragmentValidarPedidoBinding, detalle: String) {
        binding.cardResultado.setCardBackgroundColor(
            ContextCompat.getColor(requireContext(), R.color.uv_error)
        )
        binding.tvResultado.setText(R.string.validar_no_valido)
        binding.tvMensajeValidacion.text = detalle
        binding.btnMarcarEntregado.visibility = View.GONE
    }
}