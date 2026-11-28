package mx.uv.comedor.ui.admin

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.databinding.ItemAdminRecetaIngredienteBinding
import java.util.Locale

/**
 * Adaptador de lista para los ingredientes asignados a la receta de un platillo
 * (`item_admin_receta_ingrediente.xml`).
 *
 * Muestra el nombre del insumo, su existencia actual en almacén (`tvRecetaIngStock`),
 * la cantidad consumida por porción (`tvRecetaIngCantidad`) y el botón `Quitar` (`btnRecetaIngQuitar`).
 *
 * @property onEditarCantidadClick Callback disparado al pulsar la cantidad para ajustarla.
 * @property onEliminarClick Callback disparado al pulsar el botón `Quitar`.
 */
class AdminRecetaIngredienteAdapter(
    private val onEditarCantidadClick: (RecetaIngredienteUi) -> Unit,
    private val onEliminarClick: (RecetaIngredienteUi) -> Unit
) : ListAdapter<AdminRecetaIngredienteAdapter.RecetaIngredienteUi, AdminRecetaIngredienteAdapter.RecetaIngredienteViewHolder>(
    RecetaIngredienteDiffCallback()
) {

    /**
     * Modelo de presentación de una línea de ingrediente dentro de una receta.
     *
     * @property idDetalleReceta Identificador único de la relación platillo-ingrediente en BD.
     * @property idIngrediente Identificador del insumo maestro en el catálogo de inventario.
     * @property nombreIngrediente Nombre descriptivo del ingrediente (ej. `Arroz Morelos`).
     * @property stockActual Existencia disponible actualmente en almacén.
     * @property cantidadPorPorcion Cantidad consumida por cada porción vendida del platillo.
     * @property unidadMedida Unidad de inventario del insumo (`kg`, `L`, `pzas`).
     */
    data class RecetaIngredienteUi(
        val idDetalleReceta: Int,
        val idIngrediente: Int,
        val nombreIngrediente: String,
        val stockActual: Double = 0.0,
        val cantidadPorPorcion: Double,
        val unidadMedida: String
    )

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): RecetaIngredienteViewHolder {
        // Inflar el layout XML `item_admin_receta_ingrediente.xml` mediante ViewBinding
        val binding = ItemAdminRecetaIngredienteBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RecetaIngredienteViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RecetaIngredienteViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    /**
     * ViewHolder que enlaza los datos de [RecetaIngredienteUi] con `item_admin_receta_ingrediente.xml`.
     */
    inner class RecetaIngredienteViewHolder(
        private val binding: ItemAdminRecetaIngredienteBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        /**
         * Asigna nombre del insumo, stock actual en almacén, cantidad por porción y listeners.
         */
        fun vincular(item: RecetaIngredienteUi) {
            binding.tvRecetaIngNombre.text = item.nombreIngrediente
            binding.tvRecetaIngStock.text = String.format(
                Locale.US,
                "Stock actual: %.3f %s",
                item.stockActual,
                item.unidadMedida
            )
            binding.tvRecetaIngCantidad.text = String.format(
                Locale.US,
                "%.3f %s",
                item.cantidadPorPorcion,
                item.unidadMedida
            )

            binding.tvRecetaIngCantidad.setOnClickListener {
                onEditarCantidadClick(item)
            }
            binding.btnRecetaIngQuitar.setOnClickListener {
                onEliminarClick(item)
            }
        }
    }

    private class RecetaIngredienteDiffCallback : DiffUtil.ItemCallback<RecetaIngredienteUi>() {
        override fun areItemsTheSame(
            oldItem: RecetaIngredienteUi,
            newItem: RecetaIngredienteUi
        ): Boolean = oldItem.idDetalleReceta == newItem.idDetalleReceta

        override fun areContentsTheSame(
            oldItem: RecetaIngredienteUi,
            newItem: RecetaIngredienteUi
        ): Boolean = oldItem == newItem
    }
}