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
import com.example.comedor_universitario_uv.data.SupabaseClientProvider
import com.example.comedor_universitario_uv.data.model.PedidoActivo
import com.example.comedor_universitario_uv.data.repository.PedidoRepository
import com.example.comedor_universitario_uv.databinding.FragmentEmpleadoPedidosBinding
import com.example.comedor_universitario_uv.ui.adapter.PedidoEmpleadoAdapter
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class EmpleadoPedidosFragment : Fragment(R.layout.fragment_empleado_pedidos) {

    private val pedidoRepository = PedidoRepository()
    private var pedidosActivos: List<PedidoActivo> = emptyList()
    private lateinit var adapter: PedidoEmpleadoAdapter
    private var bindingRef: FragmentEmpleadoPedidosBinding? = null

    private val escanerLauncher = registerForActivityResult(ScanContract()) { result ->
        val contenido = result.contents ?: return@registerForActivityResult
        findNavController().navigate(R.id.validarPedidoFragment, bundleOf("qr_raw" to contenido))
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentEmpleadoPedidosBinding.bind(view)
        bindingRef = binding

        adapter = PedidoEmpleadoAdapter(
            onAvanzarEstado = { pedido, nuevoEstado -> cambiarEstado(pedido.idPedido, nuevoEstado) },
            onCancelarPedido = { pedido -> cambiarEstado(pedido.idPedido, "CANCELADO") }
        )

        binding.rvPedidosEmpleado.layoutManager = LinearLayoutManager(requireContext())
        binding.rvPedidosEmpleado.adapter = adapter

        binding.chipGroupEstados.setOnCheckedStateChangeListener { _, checkedIds ->
            aplicarFiltro(checkedIds.firstOrNull() ?: R.id.chipPendientes)
        }

        binding.btnEscanearQr.setOnClickListener {
            val opciones = ScanOptions().apply {
                setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                setPrompt("Escanea el código QR del comprobante")
                setBeepEnabled(true)
            }
            escanerLauncher.launch(opciones)
        }

        cargarPedidosActivos()
        suscribirRealtime()
    }

    override fun onDestroyView() {
        bindingRef = null
        super.onDestroyView()
    }

    private fun cargarPedidosActivos() {
        val binding = bindingRef ?: return
        binding.pbEmpleado.visibility = View.VISIBLE

        viewLifecycleOwner.lifecycleScope.launch {
            val res = pedidoRepository.obtenerPedidosActivosCocina()
            bindingRef?.pbEmpleado?.visibility = View.GONE
            res.onSuccess { lista ->
                pedidosActivos = lista
                bindingRef?.tvResumenCola?.text = "${lista.size} pedidos en cola"
                aplicarFiltro(bindingRef?.chipGroupEstados?.checkedChipId ?: R.id.chipPendientes)
            }
        }
    }

    private fun cambiarEstado(idPedido: Long, nuevoEstado: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            pedidoRepository.cambiarEstadoPedido(idPedido, nuevoEstado)
                .onSuccess { cargarPedidosActivos() }
                .onFailure { e ->
                    Toast.makeText(requireContext(), e.message ?: "Error al actualizar", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun aplicarFiltro(chipId: Int) {
        val binding = bindingRef ?: return
        val estadoFiltro = when (chipId) {
            R.id.chipPreparando -> "PREPARANDO"
            R.id.chipListos -> "LISTO"
            else -> "PENDIENTE"
        }
        val filtrados = pedidosActivos.filter { it.estado == estadoFiltro }
        adapter.submitList(filtrados)
        binding.tvEmpleadoVacio.visibility = if (filtrados.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun suscribirRealtime() {
        val canal = SupabaseClientProvider.client.channel("cola-cocina-uv")
        val cambios = canal.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "pedido"
        }
        cambios.onEach { cargarPedidosActivos() }.launchIn(viewLifecycleOwner.lifecycleScope)

        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { canal.subscribe() }
        }
    }
}