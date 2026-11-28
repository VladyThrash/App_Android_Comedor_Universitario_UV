package mx.uv.comedor.ui.comensal

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.databinding.ItemCarritoBinding
import java.util.Locale

/**
 * Adaptador para los artículos dentro del carrito de compras del comensal (`item_carrito.xml`).
 *
 * Muestra miniatura, nombre del platillo, notas de personalización opcionales,
 * subtotal de la línea y controles para incrementar, decrementar o eliminar la partida.
 *
 * @property onIncrementar Acción invocada al pulsar `+`.
 * @property onDecrementar Acción invocada al pulsar `−`.
 * @property onEliminar Acción invocada al pulsar el ícono de bote de basura.
 */
class CarritoItemAdapter(
    private val onIncrementar: (CarritoItemUi) -> Unit,
    private val onDecrementar: (CarritoItemUi) -> Unit,
    private val onEliminar: (CarritoItemUi) -> Unit
) : ListAdapter<CarritoItemAdapter.CarritoItemUi, CarritoItemAdapter.CarritoItemViewHolder>(CarritoDiffCallback()) {

    /**
     * Modelo de línea agregada al carrito del usuario.
     */
    data class CarritoItemUi(
        val idPlatillo: Int,
        val nombre: String,
        val precioUnitario: Double,
        val cantidad: Int,
        val cubiertoPorBeca: Boolean = false,
        val notas: String? = null,
        val imagenUrl: String? = null
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CarritoItemViewHolder {
        val binding = ItemCarritoBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CarritoItemViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CarritoItemViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    inner class CarritoItemViewHolder(
        private val binding: ItemCarritoBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun vincular(item: CarritoItemUi) {
            binding.tvItemCarritoNombre.text = item.nombre
            binding.tvItemCarritoCantidad.text = item.cantidad.toString()

            val subtotalLinea = item.precioUnitario * item.cantidad
            binding.tvItemCarritoPrecio.text = String.format(Locale.US, "$%.2f", subtotalLinea)

            val notasLimpias = item.notas?.trim().orEmpty()
            if (notasLimpias.isNotEmpty()) {
                binding.tvItemCarritoPersonalizacion.visibility = View.VISIBLE
                binding.tvItemCarritoPersonalizacion.text = notasLimpias
            } else {
                binding.tvItemCarritoPersonalizacion.visibility = View.GONE
            }

            binding.btnItemCarritoMas.setOnClickListener { onIncrementar(item) }
            binding.btnItemCarritoMenos.setOnClickListener { onDecrementar(item) }
            binding.btnItemCarritoEliminar.setOnClickListener { onEliminar(item) }
        }
    }

    private class CarritoDiffCallback : DiffUtil.ItemCallback<CarritoItemUi>() {
        override fun areItemsTheSame(oldItem: CarritoItemUi, newItem: CarritoItemUi): Boolean =
            oldItem.idPlatillo == newItem.idPlatillo && oldItem.notas == newItem.notas

        override fun areContentsTheSame(oldItem: CarritoItemUi, newItem: CarritoItemUi): Boolean =
            oldItem == newItem
    }
}