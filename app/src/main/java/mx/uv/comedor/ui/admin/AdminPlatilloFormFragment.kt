package mx.uv.comedor.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.android.material.textfield.TextInputEditText
import mx.uv.comedor.MainActivity
import mx.uv.comedor.databinding.FragmentAdminPlatilloFormBinding
import java.util.Locale

/**
 * Formulario administrativo para crear o editar un platillo del catálogo del comedor
 * (`fragment_admin_platillo_form.xml`).
 *
 * Opera en dos modos según los argumentos recibidos en el [Bundle]:
 * - **Modo Creación** (sin `ARG_ID_PLATILLO` o `<= 0`): Muestra título `"Nuevo platillo"` y
 *   valores predeterminados (`Menú del Día`, `15 min`, `Disponible para venta` activo).
 * - **Modo Edición** (con `ARG_ID_PLATILLO > 0`): Muestra título `"Editar platillo"` y
 *   precarga los datos básicos y la tabla nutricional del platillo seleccionado.
 *
 * Al guardar, valida campos obligatorios, precios y valores nutricionales opcionales,
 * emite el resultado mediante `setFragmentResult` y regresa al catálogo (`AdminMenuFragment`).
 */
class AdminPlatilloFormFragment : Fragment() {

    // Referencia nullable al binding de la vista; se nulifica en onDestroyView para evitar memory leaks
    private var _binding: FragmentAdminPlatilloFormBinding? = null
    private val binding get() = _binding!!

    // Identificador del platillo en edición; -1 indica alta de un platillo nuevo
    private var idPlatilloEdicion: Int = -1

    companion object {
        // Clave de FragmentResult para devolver el platillo guardado a AdminMenuFragment
        const val REQUEST_KEY_PLATILLO_FORM = "request_key_admin_platillo_form"

        // Claves de argumentos de entrada/salida para datos básicos del platillo
        const val ARG_ID_PLATILLO = "arg_id_platillo"
        const val ARG_NOMBRE = "arg_nombre"
        const val ARG_DESCRIPCION = "arg_descripcion"
        const val ARG_TIPO = "arg_tipo"
        const val ARG_CATEGORIA = "arg_categoria"
        const val ARG_PRECIO_NORMAL = "arg_precio_normal"
        const val ARG_PRECIO_SUBSIDIADO = "arg_precio_subsidiado"
        const val ARG_TIEMPO_PREP = "arg_tiempo_prep"
        const val ARG_IMAGEN_URL = "arg_imagen_url"
        const val ARG_DISPONIBLE = "arg_disponible"

        // Claves opcionales para información nutricional y etiquetas dietéticas
        const val ARG_CALORIAS = "arg_calorias"
        const val ARG_PROTEINAS = "arg_proteinas"
        const val ARG_CARBOS = "arg_carbos"
        const val ARG_GRASAS = "arg_grasas"
        const val ARG_FIBRA = "arg_fibra"
        const val ARG_SODIO = "arg_sodio"
        const val ARG_AZUCAR = "arg_azucar"
        const val ARG_HUELLA_CO2 = "arg_huella_co2"
        const val ARG_ALERGENOS = "arg_alergenos"
        const val ARG_ES_VEGETARIANO = "arg_es_vegetariano"
        const val ARG_ES_VEGANO = "arg_es_vegano"
        const val ARG_ES_SIN_GLUTEN = "arg_es_sin_gluten"

        // Opciones estandarizadas de modalidad y categoría gastronómica
        val TIPOS_PLATILLO = listOf("Menú del Día", "A la Carta")
        val CATEGORIAS_PLATILLO = listOf(
            "Desayuno",
            "Plato Fuerte",
            "Guarnición",
            "Bebida",
            "Postre",
            "Snacks"
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        idPlatilloEdicion = arguments?.getInt(ARG_ID_PLATILLO, -1) ?: -1
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflar el layout XML `fragment_admin_platillo_form.xml` mediante ViewBinding
        _binding = FragmentAdminPlatilloFormBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Configurar desplegables de Tipo y Categoría
        configurarSelectoresDesplegables()

        // 2. Configurar cabecera y precargar datos si se trata de edición
        inicializarModoFormulario()

        // 3. Registrar listeners de navegación y guardado
        configurarAccionesFormulario()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Liberar la referencia al binding cuando se destruye la vista
        _binding = null
    }

    /**
     * Asigna los [ArrayAdapter] a `actvFormPlatTipo` y `actvFormPlatCategoria`.
     */
    private fun configurarSelectoresDesplegables() {
        val tipoAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            TIPOS_PLATILLO
        )
        binding.actvFormPlatTipo.setAdapter(tipoAdapter)

        val categoriaAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            CATEGORIAS_PLATILLO
        )
        binding.actvFormPlatCategoria.setAdapter(categoriaAdapter)
    }

    /**
     * Ajusta los textos de cabecera (`tvPlatilloFormTitulo`, `tvPlatilloFormSubtitulo`) y
     * rellena los campos cuando `idPlatilloEdicion > 0`.
     */
    private fun inicializarModoFormulario() {
        val args = arguments
        val esEdicion = idPlatilloEdicion > 0 && args != null

        if (!esEdicion) {
            binding.tvPlatilloFormTitulo.text = "Nuevo platillo"
            binding.tvPlatilloFormSubtitulo.text =
                "Agrega un nuevo platillo al catálogo del comedor"
            binding.actvFormPlatTipo.setText(TIPOS_PLATILLO.first(), false)
            binding.actvFormPlatCategoria.setText(CATEGORIAS_PLATILLO[1], false)
            binding.btnGuardarPlatilloForm.text = "Guardar platillo"
            return
        }

        // Configurar textos de cabecera para modo edición
        binding.tvPlatilloFormTitulo.text = "Editar platillo"
        binding.tvPlatilloFormSubtitulo.text =
            "Actualiza precios, disponibilidad o ficha nutricional del platillo"
        binding.btnGuardarPlatilloForm.text = "Actualizar platillo"

        // 1. Poblar sección "Datos básicos"
        binding.etFormPlatNombre.setText(args?.getString(ARG_NOMBRE).orEmpty())
        binding.etFormPlatDescripcion.setText(args?.getString(ARG_DESCRIPCION).orEmpty())

        val tipoActual = args?.getString(ARG_TIPO).takeUnless { it.isNullOrBlank() }
            ?: TIPOS_PLATILLO.first()
        binding.actvFormPlatTipo.setText(tipoActual, false)

        val categoriaActual = args?.getString(ARG_CATEGORIA).takeUnless { it.isNullOrBlank() }
            ?: CATEGORIAS_PLATILLO[1]
        binding.actvFormPlatCategoria.setText(categoriaActual, false)

        if (args != null && args.containsKey(ARG_PRECIO_NORMAL)) {
            binding.etFormPlatPrecio.setText(
                String.format(Locale.US, "%.2f", args.getDouble(ARG_PRECIO_NORMAL))
            )
        }
        if (args != null && args.containsKey(ARG_PRECIO_SUBSIDIADO)) {
            val precioSub = args.getDouble(ARG_PRECIO_SUBSIDIADO, -1.0)
            if (precioSub >= 0.0) {
                binding.etFormPlatPrecioSub.setText(String.format(Locale.US, "%.2f", precioSub))
            }
        }

        val tiempoPrep = args?.getInt(ARG_TIEMPO_PREP, 15) ?: 15
        binding.etFormPlatTiempo.setText(tiempoPrep.toString())
        binding.etFormPlatImagenUrl.setText(args?.getString(ARG_IMAGEN_URL).orEmpty())
        binding.cbFormPlatDisponible.isChecked = args?.getBoolean(ARG_DISPONIBLE, true) ?: true

        // 2. Poblar sección "Información nutricional (opcional)"
        if (args != null) {
            asignarDecimalSiExiste(args, ARG_CALORIAS, binding.etFormNutriCalorias)
            asignarDecimalSiExiste(args, ARG_PROTEINAS, binding.etFormNutriProteinas)
            asignarDecimalSiExiste(args, ARG_CARBOS, binding.etFormNutriCarbos)
            asignarDecimalSiExiste(args, ARG_GRASAS, binding.etFormNutriGrasas)
            asignarDecimalSiExiste(args, ARG_FIBRA, binding.etFormNutriFibra)
            asignarDecimalSiExiste(args, ARG_SODIO, binding.etFormNutriSodio)
            asignarDecimalSiExiste(args, ARG_AZUCAR, binding.etFormNutriAzucar)
            asignarDecimalSiExiste(args, ARG_HUELLA_CO2, binding.etFormNutriHuella)

            binding.etFormNutriAlergenos.setText(args.getString(ARG_ALERGENOS).orEmpty())
            binding.cbFormNutriVegetariano.isChecked = args.getBoolean(ARG_ES_VEGETARIANO, false)
            binding.cbFormNutriVegano.isChecked = args.getBoolean(ARG_ES_VEGANO, false)
            binding.cbFormNutriGlutenFree.isChecked = args.getBoolean(ARG_ES_SIN_GLUTEN, false)
        }
    }

    /**
     * Registra los eventos de clic en volver, cancelar y guardar platillo.
     */
    private fun configurarAccionesFormulario() {
        val regresarAlMenu = View.OnClickListener {
            findNavController().navigateUp()
        }

        binding.btnVolverMenuPlatilloForm.setOnClickListener(regresarAlMenu)
        binding.btnCancelarPlatilloForm.setOnClickListener(regresarAlMenu)

        binding.btnGuardarPlatilloForm.setOnClickListener {
            validarYGuardarPlatillo()
        }
    }

    /**
     * Valida los datos obligatorios y opcionales del formulario, empaqueta el resultado
     * en un [Bundle] para `AdminMenuFragment` y navega hacia atrás.
     */
    private fun validarYGuardarPlatillo() {
        limpiarErrores()

        // 1. Extraer datos básicos
        val nombre = binding.etFormPlatNombre.text?.toString()?.trim().orEmpty()
        val descripcion = binding.etFormPlatDescripcion.text?.toString()?.trim().orEmpty()
        val tipo = binding.actvFormPlatTipo.text?.toString()?.trim().orEmpty()
        val categoria = binding.actvFormPlatCategoria.text?.toString()?.trim().orEmpty()
        val precioNormal = binding.etFormPlatPrecio.text?.toString()?.trim()?.toDoubleOrNull()

        val precioSubTexto = binding.etFormPlatPrecioSub.text?.toString()?.trim().orEmpty()
        val precioSubsidiado: Double? = if (precioSubTexto.isEmpty()) {
            null
        } else {
            precioSubTexto.toDoubleOrNull() ?: run {
                binding.etFormPlatPrecioSub.error = "Precio subsidiado inválido"
                return
            }
        }

        val tiempoTexto = binding.etFormPlatTiempo.text?.toString()?.trim().orEmpty()
        val tiempoPrep = if (tiempoTexto.isEmpty()) 15 else tiempoTexto.toIntOrNull()
        val imagenUrl = binding.etFormPlatImagenUrl.text?.toString()?.trim().orEmpty()
        val disponible = binding.cbFormPlatDisponible.isChecked

        // 2. Validar campos obligatorios marcados con (*)
        if (nombre.length < 3) {
            binding.etFormPlatNombre.error = "Ingresa un nombre válido (mínimo 3 caracteres)"
            binding.etFormPlatNombre.requestFocus()
            return
        }
        if (tipo !in TIPOS_PLATILLO) {
            binding.actvFormPlatTipo.error = "Selecciona un tipo válido"
            return
        }
        if (categoria !in CATEGORIAS_PLATILLO) {
            binding.actvFormPlatCategoria.error = "Selecciona una categoría válida"
            return
        }
        if (precioNormal == null || precioNormal <= 0.0) {
            binding.etFormPlatPrecio.error = "Ingresa un precio normal mayor a $0.00"
            binding.etFormPlatPrecio.requestFocus()
            return
        }
        if (precioSubsidiado != null && (precioSubsidiado < 0.0 || precioSubsidiado > precioNormal)) {
            binding.etFormPlatPrecioSub.error =
                "Debe ser entre $0.00 y $${String.format(Locale.US, "%.2f", precioNormal)}"
            binding.etFormPlatPrecioSub.requestFocus()
            return
        }
        if (tiempoPrep == null || tiempoPrep !in 1..240) {
            binding.etFormPlatTiempo.error = "Rango: 1 a 240 min"
            return
        }

        // 3. Validar valores nutricionales opcionales (si se capturaron, deben ser >= 0)
        val calorias = leerDecimalOpcional(binding.etFormNutriCalorias) ?: return
        val proteinas = leerDecimalOpcional(binding.etFormNutriProteinas) ?: return
        val carbohidratos = leerDecimalOpcional(binding.etFormNutriCarbos) ?: return
        val grasas = leerDecimalOpcional(binding.etFormNutriGrasas) ?: return
        val fibra = leerDecimalOpcional(binding.etFormNutriFibra) ?: return
        val sodio = leerDecimalOpcional(binding.etFormNutriSodio) ?: return
        val azucar = leerDecimalOpcional(binding.etFormNutriAzucar) ?: return
        val huellaCo2 = leerDecimalOpcional(binding.etFormNutriHuella) ?: return

        val alergenos = binding.etFormNutriAlergenos.text?.toString()?.trim().orEmpty()
        val esVegetariano = binding.cbFormNutriVegetariano.isChecked
        val esVegano = binding.cbFormNutriVegano.isChecked
        val esSinGluten = binding.cbFormNutriGlutenFree.isChecked

        // 4. Construir Bundle de respuesta para el fragmento padre
        val resultado = bundleOf(
            ARG_ID_PLATILLO to idPlatilloEdicion,
            ARG_NOMBRE to nombre,
            ARG_DESCRIPCION to descripcion,
            ARG_TIPO to tipo,
            ARG_CATEGORIA to categoria,
            ARG_PRECIO_NORMAL to precioNormal,
            ARG_PRECIO_SUBSIDIADO to (precioSubsidiado ?: -1.0),
            ARG_TIEMPO_PREP to tiempoPrep,
            ARG_IMAGEN_URL to imagenUrl,
            ARG_DISPONIBLE to disponible,
            ARG_ALERGENOS to alergenos,
            ARG_ES_VEGETARIANO to esVegetariano,
            ARG_ES_VEGANO to esVegano,
            ARG_ES_SIN_GLUTEN to esSinGluten
        ).apply {
            calorias.valor?.let { putDouble(ARG_CALORIAS, it) }
            proteinas.valor?.let { putDouble(ARG_PROTEINAS, it) }
            carbohidratos.valor?.let { putDouble(ARG_CARBOS, it) }
            grasas.valor?.let { putDouble(ARG_GRASAS, it) }
            fibra.valor?.let { putDouble(ARG_FIBRA, it) }
            sodio.valor?.let { putDouble(ARG_SODIO, it) }
            azucar.valor?.let { putDouble(ARG_AZUCAR, it) }
            huellaCo2.valor?.let { putDouble(ARG_HUELLA_CO2, it) }
        }

        parentFragmentManager.setFragmentResult(REQUEST_KEY_PLATILLO_FORM, resultado)

        val accion = if (idPlatilloEdicion > 0) "actualizado" else "registrado"
        (activity as? MainActivity)?.mostrarMensaje(
            "Platillo \"$nombre\" $accion correctamente.",
            MainActivity.TipoMensaje.EXITO
        )

        findNavController().navigateUp()
    }

    /**
     * Envoltorio para distinguir entre un campo nutricional vacío (`valor = null`, válido)
     * y un error de validación (retornando `null` desde [leerDecimalOpcional]).
     */
    private data class DecimalOpcional(val valor: Double?)

    /**
     * Lee un campo decimal opcional; si está vacío devuelve `DecimalOpcional(null)`,
     * y si contiene un número negativo o inválido marca error en el campo y devuelve `null`.
     */
    private fun leerDecimalOpcional(campo: TextInputEditText): DecimalOpcional? {
        val texto = campo.text?.toString()?.trim().orEmpty()
        if (texto.isEmpty()) return DecimalOpcional(null)

        val numero = texto.toDoubleOrNull()
        if (numero == null || numero < 0.0) {
            campo.error = "Valor inválido (>= 0)"
            campo.requestFocus()
            return null
        }
        return DecimalOpcional(numero)
    }

    /**
     * Precarga un campo nutricional desde [args] únicamente si la clave está presente.
     */
    private fun asignarDecimalSiExiste(args: Bundle, clave: String, campo: TextInputEditText) {
        if (args.containsKey(clave)) {
            campo.setText(String.format(Locale.US, "%.1f", args.getDouble(clave)))
        }
    }

    /**
     * Limpia los indicadores de error de todos los campos del formulario.
     */
    private fun limpiarErrores() {
        binding.etFormPlatNombre.error = null
        binding.actvFormPlatTipo.error = null
        binding.actvFormPlatCategoria.error = null
        binding.etFormPlatPrecio.error = null
        binding.etFormPlatPrecioSub.error = null
        binding.etFormPlatTiempo.error = null
        binding.etFormNutriCalorias.error = null
        binding.etFormNutriProteinas.error = null
        binding.etFormNutriCarbos.error = null
        binding.etFormNutriGrasas.error = null
        binding.etFormNutriFibra.error = null
        binding.etFormNutriSodio.error = null
        binding.etFormNutriAzucar.error = null
        binding.etFormNutriHuella.error = null
    }
}