package com.example.comedor_universitario_uv.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.comedor_universitario_uv.data.SessionManager
import com.example.comedor_universitario_uv.data.model.PlatilloItem
import com.example.comedor_universitario_uv.databinding.ItemPlatilloBinding
import java.util.Locale

class PlatilloAdapter(
    private val onPlatilloClick: (PlatilloItem) -> Unit,
    private val onAgregarClick: (PlatilloItem) -> Unit
) : RecyclerView.Adapter<PlatilloAdapter.ViewHolder>() {

    private var lista: List<PlatilloItem> = emptyList()

    fun submitList(nuevaLista: List<PlatilloItem>) {
        lista = nuevaLista
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPlatilloBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(lista[position])
    }

    override fun getItemCount(): Int = lista.size

    inner class ViewHolder(private val binding: ItemPlatilloBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: PlatilloItem) {
            binding.tvNombre.text = item.nombrePlatillo
            binding.tvDescripcion.text = item.descripcion ?: "Platillo disponible en comedor"

            val urlImagen = item.imagen?.trim()?.takeIf { it.isNotEmpty() }
            binding.ivPlatillo.load(urlImagen) {
                crossfade(true)
            }

            val tieneBeca = SessionManager.usuarioActual.value?.tieneBecaActiva == true
            val precioMostrar = if (tieneBeca && item.tipo == "MENU" && item.precioSubsidiado != null) {
                item.precioSubsidiado
            } else {
                item.precio
            }
            binding.tvPrecio.text = String.format(Locale.US, "$%.2f", precioMostrar)

            val agotado = (item.disponiblesPlatillo ?: 1) <= 0
            binding.btnAgregar.isEnabled = !agotado
            binding.btnAgregar.text = if (agotado) "Agotado" else "Agregar"

            binding.root.setOnClickListener { onPlatilloClick(item) }
            binding.btnAgregar.setOnClickListener { onAgregarClick(item) }
        }
    }
}