package mx.uv.comedor.ui.admin

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.R
import mx.uv.comedor.databinding.ItemAdminDashPedidoBinding
import java.util.Locale

/**
 * Adaptador compacto para listar los pedidos activos en el panel principal de administración
 * (`item_admin_dash_pedido.xml`).
 *
 * @property onPedidoClick Callback disparado al seleccionar una fila de pedido.
 */
class AdminDashPedidoAdapter(
    private val onPedidoClick: (DashPedidoUi) -> Unit = {}
) : ListAdapter<AdminDashPedidoAdapter.DashPedidoUi, AdminDashPedidoAdapter.DashPedidoViewHolder>(
    DashPedidoDiffCallback()
) {

    /**
     * Modelo resumido de un pedido activo en cocina o mostrador.
     *
     * @property idPedido Identificador único del pedido.
     * @property folio Folio institucional legible (ej. `UV-2026-0104`).
     * @property detalleResumen Línea secundaria con comensal, cantidad de platillos y hora.
     * @property estado Estado operativo actual (`PENDIENTE`, `PREPARANDO`, `LISTO`).
     */
    data class DashPedidoUi(
        val idPedido: Int,
        val folio: String,
        val detalleResumen: String,
        val estado: String
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DashPedidoViewHolder {
        val binding = ItemAdminDashPedidoBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DashPedidoViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DashPedidoViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    inner class DashPedidoViewHolder(
        private val binding: ItemAdminDashPedidoBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun vincular(item: DashPedidoUi) {
            val context = binding.root.context
            val estadoNorm = item.estado.uppercase(Locale.ROOT)

            binding.tvAdminItemPedidoFolio.text = item.folio
            binding.tvAdminItemPedidoDetalle.text = item.detalleResumen
            binding.tvAdminItemPedidoEstado.text = estadoNorm

            // Aplicar esquema cromático según el flujo operativo del pedido
            val (fondoRes, textoRes) = when (estadoNorm) {
                "LISTO" -> Pair(R.color.uv_verde_light, R.color.uv_verde_dark)
                "PREPARANDO", "EN_PREPARACION" -> Pair(R.color.uv_azul_light, R.color.uv_azul_dark)
                else -> Pair(R.color.uv_amarillo_light, R.color.uv_amarillo_texto)
            }

            binding.tvAdminItemPedidoEstado.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(context, fondoRes))
            binding.tvAdminItemPedidoEstado.setTextColor(
                ContextCompat.getColor(context, textoRes)
            )

            binding.root.setOnClickListener {
                onPedidoClick(item)
            }
        }
    }

    private class DashPedidoDiffCallback : DiffUtil.ItemCallback<DashPedidoUi>() {
        override fun areItemsTheSame(oldItem: DashPedidoUi, newItem: DashPedidoUi): Boolean =
            oldItem.idPedido == newItem.idPedido

        override fun areContentsTheSame(oldItem: DashPedidoUi, newItem: DashPedidoUi): Boolean =
            oldItem == newItem
    }
}