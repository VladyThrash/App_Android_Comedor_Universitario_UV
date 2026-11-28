package mx.uv.comedor.ui.comensal

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.R
import mx.uv.comedor.databinding.ItemDetallePedidoPlatilloBinding
import java.util.Locale

/**
 * Adaptador para las partidas individuales dentro del comprobante y detalle de un pedido
 * (`item_detalle_pedido_platillo.xml`).
 */
class PedidoDetallePlatilloAdapter :
    ListAdapter<PedidoDetallePlatilloAdapter.DetallePlatilloUi, PedidoDetallePlatilloAdapter.DetalleViewHolder>(
        DetalleDiffCallback()
    ) {

    /**
     * Modelo visual de cada platillo incluido en la orden.
     */
    data class DetallePlatilloUi(
        val idPlatillo: Int,
        val nombre: String,
        val descripcion: String? = null,
        val cantidad: Int,
        val precioUnitario: Double,
        val cubiertoPorBeca: Boolean = false
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DetalleViewHolder {
        val binding = ItemDetallePedidoPlatilloBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DetalleViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DetalleViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    inner class DetalleViewHolder(
        private val binding: ItemDetallePedidoPlatilloBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun vincular(item: DetallePlatilloUi) {
            val context = binding.root.context
            binding.tvDetalleItemNombre.text = item.nombre
            binding.tvDetalleItemBadgeBeca.visibility =
                if (item.cubiertoPorBeca) View.VISIBLE else View.GONE

            val desc = item.descripcion?.trim().orEmpty()
            if (desc.isNotEmpty()) {
                binding.tvDetalleItemDescripcion.visibility = View.VISIBLE
                binding.tvDetalleItemDescripcion.text = desc
            } else {
                binding.tvDetalleItemDescripcion.visibility = View.GONE
            }

            binding.tvDetalleItemCantidadPrecio.text =
                String.format(Locale.US, "%dx $%.2f", item.cantidad, item.precioUnitario)

            if (item.cubiertoPorBeca) {
                binding.tvDetalleItemSubtotal.text = "Gratis"
                binding.tvDetalleItemSubtotal.setTextColor(
                    ContextCompat.getColor(context, R.color.uv_verde_dark)
                )
            } else {
                val subtotal = item.cantidad * item.precioUnitario
                binding.tvDetalleItemSubtotal.text = String.format(Locale.US, "$%.2f", subtotal)
                binding.tvDetalleItemSubtotal.setTextColor(
                    ContextCompat.getColor(context, R.color.uv_azul)
                )
            }
        }
    }

    private class DetalleDiffCallback : DiffUtil.ItemCallback<DetallePlatilloUi>() {
        override fun areItemsTheSame(oldItem: DetallePlatilloUi, newItem: DetallePlatilloUi): Boolean =
            oldItem.idPlatillo == newItem.idPlatillo && oldItem.cubiertoPorBeca == newItem.cubiertoPorBeca

        override fun areContentsTheSame(oldItem: DetallePlatilloUi, newItem: DetallePlatilloUi): Boolean =
            oldItem == newItem
    }
}