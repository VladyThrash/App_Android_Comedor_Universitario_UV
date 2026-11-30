package com.example.comedor_universitario_uv.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.comedor_universitario_uv.R
import com.example.comedor_universitario_uv.data.model.PedidoActivo
import com.example.comedor_universitario_uv.databinding.ItemPedidoEmpleadoBinding
import java.util.Locale

class PedidoEmpleadoAdapter(
    private val onAvanzarEstado: (PedidoActivo, String) -> Unit,
    private val onCancelarPedido: (PedidoActivo) -> Unit
) : RecyclerView.Adapter<PedidoEmpleadoAdapter.ViewHolder>() {

    private var lista: List<PedidoActivo> = emptyList()

    fun submitList(nuevaLista: List<PedidoActivo>) {
        lista = nuevaLista
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPedidoEmpleadoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(lista[position])
    }

    override fun getItemCount(): Int = lista.size

    inner class ViewHolder(private val binding: ItemPedidoEmpleadoBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: PedidoActivo) {
            val ctx = binding.root.context
            binding.tvFolioEmpleado.text = "Pedido ${item.folio}"
            binding.tvHoraEmpleado.text = item.horaRecogida?.take(5)
                ?: item.fechaCreacion.substringAfter("T").take(5)
            binding.tvClienteEmpleado.text = "${item.nombreCliente} · ${item.rolCliente}"
            binding.tvProductosEmpleado.text = item.resumenPlatillos.replace(" | ", "\n")
            binding.tvTotalEmpleado.text = String.format(Locale.US, "$%.2f", item.total)
            binding.tvEstadoEmpleado.text = item.estado

            if (!item.notas.isNullOrBlank()) {
                binding.tvNotasEmpleado.text = "Nota: ${item.notas}"
                binding.tvNotasEmpleado.visibility = View.VISIBLE
            } else {
                binding.tvNotasEmpleado.visibility = View.GONE
            }

            val (siguienteEstado, textoBoton, colorEstado) = when (item.estado) {
                "PENDIENTE" -> Triple("PREPARANDO", "Marcar preparando", R.color.uv_text_secondary)
                "PREPARANDO" -> Triple("LISTO", "Marcar listo", R.color.uv_primary)
                else -> Triple("ENTREGADO", "Marcar entregado", R.color.uv_success)
            }

            binding.tvEstadoEmpleado.setTextColor(ContextCompat.getColor(ctx, colorEstado))
            binding.btnAvanzarEstado.text = textoBoton
            binding.btnAvanzarEstado.setOnClickListener { onAvanzarEstado(item, siguienteEstado) }
            binding.btnCancelarEmpleado.setOnClickListener { onCancelarPedido(item) }
        }
    }
}