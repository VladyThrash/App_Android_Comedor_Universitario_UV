package com.example.comedor_universitario_uv.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.comedor_universitario_uv.R
import com.example.comedor_universitario_uv.data.model.PedidoHistorial
import com.example.comedor_universitario_uv.databinding.ItemPedidoBinding
import java.util.Locale

class PedidoAdapter(
    private val onVerComprobante: (PedidoHistorial) -> Unit,
    private val onRepetirPedido: (PedidoHistorial) -> Unit
) : RecyclerView.Adapter<PedidoAdapter.ViewHolder>() {

    private var lista: List<PedidoHistorial> = emptyList()

    fun submitList(nuevaLista: List<PedidoHistorial>) {
        lista = nuevaLista
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPedidoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(lista[position])
    }

    override fun getItemCount(): Int = lista.size

    inner class ViewHolder(private val binding: ItemPedidoBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: PedidoHistorial) {
            val ctx = binding.root.context
            binding.tvFolioPedido.text = "Pedido ${item.folio}"
            binding.tvFechaPedido.text = item.fechaCreacion.replace("T", " ").take(16)
            binding.tvResumenPedido.text = item.resumenPlatillos
            binding.tvTotalPedido.text = String.format(Locale.US, "$%.2f", item.total)

            binding.tvEstadoPedido.text = item.estado
            val colorEstado = when (item.estado) {
                "LISTO", "ENTREGADO" -> R.color.uv_success
                "CANCELADO" -> R.color.uv_error
                else -> R.color.uv_primary
            }
            binding.tvEstadoPedido.setTextColor(ContextCompat.getColor(ctx, colorEstado))

            binding.btnVerComprobante.setOnClickListener { onVerComprobante(item) }
            binding.btnRepetirPedido.setOnClickListener { onRepetirPedido(item) }
        }
    }
}