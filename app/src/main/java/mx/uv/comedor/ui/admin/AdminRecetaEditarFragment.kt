package mx.uv.comedor.ui.admin

import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import mx.uv.comedor.MainActivity
import mx.uv.comedor.databinding.FragmentAdminRecetaEditarBinding
import java.util.Locale

/**
 * Pantalla administrativa de edición de ingredientes por platillo (`fragment_admin_receta_editar.xml`).
 *
 * Recibe el identificador y nombre del platillo seleccionado desde [AdminRecetasListaFragment]
 * y permite al administrador:
 * - Visualizar todos los insumos vinculados actualmente para preparar una porción.
 * - Agregar nuevos ingredientes desde el catálogo de almacén indicando su gramaje/cantidad decimal.
 * - Ajustar la cantidad por porción de cualquier insumo ya asignado.
 * - Eliminar ingredientes de la receta con confirmación previa.
 */
class AdminRecetaEditarFragment : Fragment() {

    // Referencia nullable al binding de la vista; se nulifica en onDestroyView para evitar fugas de memoria
    private var _binding: FragmentAdminRecetaEditarBinding? = null
    private val binding get() = _binding!!

    // Adaptador del RecyclerView de ingredientes vinculados a la receta
    private lateinit var ingredientesAdapter: AdminRecetaIngredienteAdapter

    // Lista mutable en memoria con los ingredientes que integran la receta actual
    private val ingredientesAsignados =
        mutableListOf<AdminRecetaIngredienteAdapter.RecetaIngredienteUi>()

    // Catálogo maestro de ingredientes disponibles en inventario para el selector desplegable
    private val catalogoInventario = mutableListOf<IngredienteCatalogoOption>()

    // Identificador y nombre del platillo recibidos por argumentos de navegación
    private var idPlatilloActual: Int = 1
    private var nombrePlatilloActual: String = "Platillo"

    // Contador autoincremental local para nuevos detalles de receta en modo prototipo
    private var siguienteIdDetalle: Int = 500

    /**
     * Modelo auxiliar para representar cada ingrediente disponible en el menú desplegable.
     *
     * @property idIngrediente Identificador único del insumo en inventario.
     * @property nombre Nombre comercial del ingrediente.
     * @property unidadMedida Unidad de almacenamiento (`kg`, `L`, `pzas`).
     */
    data class IngredienteCatalogoOption(
        val idIngrediente: Int,
        val nombre: String,
        val unidadMedida: String
    ) {
        override fun toString(): String = "$nombre ($unidadMedida)"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Recuperar argumentos enviados por AdminRecetasListaFragment al abrir el editor
        arguments?.let { args ->
            idPlatilloActual = args.getInt(AdminRecetasListaFragment.ARG_ID_PLATILLO, 1)
            nombrePlatilloActual =
                args.getString(AdminRecetasListaFragment.ARG_NOMBRE_PLATILLO) ?: "Platillo"
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflar el layout XML `fragment_admin_receta_editar.xml` mediante ViewBinding
        _binding = FragmentAdminRecetaEditarBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Establecer título de cabecera con el nombre del platillo seleccionado
        binding.tvRecetaEditarTitulo.text = "Receta: $nombrePlatilloActual"

        // 2. Configurar botón superior de regreso al listado de recetas
        binding.btnVolverRecetas.setOnClickListener {
            findNavController().navigateUp()
        }

        // 3. Inicializar RecyclerView de ingredientes asignados
        configurarListaIngredientes()

        // 4. Vincular el formulario inferior de alta de ingredientes
        configurarFormularioAgregar()

        // 5. Cargar catálogo de inventario e ingredientes semilla correspondientes al platillo
        cargarDatosVistaPrevia()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Liberar la referencia al binding cuando se destruye la vista
        _binding = null
    }

    /**
     * Inicializa [AdminRecetaIngredienteAdapter] y asigna el [LinearLayoutManager]
     * al RecyclerView `rvRecetaIngredientes`.
     */
    private fun configurarListaIngredientes() {
        ingredientesAdapter = AdminRecetaIngredienteAdapter(
            onEditarCantidadClick = { linea ->
                mostrarDialogoEditarCantidad(linea)
            },
            onEliminarClick = { linea ->
                confirmarEliminarIngrediente(linea)
            }
        )

        binding.rvRecetaIngredientes.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = ingredientesAdapter
        }
    }

    /**
     * Configura el selector desplegable de insumos y la validación del botón `+ Agregar`.
     */
    private fun configurarFormularioAgregar() {
        // Actualizar dinámicamente el hint de cantidad con la unidad del ingrediente elegido
        binding.actvRecetaIngrediente.setOnItemClickListener { parent, _, position, _ ->
            val seleccionado = parent.getItemAtPosition(position) as? IngredienteCatalogoOption
            if (seleccionado != null) {
                binding.etRecetaCantidadPorcion.hint = "Ej. 0.150 (${seleccionado.unidadMedida})"
                binding.actvRecetaIngrediente.error = null
            }
        }

        binding.btnAgregarIngredienteReceta.setOnClickListener {
            agregarIngredienteAReceta()
        }
    }

    /**
     * Valida la selección de ingrediente y la cantidad decimal capturada para agregar
     * una nueva línea a la receta del platillo actual.
     */
    private fun agregarIngredienteAReceta() {
        // Limpiar errores de validación previos
        binding.actvRecetaIngrediente.error = null
        binding.etRecetaCantidadPorcion.error = null

        val textoIngrediente = binding.actvRecetaIngrediente.text?.toString()?.trim().orEmpty()
        val cantidad = binding.etRecetaCantidadPorcion.text?.toString()?.trim()?.toDoubleOrNull()

        // 1. Verificar que el texto corresponda a un ingrediente válido del catálogo
        val insumoElegido = catalogoInventario.firstOrNull {
            it.toString().equals(textoIngrediente, ignoreCase = true)
        }
        if (insumoElegido == null) {
            binding.actvRecetaIngrediente.error = "Selecciona un ingrediente válido de la lista"
            return
        }

        // 2. Validar que la cantidad sea estrictamente positiva y dentro de un rango operativo lógico
        if (cantidad == null || cantidad <= 0.0 || cantidad > 100.0) {
            binding.etRecetaCantidadPorcion.error = "Ingresa una cantidad válida mayor a 0"
            return
        }

        // 3. Evitar duplicados del mismo ingrediente dentro de una misma receta
        if (ingredientesAsignados.any { it.idIngrediente == insumoElegido.idIngrediente }) {
            (activity as? MainActivity)?.mostrarMensaje(
                "${insumoElegido.nombre} ya forma parte de esta receta. Toca su cantidad para modificarla.",
                MainActivity.TipoMensaje.AVISO
            )
            return
        }

        // 4. Insertar la nueva línea de ingrediente en memoria y actualizar la vista
        ingredientesAsignados.add(
            AdminRecetaIngredienteAdapter.RecetaIngredienteUi(
                idDetalleReceta = siguienteIdDetalle++,
                idIngrediente = insumoElegido.idIngrediente,
                nombreIngrediente = insumoElegido.nombre,
                cantidadPorPorcion = cantidad,
                unidadMedida = insumoElegido.unidadMedida
            )
        )

        // 5. Restablecer los campos del formulario y notificar éxito al administrador
        binding.actvRecetaIngrediente.setText("", false)
        binding.etRecetaCantidadPorcion.text?.clear()
        binding.etRecetaCantidadPorcion.hint = "0.150"
        refrescarVistaIngredientes()

        (activity as? MainActivity)?.mostrarMensaje(
            String.format(
                Locale.US,
                "Agregado: %.3f %s de %s",
                cantidad,
                insumoElegido.unidadMedida,
                insumoElegido.nombre
            ),
            MainActivity.TipoMensaje.EXITO
        )
    }

    /**
     * Abre un cuadro de diálogo para modificar la cantidad consumida por porción de un ingrediente.
     *
     * @param linea Línea de receta seleccionada por el usuario.
     */
    private fun mostrarDialogoEditarCantidad(
        linea: AdminRecetaIngredienteAdapter.RecetaIngredienteUi
    ) {
        val contexto = requireContext()
        val densidad = resources.displayMetrics.density
        val paddingPx = (20 * densidad).toInt()

        // Construir contenedor vertical con etiqueta informativa y campo decimal
        val contenedor = LinearLayout(contexto).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(paddingPx, (12 * densidad).toInt(), paddingPx, 0)
        }

        val tvInstruccion = TextView(contexto).apply {
            text = "Cantidad necesaria para 1 porción (en ${linea.unidadMedida}):"
            textSize = 13f
        }

        val etNuevaCantidad = EditText(contexto).apply {
            hint = "0.150"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(String.format(Locale.US, "%.3f", linea.cantidadPorPorcion))
            selectAll()
        }

        contenedor.addView(tvInstruccion)
        contenedor.addView(etNuevaCantidad)

        MaterialAlertDialogBuilder(contexto)
            .setTitle("Ajustar cantidad · ${linea.nombreIngrediente}")
            .setView(contenedor)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Guardar") { _, _ ->
                val nuevaCantidad = etNuevaCantidad.text?.toString()?.toDoubleOrNull()
                if (nuevaCantidad == null || nuevaCantidad <= 0.0 || nuevaCantidad > 100.0) {
                    (activity as? MainActivity)?.mostrarMensaje(
                        "Ingresa una cantidad decimal válida mayor a 0.",
                        MainActivity.TipoMensaje.ERROR
                    )
                    return@setPositiveButton
                }

                // Actualizar el registro correspondiente manteniendo su ID original
                val idx = ingredientesAsignados.indexOfFirst {
                    it.idDetalleReceta == linea.idDetalleReceta
                }
                if (idx != -1) {
                    ingredientesAsignados[idx] = linea.copy(cantidadPorPorcion = nuevaCantidad)
                    refrescarVistaIngredientes()
                    (activity as? MainActivity)?.mostrarMensaje(
                        "Cantidad actualizada a ${String.format(Locale.US, "%.3f %s", nuevaCantidad, linea.unidadMedida)}",
                        MainActivity.TipoMensaje.EXITO
                    )
                }
            }
            .show()
    }

    /**
     * Solicita confirmación antes de retirar un ingrediente de la receta del platillo.
     *
     * @param linea Línea de receta que se desea eliminar.
     */
    private fun confirmarEliminarIngrediente(
        linea: AdminRecetaIngredienteAdapter.RecetaIngredienteUi
    ) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Quitar ingrediente")
            .setMessage("¿Deseas quitar \"${linea.nombreIngrediente}\" de la receta de $nombrePlatilloActual?")
            .setNegativeButton("Conservar", null)
            .setPositiveButton("Quitar") { _, _ ->
                ingredientesAsignados.removeAll { it.idDetalleReceta == linea.idDetalleReceta }
                refrescarVistaIngredientes()
                (activity as? MainActivity)?.mostrarMensaje(
                    "Ingrediente retirado de la receta",
                    MainActivity.TipoMensaje.AVISO
                )
            }
            .show()
    }

    /**
     * Sincroniza el contador de cabecera (`tvRecetaAsignadosHeader`) y alterna la visibilidad
     * entre el mensaje de estado vacío (`tvRecetaSinIngredientes`) y el RecyclerView.
     */
    private fun refrescarVistaIngredientes() {
        binding.tvRecetaAsignadosHeader.text =
            "Ingredientes asignados (${ingredientesAsignados.size})"

        if (ingredientesAsignados.isEmpty()) {
            binding.tvRecetaSinIngredientes.visibility = View.VISIBLE
            binding.rvRecetaIngredientes.visibility = View.GONE
        } else {
            binding.tvRecetaSinIngredientes.visibility = View.GONE
            binding.rvRecetaIngredientes.visibility = View.VISIBLE
            ingredientesAdapter.submitList(ingredientesAsignados.toList())
        }
    }

    /**
     * Carga datos semilla temporales para previsualizar el catálogo de insumos y la receta
     * correspondiente a [idPlatilloActual]. Se reemplazará por consultas al Repository en producción.
     */
    private fun cargarDatosVistaPrevia() {
        catalogoInventario.clear()
        catalogoInventario.addAll(
            listOf(
                IngredienteCatalogoOption(1, "Totopos de maíz", "kg"),
                IngredienteCatalogoOption(2, "Tomatillo verde fresco", "kg"),
                IngredienteCatalogoOption(3, "Pechuga de pollo deshebrada", "kg"),
                IngredienteCatalogoOption(4, "Queso fresco rallado", "kg"),
                IngredienteCatalogoOption(5, "Pasta de mole poblano", "kg"),
                IngredienteCatalogoOption(6, "Arroz blanco grano largo", "kg"),
                IngredienteCatalogoOption(7, "Tortilla de maíz", "pzas"),
                IngredienteCatalogoOption(8, "Frijol negro cocido", "kg"),
                IngredienteCatalogoOption(9, "Queso panela", "kg"),
                IngredienteCatalogoOption(10, "Pan integral de caja", "pzas"),
                IngredienteCatalogoOption(11, "Pechuga de pavo rebanada", "kg")
            )
        )

        // Vincular el catálogo de almacén con el selector desplegable
        val dropdownAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            catalogoInventario
        )
        binding.actvRecetaIngrediente.setAdapter(dropdownAdapter)

        // Precargar ingredientes según el platillo seleccionado en AdminRecetasListaFragment
        ingredientesAsignados.clear()
        when (idPlatilloActual) {
            1 -> ingredientesAsignados.addAll(
                listOf(
                    AdminRecetaIngredienteAdapter.RecetaIngredienteUi(1, 1, "Totopos de maíz", 0.150, "kg"),
                    AdminRecetaIngredienteAdapter.RecetaIngredienteUi(2, 2, "Tomatillo verde fresco", 0.120, "kg"),
                    AdminRecetaIngredienteAdapter.RecetaIngredienteUi(3, 3, "Pechuga de pollo deshebrada", 0.100, "kg"),
                    AdminRecetaIngredienteAdapter.RecetaIngredienteUi(4, 4, "Queso fresco rallado", 0.040, "kg")
                )
            )
            2 -> ingredientesAsignados.addAll(
                listOf(
                    AdminRecetaIngredienteAdapter.RecetaIngredienteUi(5, 5, "Pasta de mole poblano", 0.080, "kg"),
                    AdminRecetaIngredienteAdapter.RecetaIngredienteUi(6, 3, "Pechuga de pollo deshebrada", 0.180, "kg"),
                    AdminRecetaIngredienteAdapter.RecetaIngredienteUi(7, 6, "Arroz blanco grano largo", 0.100, "kg")
                )
            )
            3 -> ingredientesAsignados.addAll(
                listOf(
                    AdminRecetaIngredienteAdapter.RecetaIngredienteUi(8, 7, "Tortilla de maíz", 3.000, "pzas"),
                    AdminRecetaIngredienteAdapter.RecetaIngredienteUi(9, 8, "Frijol negro cocido", 0.140, "kg"),
                    AdminRecetaIngredienteAdapter.RecetaIngredienteUi(10, 9, "Queso panela", 0.080, "kg")
                )
            )
            // Para platillos sin receta (ej. ID 10), la lista inicia vacía para probar el alta desde cero
        }

        refrescarVistaIngredientes()
    }
}