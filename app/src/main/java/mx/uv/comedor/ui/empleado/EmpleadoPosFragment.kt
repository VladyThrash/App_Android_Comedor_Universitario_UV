package mx.uv.comedor.ui.empleado

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.chip.Chip
import com.google.android.material.tabs.TabLayout
import mx.uv.comedor.MainActivity
import mx.uv.comedor.R
import mx.uv.comedor.databinding.FragmentEmpleadoPosBinding
import mx.uv.comedor.ui.comensal.CarritoItemAdapter
import java.util.Locale

/**
 * Pantalla de Punto de Venta (POS) en mostrador (`fragment_empleado_pos.xml`).
 *
 * Permite alternar entre **Menú del Día** y **A la Carta**, filtrar platillos disponibles,
 * agregar partidas con un toque, monitorear el total en la barra inferior persistente y abrir
 * el detalle de cobro en [PosCarritoBottomSheet].
 */
class EmpleadoPosFragment : Fragment(), PosCarritoBottomSheet.PosVentaHost {

    private var _binding: FragmentEmpleadoPosBinding? = null
    private val binding get() = _binding!!

    private lateinit var posPlatilloAdapter: PosPlatilloAdapter

    private val catalogoPos = mutableListOf<PosPlatilloAdapter.PosPlatilloUi>()
    private val ventaActual = mutableListOf<CarritoItemAdapter.CarritoItemUi>()
    private var clienteAsociado: PosCarritoBottomSheet.ClientePosUi? = null

    private var mostrandoCarta: Boolean = false
    private var categoriaCartaSeleccionada: String = CATEGORIA_TODAS

    companion object {
        private const val CATEGORIA_TODAS = "TODAS"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEmpleadoPosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvPosCajeroSubtitulo.text = "Atendido por Personal de Caja UV"

        configurarGridCatalogo()
        configurarPestanasYBuscador()
        cargarCatalogoVistaPrevia()
        actualizarBarraVentaActual()

        binding.btnAbrirVentaActualPos.setOnClickListener {
            abrirModalVentaActual()
        }
        binding.cardPosBarraVentaActual.setOnClickListener {
            abrirModalVentaActual()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    // =========================================================================
    // Implementación de PosCarritoBottomSheet.PosVentaHost
    // =========================================================================

    override fun obtenerArticulosVenta(): MutableList<CarritoItemAdapter.CarritoItemUi> = ventaActual

    override fun obtenerClienteAsociado(): PosCarritoBottomSheet.ClientePosUi? = clienteAsociado

    override fun establecerClienteAsociado(cliente: PosCarritoBottomSheet.ClientePosUi?) {
        clienteAsociado = cliente
    }

    override fun notificarCambioEnVenta() {
        actualizarBarraVentaActual()
    }

    override fun finalizarVentaPos(metodoPago: String, totalCobrado: Double) {
        // Descontar cupo de platillos del menú del día vendidos
        for (partida in ventaActual) {
            val idx = catalogoPos.indexOfFirst { it.idPlatillo == partida.idPlatillo }
            if (idx != -1 && catalogoPos[idx].cupoRestante != null) {
                val nuevoCupo = (catalogoPos[idx].cupoRestante!! - partida.cantidad).coerceAtLeast(0)
                catalogoPos[idx] = catalogoPos[idx].copy(
                    cupoRestante = nuevoCupo,
                    disponible = nuevoCupo > 0
                )
            }
        }

        ventaActual.clear()
        clienteAsociado = null
        actualizarBarraVentaActual()
        aplicarFiltrosCatalogo()

        if (metodoPago != "EFECTIVO") {
            (activity as? MainActivity)?.mostrarMensaje(
                String.format(Locale.US, "Venta cobrada (%s): $%.2f", metodoPago, totalCobrado),
                MainActivity.TipoMensaje.EXITO
            )
        }
    }

    // =========================================================================
    // Configuración de catálogo y controles POS
    // =========================================================================

    private fun configurarGridCatalogo() {
        posPlatilloAdapter = PosPlatilloAdapter { platillo ->
            agregarPlatilloAVenta(platillo)
        }

        binding.rvPosPlatillos.apply {
            layoutManager = GridLayoutManager(requireContext(), 2)
            adapter = posPlatilloAdapter
        }
    }

    private fun configurarPestanasYBuscador() {
        binding.tabLayoutPosCatalogo.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                mostrandoCarta = (tab?.position ?: 0) == 1
                binding.cardPosBuscador.visibility = if (mostrandoCarta) View.VISIBLE else View.GONE
                aplicarFiltrosCatalogo()
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) = Unit
            override fun onTabReselected(tab: TabLayout.Tab?) = Unit
        })

        binding.etPosBuscarPlatillo.doAfterTextChanged {
            aplicarFiltrosCatalogo()
        }

        binding.chipGroupPosCategorias.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: R.id.chipPosTodas
            categoriaCartaSeleccionada = if (checkedId == R.id.chipPosTodas) {
                CATEGORIA_TODAS
            } else {
                group.findViewById<Chip>(checkedId)?.text?.toString() ?: CATEGORIA_TODAS
            }
            aplicarFiltrosCatalogo()
        }
    }

    private fun agregarPlatilloAVenta(platillo: PosPlatilloAdapter.PosPlatilloUi) {
        binding.tvPosAlertaError.visibility = View.GONE
        val idx = ventaActual.indexOfFirst { it.idPlatillo == platillo.idPlatillo }
        val cantidadEnCarrito = if (idx != -1) ventaActual[idx].cantidad else 0
        val cupoDisponible = platillo.cupoRestante

        if (cupoDisponible != null && cantidadEnCarrito + 1 > cupoDisponible) {
            binding.tvPosAlertaError.visibility = View.VISIBLE
            binding.tvPosAlertaError.text =
                "Solo hay $cupoDisponible ración(es) disponible(s) de ${platillo.nombre}."
            return
        }

        if (idx != -1) {
            ventaActual[idx] = ventaActual[idx].copy(cantidad = cantidadEnCarrito + 1)
        } else {
            ventaActual.add(
                CarritoItemAdapter.CarritoItemUi(
                    idPlatillo = platillo.idPlatillo,
                    nombre = platillo.nombre,
                    precioUnitario = platillo.precio,
                    cantidad = 1,
                    cubiertoPorBeca = platillo.esMenuDelDia
                )
            )
        }

        actualizarBarraVentaActual()
    }

    private fun actualizarBarraVentaActual() {
        val totalPiezas = ventaActual.sumOf { it.cantidad }
        val totalMonto = ventaActual.sumOf { it.precioUnitario * it.cantidad }

        binding.tvPosBarraResumenArticulos.text = if (totalPiezas == 1) {
            "Venta actual · 1 artículo"
        } else {
            "Venta actual · $totalPiezas artículos"
        }
        binding.tvPosBarraTotal.text = String.format(Locale.US, "$%.2f", totalMonto)
    }

    private fun abrirModalVentaActual() {
        if (childFragmentManager.findFragmentByTag(PosCarritoBottomSheet.TAG) != null) return
        PosCarritoBottomSheet().show(childFragmentManager, PosCarritoBottomSheet.TAG)
    }

    private fun construirChipsCategoriasCarta() {
        val chipTodas = binding.chipPosTodas
        binding.chipGroupPosCategorias.removeAllViews()
        binding.chipGroupPosCategorias.addView(chipTodas)

        val categorias = catalogoPos
            .filter { !it.esMenuDelDia }
            .map { it.categoria.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        for (cat in categorias) {
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = cat
                isCheckable = true
            }
            binding.chipGroupPosCategorias.addView(chip)
        }
        chipTodas.isChecked = true
        categoriaCartaSeleccionada = CATEGORIA_TODAS
    }

    private fun aplicarFiltrosCatalogo() {
        val consulta = binding.etPosBuscarPlatillo.text?.toString()?.trim().orEmpty()

        val filtrados = catalogoPos.filter { item ->
            if (!mostrandoCarta) {
                item.esMenuDelDia
            } else {
                val coincideTab = !item.esMenuDelDia
                val coincideTexto = consulta.isEmpty() ||
                    item.nombre.contains(consulta, ignoreCase = true)
                val coincideCategoria = categoriaCartaSeleccionada == CATEGORIA_TODAS ||
                    item.categoria.equals(categoriaCartaSeleccionada, ignoreCase = true)
                coincideTab && coincideTexto && coincideCategoria
            }
        }

        if (filtrados.isEmpty()) {
            binding.tvPosSinResultados.visibility = View.VISIBLE
            binding.rvPosPlatillos.visibility = View.GONE
        } else {
            binding.tvPosSinResultados.visibility = View.GONE
            binding.rvPosPlatillos.visibility = View.VISIBLE
            posPlatilloAdapter.submitList(filtrados)
        }
    }

    private fun cargarCatalogoVistaPrevia() {
        catalogoPos.clear()
        catalogoPos.addAll(
            listOf(
                PosPlatilloAdapter.PosPlatilloUi(
                    idPlatillo = 1,
                    nombre = "Chilaquiles Verdes con Pollo",
                    categoria = "Desayuno",
                    precio = 35.0,
                    esMenuDelDia = true,
                    disponible = true,
                    cupoRestante = 14
                ),
                PosPlatilloAdapter.PosPlatilloUi(
                    idPlatillo = 2,
                    nombre = "Mole Poblano con Arroz",
                    categoria = "Comida",
                    precio = 38.0,
                    esMenuDelDia = true,
                    disponible = true,
                    cupoRestante = 4
                ),
                PosPlatilloAdapter.PosPlatilloUi(
                    idPlatillo = 3,
                    nombre = "Enfrijoladas Vegetarianas",
                    categoria = "Comida",
                    precio = 35.0,
                    esMenuDelDia = true,
                    disponible = false,
                    cupoRestante = 0
                ),
                PosPlatilloAdapter.PosPlatilloUi(
                    idPlatillo = 10,
                    nombre = "Club Sándwich Universitario",
                    categoria = "Snacks",
                    precio = 48.0,
                    esMenuDelDia = false,
                    disponible = true
                ),
                PosPlatilloAdapter.PosPlatilloUi(
                    idPlatillo = 11,
                    nombre = "Agua de Jamaica Natural 500ml",
                    categoria = "Bebidas",
                    precio = 14.0,
                    esMenuDelDia = false,
                    disponible = true
                ),
                PosPlatilloAdapter.PosPlatilloUi(
                    idPlatillo = 12,
                    nombre = "Molletes con Pico de Gallo",
                    categoria = "Antojitos",
                    precio = 28.0,
                    esMenuDelDia = false,
                    disponible = true
                )
            )
        )
        construirChipsCategoriasCarta()
        aplicarFiltrosCatalogo()
    }
}