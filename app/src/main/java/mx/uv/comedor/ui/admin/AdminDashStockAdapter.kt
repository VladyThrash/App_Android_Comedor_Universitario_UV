package mx.uv.comedor.ui.admin

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.databinding.ItemAdminDashStockBinding
import java.util.Locale

/**
 * Adaptador compacto para mostrar alertas de ingredientes por debajo de su mínimo
 * en el panel de administración (`item_admin_dash_stock.xml`).
 *
 * @property onStockClick Callback disparado al pulsar un insumo en alerta.
 */
class AdminDashStockAdapter(
    private val onStockClick: (DashStockUi) -> Unit = {}
) : ListAdapter<AdminDashStockAdapter.DashStockUi, AdminDashStockAdapter.DashStockViewHolder>(
    DashStockDiffCallback()
) {

    /**
     * Modelo de alerta de existencia crítica o baja en almacén.
     */
    data class DashStockUi(
        val idIngrediente: Int,
        val nombre: String,
        val stockActual: Double,
        val stockMinimo: Double,
        val unidadMedida: String
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DashStockViewHolder {
        val binding = ItemAdminDashStockBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DashStockViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DashStockViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    inner class DashStockViewHolder(
        private val binding: ItemAdminDashStockBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun vincular(item: DashStockUi) {
            binding.tvAdminItemStockNombre.text = item.nombre
            binding.tvAdminItemStockMinimo.text = String.format(
                Locale.US,
                "Mínimo requerido: %.2f %s",
                item.stockMinimo,
                item.unidadMedida
            )
            binding.tvAdminItemStockActual.text = String.format(
                Locale.US,
                "%.2f %s",
                item.stockActual,
                item.unidadMedida
            )

            binding.root.setOnClickListener {
                onStockClick(item)
            }
        }
    }

    private class DashStockDiffCallback : DiffUtil.ItemCallback<DashStockUi>() {
        override fun areItemsTheSame(oldItem: DashStockUi, newItem: DashStockUi): Boolean =
            oldItem.idIngrediente == newItem.idIngrediente

        override fun areContentsTheSame(oldItem: DashStockUi, newItem: DashStockUi): Boolean =
            oldItem == newItem
    }
}