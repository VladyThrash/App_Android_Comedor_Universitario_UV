package mx.uv.comedor.ui.empleado

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.R
import mx.uv.comedor.databinding.ItemPosPlatilloBinding
import java.util.Locale

/**
 * Adaptador de cuadrícula (2 columnas) para el catálogo rápido del Punto de Venta
 * (`item_pos_platillo.xml`).
 *
 * Muestra nombre, categoría o turno, alertas de cupo limitado o agotado y precio de mostrador,
 * permitiendo agregar el producto a la venta actual con un solo toque.
 *
 * @property onPlatilloClick Acción invocada al seleccionar un platillo disponible.
 */
class PosPlatilloAdapter(
    private val onPlatilloClick: (PosPlatilloUi) -> Unit
) : ListAdapter<PosPlatilloAdapter.PosPlatilloUi, PosPlatilloAdapter.PosPlatilloViewHolder>(
    PosPlatilloDiffCallback()
) {

    /**
     * Modelo visual de un platillo operable desde mostrador en el POS.
     */
    data class PosPlatilloUi(
        val idPlatillo: Int,
        val nombre: String,
        val categoria: String,
        val precio: Double,
        val esMenuDelDia: Boolean,
        val disponible: Boolean = true,
        val cupoRestante: Int? = null
    )

    companion object {
        private const val UMBRAL_CUPO_BAJO = 5
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PosPlatilloViewHolder {
        val binding = ItemPosPlatilloBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PosPlatilloViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PosPlatilloViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    inner class PosPlatilloViewHolder(
        private val binding: ItemPosPlatilloBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun vincular(platillo: PosPlatilloUi) {
            val context = binding.root.context
            val cupo = platillo.cupoRestante
            val estaAgotado = !platillo.disponible || (cupo != null && cupo <= 0)

            binding.tvPosItemNombre.text = platillo.nombre
            binding.tvPosItemCategoria.text =
                if (platillo.esMenuDelDia) "Menú del Día" else platillo.categoria
            binding.tvPosItemPrecio.text = String.format(Locale.US, "$%.2f", platillo.precio)

            when {
                estaAgotado -> {
                    binding.tvPosItemEstadoStock.visibility = View.VISIBLE
                    binding.tvPosItemEstadoStock.text = "Agotado"
                    binding.tvPosItemEstadoStock.setTextColor(
                        ContextCompat.getColor(context, R.color.uv_rojo)
                    )
                    binding.cardPosPlatilloItem.alpha = 0.5f
                    binding.cardPosPlatilloItem.isEnabled = false
                }
                cupo != null && cupo in 1..UMBRAL_CUPO_BAJO -> {
                    binding.tvPosItemEstadoStock.visibility = View.VISIBLE
                    binding.tvPosItemEstadoStock.text =
                        if (cupo == 1) "Queda 1" else "Quedan $cupo"
                    binding.tvPosItemEstadoStock.setTextColor(
                        ContextCompat.getColor(context, R.color.uv_rojo)
                    )
                    binding.cardPosPlatilloItem.alpha = 1.0f
                    binding.cardPosPlatilloItem.isEnabled = true
                }
                else -> {
                    binding.tvPosItemEstadoStock.visibility = View.GONE
                    binding.cardPosPlatilloItem.alpha = 1.0f
                    binding.cardPosPlatilloItem.isEnabled = true
                }
            }

            binding.cardPosPlatilloItem.setOnClickListener {
                if (!estaAgotado) {
                    onPlatilloClick(platillo)
                }
            }
        }
    }

    private class PosPlatilloDiffCallback : DiffUtil.ItemCallback<PosPlatilloUi>() {
        override fun areItemsTheSame(
            oldItem: PosPlatilloUi,
            newItem: PosPlatilloUi
        ): Boolean = oldItem.idPlatillo == newItem.idPlatillo

        override fun areContentsTheSame(
            oldItem: PosPlatilloUi,
            newItem: PosPlatilloUi
        ): Boolean = oldItem == newItem
    }
}