package mx.uv.comedor.ui.admin

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.databinding.ItemAdminPlatilloSemanalBinding
import java.util.Locale

/**
 * Adaptador de lista para los platillos programados en cada turno (Desayuno / Comida)
 * del menú semanal (`item_admin_platillo_semanal.xml`).
 *
 * @property onQuitarClick Callback disparado al pulsar `Quitar` (`btnSemanalItemQuitar`).
 */
class AdminPlatilloSemanalAdapter(
    private val onQuitarClick: (PlatilloSemanalUi) -> Unit
) : ListAdapter<AdminPlatilloSemanalAdapter.PlatilloSemanalUi, AdminPlatilloSemanalAdapter.PlatilloSemanalViewHolder>(
    PlatilloSemanalDiffCallback()
) {

    /**
     * Modelo de asignación diaria de un platillo con control de cupo de porciones.
     */
    data class PlatilloSemanalUi(
        val idAsignacion: Int,
        val idPlatillo: Int,
        val nombrePlatillo: String,
        val cupoTotal: Int,
        val vendidos: Int,
        val precioNormal: Double
    ) {
        val restantes: Int get() = (cupoTotal - vendidos).coerceAtLeast(0)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlatilloSemanalViewHolder {
        val binding = ItemAdminPlatilloSemanalBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PlatilloSemanalViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PlatilloSemanalViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    inner class PlatilloSemanalViewHolder(
        private val binding: ItemAdminPlatilloSemanalBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun vincular(item: PlatilloSemanalUi) {
            binding.tvSemanalItemNombre.text = item.nombrePlatillo
            binding.tvSemanalItemCupoInfo.text =
                "Cupo: ${item.cupoTotal} · Vendidos: ${item.vendidos} · Restantes: ${item.restantes}"
            binding.tvSemanalItemPrecio.text = String.format(Locale.US, "$%.2f", item.precioNormal)

            binding.btnSemanalItemQuitar.setOnClickListener {
                onQuitarClick(item)
            }
        }
    }

    private class PlatilloSemanalDiffCallback : DiffUtil.ItemCallback<PlatilloSemanalUi>() {
        override fun areItemsTheSame(
            oldItem: PlatilloSemanalUi,
            newItem: PlatilloSemanalUi
        ): Boolean = oldItem.idAsignacion == newItem.idAsignacion

        override fun areContentsTheSame(
            oldItem: PlatilloSemanalUi,
            newItem: PlatilloSemanalUi
        ): Boolean = oldItem == newItem
    }
}