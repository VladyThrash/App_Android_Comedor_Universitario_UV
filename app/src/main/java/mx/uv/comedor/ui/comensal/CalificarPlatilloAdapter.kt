package mx.uv.comedor.ui.comensal

import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.databinding.ItemCalificarPlatilloBinding

/**
 * Adaptador para evaluar cada platillo incluido en un pedido entregado (`item_calificar_platillo.xml`).
 *
 * Mantiene sincronizada en memoria la puntuación de estrellas (1 a 5) y el comentario opcional
 * de hasta 500 caracteres capturados por el comensal.
 */
class CalificarPlatilloAdapter :
    ListAdapter<CalificarPlatilloAdapter.PlatilloCalificableUi, CalificarPlatilloAdapter.CalificarViewHolder>(
        CalificarDiffCallback()
    ) {

    /**
     * Modelo editable de evaluación por platillo.
     */
    data class PlatilloCalificableUi(
        val idPlatillo: Int,
        val nombre: String,
        val descripcion: String,
        var puntuacion: Int = 5,
        var comentario: String = ""
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CalificarViewHolder {
        val binding = ItemCalificarPlatilloBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CalificarViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CalificarViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    /**
     * Devuelve la lista actual de evaluaciones capturadas para su envío al backend.
     *
     * @return Lista de [PlatilloCalificableUi] con puntuación y comentario actualizados.
     */
    fun obtenerEvaluaciones(): List<PlatilloCalificableUi> = currentList.toList()

    inner class CalificarViewHolder(
        private val binding: ItemCalificarPlatilloBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private var comentarioWatcher: TextWatcher? = null

        fun vincular(item: PlatilloCalificableUi) {
            binding.tvItemCalifNombre.text = item.nombre
            binding.tvItemCalifDescripcion.text = item.descripcion

            // Evita disparar listeners residuales al reciclar tarjetas
            binding.ratingBarPlatillo.setOnRatingBarChangeListener(null)
            binding.ratingBarPlatillo.rating = item.puntuacion.coerceIn(1, 5).toFloat()
            binding.ratingBarPlatillo.setOnRatingBarChangeListener { _, rating, fromUser ->
                if (fromUser) {
                    val estrellas = rating.toInt().coerceIn(1, 5)
                    item.puntuacion = estrellas
                    if (rating < 1f) {
                        binding.ratingBarPlatillo.rating = 1f
                    }
                }
            }

            comentarioWatcher?.let { binding.etItemCalifComentario.removeTextChangedListener(it) }
            binding.etItemCalifComentario.setText(item.comentario)

            val watcher = object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    item.comentario = s?.toString()?.trim().orEmpty()
                }
            }
            binding.etItemCalifComentario.addTextChangedListener(watcher)
            comentarioWatcher = watcher
        }
    }

    private class CalificarDiffCallback : DiffUtil.ItemCallback<PlatilloCalificableUi>() {
        override fun areItemsTheSame(
            oldItem: PlatilloCalificableUi,
            newItem: PlatilloCalificableUi
        ): Boolean = oldItem.idPlatillo == newItem.idPlatillo

        override fun areContentsTheSame(
            oldItem: PlatilloCalificableUi,
            newItem: PlatilloCalificableUi
        ): Boolean = oldItem == newItem
    }
}