package mx.uv.comedor.ui.admin

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import mx.uv.comedor.R
import mx.uv.comedor.databinding.FragmentAdminUsuarioDetalleBinding
import java.util.Locale

/**
 * Pantalla administrativa de consulta de perfil individual de usuario
 * (`fragment_admin_usuario_detalle.xml`).
 *
 * Muestra la ficha completa del miembro seleccionado desde [AdminUsuariosFragment]:
 * - Avatar circular con iniciales (`tvUsuarioDetIniciales`), nombre (`tvUsuarioDetNombre`),
 *   correo institucional (`tvUsuarioDetEmail`) e insignia cromática de rol (`tvUsuarioDetRolBadge`).
 * - Tarjeta de información con teléfono de contacto (`tvUsuarioDetTelefono`),
 *   fecha de alta en la plataforma (`tvUsuarioDetFechaRegistro`) y estado de cuenta (`tvUsuarioDetEstado`).
 * - Botón superior `Volver a usuarios` (`btnVolverAUsuarios`) para regresar al directorio.
 */
class AdminUsuarioDetalleFragment : Fragment() {

    // Referencia nullable al binding de la vista; se nulifica en onDestroyView para evitar fugas de memoria
    private var _binding: FragmentAdminUsuarioDetalleBinding? = null
    private val binding get() = _binding!!

    // Datos recibidos por argumentos desde AdminUsuariosFragment
    private var iniciales: String = "UV"
    private var nombreCompleto: String = "Usuario Universitario"
    private var correo: String = "usuario@estudiantes.uv.mx"
    private var rol: String = AdminUsuarioAdapter.ROL_ESTUDIANTE
    private var telefono: String = "No registrado"
    private var fechaRegistro: String = "2026-08-14"
    private var cuentaActiva: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Recuperar todos los parámetros enviados en el Bundle de navegación
        arguments?.let { args ->
            iniciales = args.getString(AdminUsuariosFragment.ARG_INICIALES_USUARIO) ?: "UV"
            nombreCompleto =
                args.getString(AdminUsuariosFragment.ARG_NOMBRE_USUARIO) ?: "Usuario Universitario"
            correo =
                args.getString(AdminUsuariosFragment.ARG_CORREO_USUARIO) ?: "usuario@estudiantes.uv.mx"
            rol = args.getString(AdminUsuariosFragment.ARG_ROL_USUARIO)
                ?: AdminUsuarioAdapter.ROL_ESTUDIANTE
            telefono = args.getString(AdminUsuariosFragment.ARG_TELEFONO_USUARIO) ?: "No registrado"
            fechaRegistro =
                args.getString(AdminUsuariosFragment.ARG_FECHA_REGISTRO_USUARIO) ?: "2026-08-14"
            cuentaActiva = args.getBoolean(AdminUsuariosFragment.ARG_ACTIVO_USUARIO, true)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflar el layout XML `fragment_admin_usuario_detalle.xml` mediante ViewBinding
        _binding = FragmentAdminUsuarioDetalleBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Configurar botón superior de regreso al listado general de usuarios
        binding.btnVolverAUsuarios.setOnClickListener {
            findNavController().navigateUp()
        }

        // 2. Poblar la ficha completa con los datos recibidos
        renderizarFichaUsuario()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Liberar la referencia al binding cuando se destruye la vista
        _binding = null
    }

    /**
     * Asigna textos y estilos cromáticos a la cabecera con avatar y a la tarjeta de información.
     */
    private fun renderizarFichaUsuario() {
        val context = requireContext()
        val rolNorm = rol.uppercase(Locale.ROOT)

        // 1. Poblar cabecera: iniciales, nombre completo, correo e insignia de rol
        binding.tvUsuarioDetIniciales.text = iniciales
        binding.tvUsuarioDetNombre.text = nombreCompleto
        binding.tvUsuarioDetEmail.text = correo
        binding.tvUsuarioDetRolBadge.text = rolNorm

        // Aplicar esquema cromático correspondiente al rol asignado
        val (fondoRol, textoRol) = when (rolNorm) {
            AdminUsuarioAdapter.ROL_BECADO -> Pair(R.color.uv_verde_light, R.color.uv_verde_dark)
            AdminUsuarioAdapter.ROL_DOCENTE -> Pair(R.color.uv_amarillo_light, R.color.uv_amarillo_texto)
            AdminUsuarioAdapter.ROL_EMPLEADO -> Pair(R.color.uv_gris_200, R.color.uv_gris_900)
            AdminUsuarioAdapter.ROL_ADMIN -> Pair(R.color.uv_rojo_light, R.color.uv_rojo_dark)
            else -> Pair(R.color.uv_azul_light, R.color.uv_azul)
        }

        binding.tvUsuarioDetRolBadge.backgroundTintList =
            ColorStateList.valueOf(ContextCompat.getColor(context, fondoRol))
        binding.tvUsuarioDetRolBadge.setTextColor(
            ContextCompat.getColor(context, textoRol)
        )

        // 2. Poblar filas de la tarjeta "Información": teléfono, fecha de registro y estado
        binding.tvUsuarioDetTelefono.text = telefono
        binding.tvUsuarioDetFechaRegistro.text = fechaRegistro

        if (cuentaActiva) {
            binding.tvUsuarioDetEstado.text = "Activa"
            binding.tvUsuarioDetEstado.setTextColor(
                ContextCompat.getColor(context, R.color.uv_verde)
            )
        } else {
            binding.tvUsuarioDetEstado.text = "Suspendida"
            binding.tvUsuarioDetEstado.setTextColor(
                ContextCompat.getColor(context, R.color.uv_rojo)
            )
        }
    }
}