package com.example.comedor_universitario_uv.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.comedor_universitario_uv.R
import com.example.comedor_universitario_uv.data.CartManager
import com.example.comedor_universitario_uv.data.SessionManager
import com.example.comedor_universitario_uv.data.repository.PedidoRepository
import com.example.comedor_universitario_uv.databinding.FragmentCarritoBinding
import com.example.comedor_universitario_uv.ui.adapter.CarritoAdapter
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CarritoFragment : Fragment(R.layout.fragment_carrito) {

    private val pedidoRepository = PedidoRepository()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentCarritoBinding.bind(view)

        val adapter = CarritoAdapter(
            onCantidadCambiada = { idPlatillo, nuevaCant -> CartManager.actualizarCantidad(idPlatillo, nuevaCant) },
            onQuitarClick = { idPlatillo -> CartManager.actualizarCantidad(idPlatillo, 0) }
        )

        binding.rvCarrito.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCarrito.adapter = adapter

        // Mostrar chip de Beca solo si el usuario tiene beca activa con saldo
        val tieneBeca = SessionManager.usuarioActual.value?.tieneBecaActiva == true
        binding.chipBeca.visibility = if (tieneBeca) View.VISIBLE else View.GONE
        if (tieneBeca) binding.chipBeca.isChecked = true

        binding.chipGroupPago.setOnCheckedStateChangeListener { _, _ ->
            actualizarTotales(binding)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                CartManager.items.collect { items ->
                    adapter.submitList(items)
                    binding.tvCarritoVacio.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
                    binding.btnConfirmarPedido.isEnabled = items.isNotEmpty()
                    actualizarTotales(binding)
                }
            }
        }

        binding.btnConfirmarPedido.setOnClickListener {
            val itemsActuales = CartManager.items.value
            if (itemsActuales.isEmpty()) return@setOnClickListener

            val metodoPago = when (binding.chipGroupPago.checkedChipId) {
                R.id.chipTarjeta -> "TARJETA"
                R.id.chipBeca -> "BECA"
                else -> "EFECTIVO"
            }
            val resumenTexto = itemsActuales.joinToString("\n") { "${it.cantidad} x ${it.platillo.nombrePlatillo}" }
            val notasCombinadas = itemsActuales
                .mapNotNull { item -> item.personalizaciones?.let { "${item.platillo.nombrePlatillo}: $it" } }
                .joinToString(" | ")
                .takeIf { it.isNotEmpty() }

            binding.btnConfirmarPedido.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                val resultado = pedidoRepository.crearPedidoDesdeCarrito(
                    items = itemsActuales,
                    metodoPago = metodoPago,
                    notas = notasCombinadas
                )
                binding.btnConfirmarPedido.isEnabled = true

                resultado.onSuccess { pedidoCreado ->
                    val fechaHoy = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
                    findNavController().navigate(
                        R.id.comprobanteFragment,
                        bundleOf(
                            "folio" to pedidoCreado.folio,
                            "estado" to pedidoCreado.estado,
                            "qr_payload" to pedidoCreado.qrPayload,
                            "resumen" to resumenTexto,
                            "fecha" to fechaHoy,
                            "metodo_pago" to pedidoCreado.metodoPago,
                            "total" to pedidoCreado.total
                        )
                    )
                }.onFailure { e ->
                    Toast.makeText(requireContext(), e.message ?: "Error al confirmar pedido", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun actualizarTotales(binding: FragmentCarritoBinding) {
        val subtotal = CartManager.calcularSubtotal()
        val descuento = CartManager.calcularDescuentoBecaEstimado()
        val total = (subtotal - descuento).coerceAtLeast(0.0)
        binding.tvTotal.text = String.format(Locale.US, "$%.2f", total)
    }
}