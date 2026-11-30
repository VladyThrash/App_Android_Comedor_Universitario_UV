package com.example.comedor_universitario_uv.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.comedor_universitario_uv.data.model.ItemCarrito
import com.example.comedor_universitario_uv.databinding.ItemCarritoBinding
import java.util.Locale

class CarritoAdapter(
    private val onCantidadCambiada: (Long, Int) -> Unit,
    private val onQuitarClick: (Long) -> Unit
) : RecyclerView.Adapter<CarritoAdapter.ViewHolder>() {

    private var lista: List<ItemCarrito> = emptyList()

    fun submitList(nuevaLista: List<ItemCarrito>) {
        lista = nuevaLista
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCarritoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(lista[position])
    }

    override fun getItemCount(): Int = lista.size

    inner class ViewHolder(private val binding: ItemCarritoBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: ItemCarrito) {
            binding.tvNombreCarrito.text = item.platillo.nombrePlatillo
            binding.tvCantidadCarrito.text = item.cantidad.toString()
            binding.tvSubtotalCarrito.text = String.format(Locale.US, "$%.2f", item.subtotal)

            if (!item.personalizaciones.isNullOrBlank()) {
                binding.tvNotaCarrito.text = "Nota: ${item.personalizaciones}"
                binding.tvNotaCarrito.visibility = View.VISIBLE
            } else {
                binding.tvNotaCarrito.visibility = View.GONE
            }

            val idPlat = item.platillo.idPlatillo
            binding.btnMenosCarrito.setOnClickListener { onCantidadCambiada(idPlat, item.cantidad - 1) }
            binding.btnMasCarrito.setOnClickListener { onCantidadCambiada(idPlat, item.cantidad + 1) }
            binding.btnQuitarCarrito.setOnClickListener { onQuitarClick(idPlat) }
        }
    }
}