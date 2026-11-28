package mx.uv.comedor.ui.comensal

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.google.android.material.tabs.TabLayout
import mx.uv.comedor.MainActivity
import mx.uv.comedor.R
import mx.uv.comedor.databinding.FragmentMenuBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pantalla principal del catálogo del Comedor UV (`fragment_menu.xml`).
 *
 * Presenta dos vistas mediante pestañas:
 * 1. **Menú del día**: dividido en secciones de Desayuno y Comida, con cobertura de beca
 *    alimenticia para estudiantes beneficiarios.
 * 2. **A la carta**: catálogo general sin cobertura de beca, con búsqueda por texto,
 *    filtro por rango de precios y chips dinámicos de categoría.
 */
class MenuFragment : Fragment() {

    private var _binding: FragmentMenuBinding? = null
    private val binding get() = _binding!!

    private lateinit var desayunoAdapter: PlatilloAdapter
    private lateinit var comidaAdapter: PlatilloAdapter
    private lateinit var cartaAdapter: PlatilloAdapter

    private val menuDiaCompleto = mutableListOf<PlatilloAdapter.PlatilloUi>()
    private val catalogoCartaCompleto = mutableListOf<PlatilloAdapter.PlatilloUi>()

    private var categoriaCartaSeleccionada: String = CATEGORIA_TODAS

    companion object {
        const val CATEGORIA_TODAS = "TODAS"
        const val TURNO_DESAYUNO = "DESAYUNO"
        const val TURNO_COMIDA = "COMIDA"
    }

    /**
     * Infla la vista del menú del comedor mediante [FragmentMenuBinding].
     *
     * @param inflater Inflador de layouts del fragmento.
     * @param container Contenedor padre en la jerarquía de vistas.
     * @param savedInstanceState Estado previo guardado si existe.
     * @return Vista raíz del catálogo de menú.
     */
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMenuBinding.inflate(inflater, container, false)
        return binding.root
    }

    /**
     * Inicializa los adaptadores de listas, las pestañas, los filtros de "A la carta"
     * y carga los datos iniciales del menú.
     *
     * @param view Vista raíz ya inflada.
     * @param savedInstanceState Estado previo guardado si existe.
     */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarRecyclerViews()
        configurarPestanas()
        configurarFiltrosCarta()
        cargarDatosVistaPrevia()
    }

    /**
     * Libera la referencia de ViewBinding al destruir la vista.
     */
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    /**
     * Muestra u oculta la tarjeta de saldo semanal de beca alimenticia.
     *
     * @param esBecado `true` si el usuario autenticado tiene rol de becado activo.
     * @param comidasDisponibles Cantidad de comidas subsidiadas restantes en la semana actual.
     */
    fun actualizarEstadoBecaSemanal(esBecado: Boolean, comidasDisponibles: Int) {
        if (esBecado) {
            binding.cardBecaSemanal.visibility = View.VISIBLE
            val etiqueta = if (comidasDisponibles == 1) "1 comida disponible" else "$comidasDisponibles comidas disponibles"
            binding.tvComidasDisponiblesBeca.text = etiqueta
        } else {
            binding.cardBecaSemanal.visibility = View.GONE
        }
    }

    /**
     * Actualiza las listas del menú del día y de platillos a la carta con datos del servidor.
     *
     * @param platillosDia Platillos programados para hoy (Desayuno y Comida).
     * @param platillosCarta Catálogo permanente disponible a la carta.
     */
    fun actualizarCatalogos(
        platillosDia: List<PlatilloAdapter.PlatilloUi>,
        platillosCarta: List<PlatilloAdapter.PlatilloUi>
    ) {
        menuDiaCompleto.clear()
        menuDiaCompleto.addAll(platillosDia)

        catalogoCartaCompleto.clear()
        // Regla de negocio: los platillos a la carta nunca están cubiertos por la beca alimentaria
        catalogoCartaCompleto.addAll(platillosCarta.map { it.copy(cubiertoPorBeca = false) })

        renderizarMenuDelDia()
        construirChipsCategoriasCarta()
        aplicarFiltrosCarta()
    }

    private fun configurarRecyclerViews() {
        val onClickDetalle: (PlatilloAdapter.PlatilloUi) -> Unit = { platillo ->
            PlatilloDetalleBottomSheet.newInstance(platillo)
                .show(parentFragmentManager, PlatilloDetalleBottomSheet.TAG)
        }

        val onAgregarRapido: (PlatilloAdapter.PlatilloUi) -> Unit = { platillo ->
            (activity as? MainActivity)?.mostrarMensaje(
                "${platillo.nombre} agregado al carrito",
                MainActivity.TipoMensaje.EXITO
            )
        }

        desayunoAdapter = PlatilloAdapter(onClickDetalle, onAgregarRapido)
        comidaAdapter = PlatilloAdapter(onClickDetalle, onAgregarRapido)
        cartaAdapter = PlatilloAdapter(onClickDetalle, onAgregarRapido)

        binding.rvDesayunos.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = desayunoAdapter
        }

        binding.rvComidas.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = comidaAdapter
        }

        binding.rvPlatillosCarta.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = cartaAdapter
        }
    }

    private fun configurarPestanas() {
        binding.tabLayoutMenu.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                val esMenuDia = (tab?.position ?: 0) == 0
                binding.panelMenuDia.visibility = if (esMenuDia) View.VISIBLE else View.GONE
                binding.panelCarta.visibility = if (esMenuDia) View.GONE else View.VISIBLE
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) = Unit
            override fun onTabReselected(tab: TabLayout.Tab?) = Unit
        })
    }

    private fun configurarFiltrosCarta() {
        binding.etFiltroBusqueda.doAfterTextChanged { aplicarFiltrosCarta() }
        binding.etFiltroPrecioMin.doAfterTextChanged { aplicarFiltrosCarta() }
        binding.etFiltroPrecioMax.doAfterTextChanged { aplicarFiltrosCarta() }

        binding.chipGroupCategorias.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: R.id.chipCategoriaTodas
            if (checkedId == R.id.chipCategoriaTodas) {
                categoriaCartaSeleccionada = CATEGORIA_TODAS
            } else {
                val chipSeleccionado = group.findViewById<Chip>(checkedId)
                categoriaCartaSeleccionada = chipSeleccionado?.text?.toString() ?: CATEGORIA_TODAS
            }
            aplicarFiltrosCarta()
        }

        binding.btnLimpiarFiltros.setOnClickListener {
            binding.etFiltroBusqueda.text?.clear()
            binding.etFiltroPrecioMin.text?.clear()
            binding.etFiltroPrecioMax.text?.clear()
            binding.chipCategoriaTodas.isChecked = true
            categoriaCartaSeleccionada = CATEGORIA_TODAS
            aplicarFiltrosCarta()
        }
    }

    private fun renderizarMenuDelDia() {
        val diaActual = SimpleDateFormat("EEEE", Locale("es", "MX"))
            .format(Date())
            .replaceFirstChar { it.uppercase() }
        binding.tvMenuSubtitulo.text = "$diaActual — ${menuDiaCompleto.size} platillos disponibles"

        if (menuDiaCompleto.isEmpty()) {
            binding.layoutSinMenuDia.visibility = View.VISIBLE
            binding.seccionDesayuno.visibility = View.GONE
            binding.seccionComida.visibility = View.GONE
            return
        }

        binding.layoutSinMenuDia.visibility = View.GONE

        val desayunos = menuDiaCompleto.filter {
            it.categoria.equals(TURNO_DESAYUNO, ignoreCase = true)
        }
        val comidas = menuDiaCompleto.filter {
            !it.categoria.equals(TURNO_DESAYUNO, ignoreCase = true)
        }

        binding.seccionDesayuno.visibility = if (desayunos.isEmpty()) View.GONE else View.VISIBLE
        binding.seccionComida.visibility = if (comidas.isEmpty()) View.GONE else View.VISIBLE

        desayunoAdapter.submitList(desayunos)
        comidaAdapter.submitList(comidas)
    }

    private fun construirChipsCategoriasCarta() {
        val chipTodas = binding.chipCategoriaTodas
        binding.chipGroupCategorias.removeAllViews()
        binding.chipGroupCategorias.addView(chipTodas)

        val categoriasUnicas = catalogoCartaCompleto
            .map { it.categoria.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        for (categoria in categoriasUnicas) {
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = categoria
                isCheckable = true
            }
            binding.chipGroupCategorias.addView(chip)
        }
        chipTodas.isChecked = true
    }

    private fun aplicarFiltrosCarta() {
        val busqueda = binding.etFiltroBusqueda.text?.toString()?.trim().orEmpty()
        val precioMin = binding.etFiltroPrecioMin.text?.toString()?.toDoubleOrNull()
        val precioMax = binding.etFiltroPrecioMax.text?.toString()?.toDoubleOrNull()

        val filtrados = catalogoCartaCompleto.filter { platillo ->
            val coincideTexto = busqueda.isEmpty() ||
                platillo.nombre.contains(busqueda, ignoreCase = true) ||
                platillo.descripcion.contains(busqueda, ignoreCase = true)

            val coincidePrecioMin = precioMin == null || platillo.precioFinal >= precioMin
            val coincidePrecioMax = precioMax == null || platillo.precioFinal <= precioMax

            val coincideCategoria = categoriaCartaSeleccionada == CATEGORIA_TODAS ||
                platillo.categoria.equals(categoriaCartaSeleccionada, ignoreCase = true)

            coincideTexto && coincidePrecioMin && coincidePrecioMax && coincideCategoria
        }

        cartaAdapter.submitList(filtrados)
        binding.tvContadorResultados.text = if (filtrados.size == 1) {
            "1 platillo"
        } else {
            "${filtrados.size} platillos"
        }
        binding.layoutVacioBusqueda.visibility = if (filtrados.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun cargarDatosVistaPrevia() {
        val muestraDia = listOf(
            PlatilloAdapter.PlatilloUi(
                idPlatillo = 1,
                nombre = "Chilaquiles Verdes con Pollo",
                descripcion = "Totopos de maíz bañados en salsa verde asada, pechuga deshebrada, crema y queso fresco.",
                categoria = TURNO_DESAYUNO,
                precioFinal = 35.0,
                tiempoPrepMin = 12,
                disponible = true,
                cubiertoPorBeca = true,
                calorias = 520,
                proteinasGr = 28.0,
                carbohidratosGr = 54.0,
                grasasGr = 19.0
            ),
            PlatilloAdapter.PlatilloUi(
                idPlatillo = 2,
                nombre = "Enfrijoladas Vegetarianas",
                descripcion = "Tortillas de maíz rellenas de panela y espinaca con salsa de frijol negro.",
                categoria = TURNO_COMIDA,
                precioFinal = 38.0,
                tiempoPrepMin = 15,
                disponible = true,
                cubiertoPorBeca = true,
                calorias = 460,
                proteinasGr = 21.0,
                carbohidratosGr = 61.0,
                grasasGr = 13.0,
                esVegetariano = true
            )
        )

        val muestraCarta = listOf(
            PlatilloAdapter.PlatilloUi(
                idPlatillo = 10,
                nombre = "Club Sándwich Universitario",
                descripcion = "Pan integral tostado con pechuga de pavo, queso panela, aguacate y guarnición de papas.",
                categoria = "Snacks",
                precioFinal = 48.0,
                tiempoPrepMin = 10,
                disponible = true,
                cubiertoPorBeca = false
            ),
            PlatilloAdapter.PlatilloUi(
                idPlatillo = 11,
                nombre = "Agua de Jamaica Natural 500ml",
                descripcion = "Infusión natural de flor de jamaica endulzada ligeramente.",
                categoria = "Bebidas",
                precioFinal = 14.0,
                tiempoPrepMin = 2,
                disponible = true,
                cubiertoPorBeca = false
            )
        )

        actualizarCatalogos(muestraDia, muestraCarta)
    }
}