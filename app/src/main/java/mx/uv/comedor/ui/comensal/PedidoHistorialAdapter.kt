package mx.uv.comedor.ui.comensal

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.R
import mx.uv.comedor.databinding.ItemPedidoHistorialBinding
import java.util.Locale

/**
 * Adaptador para las tarjetas del historial de pedidos del comensal (`item_pedido_historial.xml`).
 *
 * Muestra folio, estado cromático, etiqueta de pedido anticipado con horario de recogida,
 * desglose resumido de platillos, total pagado, ahorro aplicado por beca y barra de acciones
 * (`Ver detalle`, `Descargar PDF`, `Calificar` / `Calificado` y `Cancelar`).
 */
class PedidoHistorialAdapter(
    private val onVerDetalle: (PedidoHistorialUi) -> Unit,
    private val onDescargarPdf: (PedidoHistorialUi) -> Unit,
    private val onCancelarPedido: (PedidoHistorialUi) -> Unit,
    private val onCalificarPedido: (PedidoHistorialUi) -> Unit
) : ListAdapter<PedidoHistorialAdapter.PedidoHistorialUi, PedidoHistorialAdapter.PedidoViewHolder>(PedidoDiffCallback()) {

    /**
     * Modelo de presentación de un pedido registrado en el historial del usuario.
     */
    data class PedidoHistorialUi(
        val idPedido: Int,
        val folio: String,
        val estado: String,
        val fechaTexto: String,
        val tipoPedido: String,
        val resumenPlatillos: String,
        val total: Double,
        val descuentoBeca: Double = 0.0,
        val fechaHoraRecogida: String? = null,
        val yaCalificado: Boolean = false
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PedidoViewHolder {
        val binding = ItemPedidoHistorialBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PedidoViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PedidoViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    inner class PedidoViewHolder(
        private val binding: ItemPedidoHistorialBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun vincular(pedido: PedidoHistorialUi) {
            val context = binding.root.context
            val estadoNorm = pedido.estado.uppercase()

            binding.tvItemPedidoFolio.text = pedido.folio
            binding.tvItemPedidoEstado.text = estadoNorm
            binding.tvItemPedidoFecha.text = pedido.fechaTexto
            binding.tvItemPedidoResumenPlatillos.text = pedido.resumenPlatillos
            binding.tvItemPedidoTotal.text = String.format(Locale.US, "$%.2f", pedido.total)

            // Colores del badge de estado
            val (fondoEstado, textoEstado) = when (estadoNorm) {
                "ENTREGADO" -> R.color.uv_verde_light to R.color.uv_verde_dark
                "LISTO", "EN_PREPARACION" -> R.color.uv_azul_light to R.color.uv_azul_dark
                "CANCELADO" -> R.color.uv_rojo_light to R.color.uv_rojo_dark
                else -> R.color.uv_amarillo_light to R.color.uv_amarillo_texto
            }
            binding.tvItemPedidoEstado.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(context, fondoEstado))
            binding.tvItemPedidoEstado.setTextColor(ContextCompat.getColor(context, textoEstado))

            // Etiqueta y horario de pedido anticipado
            val esAnticipado = pedido.tipoPedido.equals("ANTICIPADO", ignoreCase = true)
            binding.tvItemPedidoBadgeAnticipado.visibility = if (esAnticipado) View.VISIBLE else View.GONE
            if (esAnticipado && !pedido.fechaHoraRecogida.isNullOrBlank()) {
                binding.tvItemPedidoRecogida.visibility = View.VISIBLE
                binding.tvItemPedidoRecogida.text = "Recoger: ${pedido.fechaHoraRecogida}"
            } else {
                binding.tvItemPedidoRecogida.visibility = View.GONE
            }

            // Ahorro por beca alimentaria
            if (pedido.descuentoBeca > 0.0) {
                binding.tvItemPedidoDescuentoBeca.visibility = View.VISIBLE
                binding.tvItemPedidoDescuentoBeca.text =
                    String.format(Locale.US, "Beca: -$%.2f", pedido.descuentoBeca)
            } else {
                binding.tvItemPedidoDescuentoBeca.visibility = View.GONE
            }

            // Acciones condicionales según estado del pedido
            binding.btnItemPedidoCancelar.visibility =
                if (estadoNorm == "PENDIENTE") View.VISIBLE else View.GONE

            val esEntregado = estadoNorm == "ENTREGADO"
            binding.btnItemPedidoCalificar.visibility =
                if (esEntregado && !pedido.yaCalificado) View.VISIBLE else View.GONE
            binding.tvItemPedidoYaCalificado.visibility =
                if (esEntregado && pedido.yaCalificado) View.VISIBLE else View.GONE

            binding.btnItemPedidoDetalle.setOnClickListener { onVerDetalle(pedido) }
            binding.btnItemPedidoPdf.setOnClickListener { onDescargarPdf(pedido) }
            binding.btnItemPedidoCancelar.setOnClickListener { onCancelarPedido(pedido) }
            binding.btnItemPedidoCalificar.setOnClickListener { onCalificarPedido(pedido) }
        }
    }

    private class PedidoDiffCallback : DiffUtil.ItemCallback<PedidoHistorialUi>() {
        override fun areItemsTheSame(oldItem: PedidoHistorialUi, newItem: PedidoHistorialUi): Boolean =
            oldItem.idPedido == newItem.idPedido

        override fun areContentsTheSame(oldItem: PedidoHistorialUi, newItem: PedidoHistorialUi): Boolean =
            oldItem == newItem
    }
}