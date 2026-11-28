package mx.uv.comedor.ui.empleado

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import mx.uv.comedor.MainActivity
import mx.uv.comedor.R
import mx.uv.comedor.databinding.FragmentEmpleadoDisponibilidadBinding

/**
 * Pantalla de control rápido de disponibilidad de platillos "A la carta"
 * (`fragment_empleado_disponibilidad.xml`).
 *
 * Permite al personal de cocina filtrar por nombre o categoría y activar/desactivar
 * existencias en tiempo real para sincronizar el catálogo público y el POS.
 */
class EmpleadoDisponibilidadFragment : Fragment() {

    private var _binding: FragmentEmpleadoDisponibilidadBinding? = null
    private val binding get() = _binding!!

    private lateinit var disponibilidadAdapter: DisponibilidadPlatilloAdapter
    private val catalogoCompleto =
        mutableListOf<DisponibilidadPlatilloAdapter.PlatilloDisponibilidadUi>()

    private var categoriaSeleccionada: String = CATEGORIA_TODAS

    companion object {
        const val CATEGORIA_TODAS = "TODAS"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEmpleadoDisponibilidadBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarLista()
        configurarFiltros()
        cargarCatalogoVistaPrevia()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    /**
     * Carga un nuevo listado de platillos a la carta, reconstruye los chips de categoría
     * y aplica los filtros activos.
     *
     * @param platillos Lista completa de platillos permanentes del comedor.
     */
    fun actualizarCatalogo(platillos: List<DisponibilidadPlatilloAdapter.PlatilloDisponibilidadUi>) {
        catalogoCompleto.clear()
        catalogoCompleto.addAll(platillos)
        construirChipsCategorias()
        aplicarFiltros()
    }

    private fun configurarLista() {
        disponibilidadAdapter = DisponibilidadPlatilloAdapter { item ->
            alternarDisponibilidadPlatillo(item)
        }

        binding.rvDisponibilidadPlatillos.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = disponibilidadAdapter
        }
    }

    private fun configurarFiltros() {
        binding.etBuscarDisponibilidad.doAfterTextChanged {
            aplicarFiltros()
        }

        binding.chipGroupCategoriasDisp.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: R.id.chipDispTodas
            categoriaSeleccionada = if (checkedId == R.id.chipDispTodas) {
                CATEGORIA_TODAS
            } else {
                group.findViewById<Chip>(checkedId)?.text?.toString() ?: CATEGORIA_TODAS
            }
            aplicarFiltros()
        }
    }

    private fun alternarDisponibilidadPlatillo(
        item: DisponibilidadPlatilloAdapter.PlatilloDisponibilidadUi
    ) {
        val idx = catalogoCompleto.indexOfFirst { it.idPlatillo == item.idPlatillo }
        if (idx == -1) return

        val nuevoEstado = !item.disponible
        catalogoCompleto[idx] = item.copy(disponible = nuevoEstado)
        aplicarFiltros()

        val mensaje = if (nuevoEstado) {
            "${item.nombre} marcado como DISPONIBLE"
        } else {
            "${item.nombre} marcado como AGOTADO"
        }
        val tipo = if (nuevoEstado) MainActivity.TipoMensaje.EXITO else MainActivity.TipoMensaje.AVISO
        (activity as? MainActivity)?.mostrarMensaje(mensaje, tipo)
    }

    private fun construirChipsCategorias() {
        val chipTodas = binding.chipDispTodas
        binding.chipGroupCategoriasDisp.removeAllViews()
        binding.chipGroupCategoriasDisp.addView(chipTodas)

        val categorias = catalogoCompleto
            .map { it.categoria.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        for (cat in categorias) {
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = cat
                isCheckable = true
            }
            binding.chipGroupCategoriasDisp.addView(chip)
        }
        chipTodas.isChecked = true
        categoriaSeleccionada = CATEGORIA_TODAS
    }

    private fun aplicarFiltros() {
        val consulta = binding.etBuscarDisponibilidad.text?.toString()?.trim().orEmpty()

        val filtrados = catalogoCompleto.filter { platillo ->
            val coincideTexto = consulta.isEmpty() ||
                platillo.nombre.contains(consulta, ignoreCase = true) ||
                platillo.categoria.contains(consulta, ignoreCase = true)

            val coincideCategoria = categoriaSeleccionada == CATEGORIA_TODAS ||
                platillo.categoria.equals(categoriaSeleccionada, ignoreCase = true)

            coincideTexto && coincideCategoria
        }

        if (filtrados.isEmpty()) {
            binding.tvDispSinResultados.visibility = View.VISIBLE
            binding.rvDisponibilidadPlatillos.visibility = View.GONE
        } else {
            binding.tvDispSinResultados.visibility = View.GONE
            binding.rvDisponibilidadPlatillos.visibility = View.VISIBLE
            disponibilidadAdapter.submitList(filtrados)
        }
    }

    private fun cargarCatalogoVistaPrevia() {
        val muestra = listOf(
            DisponibilidadPlatilloAdapter.PlatilloDisponibilidadUi(
                idPlatillo = 10,
                nombre = "Club Sándwich Universitario",
                categoria = "Snacks",
                precio = 48.0,
                disponible = true
            ),
            DisponibilidadPlatilloAdapter.PlatilloDisponibilidadUi(
                idPlatillo = 11,
                nombre = "Agua de Jamaica Natural 500ml",
                categoria = "Bebidas",
                precio = 14.0,
                disponible = true
            ),
            DisponibilidadPlatilloAdapter.PlatilloDisponibilidadUi(
                idPlatillo = 12,
                nombre = "Molletes con Pico de Gallo",
                categoria = "Antojitos",
                precio = 28.0,
                disponible = false
            ),
            DisponibilidadPlatilloAdapter.PlatilloDisponibilidadUi(
                idPlatillo = 13,
                nombre = "Ensalada César con Pollo",
                categoria = "Plato Fuerte",
                precio = 52.0,
                disponible = true
            )
        )
        actualizarCatalogo(muestra)
    }
}