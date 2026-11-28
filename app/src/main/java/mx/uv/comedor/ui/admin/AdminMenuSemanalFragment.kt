package mx.uv.comedor.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.tabs.TabLayout
import mx.uv.comedor.MainActivity
import mx.uv.comedor.databinding.FragmentAdminMenuSemanalBinding
import java.util.Locale

/**
 * Pantalla administrativa para programar la oferta semanal del comedor (`fragment_admin_menu_semanal.xml`).
 *
 * Permite seleccionar el día laboral (`Lunes` a `Viernes`) en `tabLayoutMenuSemanalDias`
 * y administrar de forma independiente los platillos y cupos de **Desayuno** y **Comida**.
 */
class AdminMenuSemanalFragment : Fragment() {

    private var _binding: FragmentAdminMenuSemanalBinding? = null
    private val binding get() = _binding!!

    private lateinit var desayunoAdapter: AdminPlatilloSemanalAdapter
    private lateinit var comidaAdapter: AdminPlatilloSemanalAdapter

    // Índice del día seleccionado (0 = Lunes .. 4 = Viernes)
    private var diaSeleccionadoIndex: Int = 0
    private var siguienteIdAsignacion: Int = 300

    // Mapas en memoria indexados por día (0..4) para Desayuno y Comida
    private val programacionDesayuno =
        mutableMapOf<Int, MutableList<AdminPlatilloSemanalAdapter.PlatilloSemanalUi>>()
    private val programacionComida =
        mutableMapOf<Int, MutableList<AdminPlatilloSemanalAdapter.PlatilloSemanalUi>>()

    // Catálogo de platillos elegibles en los desplegables
    private val catalogoPlatillos = mutableListOf<PlatilloCatalogoOption>()

    data class PlatilloCatalogoOption(
        val idPlatillo: Int,
        val nombre: String,
        val precioNormal: Double
    ) {
        override fun toString(): String = String.format(Locale.US, "%s ($%.2f)", nombre, precioNormal)
    }

    companion object {
        private val DIAS_SEMANA = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes")
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminMenuSemanalBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarListasTurnos()
        configurarPestanasDiasYFormularios()
        cargarProgramacionVistaPrevia()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun configurarListasTurnos() {
        desayunoAdapter = AdminPlatilloSemanalAdapter { asignacion ->
            quitarAsignacion(esDesayuno = true, asignacion = asignacion)
        }
        binding.rvSemanalDesayuno.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = desayunoAdapter
        }

        comidaAdapter = AdminPlatilloSemanalAdapter { asignacion ->
            quitarAsignacion(esDesayuno = false, asignacion = asignacion)
        }
        binding.rvSemanalComida.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = comidaAdapter
        }
    }

    private fun configurarPestanasDiasYFormularios() {
        binding.tabLayoutMenuSemanalDias.addOnTabSelectedListener(
            object : TabLayout.OnTabSelectedListener {
                override fun onTabSelected(tab: TabLayout.Tab?) {
                    ocultarError()
                    diaSeleccionadoIndex = tab?.position ?: 0
                    refrescarVistaDiaActual()
                }

                override fun onTabUnselected(tab: TabLayout.Tab?) = Unit
                override fun onTabReselected(tab: TabLayout.Tab?) = Unit
            }
        )

        binding.btnSemanalAgregarDesayuno.setOnClickListener {
            agregarPlatilloATurno(esDesayuno = true)
        }

        binding.btnSemanalAgregarComida.setOnClickListener {
            agregarPlatilloATurno(esDesayuno = false)
        }
    }

    /**
     * Valida la selección de platillo y el cupo decimal/entero para agregarlo al turno
     * de Desayuno o Comida del día seleccionado.
     */
    private fun agregarPlatilloATurno(esDesayuno: Boolean) {
        ocultarError()

        val actvPlatillo = if (esDesayuno) {
            binding.actvSemanalDesayunoPlatillo
        } else {
            binding.actvSemanalComidaPlatillo
        }
        val etCupo = if (esDesayuno) {
            binding.etSemanalDesayunoCupo
        } else {
            binding.etSemanalComidaCupo
        }

        actvPlatillo.error = null
        etCupo.error = null

        val textoSeleccionado = actvPlatillo.text?.toString()?.trim().orEmpty()
        val platilloElegido = catalogoPlatillos.firstOrNull {
            it.toString().equals(textoSeleccionado, ignoreCase = true)
        }
        if (platilloElegido == null) {
            actvPlatillo.error = "Selecciona un platillo válido"
            return
        }

        val cupo = etCupo.text?.toString()?.trim()?.toIntOrNull()
        if (cupo == null || cupo !in 1..500) {
            etCupo.error = "Cupo: 1 a 500"
            return
        }

        val mapaObjetivo = if (esDesayuno) programacionDesayuno else programacionComida
        val listaDia = mapaObjetivo.getOrPut(diaSeleccionadoIndex) { mutableListOf() }

        // Evitar asignar el mismo platillo dos veces en el mismo día y turno
        if (listaDia.any { it.idPlatillo == platilloElegido.idPlatillo }) {
            mostrarError(
                "\"${platilloElegido.nombre}\" ya está asignado a este turno el día ${DIAS_SEMANA[diaSeleccionadoIndex]}."
            )
            return
        }

        listaDia.add(
            AdminPlatilloSemanalAdapter.PlatilloSemanalUi(
                idAsignacion = siguienteIdAsignacion++,
                idPlatillo = platilloElegido.idPlatillo,
                nombrePlatillo = platilloElegido.nombre,
                cupoTotal = cupo,
                vendidos = 0,
                precioNormal = platilloElegido.precioNormal
            )
        )

        actvPlatillo.setText("", false)
        etCupo.setText("50")
        refrescarVistaDiaActual()

        val nombreTurno = if (esDesayuno) "desayuno" else "comida"
        (activity as? MainActivity)?.mostrarMensaje(
            "${platilloElegido.nombre} agregado a $nombreTurno (${DIAS_SEMANA[diaSeleccionadoIndex]}) con cupo de $cupo.",
            MainActivity.TipoMensaje.EXITO
        )
    }

    private fun quitarAsignacion(
        esDesayuno: Boolean,
        asignacion: AdminPlatilloSemanalAdapter.PlatilloSemanalUi
    ) {
        val mapaObjetivo = if (esDesayuno) programacionDesayuno else programacionComida
        mapaObjetivo[diaSeleccionadoIndex]?.removeAll { it.idAsignacion == asignacion.idAsignacion }
        refrescarVistaDiaActual()

        (activity as? MainActivity)?.mostrarMensaje(
            "${asignacion.nombrePlatillo} retirado de la programación.",
            MainActivity.TipoMensaje.AVISO
        )
    }

    /**
     * Actualiza títulos, contadores y listas de Desayuno y Comida para el día activo.
     */
    private fun refrescarVistaDiaActual() {
        val nombreDia = DIAS_SEMANA.getOrElse(diaSeleccionadoIndex) { "Lunes" }

        // 1. Actualizar sección Desayuno
        val listaDesayuno = programacionDesayuno[diaSeleccionadoIndex].orEmpty()
        binding.tvSemanalDesayunoTitulo.text = "Desayuno — $nombreDia"
        binding.tvSemanalDesayunoCount.text =
            if (listaDesayuno.size == 1) "1 platillo" else "${listaDesayuno.size} platillos"

        if (listaDesayuno.isEmpty()) {
            binding.tvSemanalDesayunoVacio.visibility = View.VISIBLE
            binding.rvSemanalDesayuno.visibility = View.GONE
        } else {
            binding.tvSemanalDesayunoVacio.visibility = View.GONE
            binding.rvSemanalDesayuno.visibility = View.VISIBLE
            desayunoAdapter.submitList(listaDesayuno.toList())
        }

        // 2. Actualizar sección Comida
        val listaComida = programacionComida[diaSeleccionadoIndex].orEmpty()
        binding.tvSemanalComidaTitulo.text = "Comida — $nombreDia"
        binding.tvSemanalComidaCount.text =
            if (listaComida.size == 1) "1 platillo" else "${listaComida.size} platillos"

        if (listaComida.isEmpty()) {
            binding.tvSemanalComidaVacio.visibility = View.VISIBLE
            binding.rvSemanalComida.visibility = View.GONE
        } else {
            binding.tvSemanalComidaVacio.visibility = View.GONE
            binding.rvSemanalComida.visibility = View.VISIBLE
            comidaAdapter.submitList(listaComida.toList())
        }
    }

    private fun mostrarError(mensaje: String) {
        binding.tvMenuSemanalError.text = mensaje
        binding.tvMenuSemanalError.visibility = View.VISIBLE
    }

    private fun ocultarError() {
        binding.tvMenuSemanalError.visibility = View.GONE
    }

    private fun cargarProgramacionVistaPrevia() {
        catalogoPlatillos.clear()
        catalogoPlatillos.addAll(
            listOf(
                PlatilloCatalogoOption(1, "Chilaquiles Verdes con Pollo", 35.00),
                PlatilloCatalogoOption(2, "Mole Poblano con Arroz Rojo", 45.00),
                PlatilloCatalogoOption(3, "Enfrijoladas Vegetarianas", 32.00),
                PlatilloCatalogoOption(4, "Huevos Divorciados con Frijoles", 30.00),
                PlatilloCatalogoOption(5, "Pechuga a la Plancha con Ensalada", 42.00),
                PlatilloCatalogoOption(6, "Enchiladas Suizas Gratinadas", 40.00)
            )
        )

        val dropdownAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            catalogoPlatillos
        )
        binding.actvSemanalDesayunoPlatillo.setAdapter(dropdownAdapter)
        binding.actvSemanalComidaPlatillo.setAdapter(dropdownAdapter)

        // Programación semilla para Lunes (índice 0) y Martes (índice 1)
        programacionDesayuno[0] = mutableListOf(
            AdminPlatilloSemanalAdapter.PlatilloSemanalUi(1, 1, "Chilaquiles Verdes con Pollo", 60, 24, 35.00),
            AdminPlatilloSemanalAdapter.PlatilloSemanalUi(2, 4, "Huevos Divorciados con Frijoles", 45, 19, 30.00)
        )
        programacionComida[0] = mutableListOf(
            AdminPlatilloSemanalAdapter.PlatilloSemanalUi(3, 2, "Mole Poblano con Arroz Rojo", 50, 18, 45.00),
            AdminPlatilloSemanalAdapter.PlatilloSemanalUi(4, 3, "Enfrijoladas Vegetarianas", 40, 12, 32.00)
        )
        programacionDesayuno[1] = mutableListOf(
            AdminPlatilloSemanalAdapter.PlatilloSemanalUi(5, 1, "Chilaquiles Verdes con Pollo", 50, 0, 35.00)
        )
        programacionComida[1] = mutableListOf(
            AdminPlatilloSemanalAdapter.PlatilloSemanalUi(6, 5, "Pechuga a la Plancha con Ensalada", 55, 0, 42.00),
            AdminPlatilloSemanalAdapter.PlatilloSemanalUi(7, 6, "Enchiladas Suizas Gratinadas", 50, 0, 40.00)
        )

        refrescarVistaDiaActual()
    }
}