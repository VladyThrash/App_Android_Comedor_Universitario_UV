package com.example.comedor_universitario_uv.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.comedor_universitario_uv.R
import com.example.comedor_universitario_uv.data.CartManager
import com.example.comedor_universitario_uv.data.model.PedidoHistorial
import com.example.comedor_universitario_uv.data.model.PlatilloItem
import com.example.comedor_universitario_uv.data.repository.PedidoRepository
import com.example.comedor_universitario_uv.databinding.FragmentPedidosBinding
import com.example.comedor_universitario_uv.ui.adapter.PedidoAdapter
import kotlinx.coroutines.launch

class PedidosFragment : Fragment(R.layout.fragment_pedidos) {

    private val pedidoRepository = PedidoRepository()
    private var todosPedidos: List<PedidoHistorial> = emptyList()
    private lateinit var adapter: PedidoAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentPedidosBinding.bind(view)

        adapter = PedidoAdapter(
            onVerComprobante = { pedido ->
                findNavController().navigate(
                    R.id.comprobanteFragment,
                    bundleOf(
                        "folio" to pedido.folio,
                        "estado" to pedido.estado,
                        "qr_payload" to pedido.qrPayload,
                        "resumen" to pedido.resumenMultilinea,
                        "fecha" to pedido.fechaCreacion.replace("T", " ").take(16),
                        "metodo_pago" to if (pedido.descuentoBeca > 0) "BECA / MIXTO" else "DIRECTO",
                        "total" to pedido.total
                    )
                )
            },
            onRepetirPedido = { pedido ->
                pedido.detalles.forEach { det ->
                    val platRef = det.platillo
                    if (platRef != null) {
                        CartManager.agregar(
                            PlatilloItem(
                                idPlatillo = det.idPlatillo,
                                nombrePlatillo = platRef.nombre,
                                precio = platRef.precio.takeIf { it > 0 } ?: det.precioUnitario,
                                tipo = platRef.tipo
                            ),
                            det.cantidad,
                            det.personalizaciones
                        )
                    }
                }
                Toast.makeText(requireContext(), "Platillos agregados al carrito", Toast.LENGTH_SHORT).show()
                findNavController().navigate(R.id.carritoFragment)
            }
        )

        binding.rvPedidos.layoutManager = LinearLayoutManager(requireContext())
        binding.rvPedidos.adapter = adapter

        binding.chipGroupPedidos.setOnCheckedStateChangeListener { _, checkedIds ->
            aplicarFiltro(binding, checkedIds.firstOrNull() ?: R.id.chipActivos)
        }

        cargarPedidos(binding)
    }

    private fun cargarPedidos(binding: FragmentPedidosBinding) {
        binding.pbPedidos.visibility = View.VISIBLE
        viewLifecycleOwner.lifecycleScope.launch {
            val resultado = pedidoRepository.obtenerMisPedidos()
            binding.pbPedidos.visibility = View.GONE
            resultado.onSuccess { lista ->
                todosPedidos = lista
                aplicarFiltro(binding, binding.chipGroupPedidos.checkedChipId)
            }.onFailure {
                binding.tvPedidosVacio.visibility = View.VISIBLE
            }
        }
    }

    private fun aplicarFiltro(binding: FragmentPedidosBinding, chipId: Int) {
        val activos = setOf("PENDIENTE", "PREPARANDO", "LISTO")
        val filtrados = if (chipId == R.id.chipHistorial) {
            todosPedidos.filter { it.estado !in activos }
        } else {
            todosPedidos.filter { it.estado in activos }
        }
        adapter.submitList(filtrados)
        binding.tvPedidosVacio.visibility = if (filtrados.isEmpty()) View.VISIBLE else View.GONE
    }
}