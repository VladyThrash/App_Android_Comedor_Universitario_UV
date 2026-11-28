package mx.uv.comedor.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import mx.uv.comedor.R
import mx.uv.comedor.databinding.FragmentAdminDashboardBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pantalla principal del módulo de Administración (`fragment_admin_dashboard.xml`).
 *
 * Presenta:
 * - Saludo institucional con fecha actual (`tvAdminDashSubtitulo`).
 * - Cuatro tarjetas KPI (`tvAdminKpiPedidosActivos`, `tvAdminKpiStockBajo`,
 *   `tvAdminKpiUsuarios` y `tvAdminKpiListos`).
 * - Resumen en tiempo real de pedidos activos (`rvAdminDashPedidos`) e insumos en alerta
 *   (`rvAdminDashStockBajo`).
 * - Chips de navegación rápida hacia todas las subsecciones administrativas.
 */
class AdminDashboardFragment : Fragment() {

    private var _binding: FragmentAdminDashboardBinding? = null
    private val binding get() = _binding!!

    private lateinit var dashPedidoAdapter: AdminDashPedidoAdapter
    private lateinit var dashStockAdapter: AdminDashStockAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarCabecera()
        configurarListasResumen()
        configurarNavegacionRapida()
        cargarDatosDashboardVistaPrevia()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    /**
     * Formatea la fecha actual en español para la cabecera del panel.
     */
    private fun configurarCabecera() {
        val formatoFecha = SimpleDateFormat("EEEE d 'de' MMMM, yyyy", Locale("es", "MX"))
        val fechaCapitalizada = formatoFecha.format(Date()).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale("es", "MX")) else it.toString()
        }
        binding.tvAdminDashSubtitulo.text = "Bienvenido, Administración UV — $fechaCapitalizada"
    }

    /**
     * Inicializa los RecyclerViews de pedidos activos e inventario en alerta.
     */
    private fun configurarListasResumen() {
        dashPedidoAdapter = AdminDashPedidoAdapter {
            navegarA(R.id.nav_empleado_pos)
        }
        binding.rvAdminDashPedidos.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = dashPedidoAdapter
        }

        dashStockAdapter = AdminDashStockAdapter {
            navegarA(R.id.nav_admin_inventario)
        }
        binding.rvAdminDashStockBajo.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = dashStockAdapter
        }
    }

    /**
     * Conecta los botones de sección y los 7 chips de accesos rápidos con NavController.
     */
    private fun configurarNavegacionRapida() {
        binding.btnAdminDashVerPedidos.setOnClickListener {
            navegarA(R.id.nav_empleado_pos)
        }
        binding.btnAdminDashVerInventario.setOnClickListener {
            navegarA(R.id.nav_admin_inventario)
        }

        binding.chipAccesoMenu.setOnClickListener {
            navegarA(R.id.nav_admin_menu)
        }
        binding.chipAccesoMenuSemanal.setOnClickListener {
            navegarA(R.id.nav_admin_menu_semanal)
        }
        binding.chipAccesoRecetas.setOnClickListener {
            navegarA(R.id.nav_admin_recetas_lista)
        }
        binding.chipAccesoUsuarios.setOnClickListener {
            navegarA(R.id.nav_admin_usuarios)
        }
        binding.chipAccesoBecados.setOnClickListener {
            navegarA(R.id.nav_admin_becados)
        }
        binding.chipAccesoInventario.setOnClickListener {
            navegarA(R.id.nav_admin_inventario)
        }
        binding.chipAccesoCalificaciones.setOnClickListener {
            navegarA(R.id.nav_admin_calificaciones)
        }
    }

    private fun navegarA(destinationId: Int) {
        runCatching {
            findNavController().navigate(destinationId)
        }
    }

    /**
     * Puebla los indicadores KPI y las tarjetas de resumen con datos semilla temporales.
     */
    private fun cargarDatosDashboardVistaPrevia() {
        val pedidosActivos = listOf(
            AdminDashPedidoAdapter.DashPedidoUi(
                idPedido = 104,
                folio = "UV-2026-0104",
                detalleResumen = "Vladimir Yepez · 2 platillos · 13:15",
                estado = "LISTO"
            ),
            AdminDashPedidoAdapter.DashPedidoUi(
                idPedido = 105,
                folio = "UV-2026-0105",
                detalleResumen = "Juan Pablo Salas · 1 platillo · 13:22",
                estado = "PREPARANDO"
            ),
            AdminDashPedidoAdapter.DashPedidoUi(
                idPedido = 106,
                folio = "UV-2026-0106",
                detalleResumen = "Mariana Ríos · 3 platillos · 13:28",
                estado = "PENDIENTE"
            )
        )

        val alertasStock = listOf(
            AdminDashStockAdapter.DashStockUi(
                idIngrediente = 2,
                nombre = "Totopos de maíz",
                stockActual = 3.20,
                stockMinimo = 4.00,
                unidadMedida = "kg"
            ),
            AdminDashStockAdapter.DashStockUi(
                idIngrediente = 4,
                nombre = "Tomatillo verde fresco",
                stockActual = 0.00,
                stockMinimo = 3.50,
                unidadMedida = "kg"
            )
        )

        // Actualizar métricas KPI superiores
        binding.tvAdminKpiPedidosActivos.text = pedidosActivos.size.toString()
        binding.tvAdminKpiStockBajo.text = alertasStock.size.toString()
        binding.tvAdminKpiUsuarios.text = "148"
        binding.tvAdminKpiListos.text = pedidosActivos.count { it.estado == "LISTO" }.toString()

        // Renderizar tarjeta de pedidos activos
        if (pedidosActivos.isEmpty()) {
            binding.tvAdminDashSinPedidos.visibility = View.VISIBLE
            binding.rvAdminDashPedidos.visibility = View.GONE
        } else {
            binding.tvAdminDashSinPedidos.visibility = View.GONE
            binding.rvAdminDashPedidos.visibility = View.VISIBLE
            dashPedidoAdapter.submitList(pedidosActivos)
        }

        // Renderizar tarjeta de estado del inventario
        if (alertasStock.isEmpty()) {
            binding.layoutAdminInventarioOk.visibility = View.VISIBLE
            binding.rvAdminDashStockBajo.visibility = View.GONE
        } else {
            binding.layoutAdminInventarioOk.visibility = View.GONE
            binding.rvAdminDashStockBajo.visibility = View.VISIBLE
            dashStockAdapter.submitList(alertasStock)
        }
    }
}