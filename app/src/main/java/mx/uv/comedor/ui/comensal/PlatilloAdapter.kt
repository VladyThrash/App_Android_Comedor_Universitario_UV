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
import mx.uv.comedor.databinding.ItemPlatilloBinding
import java.util.Locale

/**
 * Adaptador de lista reactiva para tarjetas de platillos en el menú del Comedor UV (`item_platillo.xml`).
 *
 * Muestra imagen o marcador de posición, badges de turno/disponibilidad y cobertura de beca,
 * alerta de raciones limitadas y botón de agregado rápido al carrito.
 *
 * @property onPlatilloClick Acción invocada al pulsar la tarjeta para abrir el detalle nutricional.
 * @property onAgregarRapidoClick Acción invocada al pulsar el botón `+ Agregar`.
 */
class PlatilloAdapter(
    private val onPlatilloClick: (PlatilloUi) -> Unit,
    private val onAgregarRapidoClick: (PlatilloUi) -> Unit
) : ListAdapter<PlatilloAdapter.PlatilloUi, PlatilloAdapter.PlatilloViewHolder>(PlatilloDiffCallback()) {

    /**
     * Modelo de presentación de un platillo con datos de menú, cupo diario y ficha nutricional.
     */
    data class PlatilloUi(
        val idPlatillo: Int,
        val nombre: String,
        val descripcion: String,
        val categoria: String,
        val precioFinal: Double,
        val tiempoPrepMin: Int,
        val disponible: Boolean,
        val cubiertoPorBeca: Boolean,
        val esMenuDelDia: Boolean = true,
        val cupoRestante: Int? = null,
        val imagenUrl: String? = null,
        val calorias: Int = 0,
        val proteinasGr: Double = 0.0,
        val carbohidratosGr: Double = 0.0,
        val grasasGr: Double = 0.0,
        val fibraGr: Double = 0.0,
        val sodioMg: Double = 0.0,
        val huellaCarbonoKg: Double? = null,
        val nivelHuella: String? = null,
        val esVegetariano: Boolean = false,
        val esVegano: Boolean = false,
        val esGlutenFree: Boolean = false,
        val alergenos: String? = null
    )

    companion object {
        private const val UMBRAL_CUPO_BAJO = 5
    }

    /**
     * Crea una nueva instancia de [PlatilloViewHolder] inflando `item_platillo.xml`.
     *
     * @param parent Contenedor [RecyclerView] donde se alojará la tarjeta.
     * @param viewType Tipo de vista.
     * @return Instancia inicializada de [PlatilloViewHolder].
     */
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlatilloViewHolder {
        val binding = ItemPlatilloBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PlatilloViewHolder(binding)
    }

    /**
     * Vincula los datos del platillo en la posición indicada con su tarjeta visual.
     *
     * @param holder ViewHolder destino.
     * @param position Índice del platillo dentro de la lista filtrada.
     */
    override fun onBindViewHolder(holder: PlatilloViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    /**
     * Contenedor de vistas de una tarjeta individual del catálogo de platillos.
     */
    inner class PlatilloViewHolder(
        private val binding: ItemPlatilloBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        /**
         * Rellena badges, alertas de cupo, precio subsidiado/becado y disponibilidad del platillo.
         *
         * @param platillo Datos visuales del platillo a renderizar.
         */
        fun vincular(platillo: PlatilloUi) {
            val context = binding.root.context
            binding.tvPlatilloNombre.text = platillo.nombre
            binding.tvPlatilloDescripcion.text = platillo.descripcion

            // Badge superior izquierdo: prioridad a AGOTADO si no hay existencias en turno
            if (!platillo.disponible) {
                binding.tvPlatilloBadge.text = "AGOTADO"
                binding.tvPlatilloBadge.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.uv_rojo))
            } else {
                binding.tvPlatilloBadge.text = if (platillo.esMenuDelDia) "Menú del día" else platillo.categoria
                binding.tvPlatilloBadge.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.uv_azul))
            }

            // Badge superior derecho: visible únicamente cuando el platillo entra en el paquete de beca
            binding.tvPlatilloBadgeBeca.visibility =
                if (platillo.cubiertoPorBeca && platillo.disponible) View.VISIBLE else View.GONE

            // Alerta de últimas raciones cuando el cupo diario es menor o igual a 5 porciones
            val cupo = platillo.cupoRestante
            if (platillo.disponible && cupo != null && cupo in 1..UMBRAL_CUPO_BAJO) {
                binding.tvPlatilloCupoRestante.visibility = View.VISIBLE
                binding.tvPlatilloCupoRestante.text = if (cupo == 1) "Solo queda 1" else "Solo quedan $cupo"
            } else {
                binding.tvPlatilloCupoRestante.visibility = View.GONE
            }

            // Placeholder mientras no se cargue una URL remota en ivPlatilloImagen
            binding.tvSinImagen.visibility =
                if (platillo.imagenUrl.isNullOrBlank()) View.VISIBLE else View.GONE

            if (platillo.cubiertoPorBeca) {
                binding.tvPlatilloPrecio.text = "$0.00"
                binding.tvPlatilloPrecio.setTextColor(ContextCompat.getColor(context, R.color.uv_verde_dark))
            } else {
                binding.tvPlatilloPrecio.text = String.format(Locale.US, "$%.2f", platillo.precioFinal)
                binding.tvPlatilloPrecio.setTextColor(ContextCompat.getColor(context, R.color.uv_azul))
            }

            binding.btnAgregarPlatillo.isEnabled = platillo.disponible
            binding.btnAgregarPlatillo.alpha = if (platillo.disponible) 1.0f else 0.45f

            binding.cardPlatillo.setOnClickListener { onPlatilloClick(platillo) }
            binding.btnAgregarPlatillo.setOnClickListener {
                if (platillo.disponible) {
                    onAgregarRapidoClick(platillo)
                }
            }
        }
    }

    private class PlatilloDiffCallback : DiffUtil.ItemCallback<PlatilloUi>() {
        override fun areItemsTheSame(oldItem: PlatilloUi, newItem: PlatilloUi): Boolean =
            oldItem.idPlatillo == newItem.idPlatillo

        override fun areContentsTheSame(oldItem: PlatilloUi, newItem: PlatilloUi): Boolean =
            oldItem == newItem
    }
}