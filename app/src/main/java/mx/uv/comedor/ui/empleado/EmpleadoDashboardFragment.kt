package mx.uv.comedor.ui.empleado

import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import mx.uv.comedor.MainActivity
import mx.uv.comedor.R
import mx.uv.comedor.databinding.FragmentEmpleadoDashboardBinding

/**
 * Panel operativo de cocina para personal del comedor (`fragment_empleado_dashboard.xml`).
 *
 * Presenta indicadores KPI en tiempo real (Pendientes, Preparando, Listos y Anticipados),
 * barra de cuenta regresiva de auto-actualización cada 30 segundos, filtros por estado/tipo
 * y gestión directa del ciclo de vida de cada comanda.
 */
class EmpleadoDashboardFragment : Fragment() {

    private var _binding: FragmentEmpleadoDashboardBinding? = null
    private val binding get() = _binding!!

    private lateinit var cocinaAdapter: PedidoCocinaAdapter
    private val comandasActivas = mutableListOf<PedidoCocinaAdapter.PedidoCocinaUi>()

    private var filtroSeleccionado: Int = R.id.chipCocinaTodos
    private var temporizadorRefresh: CountDownTimer? = null

    companion object {
        private const val INTERVALO_REFRESH_SEGUNDOS = 30
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEmpleadoDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarListaComandas()
        configurarFiltros()

        binding.btnCocinaActualizar.setOnClickListener {
            reiniciarTemporizadorRefresh()
            refrescarTablero()
            (activity as? MainActivity)?.mostrarMensaje(
                "Tablero de cocina actualizado",
                MainActivity.TipoMensaje.INFO
            )
        }

        cargarComandasVistaPrevia()
        reiniciarTemporizadorRefresh()
    }

    override fun onDestroyView() {
        temporizadorRefresh?.cancel()
        temporizadorRefresh = null
        super.onDestroyView()
        _binding = null
    }

    private fun configurarListaComandas() {
        cocinaAdapter = PedidoCocinaAdapter(
            onAvanzarEstado = { comanda ->
                avanzarEstadoComanda(comanda)
            },
            onCancelarComanda = { comanda ->
                confirmarCancelacionComanda(comanda)
            }
        )

        binding.rvPedidosCocina.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = cocinaAdapter
        }
    }

    private fun configurarFiltros() {
        binding.chipGroupFiltroCocina.setOnCheckedStateChangeListener { _, checkedIds ->
            filtroSeleccionado = checkedIds.firstOrNull() ?: R.id.chipCocinaTodos
            aplicarFiltroYRenderizar()
        }
    }

    private fun avanzarEstadoComanda(comanda: PedidoCocinaAdapter.PedidoCocinaUi) {
        val idx = comandasActivas.indexOfFirst { it.idPedido == comanda.idPedido }
        if (idx == -1) return

        when (comanda.estado.uppercase()) {
            PedidoCocinaAdapter.ESTADO_PENDIENTE -> {
                comandasActivas[idx] = comanda.copy(estado = PedidoCocinaAdapter.ESTADO_PREPARANDO)
                (activity as? MainActivity)?.mostrarMensaje(
                    "Pedido ${comanda.folio} en preparación",
                    MainActivity.TipoMensaje.INFO
                )
            }
            PedidoCocinaAdapter.ESTADO_PREPARANDO -> {
                comandasActivas[idx] = comanda.copy(estado = PedidoCocinaAdapter.ESTADO_LISTO)
                (activity as? MainActivity)?.mostrarMensaje(
                    "Pedido ${comanda.folio} listo para entrega",
                    MainActivity.TipoMensaje.EXITO
                )
            }
            PedidoCocinaAdapter.ESTADO_LISTO -> {
                comandasActivas.removeAt(idx)
                (activity as? MainActivity)?.mostrarMensaje(
                    "Pedido ${comanda.folio} entregado al comensal",
                    MainActivity.TipoMensaje.EXITO
                )
            }
        }
        refrescarTablero()
    }

    private fun confirmarCancelacionComanda(comanda: PedidoCocinaAdapter.PedidoCocinaUi) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Cancelar comanda ${comanda.folio}")
            .setMessage("¿Confirmas la cancelación de este pedido en cocina?")
            .setNegativeButton("Volver", null)
            .setPositiveButton("Sí, cancelar") { _, _ ->
                comandasActivas.removeAll { it.idPedido == comanda.idPedido }
                refrescarTablero()
                (activity as? MainActivity)?.mostrarMensaje(
                    "Comanda ${comanda.folio} cancelada",
                    MainActivity.TipoMensaje.AVISO
                )
            }
            .show()
    }

    private fun refrescarTablero() {
        val totalActivos = comandasActivas.size
        val pendientes = comandasActivas.count { it.estado == PedidoCocinaAdapter.ESTADO_PENDIENTE }
        val preparando = comandasActivas.count { it.estado == PedidoCocinaAdapter.ESTADO_PREPARANDO }
        val listos = comandasActivas.count { it.estado == PedidoCocinaAdapter.ESTADO_LISTO }
        val anticipados = comandasActivas.count { it.tipoPedido.equals("ANTICIPADO", ignoreCase = true) }

        binding.tvCocinaSubtitulo.text = "$totalActivos pedidos activos — Actualiza cada 30s"
        binding.tvKpiPendientes.text = pendientes.toString()
        binding.tvKpiPreparando.text = preparando.toString()
        binding.tvKpiListos.text = listos.toString()
        binding.tvKpiAnticipados.text = anticipados.toString()

        aplicarFiltroYRenderizar()
    }

    private fun aplicarFiltroYRenderizar() {
        val filtrados = when (filtroSeleccionado) {
            R.id.chipCocinaPendiente -> comandasActivas.filter {
                it.estado == PedidoCocinaAdapter.ESTADO_PENDIENTE
            }
            R.id.chipCocinaPreparando -> comandasActivas.filter {
                it.estado == PedidoCocinaAdapter.ESTADO_PREPARANDO
            }
            R.id.chipCocinaListo -> comandasActivas.filter {
                it.estado == PedidoCocinaAdapter.ESTADO_LISTO
            }
            R.id.chipCocinaAnticipado -> comandasActivas.filter {
                it.tipoPedido.equals("ANTICIPADO", ignoreCase = true)
            }
            else -> comandasActivas.toList()
        }

        if (filtrados.isEmpty()) {
            binding.layoutCocinaVacio.visibility = View.VISIBLE
            binding.rvPedidosCocina.visibility = View.GONE
        } else {
            binding.layoutCocinaVacio.visibility = View.GONE
            binding.rvPedidosCocina.visibility = View.VISIBLE
            cocinaAdapter.submitList(filtrados)
        }
    }

    private fun reiniciarTemporizadorRefresh() {
        temporizadorRefresh?.cancel()
        binding.progressCocinaRefresh.max = INTERVALO_REFRESH_SEGUNDOS
        binding.progressCocinaRefresh.progress = INTERVALO_REFRESH_SEGUNDOS

        temporizadorRefresh = object : CountDownTimer(INTERVALO_REFRESH_SEGUNDOS * 1000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val segundosRestantes = (millisUntilFinished / 1000L).toInt()
                _binding?.progressCocinaRefresh?.progress = segundosRestantes
            }

            override fun onFinish() {
                if (_binding != null) {
                    refrescarTablero()
                    reiniciarTemporizadorRefresh()
                }
            }
        }.start()
    }

    private fun cargarComandasVistaPrevia() {
        comandasActivas.clear()
        comandasActivas.addAll(
            listOf(
                PedidoCocinaAdapter.PedidoCocinaUi(
                    idPedido = 104,
                    folio = "UV-2026-0104",
                    tipoPedido = "INMEDIATO",
                    horaRecepcion = "13:15",
                    estado = PedidoCocinaAdapter.ESTADO_PENDIENTE,
                    detallePlatillos = "2x Chilaquiles Verdes [Beca]\n    Sin cebolla, salsa aparte\n1x Agua de Jamaica 500ml",
                    instruccionesEspeciales = "Servir para llevar con cubiertos."
                ),
                PedidoCocinaAdapter.PedidoCocinaUi(
                    idPedido = 105,
                    folio = "UV-2026-0105",
                    tipoPedido = "ANTICIPADO",
                    horaRecepcion = "12:50",
                    estado = PedidoCocinaAdapter.ESTADO_PREPARANDO,
                    detallePlatillos = "1x Enfrijoladas Vegetarianas [Beca]\n1x Ensalada Verde con Aguacate",
                    horarioRecogidaAnticipada = "Recoger a las 14:30 · Barra Principal"
                ),
                PedidoCocinaAdapter.PedidoCocinaUi(
                    idPedido = 102,
                    folio = "UV-2026-0102",
                    tipoPedido = "INMEDIATO",
                    horaRecepcion = "13:02",
                    estado = PedidoCocinaAdapter.ESTADO_LISTO,
                    detallePlatillos = "1x Club Sándwich Universitario"
                )
            )
        )
        refrescarTablero()
    }
}