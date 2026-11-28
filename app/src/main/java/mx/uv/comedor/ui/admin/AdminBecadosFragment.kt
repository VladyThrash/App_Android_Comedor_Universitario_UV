package mx.uv.comedor.ui.admin

import android.app.DatePickerDialog
import android.os.Bundle
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import mx.uv.comedor.MainActivity
import mx.uv.comedor.databinding.FragmentAdminBecadosBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Pantalla administrativa para gestionar el padrón de becados autorizados (`fragment_admin_becados.xml`).
 *
 * Permite al administrador:
 * - Desplegar u ocultar el formulario colapsable `cardFormNuevoBecado` mediante `btnToggleFormNuevoBecado`.
 * - Dar de alta nuevos estudiantes pre-aprobados validando correo institucional UV, matrícula única,
 *   modalidad de beca (`Completa` / `Parcial`), comidas semanales y fecha de vigencia (`YYYY-MM-DD`).
 * - Renovar o actualizar la vigencia de cualquier registro mediante selector de fecha nativo.
 * - Revocar autorizaciones del padrón con confirmación explícita.
 */
class AdminBecadosFragment : Fragment() {

    // Referencia nullable al binding de la vista; se nulifica en onDestroyView para evitar memory leaks
    private var _binding: FragmentAdminBecadosBinding? = null
    private val binding get() = _binding!!

    // Adaptador del RecyclerView y colección maestra en memoria del padrón de becados
    private lateinit var becadosAdapter: AdminBecadoAdapter
    private val padronBecados = mutableListOf<AdminBecadoAdapter.BecadoAutorizadoUi>()

    // Contador autoincremental local para identificar altas en modo prototipo
    private var siguienteIdAutorizacion: Int = 50

    companion object {
        // Modalidades oficiales de beca alimenticia soportadas en el desplegable
        private val TIPOS_BECA = listOf("Completa", "Parcial")

        // Dominios institucionales aceptados para estudiantes de la Universidad Veracruzana
        private val DOMINIOS_UV_VALIDOS = listOf("@estudiantes.uv.mx", "@uv.mx")
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflar el layout XML `fragment_admin_becados.xml` mediante ViewBinding
        _binding = FragmentAdminBecadosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Inicializar RecyclerView y callbacks de renovación/revocación
        configurarListaBecados()

        // 2. Configurar formulario colapsable, selector de tipo de beca y selector de fecha
        configurarFormularioNuevoBecado()

        // 3. Cargar padrón inicial de demostración
        cargarBecadosVistaPrevia()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Liberar la referencia al binding cuando se destruye la vista
        _binding = null
    }

    /**
     * Inicializa [AdminBecadoAdapter] y asigna el [LinearLayoutManager] sobre `rvAdminBecadosAutorizados`.
     */
    private fun configurarListaBecados() {
        becadosAdapter = AdminBecadoAdapter(
            onActualizarVigenciaClick = { becado ->
                mostrarSelectorFechaRenovacion(becado)
            },
            onRevocarClick = { becado ->
                confirmarRevocacionBecado(becado)
            }
        )

        binding.rvAdminBecadosAutorizados.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = becadosAdapter
        }
    }

    /**
     * Enlaza los controles del formulario colapsable (`cardFormNuevoBecado`):
     * - Alternancia de visibilidad con `btnToggleFormNuevoBecado` y `btnCancelarFormBecado`.
     * - Desplegable `actvBecadoTipoBeca` con ajuste sugerido de comidas semanales.
     * - Selector de calendario en `etBecadoVigenciaHasta`.
     * - Validación y guardado en `btnGuardarNuevoBecado`.
     */
    private fun configurarFormularioNuevoBecado() {
        // Configurar adaptador del menú desplegable de tipo de beca
        val tipoBecaAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            TIPOS_BECA
        )
        binding.actvBecadoTipoBeca.setAdapter(tipoBecaAdapter)
        binding.actvBecadoTipoBeca.setText("Completa", false)

        // Sugerir automáticamente 10 comidas/sem para Beca Completa y 5 para Beca Parcial
        binding.actvBecadoTipoBeca.setOnItemClickListener { _, _, position, _ ->
            val tipoSeleccionado = TIPOS_BECA[position]
            val comidasSugeridas = if (tipoSeleccionado == "Completa") "10" else "5"
            binding.etBecadoComidasSemana.setText(comidasSugeridas)
        }

        // Mostrar u ocultar la tarjeta de registro al pulsar "+ Agregar" en la cabecera
        binding.btnToggleFormNuevoBecado.setOnClickListener {
            ocultarBannersAlerta()
            val estaVisible = binding.cardFormNuevoBecado.visibility == View.VISIBLE
            alternarVisibilidadFormulario(mostrar = !estaVisible)
        }

        // Ocultar y limpiar el formulario al pulsar "Cancelar"
        binding.btnCancelarFormBecado.setOnClickListener {
            limpiarCamposFormulario()
            alternarVisibilidadFormulario(mostrar = false)
        }

        // Abrir DatePickerDialog al tocar el campo de fecha de vigencia
        binding.etBecadoVigenciaHasta.setOnClickListener {
            abrirDatePicker { fechaIso ->
                binding.etBecadoVigenciaHasta.error = null
                binding.etBecadoVigenciaHasta.setText(fechaIso)
            }
        }

        // Validar y registrar al nuevo becado en el padrón
        binding.btnGuardarNuevoBecado.setOnClickListener {
            validarYGuardarNuevoBecado()
        }
    }

    /**
     * Valida todos los campos obligatorios del formulario y agrega el nuevo becado a [padronBecados].
     */
    private fun validarYGuardarNuevoBecado() {
        ocultarBannersAlerta()
        limpiarErroresFormulario()

        // 1. Extraer y normalizar las entradas de texto
        val email = binding.etBecadoEmail.text?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val matricula = binding.etBecadoMatricula.text?.toString()?.trim()?.uppercase(Locale.ROOT).orEmpty()
        val nombreCompleto = binding.etBecadoNombreCompleto.text?.toString()?.trim().orEmpty()
        val tipoBeca = binding.actvBecadoTipoBeca.text?.toString()?.trim()
            .takeUnless { it.isNullOrEmpty() } ?: "Completa"
        val comidasSemana = binding.etBecadoComidasSemana.text?.toString()?.trim()?.toIntOrNull()
        val vigenciaHasta = binding.etBecadoVigenciaHasta.text?.toString()?.trim().orEmpty()
        val notas = binding.etBecadoNotas.text?.toString()?.trim().takeUnless { it.isNullOrEmpty() }

        // 2. Validar formato de correo electrónico institucional UV
        val esCorreoValido = Patterns.EMAIL_ADDRESS.matcher(email).matches() &&
            DOMINIOS_UV_VALIDOS.any { email.endsWith(it) }
        if (!esCorreoValido) {
            binding.etBecadoEmail.error = "Ingresa un correo institucional válido (@estudiantes.uv.mx)"
            return
        }

        // 3. Validar matrícula universitaria (mínimo 8 caracteres, ej. ZS21000XXX)
        if (matricula.length < 8) {
            binding.etBecadoMatricula.error = "Ingresa una matrícula UV válida (ej. ZS22000145)"
            return
        }

        // 4. Validar nombre completo del estudiante
        if (nombreCompleto.length < 5) {
            binding.etBecadoNombreCompleto.error = "Ingresa el nombre completo del estudiante"
            return
        }

        // 5. Validar cuota semanal entre 1 y 21 comidas
        if (comidasSemana == null || comidasSemana !in 1..21) {
            binding.etBecadoComidasSemana.error = "Rango: 1 a 21"
            return
        }

        // 6. Validar selección de fecha límite de vigencia
        if (vigenciaHasta.isEmpty()) {
            binding.etBecadoVigenciaHasta.error = "Selecciona la fecha límite de vigencia"
            mostrarBannerError("Debes seleccionar la fecha de vigencia de la beca.")
            return
        }

        // 7. Evitar registros duplicados por matrícula o correo institucional
        val yaExiste = padronBecados.any {
            it.matricula.equals(matricula, ignoreCase = true) ||
                it.emailInstitucional.equals(email, ignoreCase = true)
        }
        if (yaExiste) {
            mostrarBannerError("La matrícula $matricula o el correo $email ya se encuentran en la lista.")
            return
        }

        // 8. Insertar el nuevo becado autorizado al inicio del padrón
        padronBecados.add(
            0,
            AdminBecadoAdapter.BecadoAutorizadoUi(
                idAutorizacion = siguienteIdAutorizacion++,
                matricula = matricula,
                emailInstitucional = email,
                nombreCompleto = nombreCompleto,
                tipoBeca = tipoBeca,
                comidasPorSemana = comidasSemana,
                vigenciaHasta = vigenciaHasta,
                notas = notas,
                vigente = esFechaVigente(vigenciaHasta)
            )
        )

        // 9. Limpiar formulario, colapsar tarjeta, actualizar lista y mostrar confirmación
        limpiarCamposFormulario()
        alternarVisibilidadFormulario(mostrar = false)
        refrescarListadoBecados()

        val mensaje = "$nombreCompleto ($matricula) agregado al padrón de becados."
        mostrarBannerExito(mensaje)
        (activity as? MainActivity)?.mostrarMensaje(mensaje, MainActivity.TipoMensaje.EXITO)
    }

    /**
     * Abre un [DatePickerDialog] para actualizar la fecha de vigencia de un becado existente.
     *
     * @param becado Registro seleccionado en la lista.
     */
    private fun mostrarSelectorFechaRenovacion(becado: AdminBecadoAdapter.BecadoAutorizadoUi) {
        ocultarBannersAlerta()
        abrirDatePicker { nuevaFechaIso ->
            val idx = padronBecados.indexOfFirst { it.idAutorizacion == becado.idAutorizacion }
            if (idx != -1) {
                padronBecados[idx] = becado.copy(
                    vigenciaHasta = nuevaFechaIso,
                    vigente = esFechaVigente(nuevaFechaIso)
                )
                refrescarListadoBecados()
                val mensaje = "Vigencia de ${becado.nombreCompleto} actualizada hasta $nuevaFechaIso."
                mostrarBannerExito(mensaje)
                (activity as? MainActivity)?.mostrarMensaje(mensaje, MainActivity.TipoMensaje.EXITO)
            }
        }
    }

    /**
     * Solicita confirmación antes de revocar y retirar a un estudiante del padrón autorizado.
     *
     * @param becado Registro seleccionado para revocación.
     */
    private fun confirmarRevocacionBecado(becado: AdminBecadoAdapter.BecadoAutorizadoUi) {
        ocultarBannersAlerta()
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Revocar autorización de beca")
            .setMessage("¿Confirmas retirar a ${becado.nombreCompleto} (${becado.matricula}) de la lista de becados autorizados?")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Sí, revocar") { _, _ ->
                padronBecados.removeAll { it.idAutorizacion == becado.idAutorizacion }
                refrescarListadoBecados()
                val mensaje = "Autorización de ${becado.nombreCompleto} revocada."
                mostrarBannerExito(mensaje)
                (activity as? MainActivity)?.mostrarMensaje(mensaje, MainActivity.TipoMensaje.AVISO)
            }
            .show()
    }

    /**
     * Despliega el selector de calendario nativo del sistema y devuelve la fecha elegida
     * formateada en estándar ISO `YYYY-MM-DD`.
     *
     * @param onFechaSeleccionada Callback que recibe la cadena de fecha formateada.
     */
    private fun abrirDatePicker(onFechaSeleccionada: (String) -> Unit) {
        val calendario = Calendar.getInstance()
        DatePickerDialog(
            requireContext(),
            { _, year, month, dayOfMonth ->
                val fechaFormateada = String.format(
                    Locale.US,
                    "%04d-%02d-%02d",
                    year,
                    month + 1,
                    dayOfMonth
                )
                onFechaSeleccionada(fechaFormateada)
            },
            calendario.get(Calendar.YEAR),
            calendario.get(Calendar.MONTH),
            calendario.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    /**
     * Evalúa si una fecha en formato `YYYY-MM-DD` es igual o posterior al día actual.
     *
     * @param fechaIso Cadena de fecha en formato `yyyy-MM-dd`.
     * @return `true` si la beca aún se encuentra vigente; `false` si la fecha ya expiró.
     */
    private fun esFechaVigente(fechaIso: String): Boolean {
        val formato = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val hoyStr = formato.format(Calendar.getInstance().time)
        return fechaIso >= hoyStr
    }

    /**
     * Alterna la visibilidad de `cardFormNuevoBecado` y actualiza la etiqueta de `btnToggleFormNuevoBecado`.
     */
    private fun alternarVisibilidadFormulario(mostrar: Boolean) {
        binding.cardFormNuevoBecado.visibility = if (mostrar) View.VISIBLE else View.GONE
        binding.btnToggleFormNuevoBecado.text = if (mostrar) "Cerrar" else "+ Agregar"
    }

    /**
     * Restablece los valores por defecto de todos los campos del formulario de alta.
     */
    private fun limpiarCamposFormulario() {
        limpiarErroresFormulario()
        binding.etBecadoEmail.text?.clear()
        binding.etBecadoMatricula.text?.clear()
        binding.etBecadoNombreCompleto.text?.clear()
        binding.actvBecadoTipoBeca.setText("Completa", false)
        binding.etBecadoComidasSemana.setText("10")
        binding.etBecadoVigenciaHasta.text?.clear()
        binding.etBecadoNotas.text?.clear()
    }

    /**
     * Limpia los indicadores de error en los `TextInputEditText` del formulario.
     */
    private fun limpiarErroresFormulario() {
        binding.etBecadoEmail.error = null
        binding.etBecadoMatricula.error = null
        binding.etBecadoNombreCompleto.error = null
        binding.etBecadoComidasSemana.error = null
        binding.etBecadoVigenciaHasta.error = null
    }

    /**
     * Sincroniza el subtítulo de conteo y alterna entre el mensaje vacío (`tvBecadosVacio`)
     * y el listado de becados autorizados (`rvAdminBecadosAutorizados`).
     */
    private fun refrescarListadoBecados() {
        val total = padronBecados.size
        val vigentes = padronBecados.count { it.vigente }
        binding.tvBecadosSubtitulo.text = "$total becados en lista — $vigentes vigentes UV"

        if (padronBecados.isEmpty()) {
            binding.tvBecadosVacio.visibility = View.VISIBLE
            binding.rvAdminBecadosAutorizados.visibility = View.GONE
        } else {
            binding.tvBecadosVacio.visibility = View.GONE
            binding.rvAdminBecadosAutorizados.visibility = View.VISIBLE
            becadosAdapter.submitList(padronBecados.toList())
        }
    }

    /**
     * Muestra un mensaje de confirmación en el banner verde superior (`tvBecadosExito`).
     */
    private fun mostrarBannerExito(mensaje: String) {
        binding.tvBecadosError.visibility = View.GONE
        binding.tvBecadosExito.text = mensaje
        binding.tvBecadosExito.visibility = View.VISIBLE
    }

    /**
     * Muestra un mensaje de error en el banner rojo superior (`tvBecadosError`).
     */
    private fun mostrarBannerError(mensaje: String) {
        binding.tvBecadosExito.visibility = View.GONE
        binding.tvBecadosError.text = mensaje
        binding.tvBecadosError.visibility = View.VISIBLE
    }

    /**
     * Oculta ambos banners superiores de alerta.
     */
    private fun ocultarBannersAlerta() {
        binding.tvBecadosExito.visibility = View.GONE
        binding.tvBecadosError.visibility = View.GONE
    }

    /**
     * Carga datos semilla temporales para previsualizar el padrón de becados autorizados.
     * En producción se reemplazará por la observación del ViewModel conectado a base de datos.
     */
    private fun cargarBecadosVistaPrevia() {
        padronBecados.clear()
        padronBecados.addAll(
            listOf(
                AdminBecadoAdapter.BecadoAutorizadoUi(
                    idAutorizacion = 1,
                    matricula = "ZS22000145",
                    emailInstitucional = "zs22000145@estudiantes.uv.mx",
                    nombreCompleto = "Juan Pablo Salas González",
                    tipoBeca = "Completa",
                    comidasPorSemana = 10,
                    vigenciaHasta = "2026-12-18",
                    notas = "Convocatoria Semestre Agosto 2026 - Enero 2027 · FIEE Boca del Río.",
                    vigente = true
                ),
                AdminBecadoAdapter.BecadoAutorizadoUi(
                    idAutorizacion = 2,
                    matricula = "ZS23004812",
                    emailInstitucional = "zs23004812@estudiantes.uv.mx",
                    nombreCompleto = "Mariana Ríos Castellanos",
                    tipoBeca = "Parcial",
                    comidasPorSemana = 5,
                    vigenciaHasta = "2026-12-18",
                    notas = "Turno vespertino · Facultad de Enfermería.",
                    vigente = true
                ),
                AdminBecadoAdapter.BecadoAutorizadoUi(
                    idAutorizacion = 3,
                    matricula = "ZS21009934",
                    emailInstitucional = "zs21009934@estudiantes.uv.mx",
                    nombreCompleto = "Alejandro Torres Aguilar",
                    tipoBeca = "Completa",
                    comidasPorSemana = 10,
                    vigenciaHasta = "2026-07-15",
                    notas = "Pendiente renovación semestral.",
                    vigente = false
                )
            )
        )
        refrescarListadoBecados()
    }
}