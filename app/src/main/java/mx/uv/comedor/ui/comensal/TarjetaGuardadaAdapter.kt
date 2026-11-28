package mx.uv.comedor.ui.comensal

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.databinding.ItemTarjetaGuardadaBinding

/**
 * Adaptador para las tarjetas bancarias tokenizadas del usuario (`item_tarjeta_guardada.xml`).
 *
 * Muestra únicamente los últimos 4 dígitos enmascarados, alias, titular, fecha de expiración
 * y acciones para marcar como predeterminada o eliminar el método de pago.
 */
class TarjetaGuardadaAdapter(
    private val onMarcarPredeterminada: (TarjetaGuardadaUi) -> Unit,
    private val onEliminarTarjeta: (TarjetaGuardadaUi) -> Unit
) : ListAdapter<TarjetaGuardadaAdapter.TarjetaGuardadaUi, TarjetaGuardadaAdapter.TarjetaViewHolder>(
    TarjetaDiffCallback()
) {

    /**
     * Modelo de presentación de una tarjeta guardada (sin PAN completo ni CVV).
     */
    data class TarjetaGuardadaUi(
        val idTarjeta: Int,
        val alias: String,
        val ultimosCuatro: String,
        val titular: String,
        val vencimiento: String,
        val predeterminada: Boolean = false
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TarjetaViewHolder {
        val binding = ItemTarjetaGuardadaBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return TarjetaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TarjetaViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    inner class TarjetaViewHolder(
        private val binding: ItemTarjetaGuardadaBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun vincular(tarjeta: TarjetaGuardadaUi) {
            binding.tvTarjetaAliasItem.text = tarjeta.alias.uppercase()
            binding.tvTarjetaNumeroEnmascarado.text = "•••• •••• •••• ${tarjeta.ultimosCuatro}"
            binding.tvTarjetaTitularItem.text = tarjeta.titular.uppercase()
            binding.tvTarjetaVencimientoItem.text = tarjeta.vencimiento

            binding.tvTarjetaBadgePredeterminada.visibility =
                if (tarjeta.predeterminada) View.VISIBLE else View.GONE
            binding.btnTarjetaMarcarPredeterminada.visibility =
                if (tarjeta.predeterminada) View.GONE else View.VISIBLE

            binding.btnTarjetaMarcarPredeterminada.setOnClickListener {
                onMarcarPredeterminada(tarjeta)
            }
            binding.btnTarjetaEliminar.setOnClickListener {
                onEliminarTarjeta(tarjeta)
            }
        }
    }

    private class TarjetaDiffCallback : DiffUtil.ItemCallback<TarjetaGuardadaUi>() {
        override fun areItemsTheSame(
            oldItem: TarjetaGuardadaUi,
            newItem: TarjetaGuardadaUi
        ): Boolean = oldItem.idTarjeta == newItem.idTarjeta

        override fun areContentsTheSame(
            oldItem: TarjetaGuardadaUi,
            newItem: TarjetaGuardadaUi
        ): Boolean = oldItem == newItem
    }
}