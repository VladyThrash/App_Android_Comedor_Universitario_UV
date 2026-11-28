package mx.uv.comedor.ui.comensal

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import mx.uv.comedor.MainActivity
import mx.uv.comedor.databinding.FragmentCalendarioBecaBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Pantalla de administración semanal de beca alimenticia (`fragment_calendario_beca.xml`).
 *
 * Permite al estudiante becado consultar sus comidas asignadas por semana, navegar entre
 * semanas hábiles (Lunes a Viernes) y apartar o cancelar turnos de Desayuno y Comida.
 */
class BecadoPanelFragment : Fragment() {

    private var _binding: FragmentCalendarioBecaBinding? = null
    private val binding get() = _binding!!

    private lateinit var diasAdapter: DiaCalendarioBecaAdapter

    private val cupoSemanalMaximo = 5
    private var desplazamientoSemanas = 0
    private val diasSemanaActual = mutableListOf<DiaCalendarioBecaAdapter.DiaCalendarioBecaUi>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCalendarioBecaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvCalendarioSubtitulo.text =
            "Aparta tus desayunos y comidas con anticipación. Tu beca te da $cupoSemanalMaximo comidas por semana."

        diasAdapter = DiaCalendarioBecaAdapter { dia, turno ->
            procesarCambioTurno(dia, turno)
        }

        binding.rvDiasCalendarioBeca.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = diasAdapter
        }

        binding.btnSemanaAnterior.setOnClickListener {
            desplazamientoSemanas--
            ocultarBanners()
            cargarSemana(desplazamientoSemanas)
        }

        binding.btnSemanaSiguiente.setOnClickListener {
            desplazamientoSemanas++
            ocultarBanners()
            cargarSemana(desplazamientoSemanas)
        }

        cargarSemana(0)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun procesarCambioTurno(
        dia: DiaCalendarioBecaAdapter.DiaCalendarioBecaUi,
        turno: String
    ) {
        ocultarBanners()
        val idx = diasSemanaActual.indexOfFirst { it.fechaIso == dia.fechaIso }
        if (idx == -1) return

        val actual = diasSemanaActual[idx]
        val yaEstabaApartado = if (turno == DiaCalendarioBecaAdapter.TURNO_DESAYUNO) {
            actual.desayunoApartado
        } else {
            actual.comidaApartada
        }

        val etiquetaTurno = if (turno == DiaCalendarioBecaAdapter.TURNO_DESAYUNO) "Desayuno" else "Comida"

        if (yaEstabaApartado) {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Cancelar apartado")
                .setMessage("¿Deseas liberar tu apartado de $etiquetaTurno del ${actual.nombreDia} ${actual.fechaCorta}?")
                .setNegativeButton("Conservar", null)
                .setPositiveButton("Sí, cancelar") { _, _ ->
                    diasSemanaActual[idx] = if (turno == DiaCalendarioBecaAdapter.TURNO_DESAYUNO) {
                        actual.copy(desayunoApartado = false)
                    } else {
                        actual.copy(comidaApartada = false)
                    }
                    refrescarResumenYLista()
                    mostrarExito("Apartado de $etiquetaTurno cancelado. Se restauró 1 comida a tu saldo semanal.")
                }
                .show()
        } else {
            val apartadas = contarComidasApartadas()
            if (apartadas >= cupoSemanalMaximo) {
                mostrarError("Ya alcanzaste tu límite de $cupoSemanalMaximo comidas apartadas para esta semana.")
                return
            }

            diasSemanaActual[idx] = if (turno == DiaCalendarioBecaAdapter.TURNO_DESAYUNO) {
                actual.copy(desayunoApartado = true)
            } else {
                actual.copy(comidaApartada = true)
            }
            refrescarResumenYLista()
            mostrarExito("$etiquetaTurno apartado para el ${actual.nombreDia} ${actual.fechaCorta}.")
            (activity as? MainActivity)?.mostrarMensaje(
                "$etiquetaTurno apartado correctamente",
                MainActivity.TipoMensaje.EXITO
            )
        }
    }

    private fun cargarSemana(offsetSemanas: Int) {
        val localeEs = Locale("es", "MX")
        val formatoIso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val formatoCorto = SimpleDateFormat("d MMM", localeEs)
        val formatoMesLargo = SimpleDateFormat("d 'de' MMMM", localeEs)

        val hoyCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val hoyIso = formatoIso.format(hoyCal.time)

        val lunes = (hoyCal.clone() as Calendar).apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            add(Calendar.WEEK_OF_YEAR, offsetSemanas)
        }

        val nombresDias = listOf("LUNES", "MARTES", "MIÉRCOLES", "JUEVES", "VIERNES")
        diasSemanaActual.clear()

        var fechaViernesTexto = ""
        val fechaLunesTexto = formatoCorto.format(lunes.time)

        for (i in 0..4) {
            val diaCal = (lunes.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
            val iso = formatoIso.format(diaCal.time)
            val corta = formatoCorto.format(diaCal.time)
            if (i == 4) {
                fechaViernesTexto = formatoMesLargo.format(diaCal.time)
            }

            val esHoy = (iso == hoyIso)
            val esPasado = diaCal.before(hoyCal)

            // Datos de ejemplo para la semana actual
            val desayunoDemo = (offsetSemanas == 0 && i == 0)
            val comidaDemo = (offsetSemanas == 0 && (i == 1 || i == 3))

            diasSemanaActual.add(
                DiaCalendarioBecaAdapter.DiaCalendarioBecaUi(
                    fechaIso = iso,
                    nombreDia = nombresDias[i],
                    fechaCorta = corta,
                    esHoy = esHoy,
                    esPasado = esPasado,
                    desayunoApartado = desayunoDemo,
                    comidaApartada = comidaDemo
                )
            )
        }

        binding.tvSemanaRangoTitulo.text = "$fechaLunesTexto al $fechaViernesTexto"
        binding.tvSemanaActualTag.visibility = if (offsetSemanas == 0) View.VISIBLE else View.GONE

        refrescarResumenYLista()
    }

    private fun refrescarResumenYLista() {
        val apartadas = contarComidasApartadas()
        val disponibles = (cupoSemanalMaximo - apartadas).coerceAtLeast(0)

        binding.tvCalComidasPorSemana.text = cupoSemanalMaximo.toString()
        binding.tvCalApartadasSemana.text = apartadas.toString()
        binding.tvCalDisponiblesSemana.text = disponibles.toString()

        diasAdapter.submitList(diasSemanaActual.toList())
    }

    private fun contarComidasApartadas(): Int {
        return diasSemanaActual.sumOf { dia ->
            (if (dia.desayunoApartado) 1 else 0) + (if (dia.comidaApartada) 1 else 0)
        }
    }

    private fun mostrarExito(mensaje: String) {
        binding.tvCalendarioError.visibility = View.GONE
        binding.tvCalendarioExito.text = mensaje
        binding.tvCalendarioExito.visibility = View.VISIBLE
    }

    private fun mostrarError(mensaje: String) {
        binding.tvCalendarioExito.visibility = View.GONE
        binding.tvCalendarioError.text = mensaje
        binding.tvCalendarioError.visibility = View.VISIBLE
    }

    private fun ocultarBanners() {
        binding.tvCalendarioExito.visibility = View.GONE
        binding.tvCalendarioError.visibility = View.GONE
    }
}