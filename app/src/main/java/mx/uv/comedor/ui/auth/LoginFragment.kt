package mx.uv.comedor.ui.auth

import android.os.Bundle
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import mx.uv.comedor.MainActivity
import mx.uv.comedor.R
import mx.uv.comedor.databinding.ActivityLoginBinding

/**
 * Pantalla de inicio de sesión para comensales, empleados y administradores del Comedor UV.
 *
 * Vincula el layout `activity_login.xml` mediante [ActivityLoginBinding], valida el correo
 * institucional y contraseña, y redirige al módulo inicial correspondiente al rol autenticado.
 */
class LoginFragment : Fragment() {

    private var _binding: ActivityLoginBinding? = null
    private val binding get() = _binding!!

    companion object {
        const val ARG_MENSAJE_EXITO = "arg_mensaje_exito"
        private const val DOMINIO_ESTUDIANTE_UV = "@estudiantes.uv.mx"
        private const val DOMINIO_INSTITUCIONAL_UV = "@uv.mx"
    }

    /**
     * Infla la vista de inicio de sesión mediante [ActivityLoginBinding].
     *
     * @param inflater Inflador de layouts del fragmento.
     * @param container Contenedor padre en la jerarquía de vistas.
     * @param savedInstanceState Estado previo guardado si existe.
     * @return Vista raíz del formulario de acceso.
     */
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = ActivityLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    /**
     * Configura los eventos de acceso, alertas de estado y navegación hacia el registro.
     *
     * @param view Vista raíz ya inflada.
     * @param savedInstanceState Estado previo guardado si existe.
     */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Si el usuario llega redirigido desde un registro exitoso, mostrar el banner verde
        val mensajePrevio = arguments?.getString(ARG_MENSAJE_EXITO)
        if (!mensajePrevio.isNullOrBlank()) {
            mostrarMensajeExito(mensajePrevio)
        }

        binding.btnLogin.setOnClickListener {
            ocultarBanners()
            if (validarFormularioLogin()) {
                ejecutarInicioSesionLocal()
            }
        }

        binding.tvIrRegistro.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_registro)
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
     * Verifica que el correo electrónico tenga formato válido y que la contraseña no esté vacía.
     *
     * @return `true` si ambos campos cumplen con los requisitos mínimos; `false` en caso contrario.
     */
    fun validarFormularioLogin(): Boolean {
        val correo = binding.etEmail.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()

        binding.tilEmail.error = null
        binding.tilPassword.error = null

        if (correo.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            binding.tilEmail.error = "Ingresa un correo electrónico válido"
            return false
        }

        if (password.isEmpty()) {
            binding.tilPassword.error = "Ingresa tu contraseña"
            return false
        }

        return true
    }

    /**
     * Muestra un mensaje de error en el banner superior del formulario de acceso.
     *
     * @param mensaje Descripción del error devuelto por validación o por el servidor.
     */
    fun mostrarErrorBanner(mensaje: String) {
        binding.tvLoginMensaje.visibility = View.GONE
        binding.tvLoginError.text = mensaje
        binding.tvLoginError.visibility = View.VISIBLE
    }

    /**
     * Muestra un aviso positivo en el banner superior (ej. cuenta registrada o sesión cerrada).
     *
     * @param mensaje Texto informativo a desplegar.
     */
    fun mostrarMensajeExito(mensaje: String) {
        binding.tvLoginError.visibility = View.GONE
        binding.tvLoginMensaje.text = mensaje
        binding.tvLoginMensaje.visibility = View.VISIBLE
    }

    /**
     * Alterna el indicador de carga y bloquea el botón principal mientras responde el servidor.
     *
     * @param cargando `true` durante la petición HTTP; `false` al finalizar.
     */
    fun establecerCargando(cargando: Boolean) {
        binding.btnLogin.isEnabled = !cargando
        binding.progressLogin.visibility = if (cargando) View.VISIBLE else View.GONE
    }

    private fun ocultarBanners() {
        binding.tvLoginError.visibility = View.GONE
        binding.tvLoginMensaje.visibility = View.GONE
    }

    private fun ejecutarInicioSesionLocal() {
        val correo = binding.etEmail.text?.toString()?.trim().orEmpty().lowercase()
        val mainActivity = activity as? MainActivity ?: return

        // Asignación provisional por prefijo/dominio mientras se conecta AuthRepository
        val rolAsignado = when {
            correo.startsWith("admin") -> MainActivity.ROL_ADMIN
            correo.startsWith("empleado") || correo.startsWith("cocina") -> MainActivity.ROL_EMPLEADO
            correo.startsWith("becado") -> MainActivity.ROL_BECADO
            correo.endsWith(DOMINIO_INSTITUCIONAL_UV) -> MainActivity.ROL_DOCENTE
            correo.endsWith(DOMINIO_ESTUDIANTE_UV) -> MainActivity.ROL_ESTUDIANTE
            else -> MainActivity.ROL_ESTUDIANTE
        }

        mainActivity.aplicarConfiguracionPorRol(
            rol = rolAsignado,
            nombreCompleto = correo.substringBefore("@").replace(".", " ").uppercase(),
            email = correo
        )

        val destinoInicial = when (rolAsignado) {
            MainActivity.ROL_ADMIN -> R.id.nav_admin_dashboard
            MainActivity.ROL_EMPLEADO -> R.id.nav_empleado_dashboard
            else -> R.id.nav_menu
        }

        findNavController().navigate(destinoInicial)
        mainActivity.mostrarMensaje("Bienvenido al Comedor UV", MainActivity.TipoMensaje.EXITO)
    }
}