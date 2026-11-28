package mx.uv.comedor.ui.comensal

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.chip.Chip
import com.google.android.material.tabs.TabLayout
import mx.uv.comedor.MainActivity
import mx.uv.comedor.R
import mx.uv.comedor.databinding.DialogPlatilloDetalleBinding
import java.util.Locale

/**
 * Hoja modal inferior con el detalle completo de un platillo (`dialog_platillo_detalle.xml`).
 *
 * Ofrece dos pestañas:
 * - **Detalle**: descripción, precio (o gratuidad por beca), tiempo de preparación,
 *   notas de personalización y selector de cantidad.
 * - **Nutrición**: huella de carbono (`kg CO₂e`), desglose de macronutrientes,
 *   chips dietéticos (Vegetariano, Vegano, Sin gluten) y advertencia de alérgenos.
 */
class PlatilloDetalleBottomSheet : BottomSheetDialogFragment() {

    private var _binding: DialogPlatilloDetalleBinding? = null
    private val binding get() = _binding!!

    private var cantidadActual: Int = 1

    companion object {
        const val TAG = "PlatilloDetalleBottomSheet"

        private const val ARG_ID = "arg_id"
        private const val ARG_NOMBRE = "arg_nombre"
        private const val ARG_DESC = "arg_desc"
        private const val ARG_PRECIO = "arg_precio"
        private const val ARG_TIEMPO = "arg_tiempo"
        private const val ARG_DISPONIBLE = "arg_disponible"
        private const val ARG_BECA = "arg_beca"
        private const val ARG_CALORIAS = "arg_calorias"
        private const val ARG_PROTEINAS = "arg_proteinas"
        private const val ARG_CARBOS = "arg_carbos"
        private const val ARG_GRASAS = "arg_grasas"
        private const val ARG_FIBRA = "arg_fibra"
        private const val ARG_SODIO = "arg_sodio"
        private const val ARG_HUELLA_KG = "arg_huella_kg"
        private const val ARG_NIVEL_HUELLA = "arg_nivel_huella"
        private const val ARG_VEGETARIANO = "arg_vegetariano"
        private const val ARG_VEGANO = "arg_vegano"
        private const val ARG_GLUTEN_FREE = "arg_gluten_free"
        private const val ARG_ALERGENOS = "arg_alergenos"

        /**
         * Crea una instancia configurada del modal a partir de un [PlatilloAdapter.PlatilloUi].
         *
         * @param platillo Modelo visual del platillo seleccionado.
         * @return Instancia lista para mostrarse con `show(...)`.
         */
        fun newInstance(platillo: PlatilloAdapter.PlatilloUi): PlatilloDetalleBottomSheet {
            return PlatilloDetalleBottomSheet().apply {
                arguments = Bundle().apply {
                    putInt(ARG_ID, platillo.idPlatillo)
                    putString(ARG_NOMBRE, platillo.nombre)
                    putString(ARG_DESC, platillo.descripcion)
                    putDouble(ARG_PRECIO, platillo.precioFinal)
                    putInt(ARG_TIEMPO, platillo.tiempoPrepMin)
                    putBoolean(ARG_DISPONIBLE, platillo.disponible)
                    putBoolean(ARG_BECA, platillo.cubiertoPorBeca)
                    putInt(ARG_CALORIAS, platillo.calorias)
                    putDouble(ARG_PROTEINAS, platillo.proteinasGr)
                    putDouble(ARG_CARBOS, platillo.carbohidratosGr)
                    putDouble(ARG_GRASAS, platillo.grasasGr)
                    putDouble(ARG_FIBRA, platillo.fibraGr)
                    putDouble(ARG_SODIO, platillo.sodioMg)
                    platillo.huellaCarbonoKg?.let { putDouble(ARG_HUELLA_KG, it) }
                    putString(ARG_NIVEL_HUELLA, platillo.nivelHuella)
                    putBoolean(ARG_VEGETARIANO, platillo.esVegetariano)
                    putBoolean(ARG_VEGANO, platillo.esVegano)
                    putBoolean(ARG_GLUTEN_FREE, platillo.esGlutenFree)
                    putString(ARG_ALERGENOS, platillo.alergenos)
                }
            }
        }
    }

    /**
     * Infla la vista del detalle de platillo mediante [DialogPlatilloDetalleBinding].
     *
     * @param inflater Inflador de layouts del diálogo.
     * @param container Contenedor padre en la jerarquía de vistas.
     * @param savedInstanceState Estado previo guardado si existe.
     * @return Vista raíz del modal de platillo.
     */
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogPlatilloDetalleBinding.inflate(inflater, container, false)
        return binding.root
    }

    /**
     * Vincula la información general, los indicadores nutricionales, las pestañas
     * y los controles de cantidad y agregado al carrito.
     *
     * @param view Vista raíz ya inflada.
     * @param savedInstanceState Estado previo guardado si existe.
     */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val args = requireArguments()
        val nombre = args.getString(ARG_NOMBRE).orEmpty()
        val descripcion = args.getString(ARG_DESC).orEmpty()
        val precio = args.getDouble(ARG_PRECIO, 0.0)
        val tiempoMin = args.getInt(ARG_TIEMPO, 10)
        val disponible = args.getBoolean(ARG_DISPONIBLE, true)
        val cubiertoPorBeca = args.getBoolean(ARG_BECA, false)

        binding.tvModalPlatilloNombre.text = nombre
        binding.tvModalPlatilloDesc.text = descripcion
        binding.tvModalPlatilloTiempo.text = "$tiempoMin min"

        if (cubiertoPorBeca) {
            binding.tvModalPlatilloPrecio.text = "$0.00 (Beca)"
            binding.tvModalPlatilloPrecio.setTextColor(
                ContextCompat.getColor(requireContext(), R.color.uv_verde_dark)
            )
        } else {
            binding.tvModalPlatilloPrecio.text = String.format(Locale.US, "$%.2f", precio)
        }

        renderizarNutricion(args)
        configurarPestanas()
        configurarControlesCantidad(disponible, nombre)

        binding.btnCerrarModalPlatillo.setOnClickListener { dismiss() }
        binding.btnCancelarModalPlatillo.setOnClickListener { dismiss() }
    }

    /**
     * Libera la referencia de ViewBinding al destruir la vista.
     */
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun configurarPestanas() {
        binding.tabLayoutModalPlatillo.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                val esDetalle = (tab?.position ?: 0) == 0
                binding.layoutModalTabDetalle.visibility = if (esDetalle) View.VISIBLE else View.GONE
                binding.layoutModalTabNutricion.visibility = if (esDetalle) View.GONE else View.VISIBLE
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) = Unit
            override fun onTabReselected(tab: TabLayout.Tab?) = Unit
        })
    }

    private fun renderizarNutricion(args: Bundle) {
        val calorias = args.getInt(ARG_CALORIAS, 0)
        val proteinas = args.getDouble(ARG_PROTEINAS, 0.0)
        val carbos = args.getDouble(ARG_CARBOS, 0.0)
        val grasas = args.getDouble(ARG_GRASAS, 0.0)
        val fibra = args.getDouble(ARG_FIBRA, 0.0)
        val sodio = args.getDouble(ARG_SODIO, 0.0)

        val tieneDatosNutri = calorias > 0 || proteinas > 0.0 || carbos > 0.0 || grasas > 0.0
        if (!tieneDatosNutri) {
            binding.tvSinInfoNutricional.visibility = View.VISIBLE
            binding.layoutInfoNutricional.visibility = View.GONE
            return
        }

        binding.tvSinInfoNutricional.visibility = View.GONE
        binding.layoutInfoNutricional.visibility = View.VISIBLE

        binding.tvNutriCalorias.text = calorias.toString()
        binding.tvNutriProteinas.text = String.format(Locale.US, "%.0fg", proteinas)
        binding.tvNutriCarbos.text = String.format(Locale.US, "%.0fg", carbos)
        binding.tvNutriGrasas.text = String.format(Locale.US, "%.0fg", grasas)
        binding.tvNutriFibra.text = String.format(Locale.US, "%.0fg", fibra)
        binding.tvNutriSodio.text = String.format(Locale.US, "%.0fmg", sodio)

        // Huella de carbono
        if (args.containsKey(ARG_HUELLA_KG)) {
            val huellaKg = args.getDouble(ARG_HUELLA_KG)
            val nivel = args.getString(ARG_NIVEL_HUELLA)?.uppercase().orEmpty()
            binding.tvModalHuellaKg.text = String.format(Locale.US, "%.2f kg CO₂e", huellaKg)
            binding.tvModalNivelHuella.text = if (nivel.isNotEmpty()) "Huella $nivel" else "Huella registrada"

            val (fondoRes, textoRes) = when (nivel) {
                "ALTA" -> R.color.uv_rojo_light to R.color.uv_rojo_dark
                "MEDIA" -> R.color.uv_amarillo_light to R.color.uv_amarillo_texto
                else -> R.color.uv_verde_light to R.color.uv_verde_dark
            }
            binding.tvModalNivelHuella.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(requireContext(), fondoRes))
            binding.tvModalNivelHuella.setTextColor(ContextCompat.getColor(requireContext(), textoRes))
        } else {
            binding.tvModalNivelHuella.text = "Huella N/D"
            binding.tvModalHuellaKg.text = ""
        }

        // Chips dietéticos
        binding.chipGroupModalDieta.removeAllViews()
        if (args.getBoolean(ARG_VEGETARIANO)) agregarChipDieta("Vegetariano")
        if (args.getBoolean(ARG_VEGANO)) agregarChipDieta("Vegano")
        if (args.getBoolean(ARG_GLUTEN_FREE)) agregarChipDieta("Sin gluten")

        // Alérgenos
        val alergenos = args.getString(ARG_ALERGENOS)?.trim().orEmpty()
        if (alergenos.isNotEmpty()) {
            binding.tvModalAlergenos.visibility = View.VISIBLE
            binding.tvModalAlergenos.text = "Alérgenos: $alergenos"
        } else {
            binding.tvModalAlergenos.visibility = View.GONE
        }
    }

    private fun agregarChipDieta(etiqueta: String) {
        val chip = Chip(requireContext()).apply {
            text = etiqueta
            isClickable = false
            isCheckable = false
        }
        binding.chipGroupModalDieta.addView(chip)
    }

    private fun configurarControlesCantidad(disponible: Boolean, nombrePlatillo: String) {
        binding.tvModalCantidad.text = cantidadActual.toString()

        binding.btnModalCantidadMenos.setOnClickListener {
            if (cantidadActual > 1) {
                cantidadActual--
                binding.tvModalCantidad.text = cantidadActual.toString()
            }
        }

        binding.btnModalCantidadMas.setOnClickListener {
            if (cantidadActual < 10) {
                cantidadActual++
                binding.tvModalCantidad.text = cantidadActual.toString()
            }
        }

        binding.btnAgregarDesdeModal.isEnabled = disponible
        binding.btnAgregarDesdeModal.setOnClickListener {
            val notas = binding.etModalPersonalizacion.text?.toString()?.trim().orEmpty()
            val resumen = if (notas.isEmpty()) {
                "$cantidadActual × $nombrePlatillo agregado al carrito"
            } else {
                "$cantidadActual × $nombrePlatillo ($notas) agregado al carrito"
            }
            (activity as? MainActivity)?.mostrarMensaje(resumen, MainActivity.TipoMensaje.EXITO)
            dismiss()
        }
    }
}