package mx.uv.comedor.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.tabs.TabLayout
import mx.uv.comedor.R
import mx.uv.comedor.databinding.FragmentAdminUsuariosBinding

/**
 * Pantalla administrativa de directorio y filtrado de usuarios (`fragment_admin_usuarios.xml`).
 *
 * Permite filtrar por rol mediante `tabLayoutUsuariosRol`, buscar por nombre o correo
 * y navegar hacia `nav_admin_usuario_detalle` (`fragment_admin_usuario_detalle.xml`)
 * al pulsar `Detalle` en cualquier tarjeta.
 */
class AdminUsuariosFragment : Fragment() {

    private var _binding: FragmentAdminUsuariosBinding? = null
    private val binding get() = _binding!!

    private lateinit var usuariosAdapter: AdminUsuarioAdapter
    private val directorioCompleto = mutableListOf<AdminUsuarioAdapter.AdminUsuarioUi>()
    private var indiceTabRolSeleccionado: Int = 0

    companion object {
        const val ARG_ID_USUARIO = "arg_id_usuario"
        const val ARG_INICIALES_USUARIO = "arg_iniciales_usuario"
        const val ARG_NOMBRE_USUARIO = "arg_nombre_usuario"
        const val ARG_CORREO_USUARIO = "arg_correo_usuario"
        const val ARG_META_USUARIO = "arg_meta_usuario"
        const val ARG_ROL_USUARIO = "arg_rol_usuario"
        const val ARG_TELEFONO_USUARIO = "arg_telefono_usuario"
        const val ARG_FECHA_REGISTRO_USUARIO = "arg_fecha_registro_usuario"
        const val ARG_ACTIVO_USUARIO = "arg_activo_usuario"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminUsuariosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarListaUsuarios()
        configurarPestanasYBuscador()
        cargarDirectorioVistaPrevia()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun configurarListaUsuarios() {
        usuariosAdapter = AdminUsuarioAdapter { usuario ->
            abrirDetalleUsuario(usuario)
        }

        binding.rvAdminUsuarios.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = usuariosAdapter
        }
    }

    /**
     * Navega hacia `fragment_admin_usuario_detalle.xml` enviando los datos del usuario seleccionado.
     */
    private fun abrirDetalleUsuario(usuario: AdminUsuarioAdapter.AdminUsuarioUi) {
        val args = bundleOf(
            ARG_ID_USUARIO to usuario.idUsuario,
            ARG_INICIALES_USUARIO to usuario.iniciales,
            ARG_NOMBRE_USUARIO to usuario.nombreCompleto,
            ARG_CORREO_USUARIO to usuario.correo,
            ARG_META_USUARIO to usuario.identificadorYDependencia,
            ARG_ROL_USUARIO to usuario.rol,
            ARG_TELEFONO_USUARIO to usuario.telefono,
            ARG_FECHA_REGISTRO_USUARIO to usuario.fechaRegistro,
            ARG_ACTIVO_USUARIO to usuario.activo
        )
        runCatching {
            findNavController().navigate(R.id.nav_admin_usuario_detalle, args)
        }
    }

    private fun configurarPestanasYBuscador() {
        binding.tabLayoutUsuariosRol.addOnTabSelectedListener(
            object : TabLayout.OnTabSelectedListener {
                override fun onTabSelected(tab: TabLayout.Tab?) {
                    indiceTabRolSeleccionado = tab?.position ?: 0
                    aplicarFiltrosYRenderizar()
                }

                override fun onTabUnselected(tab: TabLayout.Tab?) = Unit
                override fun onTabReselected(tab: TabLayout.Tab?) = Unit
            }
        )

        binding.etBuscarUsuariosAdmin.doAfterTextChanged {
            aplicarFiltrosYRenderizar()
        }

        binding.etBuscarUsuariosAdmin.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                aplicarFiltrosYRenderizar()
                true
            } else {
                false
            }
        }

        binding.btnBuscarUsuariosAdmin.setOnClickListener {
            aplicarFiltrosYRenderizar()
        }
    }

    private fun aplicarFiltrosYRenderizar() {
        val consulta = binding.etBuscarUsuariosAdmin.text?.toString()?.trim().orEmpty()

        val rolFiltro: String? = when (indiceTabRolSeleccionado) {
            1 -> AdminUsuarioAdapter.ROL_ESTUDIANTE
            2 -> AdminUsuarioAdapter.ROL_BECADO
            3 -> AdminUsuarioAdapter.ROL_DOCENTE
            4 -> AdminUsuarioAdapter.ROL_EMPLEADO
            5 -> AdminUsuarioAdapter.ROL_ADMIN
            else -> null
        }

        val filtrados = directorioCompleto.filter { usuario ->
            val coincideRol = rolFiltro == null ||
                usuario.rol.equals(rolFiltro, ignoreCase = true)

            val coincideTexto = consulta.isEmpty() ||
                usuario.nombreCompleto.contains(consulta, ignoreCase = true) ||
                usuario.correo.contains(consulta, ignoreCase = true) ||
                usuario.identificadorYDependencia.contains(consulta, ignoreCase = true)

            coincideRol && coincideTexto
        }

        binding.tvAdminUsuariosSubtitulo.text =
            "${directorioCompleto.size} usuarios registrados — Mostrando ${filtrados.size}"

        if (filtrados.isEmpty()) {
            binding.tvAdminUsuariosVacio.visibility = View.VISIBLE
            binding.rvAdminUsuarios.visibility = View.GONE
        } else {
            binding.tvAdminUsuariosVacio.visibility = View.GONE
            binding.rvAdminUsuarios.visibility = View.VISIBLE
            usuariosAdapter.submitList(filtrados.toList())
        }
    }

    private fun cargarDirectorioVistaPrevia() {
        directorioCompleto.clear()
        directorioCompleto.addAll(
            listOf(
                AdminUsuarioAdapter.AdminUsuarioUi(
                    idUsuario = 1,
                    iniciales = "VY",
                    nombreCompleto = "Vladimir Yepez Contreras",
                    correo = "zs22000000@estudiantes.uv.mx",
                    identificadorYDependencia = "Matrícula: S22000000 · FIEE Boca del Río",
                    rol = AdminUsuarioAdapter.ROL_ADMIN,
                    activo = true
                ),
                AdminUsuarioAdapter.AdminUsuarioUi(
                    idUsuario = 2,
                    iniciales = "JS",
                    nombreCompleto = "Juan Pablo Salas González",
                    correo = "zs22000145@estudiantes.uv.mx",
                    identificadorYDependencia = "Matrícula: S22000145 · FIEE Boca del Río",
                    rol = AdminUsuarioAdapter.ROL_BECADO,
                    activo = true
                ),
                AdminUsuarioAdapter.AdminUsuarioUi(
                    idUsuario = 3,
                    iniciales = "MR",
                    nombreCompleto = "Mariana Ríos Castellanos",
                    correo = "zs23004812@estudiantes.uv.mx",
                    identificadorYDependencia = "Matrícula: S23004812 · Facultad de Enfermería",
                    rol = AdminUsuarioAdapter.ROL_ESTUDIANTE,
                    activo = true
                ),
                AdminUsuarioAdapter.AdminUsuarioUi(
                    idUsuario = 4,
                    iniciales = "CM",
                    nombreCompleto = "Dr. Carlos Mendoza Hernández",
                    correo = "cmendoza@uv.mx",
                    identificadorYDependencia = "No. Personal: 41892 · Académico FIEE",
                    rol = AdminUsuarioAdapter.ROL_DOCENTE,
                    activo = true
                ),
                AdminUsuarioAdapter.AdminUsuarioUi(
                    idUsuario = 5,
                    iniciales = "LG",
                    nombreCompleto = "Laura Gómez Domínguez",
                    correo = "lgomez@uv.mx",
                    identificadorYDependencia = "No. Personal: 50311 · Cocina y Caja POS",
                    rol = AdminUsuarioAdapter.ROL_EMPLEADO,
                    activo = true
                ),
                AdminUsuarioAdapter.AdminUsuarioUi(
                    idUsuario = 6,
                    iniciales = "AT",
                    nombreCompleto = "Alejandro Torres Aguilar",
                    correo = "zs21009934@estudiantes.uv.mx",
                    identificadorYDependencia = "Matrícula: S21009934 · Facultad de Ingeniería",
                    rol = AdminUsuarioAdapter.ROL_BECADO,
                    activo = false
                )
            )
        )
        aplicarFiltrosYRenderizar()
    }
}