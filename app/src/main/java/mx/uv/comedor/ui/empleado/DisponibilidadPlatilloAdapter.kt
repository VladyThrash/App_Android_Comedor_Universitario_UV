package mx.uv.comedor.ui.empleado

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.R
import mx.uv.comedor.databinding.ItemDisponibilidadPlatilloBinding
import java.util.Locale

/**
 * Adaptador para gestionar en tiempo real la disponibilidad de platillos a la carta
 * (`item_disponibilidad_platillo.xml`).
 *
 * Permite alternar cada platillo entre `Disponible` y `Agotado` con retroalimentación
 * cromática inmediata para cocina y punto de venta.
 *
 * @property onToggleDisponibilidad Acción invocada al pulsar el botón de estado del platillo.
 */
class DisponibilidadPlatilloAdapter(
    private val onToggleDisponibilidad: (PlatilloDisponibilidadUi) -> Unit
) : ListAdapter<DisponibilidadPlatilloAdapter.PlatilloDisponibilidadUi, DisponibilidadPlatilloAdapter.DisponibilidadViewHolder>(
    DisponibilidadDiffCallback()
) {

    /**
     * Modelo visual de disponibilidad operativa de un platillo a la carta.
     */
    data class PlatilloDisponibilidadUi(
        val idPlatillo: Int,
        val nombre: String,
        val categoria: String,
        val precio: Double,
        val disponible: Boolean
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DisponibilidadViewHolder {
        val binding = ItemDisponibilidadPlatilloBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DisponibilidadViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DisponibilidadViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    inner class DisponibilidadViewHolder(
        private val binding: ItemDisponibilidadPlatilloBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun vincular(item: PlatilloDisponibilidadUi) {
            val context = binding.root.context

            binding.tvDispPlatilloNombre.text = item.nombre
            binding.tvDispPlatilloCategoria.text = item.categoria
            binding.tvDispPlatilloPrecio.text = String.format(Locale.US, "$%.2f", item.precio)

            if (item.disponible) {
                binding.cardDispPlatillo.alpha = 1.0f
                binding.btnToggleDisponibilidad.text = "Disponible"
                binding.btnToggleDisponibilidad.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.uv_verde_light))
                binding.btnToggleDisponibilidad.setTextColor(
                    ContextCompat.getColor(context, R.color.uv_verde_dark)
                )
            } else {
                binding.cardDispPlatillo.alpha = 0.72f
                binding.btnToggleDisponibilidad.text = "Agotado"
                binding.btnToggleDisponibilidad.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.uv_rojo_light))
                binding.btnToggleDisponibilidad.setTextColor(
                    ContextCompat.getColor(context, R.color.uv_rojo_dark)
                )
            }

            binding.btnToggleDisponibilidad.setOnClickListener {
                onToggleDisponibilidad(item)
            }
        }
    }

    private class DisponibilidadDiffCallback : DiffUtil.ItemCallback<PlatilloDisponibilidadUi>() {
        override fun areItemsTheSame(
            oldItem: PlatilloDisponibilidadUi,
            newItem: PlatilloDisponibilidadUi
        ): Boolean = oldItem.idPlatillo == newItem.idPlatillo

        override fun areContentsTheSame(
            oldItem: PlatilloDisponibilidadUi,
            newItem: PlatilloDisponibilidadUi
        ): Boolean = oldItem == newItem
    }
}