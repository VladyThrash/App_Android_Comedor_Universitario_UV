package mx.uv.comedor.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.tabs.TabLayout
import mx.uv.comedor.databinding.FragmentAdminInventarioMovimientosBinding

/**
 * Pantalla dedicada al historial de movimientos de inventario (`fragment_admin_inventario_movimientos.xml`).
 *
 * Puede abrirse de forma global o filtrada para un ingrediente específico mediante
 * [ARG_ID_INGREDIENTE] y [ARG_NOMBRE_INGREDIENTE].
 */
class AdminInventarioMovimientosFragment : Fragment() {

    private var _binding: FragmentAdminInventarioMovimientosBinding? = null
    private val binding get() = _binding!!

    private lateinit var movimientoInvAdapter: AdminMovimientoInvAdapter
    private var idIngredienteFiltro: Int = -1
    private var nombreIngredienteFiltro: String? = null

    companion object {
        const val ARG_ID_INGREDIENTE = "arg_id_ingrediente"
        const val ARG_NOMBRE_INGREDIENTE = "arg_nombre_ingrediente"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let { args ->
            idIngredienteFiltro = args.getInt(ARG_ID_INGREDIENTE, -1)
            nombreIngredienteFiltro = args.getString(ARG_NOMBRE_INGREDIENTE)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminInventarioMovimientosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Personalizar título si se abrió desde un insumo en particular
        if (!nombreIngredienteFiltro.isNullOrBlank()) {
            binding.tvMovHistorialTitulo.text = "Movimientos · $nombreIngredienteFiltro"
        }

        // Configurar navegación de regreso a Inventario desde botón y pestaña 0 ("Ingredientes")
        binding.btnVolverAInventario.setOnClickListener {
            findNavController().navigateUp()
        }

        // Seleccionar por defecto la segunda pestaña ("Movimientos")
        binding.tabLayoutMovimientosInv.getTabAt(1)?.select()
        binding.tabLayoutMovimientosInv.addOnTabSelectedListener(
            object : TabLayout.OnTabSelectedListener {
                override fun onTabSelected(tab: TabLayout.Tab?) {
                    if (tab?.position == 0) {
                        findNavController().navigateUp()
                    }
                }

                override fun onTabUnselected(tab: TabLayout.Tab?) = Unit
                override fun onTabReselected(tab: TabLayout.Tab?) = Unit
            }
        )

        movimientoInvAdapter = AdminMovimientoInvAdapter()
        binding.rvAdminMovimientosInv.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = movimientoInvAdapter
        }

        cargarHistorialVistaPrevia()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun cargarHistorialVistaPrevia() {
        val todos = listOf(
            AdminMovimientoInvAdapter.MovimientoInvDetalleUi(
                idMovimiento = 1,
                tipo = "ENTRADA",
                fechaHora = "27/11/2026 11:20",
                cantidadDelta = 10.00,
                unidadMedida = "kg",
                idIngrediente = 1,
                nombreIngrediente = "Pechuga de Pollo",
                stockResultante = 18.50,
                motivo = "Compra semanal proveedor local"
            ),
            AdminMovimientoInvAdapter.MovimientoInvDetalleUi(
                idMovimiento = 2,
                tipo = "VENTA",
                fechaHora = "27/11/2026 13:15",
                cantidadDelta = 0.45,
                unidadMedida = "kg",
                idIngrediente = 2,
                nombreIngrediente = "Totopos de maíz",
                stockResultante = 3.20,
                motivo = "Descuento automático · Pedido UV-2026-0104"
            ),
            AdminMovimientoInvAdapter.MovimientoInvDetalleUi(
                idMovimiento = 3,
                tipo = "MERMA",
                fechaHora = "26/11/2026 18:10",
                cantidadDelta = 1.25,
                unidadMedida = "kg",
                idIngrediente = 4,
                nombreIngrediente = "Tomatillo verde fresco",
                stockResultante = 0.00,
                motivo = "Merma por maduración excesiva"
            )
        )

        val filtrados = if (idIngredienteFiltro > 0) {
            todos.filter { it.idIngrediente == idIngredienteFiltro }
        } else {
            todos
        }

        binding.tvMovHistorialSubtitulo.text = "Últimos ${filtrados.size} movimientos registrados"

        if (filtrados.isEmpty()) {
            binding.tvMovimientosVacio.visibility = View.VISIBLE
            binding.rvAdminMovimientosInv.visibility = View.GONE
        } else {
            binding.tvMovimientosVacio.visibility = View.GONE
            binding.rvAdminMovimientosInv.visibility = View.VISIBLE
            movimientoInvAdapter.submitList(filtrados)
        }
    }
}