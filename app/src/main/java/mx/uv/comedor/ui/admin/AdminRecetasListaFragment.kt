package mx.uv.comedor.ui.admin

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.R
import mx.uv.comedor.databinding.ItemAdminRecetaPlatilloBinding

/**
 * Adaptador de lista para el directorio de platillos con configuración de recetas
 * (`item_admin_receta_platillo.xml`).
 *
 * Muestra cada platillo registrado junto con:
 * - Su categoría gastronómica y modalidad.
 * - Una insignia cromática indicando cuántos insumos tiene asociados (`N insumos` en verde
 *   cuando ya posee receta, o `Sin receta` en amarillo cuando requiere configuración).
 * - Un resumen de los ingredientes principales que se descontarán del inventario por porción.
 *
 * @property onConfigurarRecetaClick Callback disparado al pulsar la tarjeta o el botón `Editar receta`.
 */
class AdminRecetaPlatilloAdapter(
    private val onConfigurarRecetaClick: (RecetaPlatilloResumenUi) -> Unit
) : ListAdapter<AdminRecetaPlatilloAdapter.RecetaPlatilloResumenUi, AdminRecetaPlatilloAdapter.RecetaPlatilloViewHolder>(
    RecetaPlatilloDiffCallback()
) {

    /**
     * Modelo de presentación que resume el estado de la receta de un platillo.
     *
     * @property idPlatillo Identificador único del platillo en base de datos.
     * @property nombrePlatillo Nombre comercial del platillo.
     * @property categoriaYModalidad Etiqueta descriptiva con categoría y tipo (ej. `Desayuno · Menú del Día`).
     * @property cantidadInsumos Número total de ingredientes vinculados actualmente a su receta.
     * @property resumenInsumos Cadena legible con los ingredientes y cantidades por porción.
     */
    data class RecetaPlatilloResumenUi(
        val idPlatillo: Int,
        val nombrePlatillo: String,
        val categoriaYModalidad: String,
        val cantidadInsumos: Int,
        val resumenInsumos: String
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecetaPlatilloViewHolder {
        // Inflar el layout XML `item_admin_receta_platillo.xml` mediante ViewBinding
        val binding = ItemAdminRecetaPlatilloBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RecetaPlatilloViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RecetaPlatilloViewHolder, position: Int) {
        // Vincular el elemento de la posición solicitada con su ViewHolder correspondiente
        holder.vincular(getItem(position))
    }

    /**
     * ViewHolder encargado de poblar y estilizar cada tarjeta del listado de recetas.
     *
     * @property binding Referencia tipada a los controles visuales de `item_admin_receta_platillo.xml`.
     */
    inner class RecetaPlatilloViewHolder(
        private val binding: ItemAdminRecetaPlatilloBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        /**
         * Asigna textos, colores de estado según tenga o no insumos vinculados y listeners de toque.
         *
         * @param item Instancia de [RecetaPlatilloResumenUi] con los datos actuales del platillo.
         */
        fun vincular(item: RecetaPlatilloResumenUi) {
            val context = binding.root.context
            val tieneReceta = item.cantidadInsumos > 0

            // 1. Asignar nombre del platillo y subtítulo con categoría y modalidad
            binding.tvAdminRecetaPlatNombre.text = item.nombrePlatillo
            binding.tvAdminRecetaPlatCategoria.text = item.categoriaYModalidad

            // 2. Configurar insignia superior y texto de acción según si ya tiene ingredientes asignados
            if (tieneReceta) {
                binding.tvAdminRecetaPlatConteoBadge.text =
                    if (item.cantidadInsumos == 1) "1 insumo" else "${item.cantidadInsumos} insumos"
                binding.tvAdminRecetaPlatConteoBadge.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.uv_verde_light))
                binding.tvAdminRecetaPlatConteoBadge.setTextColor(
                    ContextCompat.getColor(context, R.color.uv_verde_dark)
                )

                binding.tvAdminRecetaPlatResumen.text = item.resumenInsumos
                binding.btnAdminRecetaConfigurar.text = "Editar receta"
            } else {
                // Resaltar en amarillo de advertencia los platillos sin descuento automático de almacén
                binding.tvAdminRecetaPlatConteoBadge.text = "Sin receta"
                binding.tvAdminRecetaPlatConteoBadge.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.uv_amarillo_light))
                binding.tvAdminRecetaPlatConteoBadge.setTextColor(
                    ContextCompat.getColor(context, R.color.uv_amarillo_texto)
                )

                binding.tvAdminRecetaPlatResumen.text =
                    "Aún no tiene ingredientes asociados. Configúralos para descontar stock automáticamente."
                binding.btnAdminRecetaConfigurar.text = "Asignar insumos"
            }

            // 3. Permitir abrir el editor tanto desde el botón dedicado como tocando toda la tarjeta
            binding.btnAdminRecetaConfigurar.setOnClickListener {
                onConfigurarRecetaClick(item)
            }
            binding.cardAdminRecetaPlatillo.setOnClickListener {
                onConfigurarRecetaClick(item)
            }
        }
    }

    /**
     * Comparador DiffUtil para calcular diferencias puntuales al actualizar el directorio de recetas.
     */
    private class RecetaPlatilloDiffCallback : DiffUtil.ItemCallback<RecetaPlatilloResumenUi>() {
        override fun areItemsTheSame(
            oldItem: RecetaPlatilloResumenUi,
            newItem: RecetaPlatilloResumenUi
        ): Boolean = oldItem.idPlatillo == newItem.idPlatillo

        override fun areContentsTheSame(
            oldItem: RecetaPlatilloResumenUi,
            newItem: RecetaPlatilloResumenUi
        ): Boolean = oldItem == newItem
    }
}