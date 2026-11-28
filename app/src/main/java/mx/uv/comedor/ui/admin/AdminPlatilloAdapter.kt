package mx.uv.comedor.ui.admin

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.R
import mx.uv.comedor.databinding.ItemAdminPlatilloBinding
import java.util.Locale

/**
 * Adaptador de lista para los platillos de las secciones **Menú del Día** y **A la Carta**
 * (`item_admin_platillo.xml`).
 *
 * @property onEditarClick Callback disparado al pulsar `Editar` para abrir `AdminPlatilloFormFragment`.
 * @property onToggleDisponibleClick Callback disparado al pulsar `Desactivar` o `Activar`.
 */
class AdminPlatilloAdapter(
    private val onEditarClick: (PlatilloAdminUi) -> Unit,
    private val onToggleDisponibleClick: (PlatilloAdminUi) -> Unit
) : ListAdapter<AdminPlatilloAdapter.PlatilloAdminUi, AdminPlatilloAdapter.PlatilloAdminViewHolder>(
    PlatilloAdminDiffCallback()
) {

    /**
     * Modelo completo de un platillo en el catálogo administrativo.
     */
    data class PlatilloAdminUi(
        val idPlatillo: Int,
        val nombre: String,
        val descripcion: String,
        val tipo: String,
        val categoria: String,
        val precioNormal: Double,
        val precioSubsidiado: Double? = null,
        val tiempoPrepMin: Int = 15,
        val imagenUrl: String = "",
        val disponible: Boolean = true,
        val calorias: Double? = null,
        val proteinas: Double? = null,
        val carbohidratos: Double? = null,
        val grasas: Double? = null,
        val fibra: Double? = null,
        val sodio: Double? = null,
        val azucar: Double? = null,
        val huellaCo2: Double? = null,
        val alergenos: String = "",
        val esVegetariano: Boolean = false,
        val esVegano: Boolean = false,
        val esSinGluten: Boolean = false
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlatilloAdminViewHolder {
        val binding = ItemAdminPlatilloBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PlatilloAdminViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PlatilloAdminViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    inner class PlatilloAdminViewHolder(
        private val binding: ItemAdminPlatilloBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun vincular(item: PlatilloAdminUi) {
            val context = binding.root.context

            binding.tvAdminPlatNombre.text = item.nombre
            binding.tvAdminPlatDesc.text = item.descripcion.ifBlank { "Sin descripción registrada." }
            binding.tvAdminPlatCategoria.text = item.categoria
            binding.tvAdminPlatTiempo.text = "· ${item.tiempoPrepMin} min"

            // Formatear precio normal y precio subsidiado si aplica
            binding.tvAdminPlatPrecios.text = if (item.precioSubsidiado != null && item.precioSubsidiado >= 0.0) {
                String.format(
                    Locale.US,
                    "$%.2f (Sub: $%.2f)",
                    item.precioNormal,
                    item.precioSubsidiado
                )
            } else {
                String.format(Locale.US, "$%.2f", item.precioNormal)
            }

            // Ajustar badge de disponibilidad y botón de alternancia
            if (item.disponible) {
                binding.root.alpha = 1.0f
                binding.tvAdminPlatEstadoBadge.text = "DISPONIBLE"
                binding.tvAdminPlatEstadoBadge.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.uv_verde_light))
                binding.tvAdminPlatEstadoBadge.setTextColor(
                    ContextCompat.getColor(context, R.color.uv_verde_dark)
                )

                binding.btnAdminPlatToggle.text = "Desactivar"
                binding.btnAdminPlatToggle.setTextColor(
                    ContextCompat.getColor(context, R.color.uv_rojo)
                )
            } else {
                binding.root.alpha = 0.72f
                binding.tvAdminPlatEstadoBadge.text = "INACTIVO"
                binding.tvAdminPlatEstadoBadge.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.uv_rojo_light))
                binding.tvAdminPlatEstadoBadge.setTextColor(
                    ContextCompat.getColor(context, R.color.uv_rojo_dark)
                )

                binding.btnAdminPlatToggle.text = "Activar"
                binding.btnAdminPlatToggle.setTextColor(
                    ContextCompat.getColor(context, R.color.uv_verde_dark)
                )
            }

            binding.btnAdminPlatEditar.setOnClickListener {
                onEditarClick(item)
            }
            binding.btnAdminPlatToggle.setOnClickListener {
                onToggleDisponibleClick(item)
            }
        }
    }

    private class PlatilloAdminDiffCallback : DiffUtil.ItemCallback<PlatilloAdminUi>() {
        override fun areItemsTheSame(oldItem: PlatilloAdminUi, newItem: PlatilloAdminUi): Boolean =
            oldItem.idPlatillo == newItem.idPlatillo

        override fun areContentsTheSame(oldItem: PlatilloAdminUi, newItem: PlatilloAdminUi): Boolean =
            oldItem == newItem
    }
}