package mx.uv.comedor.ui.admin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.databinding.ItemAdminCalificacionBinding

/**
 * Adaptador de lista para las reseñas y calificaciones emitidas por comensales
 * (`item_admin_calificacion.xml`).
 */
class AdminCalificacionAdapter :
    ListAdapter<AdminCalificacionAdapter.CalificacionAdminUi, AdminCalificacionAdapter.CalificacionViewHolder>(
        CalificacionDiffCallback()
    ) {

    /**
     * Modelo de presentación de una calificación de platillo.
     */
    data class CalificacionAdminUi(
        val idCalificacion: Int,
        val nombrePlatillo: String,
        val nombreUsuario: String,
        val fecha: String,
        val puntuacion: Float,
        val comentario: String? = null
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CalificacionViewHolder {
        val binding = ItemAdminCalificacionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CalificacionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CalificacionViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    inner class CalificacionViewHolder(
        private val binding: ItemAdminCalificacionBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun vincular(item: CalificacionAdminUi) {
            binding.tvCalifItemPlatillo.text = item.nombrePlatillo
            binding.tvCalifItemFecha.text = item.fecha
            binding.tvCalifItemUsuario.text = "por ${item.nombreUsuario}"
            binding.rbCalifItemPuntuacion.rating = item.puntuacion

            val comentarioLimpio = item.comentario?.trim().orEmpty()
            if (comentarioLimpio.isNotEmpty()) {
                binding.tvCalifItemComentario.visibility = View.VISIBLE
                binding.tvCalifItemComentario.text = "\"$comentarioLimpio\""
            } else {
                binding.tvCalifItemComentario.visibility = View.GONE
            }
        }
    }

    private class CalificacionDiffCallback : DiffUtil.ItemCallback<CalificacionAdminUi>() {
        override fun areItemsTheSame(
            oldItem: CalificacionAdminUi,
            newItem: CalificacionAdminUi
        ): Boolean = oldItem.idCalificacion == newItem.idCalificacion

        override fun areContentsTheSame(
            oldItem: CalificacionAdminUi,
            newItem: CalificacionAdminUi
        ): Boolean = oldItem == newItem
    }
}