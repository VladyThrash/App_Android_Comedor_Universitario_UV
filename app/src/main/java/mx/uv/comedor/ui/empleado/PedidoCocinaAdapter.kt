package mx.uv.comedor.ui.empleado

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.R
import mx.uv.comedor.databinding.ItemPedidoCocinaBinding

/**
 * Adaptador para las tarjetas de comandas activas en el tablero de cocina (`item_pedido_cocina.xml`).
 *
 * Muestra identificador de color lateral, folio, tipo y hora de recepción, badge de estado,
 * franja de entrega programada en pedidos anticipados, desglose de platillos con anotaciones,
 * instrucciones especiales y controles de avance de estado o cancelación.
 */
class PedidoCocinaAdapter(
    private val onAvanzarEstado: (PedidoCocinaUi) -> Unit,
    private val onCancelarComanda: (PedidoCocinaUi) -> Unit
) : ListAdapter<PedidoCocinaAdapter.PedidoCocinaUi, PedidoCocinaAdapter.ComandaViewHolder>(
    ComandaDiffCallback()
) {

    /**
     * Modelo de presentación de una comanda en cocina.
     */
    data class PedidoCocinaUi(
        val idPedido: Int,
        val folio: String,
        val tipoPedido: String,
        val horaRecepcion: String,
        val estado: String,
        val detallePlatillos: String,
        val horarioRecogidaAnticipada: String? = null,
        val instruccionesEspeciales: String? = null
    )

    companion object {
        const val ESTADO_PENDIENTE = "PENDIENTE"
        const val ESTADO_PREPARANDO = "EN_PREPARACION"
        const val ESTADO_LISTO = "LISTO"
        const val ESTADO_ENTREGADO = "ENTREGADO"
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ComandaViewHolder {
        val binding = ItemPedidoCocinaBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ComandaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ComandaViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    inner class ComandaViewHolder(
        private val binding: ItemPedidoCocinaBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun vincular(comanda: PedidoCocinaUi) {
            val context = binding.root.context
            val estadoNorm = comanda.estado.uppercase()
            val esAnticipado = comanda.tipoPedido.equals("ANTICIPADO", ignoreCase = true)

            binding.tvCocinaFolio.text = comanda.folio
            val etiquetaTipo = if (esAnticipado) "Anticipado" else "Inmediato"
            binding.tvCocinaTipoHora.text = "$etiquetaTipo · ${comanda.horaRecepcion}"
            binding.tvCocinaEstadoBadge.text = estadoNorm
            binding.tvCocinaPlatillosLista.text = comanda.detallePlatillos

            // Borde lateral e insignia según estado operativo
            val (colorBorde, fondoBadge, textoBadge) = when (estadoNorm) {
                ESTADO_PREPARANDO -> Triple(
                    R.color.uv_azul,
                    R.color.uv_azul_light,
                    R.color.uv_azul_dark
                )
                ESTADO_LISTO -> Triple(
                    R.color.uv_verde,
                    R.color.uv_verde_light,
                    R.color.uv_verde_dark
                )
                else -> Triple(
                    if (esAnticipado) R.color.uv_amarillo_texto else R.color.uv_amarillo,
                    R.color.uv_amarillo_light,
                    R.color.uv_amarillo_texto
                )
            }
            binding.viewCocinaBordeLateral.setBackgroundColor(ContextCompat.getColor(context, colorBorde))
            binding.tvCocinaEstadoBadge.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(context, fondoBadge))
            binding.tvCocinaEstadoBadge.setTextColor(ContextCompat.getColor(context, textoBadge))

            // Franja amarilla de recogida programada
            if (esAnticipado && !comanda.horarioRecogidaAnticipada.isNullOrBlank()) {
                binding.tvCocinaRecogidaAnticipada.visibility = View.VISIBLE
                binding.tvCocinaRecogidaAnticipada.text = comanda.horarioRecogidaAnticipada
            } else {
                binding.tvCocinaRecogidaAnticipada.visibility = View.GONE
            }

            // Caja de instrucciones especiales del pedido
            val notas = comanda.instruccionesEspeciales?.trim().orEmpty()
            if (notas.isNotEmpty()) {
                binding.layoutCocinaNotas.visibility = View.VISIBLE
                binding.tvCocinaNotasTexto.text = notas
            } else {
                binding.layoutCocinaNotas.visibility = View.GONE
            }

            // Botón principal según el siguiente paso del flujo de cocina
            when (estadoNorm) {
                ESTADO_PENDIENTE -> {
                    binding.btnCocinaAvanzarEstado.text = "Iniciar preparación"
                    binding.btnCocinaAvanzarEstado.backgroundTintList =
                        ColorStateList.valueOf(ContextCompat.getColor(context, R.color.uv_azul))
                    binding.btnCocinaCancelar.visibility = View.VISIBLE
                }
                ESTADO_PREPARANDO -> {
                    binding.btnCocinaAvanzarEstado.text = "Marcar como listo"
                    binding.btnCocinaAvanzarEstado.backgroundTintList =
                        ColorStateList.valueOf(ContextCompat.getColor(context, R.color.uv_verde))
                    binding.btnCocinaCancelar.visibility = View.VISIBLE
                }
                ESTADO_LISTO -> {
                    binding.btnCocinaAvanzarEstado.text = "Entregar al cliente"
                    binding.btnCocinaAvanzarEstado.backgroundTintList =
                        ColorStateList.valueOf(ContextCompat.getColor(context, R.color.uv_verde_dark))
                    binding.btnCocinaCancelar.visibility = View.GONE
                }
                else -> {
                    binding.btnCocinaAvanzarEstado.text = "Completado"
                    binding.btnCocinaCancelar.visibility = View.GONE
                }
            }

            binding.btnCocinaAvanzarEstado.setOnClickListener { onAvanzarEstado(comanda) }
            binding.btnCocinaCancelar.setOnClickListener { onCancelarComanda(comanda) }
        }
    }

    private class ComandaDiffCallback : DiffUtil.ItemCallback<PedidoCocinaUi>() {
        override fun areItemsTheSame(oldItem: PedidoCocinaUi, newItem: PedidoCocinaUi): Boolean =
            oldItem.idPedido == newItem.idPedido

        override fun areContentsTheSame(oldItem: PedidoCocinaUi, newItem: PedidoCocinaUi): Boolean =
            oldItem == newItem
    }
}