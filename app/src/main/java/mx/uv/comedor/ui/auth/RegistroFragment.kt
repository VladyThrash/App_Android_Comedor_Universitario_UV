package mx.uv.comedor.ui.auth

import android.content.res.ColorStateList
import android.os.Bundle
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import mx.uv.comedor.MainActivity
import mx.uv.comedor.R
import mx.uv.comedor.databinding.ActivityRegistroBinding

/**
 * Pantalla de registro de nuevos comensales universitarios (`activity_registro.xml`).
 *
 * Implementa la validación de correo institucional (`@uv.mx` o `@estudiantes.uv.mx`),
 * medidor dinámico de fortaleza de contraseña y despliegue condicional de campos académicos
 * o laborales según el perfil seleccionado (`ESTUDIANTE`, `BECADO` o `DOCENTE`).
 */
class RegistroFragment : Fragment() {

    private var _binding: ActivityRegistroBinding? = null
    private val binding get() = _binding!!

    private var rolSeleccionado: String = MainActivity.ROL_ESTUDIANTE

    companion object {
        private const val DOMINIO_ESTUDIANTE_UV = "@estudiantes.uv.mx"
        private const val DOMINIO_DOCENTE_UV = "@uv.mx"

        private val REGEX_MATRICULA_UV = Regex("^[zZ]?[sS]\\d{8}$")
        private val SEMESTRES_UV = (1..12).map { "$it° semestre" }
        private val CATEGORIAS_DOCENTE = listOf(
            "Profesor de Tiempo Completo",
            "Profesor por Asignatura",
            "Técnico Académico",
            "Investigador"
        )
    }

    /**
     * Infla la vista de registro mediante [ActivityRegistroBinding].
     *
     * @param inflater Inflador de layouts del fragmento.
     * @param container Contenedor padre en la jerarquía de vistas.
     * @param savedInstanceState Estado previo guardado si existe.
     * @return Vista raíz del formulario de registro.
     */
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = ActivityRegistroBinding.inflate(inflater, container, false)
        return binding.root
    }

    /**
     * Inicializa los menús desplegables, el selector de rol, el medidor de contraseña
     * y los eventos de envío del formulario.
     *
     * @param view Vista raíz ya inflada.
     * @param savedInstanceState Estado previo guardado si existe.
     */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarDesplegables()
        configurarSelectorRol()
        configurarMedidorContrasena()

        binding.btnRegistro.setOnClickListener {
            ocultarBanners()
            if (validarFormularioRegistro()) {
                ejecutarRegistroLocal()
            }
        }

        binding.tvIrLogin.setOnClickListener {
            findNavController().navigate(R.id.action_registro_to_login)
        }
    }

    /**
     * Libera la referencia de ViewBinding al destruir la vista.
     */
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    /**
     * Valida los datos generales, correo institucional, contraseña y campos específicos del rol.
     *
     * @return `true` si todos los campos cumplen las reglas del Comedor UV.
     */
    fun validarFormularioRegistro(): Boolean {
        val nombre = binding.etNombre.text?.toString()?.trim().orEmpty()
        val apellidos = binding.etApellidos.text?.toString()?.trim().orEmpty()
        val correo = binding.etEmailRegistro.text?.toString()?.trim().orEmpty().lowercase()
        val telefono = binding.etTelefono.text?.toString()?.trim().orEmpty()
        val password = binding.etPasswordRegistro.text?.toString().orEmpty()
        val confirmar = binding.etConfirmarPassword.text?.toString().orEmpty()

        limpiarErrores()

        if (nombre.length < 2) {
            binding.tilNombre.error = "Ingresa tu nombre"
            return false
        }

        if (apellidos.length < 2) {
            binding.tilApellidos.error = "Ingresa tus apellidos"
            return false
        }

        if (correo.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            binding.tilEmailRegistro.error = "Ingresa un correo electrónico válido"
            return false
        }

        val esDominioUv = correo.endsWith(DOMINIO_ESTUDIANTE_UV) || correo.endsWith(DOMINIO_DOCENTE_UV)
        if (!esDominioUv) {
            binding.tilEmailRegistro.error = "Usa tu correo @uv.mx o @estudiantes.uv.mx"
            return false
        }

        if (telefono.isNotEmpty() && telefono.length != 10) {
            binding.tilTelefono.error = "El teléfono debe tener 10 dígitos"
            return false
        }

        if (password.length < 8) {
            binding.tilPasswordRegistro.error = "La contraseña debe tener al menos 8 caracteres"
            return false
        }

        if (password != confirmar) {
            binding.tilConfirmarPassword.error = "Las contraseñas no coinciden"
            return false
        }

        if (!validarCamposPorRol(correo)) {
            return false
        }

        if (!binding.cbTerminos.isChecked) {
            mostrarErrorBanner("Debes aceptar el aviso de uso de datos del Comedor UV.")
            return false
        }

        return true
    }

    /**
     * Muestra un mensaje de error en el banner superior del formulario de registro.
     *
     * @param mensaje Descripción del error de validación o del backend.
     */
    fun mostrarErrorBanner(mensaje: String) {
        binding.tvRegistroExito.visibility = View.GONE
        binding.tvRegistroError.text = mensaje
        binding.tvRegistroError.visibility = View.VISIBLE
    }

    private fun configurarDesplegables() {
        val adapterSemestres = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            SEMESTRES_UV
        )
        binding.actvSemestreEstudiante.setAdapter(adapterSemestres)
        binding.actvSemestreBecado.setAdapter(adapterSemestres)

        val adapterCategorias = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            CATEGORIAS_DOCENTE
        )
        binding.actvCategoriaDocente.setAdapter(adapterCategorias)
    }

    private fun configurarSelectorRol() {
        binding.toggleGroupRol.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener

            binding.containerCamposEstudiante.visibility = View.GONE
            binding.containerCamposBecado.visibility = View.GONE
            binding.containerCamposDocente.visibility = View.GONE

            when (checkedId) {
                R.id.btnRolEstudiante -> {
                    rolSeleccionado = MainActivity.ROL_ESTUDIANTE
                    binding.containerCamposEstudiante.visibility = View.VISIBLE
                }
                R.id.btnRolBecado -> {
                    rolSeleccionado = MainActivity.ROL_BECADO
                    binding.containerCamposBecado.visibility = View.VISIBLE
                }
                R.id.btnRolDocente -> {
                    rolSeleccionado = MainActivity.ROL_DOCENTE
                    binding.containerCamposDocente.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun configurarMedidorContrasena() {
        binding.etPasswordRegistro.doAfterTextChanged { editable ->
            val clave = editable?.toString().orEmpty()
            if (clave.isEmpty()) {
                binding.layoutPasswordStrength.visibility = View.GONE
                return@doAfterTextChanged
            }

            binding.layoutPasswordStrength.visibility = View.VISIBLE
            var puntaje = 0
            if (clave.length >= 8) puntaje += 35
            if (clave.any { it.isUpperCase() }) puntaje += 20
            if (clave.any { it.isDigit() }) puntaje += 25
            if (clave.any { !it.isLetterOrDigit() }) puntaje += 20

            binding.progressPasswordStrength.progress = puntaje.coerceIn(10, 100)

            val (etiqueta, colorRes) = when {
                puntaje < 50 -> "Débil" to R.color.uv_rojo
                puntaje < 80 -> "Regular" to R.color.uv_amarillo
                else -> "Segura" to R.color.uv_verde
            }

            val color = ContextCompat.getColor(requireContext(), colorRes)
            binding.progressPasswordStrength.progressTintList = ColorStateList.valueOf(color)
            binding.tvPasswordStrengthText.text = etiqueta
            binding.tvPasswordStrengthText.setTextColor(color)
        }
    }

    private fun validarCamposPorRol(correo: String): Boolean {
        return when (rolSeleccionado) {
            MainActivity.ROL_ESTUDIANTE -> {
                val matricula = binding.etMatricula.text?.toString()?.trim().orEmpty()
                val carrera = binding.etCarreraEstudiante.text?.toString()?.trim().orEmpty()

                if (!REGEX_MATRICULA_UV.matches(matricula)) {
                    mostrarErrorBanner("Ingresa una matrícula UV válida (ej. zS22012345).")
                    return false
                }
                if (carrera.isEmpty()) {
                    mostrarErrorBanner("Indica tu carrera universitaria.")
                    return false
                }
                true
            }
            MainActivity.ROL_BECADO -> {
                val carrera = binding.etCarreraBecado.text?.toString()?.trim().orEmpty()
                if (!correo.endsWith(DOMINIO_ESTUDIANTE_UV)) {
                    binding.tilEmailRegistro.error = "Los becados deben registrarse con @estudiantes.uv.mx"
                    return false
                }
                if (carrera.isEmpty()) {
                    mostrarErrorBanner("Indica tu carrera universitaria.")
                    return false
                }
                true
            }
            MainActivity.ROL_DOCENTE -> {
                val numEmpleado = binding.etNumEmpleadoDocente.text?.toString()?.trim().orEmpty()
                val facultad = binding.etFacultad.text?.toString()?.trim().orEmpty()
                val departamento = binding.etDepartamento.text?.toString()?.trim().orEmpty()

                if (!correo.endsWith(DOMINIO_DOCENTE_UV)) {
                    binding.tilEmailRegistro.error = "Los docentes deben usar su correo institucional @uv.mx"
                    return false
                }
                if (numEmpleado.isEmpty() || facultad.isEmpty() || departamento.isEmpty()) {
                    mostrarErrorBanner("Completa tu número de empleado, facultad y departamento.")
                    return false
                }
                true
            }
            else -> true
        }
    }

    private fun limpiarErrores() {
        binding.tilNombre.error = null
        binding.tilApellidos.error = null
        binding.tilEmailRegistro.error = null
        binding.tilTelefono.error = null
        binding.tilPasswordRegistro.error = null
        binding.tilConfirmarPassword.error = null
    }

    private fun ocultarBanners() {
        binding.tvRegistroError.visibility = View.GONE
        binding.tvRegistroExito.visibility = View.GONE
    }

    private fun ejecutarRegistroLocal() {
        val args = Bundle().apply {
            putString(
                LoginFragment.ARG_MENSAJE_EXITO,
                "Cuenta creada correctamente. Ya puedes iniciar sesión con tu correo UV."
            )
        }
        (activity as? MainActivity)?.mostrarMensaje(
            "Registro completado con éxito",
            MainActivity.TipoMensaje.EXITO
        )
        findNavController().navigate(R.id.action_registro_to_login, args)
    }
}