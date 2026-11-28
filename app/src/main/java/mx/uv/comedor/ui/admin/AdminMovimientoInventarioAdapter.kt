package mx.uv.comedor.ui.admin

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.R
import mx.uv.comedor.databinding.ItemAdminMovimientoInvBinding
import java.util.Locale

/**
 * Adaptador de tarjetas de auditoría para `fragment_admin_inventario_movimientos.xml`
 * (`item_admin_movimiento_inv.xml`), incluyendo el saldo resultante tras cada operación.
 */
class AdminMovimientoInvAdapter :
    ListAdapter<AdminMovimientoInvAdapter.MovimientoInvDetalleUi, AdminMovimientoInvAdapter.MovimientoInvViewHolder>(
        MovimientoInvDiffCallback()
    ) {

    /**
     * Modelo de auditoría de un movimiento de almacén con saldo resultante.
     */
    data class MovimientoInvDetalleUi(
        val idMovimiento: Int,
        val tipo: String,
        val fechaHora: String,
        val cantidadDelta: Double,
        val unidadMedida: String,
        val idIngrediente: Int,
        val nombreIngrediente: String,
        val stockResultante: Double,
        val motivo: String
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MovimientoInvViewHolder {
        val binding = ItemAdminMovimientoInvBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return MovimientoInvViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MovimientoInvViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    inner class MovimientoInvViewHolder(
        private val binding: ItemAdminMovimientoInvBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun vincular(item: MovimientoInvDetalleUi) {
            val context = binding.root.context
            val tipoNorm = item.tipo.uppercase(Locale.ROOT)

            binding.tvMovItemTipoPill.text = tipoNorm
            binding.tvMovItemFecha.text = item.fechaHora
            binding.tvMovItemIngrediente.text =
                "Ingrediente #${item.idIngrediente} — ${item.nombreIngrediente}"
            binding.tvMovItemStockResultante.text = String.format(
                Locale.US,
                "Stock resultante: %.2f %s",
                item.stockResultante,
                item.unidadMedida
            )
            binding.tvMovItemMotivo.text = item.motivo

            val (prefijo, fondoRes, textoRes) = when (tipoNorm) {
                "ENTRADA" -> Triple("+", R.color.uv_verde_light, R.color.uv_verde_dark)
                "MERMA", "SALIDA" -> Triple("-", R.color.uv_rojo_light, R.color.uv_rojo_dark)
                else -> Triple("-", R.color.uv_azul_light, R.color.uv_azul_dark)
            }

            binding.tvMovItemCantidad.text = String.format(
                Locale.US,
                "%s%.2f %s",
                prefijo,
                item.cantidadDelta,
                item.unidadMedida
            )
            binding.tvMovItemCantidad.setTextColor(ContextCompat.getColor(context, textoRes))

            binding.tvMovItemTipoPill.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(context, fondoRes))
            binding.tvMovItemTipoPill.setTextColor(ContextCompat.getColor(context, textoRes))
        }
    }

    private class MovimientoInvDiffCallback : DiffUtil.ItemCallback<MovimientoInvDetalleUi>() {
        override fun areItemsTheSame(
            oldItem: MovimientoInvDetalleUi,
            newItem: MovimientoInvDetalleUi
        ): Boolean = oldItem.idMovimiento == newItem.idMovimiento

        override fun areContentsTheSame(
            oldItem: MovimientoInvDetalleUi,
            newItem: MovimientoInvDetalleUi
        ): Boolean = oldItem == newItem
    }
}