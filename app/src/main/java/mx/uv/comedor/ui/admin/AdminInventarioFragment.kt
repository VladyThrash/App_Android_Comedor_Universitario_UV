package mx.uv.comedor.ui.admin

import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayout
import mx.uv.comedor.MainActivity
import mx.uv.comedor.databinding.DialogAdminMovimientoStockBinding
import mx.uv.comedor.databinding.DialogAdminNuevoIngredienteBinding
import mx.uv.comedor.databinding.FragmentAdminInventarioBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pantalla administrativa de control de almacén e inventario (`fragment_admin_inventario.xml`).
 *
 * Permite al administrador:
 * - Alternar entre el catálogo de **Ingredientes** y la bitácora de **Movimientos** mediante `tabLayoutInventario`.
 * - Dar de alta nuevos insumos inflando `dialog_admin_nuevo_ingrediente.xml` desde `btnAbrirModalNuevoIngrediente`.
 * - Registrar entradas (`Entrada (sumar stock)`) o salidas/mermas (`Salida / Merma (restar stock)`)
 *   inflando `dialog_admin_movimiento_stock.xml`, actualizando existencias y asentando la bitácora.
 * - Configurar el umbral mínimo de alerta para cada ingrediente.
 */
class AdminInventarioFragment : Fragment() {

    // Referencia nullable al binding de la vista; se nulifica en onDestroyView para evitar memory leaks
    private var _binding: FragmentAdminInventarioBinding? = null
    private val binding get() = _binding!!

    // Adaptadores independientes que comparten el RecyclerView `rvAdminIngredientes` según la pestaña activa
    private lateinit var ingredienteAdapter: AdminIngredienteAdapter
    private lateinit var movimientoAdapter: AdminMovimientoInventarioAdapter

    // Colecciones en memoria con el inventario actual y el historial cronológico de movimientos
    private val listaIngredientes = mutableListOf<AdminIngredienteAdapter.IngredienteInventarioUi>()
    private val historialMovimientos =
        mutableListOf<AdminMovimientoInventarioAdapter.MovimientoInventarioUi>()

    // Índice de la pestaña seleccionada en `tabLayoutInventario` (0 = Ingredientes, 1 = Movimientos)
    private var tabActivaIndex: Int = 0

    // Contadores autoincrementales locales para registros creados en modo prototipo
    private var siguienteIdIngrediente: Int = 100
    private var siguienteIdMovimiento: Int = 500

    companion object {
        // Unidades de medida estandarizadas soportadas en el desplegable `actvNuevoIngUnidad`
        private val UNIDADES_MEDIDA = listOf("kg", "L", "pzas")

        // Opciones del selector `actvMovModalTipo` en `dialog_admin_movimiento_stock.xml`
        private const val OPCION_MOV_ENTRADA = "Entrada (sumar stock)"
        private const val OPCION_MOV_SALIDA = "Salida / Merma (restar stock)"
        private val OPCIONES_MOVIMIENTO = listOf(OPCION_MOV_ENTRADA, OPCION_MOV_SALIDA)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflar el layout XML `fragment_admin_inventario.xml` mediante ViewBinding
        _binding = FragmentAdminInventarioBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Inicializar los adaptadores de Ingredientes y Movimientos
        configurarAdaptadoresYLista()

        // 2. Configurar cambio de pestañas y botón de alta de nuevo ingrediente
        configurarPestanasYAcciones()

        // 3. Cargar datos semilla temporales de almacén y movimientos
        cargarInventarioVistaPrevia()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Liberar la referencia al binding cuando se destruye la vista
        _binding = null
    }

    /**
     * Inicializa [AdminIngredienteAdapter] y [AdminMovimientoInventarioAdapter] y configura
     * el [LinearLayoutManager] sobre `rvAdminIngredientes`.
     */
    private fun configurarAdaptadoresYLista() {
        ingredienteAdapter = AdminIngredienteAdapter(
            onRegistrarEntradaClick = { ingrediente ->
                mostrarDialogoMovimientoStock(ingrediente, preseleccionarEntrada = true)
            },
            onRegistrarSalidaClick = { ingrediente ->
                mostrarDialogoMovimientoStock(ingrediente, preseleccionarEntrada = false)
            },
            onEditarMinimoClick = { ingrediente ->
                mostrarDialogoEditarStockMinimo(ingrediente)
            }
        )

        movimientoAdapter = AdminMovimientoInventarioAdapter()

        binding.rvAdminIngredientes.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = ingredienteAdapter
        }
    }

    /**
     * Conecta `tabLayoutInventario` para alternar entre ingredientes y bitácora,
     * y vincula `btnAbrirModalNuevoIngrediente` para desplegar `dialog_admin_nuevo_ingrediente.xml`.
     */
    private fun configurarPestanasYAcciones() {
        binding.tabLayoutInventario.addOnTabSelectedListener(
            object : TabLayout.OnTabSelectedListener {
                override fun onTabSelected(tab: TabLayout.Tab?) {
                    ocultarBannersAlerta()
                    tabActivaIndex = tab?.position ?: 0
                    refrescarVistaSegunPestana()
                }

                override fun onTabUnselected(tab: TabLayout.Tab?) = Unit
                override fun onTabReselected(tab: TabLayout.Tab?) = Unit
            }
        )

        binding.btnAbrirModalNuevoIngrediente.setOnClickListener {
            ocultarBannersAlerta()
            mostrarDialogoNuevoIngrediente()
        }
    }

    /**
     * Infla `dialog_admin_nuevo_ingrediente.xml` mediante [DialogAdminNuevoIngredienteBinding],
     * valida los campos obligatorios (`etNuevoIngNombre`, `actvNuevoIngUnidad`, `etNuevoIngStockMinimo`,
     * `etNuevoIngPrecio`) y crea el nuevo insumo junto con su asiento inicial en bitácora.
     */
    private fun mostrarDialogoNuevoIngrediente() {
        val dialogBinding = DialogAdminNuevoIngredienteBinding.inflate(layoutInflater)

        // Configurar el selector desplegable de unidades de medida
        val unidadAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            UNIDADES_MEDIDA
        )
        dialogBinding.actvNuevoIngUnidad.setAdapter(unidadAdapter)
        dialogBinding.actvNuevoIngUnidad.setText("kg", false)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.btnCancelarNuevoIngrediente.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnGuardarNuevoIngrediente.setOnClickListener {
            // Limpiar errores previos en los controles del modal
            dialogBinding.etNuevoIngNombre.error = null
            dialogBinding.actvNuevoIngUnidad.error = null
            dialogBinding.etNuevoIngStockInicial.error = null
            dialogBinding.etNuevoIngStockMinimo.error = null
            dialogBinding.etNuevoIngPrecio.error = null

            val nombre = dialogBinding.etNuevoIngNombre.text?.toString()?.trim().orEmpty()
            val descripcion = dialogBinding.etNuevoIngDesc.text?.toString()?.trim().orEmpty()
            val unidad = dialogBinding.actvNuevoIngUnidad.text?.toString()?.trim().orEmpty()
            val categoria = dialogBinding.etNuevoIngCategoria.text?.toString()?.trim().orEmpty()
            val stockInicialStr = dialogBinding.etNuevoIngStockInicial.text?.toString()?.trim().orEmpty()
            val stockMinimo = dialogBinding.etNuevoIngStockMinimo.text?.toString()?.toDoubleOrNull()
            val precioUnitario = dialogBinding.etNuevoIngPrecio.text?.toString()?.toDoubleOrNull()
            val proveedor = dialogBinding.etNuevoIngProveedor.text?.toString()?.trim().orEmpty()

            // 1. Validar campos obligatorios marcados con (*)
            if (nombre.length < 2) {
                dialogBinding.etNuevoIngNombre.error = "Ingresa el nombre del ingrediente"
                return@setOnClickListener
            }
            if (unidad !in UNIDADES_MEDIDA) {
                dialogBinding.actvNuevoIngUnidad.error = "Selecciona una unidad válida"
                return@setOnClickListener
            }
            if (stockMinimo == null || stockMinimo < 0.0) {
                dialogBinding.etNuevoIngStockMinimo.error = "Ingresa un mínimo válido (>= 0)"
                return@setOnClickListener
            }
            if (precioUnitario == null || precioUnitario < 0.0) {
                dialogBinding.etNuevoIngPrecio.error = "Ingresa el precio unitario (>= 0)"
                return@setOnClickListener
            }

            val stockInicial = if (stockInicialStr.isEmpty()) {
                0.0
            } else {
                stockInicialStr.toDoubleOrNull() ?: run {
                    dialogBinding.etNuevoIngStockInicial.error = "Cantidad decimal inválida"
                    return@setOnClickListener
                }
            }
            if (stockInicial < 0.0) {
                dialogBinding.etNuevoIngStockInicial.error = "El stock inicial no puede ser negativo"
                return@setOnClickListener
            }

            // 2. Evitar duplicados por nombre en el catálogo
            if (listaIngredientes.any { it.nombre.equals(nombre, ignoreCase = true) }) {
                dialogBinding.etNuevoIngNombre.error = "Este ingrediente ya existe en inventario"
                return@setOnClickListener
            }

            // 3. Insertar ingrediente al inicio del catálogo
            val nuevoIngrediente = AdminIngredienteAdapter.IngredienteInventarioUi(
                idIngrediente = siguienteIdIngrediente++,
                nombre = nombre,
                unidadMedida = unidad,
                stockActual = stockInicial,
                stockMinimo = stockMinimo,
                costoUnitario = precioUnitario
            )
            listaIngredientes.add(0, nuevoIngrediente)

            // 4. Registrar movimiento inicial en bitácora si arrancó con existencia > 0
            if (stockInicial > 0.0) {
                val detallesAlta = buildList {
                    add("Alta inicial de inventario")
                    if (categoria.isNotEmpty()) add("Cat: $categoria")
                    if (proveedor.isNotEmpty()) add("Prov: $proveedor")
                    if (descripcion.isNotEmpty()) add(descripcion)
                }.joinToString(" · ")

                registrarAsientoBitacora(
                    tipo = AdminMovimientoInventarioAdapter.TIPO_ENTRADA,
                    nombreIngrediente = nombre,
                    cantidadDelta = stockInicial,
                    unidadMedida = unidad,
                    motivo = detallesAlta
                )
            }

            dialog.dismiss()
            refrescarVistaSegunPestana()

            val mensaje = "Ingrediente \"$nombre\" creado correctamente."
            mostrarBannerExito(mensaje)
            (activity as? MainActivity)?.mostrarMensaje(mensaje, MainActivity.TipoMensaje.EXITO)
        }

        dialog.show()
    }

    /**
     * Infla `dialog_admin_movimiento_stock.xml` mediante [DialogAdminMovimientoStockBinding]
     * para registrar una entrada de compra o una salida/merma sobre [ingrediente].
     *
     * @param ingrediente Insumo seleccionado.
     * @param preseleccionarEntrada `true` para abrir preseleccionado en Entrada; `false` en Salida/Merma.
     */
    private fun mostrarDialogoMovimientoStock(
        ingrediente: AdminIngredienteAdapter.IngredienteInventarioUi,
        preseleccionarEntrada: Boolean
    ) {
        val dialogBinding = DialogAdminMovimientoStockBinding.inflate(layoutInflater)

        // Poblar cabecera informativa y unidad bloqueada del insumo
        dialogBinding.tvMovModalIngredienteNombre.text = String.format(
            Locale.US,
            "%s · Existencia actual: %.3f %s",
            ingrediente.nombre,
            ingrediente.stockActual,
            ingrediente.unidadMedida
        )
        dialogBinding.etMovModalUnidad.setText(ingrediente.unidadMedida)

        // Configurar desplegable de tipo de movimiento
        val tipoAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            OPCIONES_MOVIMIENTO
        )
        dialogBinding.actvMovModalTipo.setAdapter(tipoAdapter)
        dialogBinding.actvMovModalTipo.setText(
            if (preseleccionarEntrada) OPCION_MOV_ENTRADA else OPCION_MOV_SALIDA,
            false
        )

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.btnCancelarMovModal.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnConfirmarMovModal.setOnClickListener {
            dialogBinding.etMovModalCantidad.error = null

            val tipoSeleccionado = dialogBinding.actvMovModalTipo.text?.toString()?.trim().orEmpty()
            val esEntrada = tipoSeleccionado == OPCION_MOV_ENTRADA
            val cantidad = dialogBinding.etMovModalCantidad.text?.toString()?.toDoubleOrNull()

            // 1. Validar cantidad estrictamente positiva
            if (cantidad == null || cantidad <= 0.0) {
                dialogBinding.etMovModalCantidad.error = "Ingresa una cantidad mayor a 0"
                return@setOnClickListener
            }

            // 2. Evitar saldos negativos en salidas o mermas
            if (!esEntrada && cantidad > ingrediente.stockActual) {
                dialogBinding.etMovModalCantidad.error = String.format(
                    Locale.US,
                    "Máximo disponible: %.3f %s",
                    ingrediente.stockActual,
                    ingrediente.unidadMedida
                )
                return@setOnClickListener
            }

            val motivoTexto = dialogBinding.etMovModalMotivo.text?.toString()?.trim()
                .takeUnless { it.isNullOrEmpty() }
                ?: if (esEntrada) "Reabastecimiento de almacén" else "Ajuste / merma operativa"

            val nuevoStock = if (esEntrada) {
                ingrediente.stockActual + cantidad
            } else {
                (ingrediente.stockActual - cantidad).coerceAtLeast(0.0)
            }

            // 3. Actualizar existencia en la lista maestra de ingredientes
            val idx = listaIngredientes.indexOfFirst { it.idIngrediente == ingrediente.idIngrediente }
            if (idx != -1) {
                listaIngredientes[idx] = ingrediente.copy(stockActual = nuevoStock)
            }

            // 4. Registrar asiento cronológico en la bitácora de movimientos
            registrarAsientoBitacora(
                tipo = if (esEntrada) {
                    AdminMovimientoInventarioAdapter.TIPO_ENTRADA
                } else {
                    AdminMovimientoInventarioAdapter.TIPO_MERMA
                },
                nombreIngrediente = ingrediente.nombre,
                cantidadDelta = cantidad,
                unidadMedida = ingrediente.unidadMedida,
                motivo = motivoTexto
            )

            dialog.dismiss()
            refrescarVistaSegunPestana()

            val accionStr = if (esEntrada) "Entrada" else "Salida"
            val mensaje = String.format(
                Locale.US,
                "%s de %.3f %s registrada para %s.",
                accionStr,
                cantidad,
                ingrediente.unidadMedida,
                ingrediente.nombre
            )
            mostrarBannerExito(mensaje)
            (activity as? MainActivity)?.mostrarMensaje(mensaje, MainActivity.TipoMensaje.EXITO)
        }

        dialog.show()
    }

    /**
     * Abre un modal para modificar el umbral de alerta (`stockMinimo`) de un ingrediente.
     *
     * @param ingrediente Insumo cuyo mínimo se actualizará.
     */
    private fun mostrarDialogoEditarStockMinimo(
        ingrediente: AdminIngredienteAdapter.IngredienteInventarioUi
    ) {
        val contexto = requireContext()
        val densidad = resources.displayMetrics.density
        val paddingPx = (20 * densidad).toInt()

        val contenedor = LinearLayout(contexto).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(paddingPx, (12 * densidad).toInt(), paddingPx, 0)
        }

        val etNuevoMinimo = EditText(contexto).apply {
            hint = "Nuevo stock mínimo (${ingrediente.unidadMedida})"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(String.format(Locale.US, "%.3f", ingrediente.stockMinimo))
            selectAll()
        }
        contenedor.addView(etNuevoMinimo)

        MaterialAlertDialogBuilder(contexto)
            .setTitle("Stock mínimo · ${ingrediente.nombre}")
            .setView(contenedor)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Actualizar") { _, _ ->
                val nuevoMinimo = etNuevoMinimo.text?.toString()?.toDoubleOrNull()
                if (nuevoMinimo == null || nuevoMinimo < 0.0) {
                    mostrarBannerError("Ingresa un umbral mínimo válido mayor o igual a 0.")
                    return@setPositiveButton
                }

                val idx = listaIngredientes.indexOfFirst { it.idIngrediente == ingrediente.idIngrediente }
                if (idx != -1) {
                    listaIngredientes[idx] = ingrediente.copy(stockMinimo = nuevoMinimo)
                    refrescarVistaSegunPestana()
                    val mensaje = String.format(
                        Locale.US,
                        "Mínimo de %s actualizado a %.3f %s.",
                        ingrediente.nombre,
                        nuevoMinimo,
                        ingrediente.unidadMedida
                    )
                    mostrarBannerExito(mensaje)
                    (activity as? MainActivity)?.mostrarMensaje(mensaje, MainActivity.TipoMensaje.EXITO)
                }
            }
            .show()
    }

    /**
     * Inserta un nuevo registro al principio de [historialMovimientos] con la fecha y hora actuales.
     */
    private fun registrarAsientoBitacora(
        tipo: String,
        nombreIngrediente: String,
        cantidadDelta: Double,
        unidadMedida: String,
        motivo: String
    ) {
        val formatoFecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        historialMovimientos.add(
            0,
            AdminMovimientoInventarioAdapter.MovimientoInventarioUi(
                idMovimiento = siguienteIdMovimiento++,
                tipo = tipo,
                nombreIngrediente = nombreIngrediente,
                cantidadDelta = cantidadDelta,
                unidadMedida = unidadMedida,
                motivo = motivo,
                fechaHora = formatoFecha.format(Date())
            )
        )
    }

    /**
     * Sincroniza el subtítulo superior, el adaptador activo en `rvAdminIngredientes`
     * y el mensaje de estado vacío según la pestaña seleccionada (0 = Ingredientes, 1 = Movimientos).
     */
    private fun refrescarVistaSegunPestana() {
        val enAlerta = listaIngredientes.count { it.stockActual <= it.stockMinimo }
        binding.tvInventarioSubtitulo.text =
            "${listaIngredientes.size} ingredientes registrados · $enAlerta en alerta"

        if (tabActivaIndex == 0) {
            if (binding.rvAdminIngredientes.adapter !== ingredienteAdapter) {
                binding.rvAdminIngredientes.adapter = ingredienteAdapter
            }

            if (listaIngredientes.isEmpty()) {
                binding.tvInventarioVacio.text =
                    "Sin ingredientes registrados. Comienza agregando tu primer ingrediente."
                binding.tvInventarioVacio.visibility = View.VISIBLE
                binding.rvAdminIngredientes.visibility = View.GONE
            } else {
                binding.tvInventarioVacio.visibility = View.GONE
                binding.rvAdminIngredientes.visibility = View.VISIBLE
                ingredienteAdapter.submitList(listaIngredientes.toList())
            }
        } else {
            if (binding.rvAdminIngredientes.adapter !== movimientoAdapter) {
                binding.rvAdminIngredientes.adapter = movimientoAdapter
            }

            if (historialMovimientos.isEmpty()) {
                binding.tvInventarioVacio.text =
                    "Aún no hay movimientos de entrada, salida o venta registrados."
                binding.tvInventarioVacio.visibility = View.VISIBLE
                binding.rvAdminIngredientes.visibility = View.GONE
            } else {
                binding.tvInventarioVacio.visibility = View.GONE
                binding.rvAdminIngredientes.visibility = View.VISIBLE
                movimientoAdapter.submitList(historialMovimientos.toList())
            }
        }
    }

    /**
     * Muestra un mensaje de confirmación en el banner verde superior (`tvInventarioExito`).
     */
    private fun mostrarBannerExito(mensaje: String) {
        binding.tvInventarioError.visibility = View.GONE
        binding.tvInventarioExito.text = mensaje
        binding.tvInventarioExito.visibility = View.VISIBLE
    }

    /**
     * Muestra un mensaje de validación en el banner rojo superior (`tvInventarioError`).
     */
    private fun mostrarBannerError(mensaje: String) {
        binding.tvInventarioExito.visibility = View.GONE
        binding.tvInventarioError.text = mensaje
        binding.tvInventarioError.visibility = View.VISIBLE
    }

    /**
     * Oculta ambos banners superiores de alerta.
     */
    private fun ocultarBannersAlerta() {
        binding.tvInventarioExito.visibility = View.GONE
        binding.tvInventarioError.visibility = View.GONE
    }

    /**
     * Carga datos semilla temporales para previsualizar el almacén y su bitácora de movimientos.
     * En producción se reemplazará por la consulta al ViewModel/Repository del módulo.
     */
    private fun cargarInventarioVistaPrevia() {
        listaIngredientes.clear()
        listaIngredientes.addAll(
            listOf(
                AdminIngredienteAdapter.IngredienteInventarioUi(
                    idIngrediente = 1,
                    nombre = "Pechuga de pollo deshebrada",
                    unidadMedida = "kg",
                    stockActual = 18.500,
                    stockMinimo = 5.000,
                    costoUnitario = 115.00
                ),
                AdminIngredienteAdapter.IngredienteInventarioUi(
                    idIngrediente = 2,
                    nombre = "Totopos de maíz",
                    unidadMedida = "kg",
                    stockActual = 3.200,
                    stockMinimo = 4.000,
                    costoUnitario = 34.00
                ),
                AdminIngredienteAdapter.IngredienteInventarioUi(
                    idIngrediente = 3,
                    nombre = "Arroz blanco grano largo",
                    unidadMedida = "kg",
                    stockActual = 24.000,
                    stockMinimo = 6.000,
                    costoUnitario = 26.50
                ),
                AdminIngredienteAdapter.IngredienteInventarioUi(
                    idIngrediente = 4,
                    nombre = "Tomatillo verde fresco",
                    unidadMedida = "kg",
                    stockActual = 0.000,
                    stockMinimo = 3.500,
                    costoUnitario = 22.00
                ),
                AdminIngredienteAdapter.IngredienteInventarioUi(
                    idIngrediente = 5,
                    nombre = "Tortilla de maíz",
                    unidadMedida = "pzas",
                    stockActual = 320.000,
                    stockMinimo = 100.000,
                    costoUnitario = 0.90
                )
            )
        )

        historialMovimientos.clear()
        historialMovimientos.addAll(
            listOf(
                AdminMovimientoInventarioAdapter.MovimientoInventarioUi(
                    idMovimiento = 1,
                    tipo = AdminMovimientoInventarioAdapter.TIPO_VENTA,
                    nombreIngrediente = "Totopos de maíz",
                    cantidadDelta = 0.450,
                    unidadMedida = "kg",
                    motivo = "Consumo por receta · Pedido #UV-2026-0108",
                    fechaHora = "27/11/2026 14:20"
                ),
                AdminMovimientoInventarioAdapter.MovimientoInventarioUi(
                    idMovimiento = 2,
                    tipo = AdminMovimientoInventarioAdapter.TIPO_ENTRADA,
                    nombreIngrediente = "Pechuga de pollo deshebrada",
                    cantidadDelta = 15.000,
                    unidadMedida = "kg",
                    motivo = "Compra proveedor avícola · Remisión #892",
                    fechaHora = "27/11/2026 08:40"
                ),
                AdminMovimientoInventarioAdapter.MovimientoInventarioUi(
                    idMovimiento = 3,
                    tipo = AdminMovimientoInventarioAdapter.TIPO_MERMA,
                    nombreIngrediente = "Tomatillo verde fresco",
                    cantidadDelta = 1.250,
                    unidadMedida = "kg",
                    motivo = "Merma por maduración excesiva en cámara fría",
                    fechaHora = "26/11/2026 18:10"
                )
            )
        )

        refrescarVistaSegunPestana()
    }
}