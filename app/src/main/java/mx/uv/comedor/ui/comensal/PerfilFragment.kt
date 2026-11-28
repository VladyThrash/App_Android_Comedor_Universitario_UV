package mx.uv.comedor.ui.comensal

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayout
import mx.uv.comedor.MainActivity
import mx.uv.comedor.R
import mx.uv.comedor.databinding.FragmentPerfilBinding
import java.util.Calendar
import java.util.Locale

/**
 * Pantalla de perfil y configuración de cuenta del comensal (`fragment_perfil.xml`).
 *
 * Organiza en 5 pestañas deslizables:
 * 1. **Datos personales**: edición de nombre, apellidos y teléfono institucional/personal.
 * 2. **Seguridad**: cambio de contraseña con cierre automático de sesión al confirmar.
 * 3. **Mis Tarjetas**: gestión de tarjetas enmascaradas (solo últimos 4 dígitos).
 * 4. **Mi beca**: progreso semanal de comidas subsidiadas y vigencia semestral.
 * 5. **Datos académicos**: matrícula, carrera y semestre de solo lectura.
 */
class PerfilFragment : Fragment() {

    private var _binding: FragmentPerfilBinding? = null
    private val binding get() = _binding!!

    private lateinit var tarjetasAdapter: TarjetaGuardadaAdapter
    private val tarjetasGuardadas = mutableListOf<TarjetaGuardadaAdapter.TarjetaGuardadaUi>()
    private var siguienteIdTarjeta = 3

    companion object {
        private val MESES_TARJETA = (1..12).map { String.format(Locale.US, "%02d", it) }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPerfilBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarPestanasPerfil()
        configurarTabDatosPersonales()
        configurarTabSeguridad()
        configurarTabTarjetas()
        cargarDatosVistaPrevia()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun configurarPestanasPerfil() {
        binding.tabLayoutPerfil.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                ocultarAlertas()
                val posicion = tab?.position ?: 0
                binding.panelPerfilDatos.visibility = if (posicion == 0) View.VISIBLE else View.GONE
                binding.panelPerfilSeguridad.visibility = if (posicion == 1) View.VISIBLE else View.GONE
                binding.panelPerfilTarjetas.visibility = if (posicion == 2) View.VISIBLE else View.GONE
                binding.panelPerfilBeca.visibility = if (posicion == 3) View.VISIBLE else View.GONE
                binding.panelPerfilAcademico.visibility = if (posicion == 4) View.VISIBLE else View.GONE
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) = Unit
            override fun onTabReselected(tab: TabLayout.Tab?) = Unit
        })
    }

    private fun configurarTabDatosPersonales() {
        binding.btnGuardarDatosPerfil.setOnClickListener {
            ocultarAlertas()
            val nombre = binding.etPerfilNombre.text?.toString()?.trim().orEmpty()
            val apellidos = binding.etPerfilApellidos.text?.toString()?.trim().orEmpty()
            val telefono = binding.etPerfilTelefono.text?.toString()?.trim().orEmpty()

            if (nombre.length < 2 || apellidos.length < 2) {
                mostrarAlertaError("Ingresa tu nombre y apellidos completos.")
                return@setOnClickListener
            }

            if (telefono.isNotEmpty() && telefono.length != 10) {
                mostrarAlertaError("El número telefónico debe contener exactamente 10 dígitos.")
                return@setOnClickListener
            }

            val nombreCompleto = "$nombre $apellidos"
            binding.tvPerfilNombreCompleto.text = nombreCompleto
            binding.tvPerfilIniciales.text = obtenerIniciales(nombre, apellidos)

            mostrarAlertaExito("Tus datos personales se actualizaron correctamente.")
            (activity as? MainActivity)?.mostrarMensaje(
                "Perfil actualizado",
                MainActivity.TipoMensaje.EXITO
            )
        }
    }

    private fun configurarTabSeguridad() {
        binding.etPassNueva.doAfterTextChanged { editable ->
            val nueva = editable?.toString().orEmpty()
            if (nueva.isEmpty()) {
                binding.tvMsgPassNueva.visibility = View.GONE
                return@doAfterTextChanged
            }
            binding.tvMsgPassNueva.visibility = View.VISIBLE
            if (nueva.length < 8) {
                binding.tvMsgPassNueva.text = "Faltan ${8 - nueva.length} caracteres (mínimo 8)."
                binding.tvMsgPassNueva.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.uv_rojo)
                )
            } else {
                binding.tvMsgPassNueva.text = "Longitud válida."
                binding.tvMsgPassNueva.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.uv_verde_dark)
                )
            }
        }

        binding.btnCambiarPassword.setOnClickListener {
            ocultarAlertas()
            val actual = binding.etPassActual.text?.toString().orEmpty()
            val nueva = binding.etPassNueva.text?.toString().orEmpty()
            val confirmar = binding.etPassConfirmar.text?.toString().orEmpty()

            if (actual.isEmpty()) {
                mostrarAlertaError("Ingresa tu contraseña actual.")
                return@setOnClickListener
            }
            if (nueva.length < 8) {
                mostrarAlertaError("La nueva contraseña debe tener al menos 8 caracteres.")
                return@setOnClickListener
            }
            if (nueva == actual) {
                mostrarAlertaError("La nueva contraseña debe ser distinta a la actual.")
                return@setOnClickListener
            }
            if (nueva != confirmar) {
                mostrarAlertaError("La confirmación de contraseña no coincide.")
                return@setOnClickListener
            }

            (activity as? MainActivity)?.apply {
                aplicarConfiguracionPorRol(MainActivity.ROL_INVITADO, "Invitado", "")
                mostrarMensaje(
                    "Contraseña actualizada. Inicia sesión nuevamente.",
                    MainActivity.TipoMensaje.EXITO
                )
            }
            findNavController().navigate(R.id.nav_login)
        }
    }

    private fun configurarTabTarjetas() {
        tarjetasAdapter = TarjetaGuardadaAdapter(
            onMarcarPredeterminada = { tarjeta ->
                for (i in tarjetasGuardadas.indices) {
                    tarjetasGuardadas[i] = tarjetasGuardadas[i].copy(
                        predeterminada = (tarjetasGuardadas[i].idTarjeta == tarjeta.idTarjeta)
                    )
                }
                refrescarListaTarjetas()
                mostrarAlertaExito("La tarjeta •••• ${tarjeta.ultimosCuatro} es ahora tu método predeterminado.")
            },
            onEliminarTarjeta = { tarjeta ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Eliminar tarjeta")
                    .setMessage("¿Deseas eliminar la tarjeta ${tarjeta.alias} (•••• ${tarjeta.ultimosCuatro})?")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Eliminar") { _, _ ->
                        tarjetasGuardadas.removeAll { it.idTarjeta == tarjeta.idTarjeta }
                        if (tarjetasGuardadas.isNotEmpty() && tarjetasGuardadas.none { it.predeterminada }) {
                            tarjetasGuardadas[0] = tarjetasGuardadas[0].copy(predeterminada = true)
                        }
                        refrescarListaTarjetas()
                        mostrarAlertaExito("Tarjeta eliminada de tu cuenta.")
                    }
                    .show()
            }
        )

        binding.rvTarjetasGuardadas.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = tarjetasAdapter
        }

        // Formateo visual en bloques de 4 dígitos mientras se captura la tarjeta
        binding.etTarjetaNumero.addTextChangedListener(object : TextWatcher {
            private var editando = false
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                if (editando || s == null) return
                editando = true
                val digitos = s.toString().filter { it.isDigit() }.take(16)
                val formateado = digitos.chunked(4).joinToString(" ")
                if (s.toString() != formateado) {
                    s.replace(0, s.length, formateado)
                }
                editando = false
            }
        })

        val adapterMes = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            MESES_TARJETA
        )
        binding.actvTarjetaMes.setAdapter(adapterMes)

        val anioActual = Calendar.getInstance().get(Calendar.YEAR)
        val aniosDisponibles = (anioActual..(anioActual + 10)).map { it.toString() }
        val adapterAnio = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            aniosDisponibles
        )
        binding.actvTarjetaAnio.setAdapter(adapterAnio)

        binding.btnGuardarTarjeta.setOnClickListener {
            guardarNuevaTarjeta()
        }
    }

    private fun guardarNuevaTarjeta() {
        ocultarAlertas()
        val alias = binding.etTarjetaAlias.text?.toString()?.trim().orEmpty()
        val digitos = binding.etTarjetaNumero.text?.toString()?.filter { it.isDigit() }.orEmpty()
        val titular = binding.etTarjetaTitular.text?.toString()?.trim().orEmpty()
        val mes = binding.actvTarjetaMes.text?.toString()?.trim().orEmpty()
        val anio = binding.actvTarjetaAnio.text?.toString()?.trim().orEmpty()
        val predeterminada = binding.cbTarjetaPredeterminada.isChecked || tarjetasGuardadas.isEmpty()

        if (alias.isEmpty()) {
            mostrarAlertaError("Asigna un alias para identificar tu tarjeta.")
            return
        }
        if (digitos.length < 15) {
            mostrarAlertaError("Ingresa un número de tarjeta válido (15 o 16 dígitos).")
            return
        }
        if (titular.length < 3) {
            mostrarAlertaError("Ingresa el nombre del titular de la tarjeta.")
            return
        }
        if (mes.isEmpty() || anio.isEmpty()) {
            mostrarAlertaError("Selecciona el mes y año de vencimiento.")
            return
        }

        val ultimosCuatro = digitos.takeLast(4)
        val vencimientoCorto = "$mes/${anio.takeLast(2)}"

        if (predeterminada) {
            for (i in tarjetasGuardadas.indices) {
                tarjetasGuardadas[i] = tarjetasGuardadas[i].copy(predeterminada = false)
            }
        }

        tarjetasGuardadas.add(
            TarjetaGuardadaAdapter.TarjetaGuardadaUi(
                idTarjeta = siguienteIdTarjeta++,
                alias = alias,
                ultimosCuatro = ultimosCuatro,
                titular = titular,
                vencimiento = vencimientoCorto,
                predeterminada = predeterminada
            )
        )

        // Limpiar formulario para no retener el número completo en memoria de vista
        binding.etTarjetaAlias.text?.clear()
        binding.etTarjetaNumero.text?.clear()
        binding.etTarjetaTitular.text?.clear()
        binding.actvTarjetaMes.setText("", false)
        binding.actvTarjetaAnio.setText("", false)
        binding.cbTarjetaPredeterminada.isChecked = false

        refrescarListaTarjetas()
        mostrarAlertaExito("Tarjeta terminación •••• $ultimosCuatro agregada correctamente.")
    }

    private fun refrescarListaTarjetas() {
        if (tarjetasGuardadas.isEmpty()) {
            binding.layoutSinTarjetas.visibility = View.VISIBLE
            binding.rvTarjetasGuardadas.visibility = View.GONE
        } else {
            binding.layoutSinTarjetas.visibility = View.GONE
            binding.rvTarjetasGuardadas.visibility = View.VISIBLE
            tarjetasAdapter.submitList(tarjetasGuardadas.toList())
        }
    }

    private fun cargarDatosVistaPrevia() {
        val mainActivity = activity as? MainActivity
        val rol = mainActivity?.obtenerRolActual() ?: MainActivity.ROL_ESTUDIANTE

        val nombreDemo = "Vladimir"
        val apellidosDemo = "Yepez Contreras"
        val correoDemo = "zs22000000@estudiantes.uv.mx"

        binding.tvPerfilIniciales.text = obtenerIniciales(nombreDemo, apellidosDemo)
        binding.tvPerfilNombreCompleto.text = "$nombreDemo $apellidosDemo"
        binding.tvPerfilEmailHeader.text = correoDemo
        binding.tvPerfilRolBadge.text = rol

        binding.etPerfilNombre.setText(nombreDemo)
        binding.etPerfilApellidos.setText(apellidosDemo)
        binding.etPerfilEmailDisabled.setText(correoDemo)
        binding.etPerfilTelefono.setText("2291234567")

        // Resumen de beca
        val usadas = 2
        val maximo = 5
        val restantes = (maximo - usadas).coerceAtLeast(0)
        binding.tvBecaConteoUso.text = "$usadas / $maximo"
        binding.progressBecaUso.progress = (usadas * 100) / maximo
        binding.tvBecaDescripcionRestante.text =
            "Te quedan $restantes comidas de beca disponibles esta semana."
        binding.tvBecaTipo.text = "Alimentaria Completa"
        binding.tvBecaVigencia.text = "2026-08-01 al 2026-12-15"
        binding.tvBecaEstadoVigencia.text =
            if (rol == MainActivity.ROL_BECADO) "Activa" else "No asignada"

        // Datos académicos
        binding.tvAcademicoMatricula.text = "zS22000000"
        binding.tvAcademicoCarrera.text = "Ingeniería Informática"
        binding.tvAcademicoSemestre.text = "7°"

        // Tarjetas de ejemplo
        tarjetasGuardadas.clear()
        tarjetasGuardadas.addAll(
            listOf(
                TarjetaGuardadaAdapter.TarjetaGuardadaUi(
                    idTarjeta = 1,
                    alias = "Mi tarjeta principal",
                    ultimosCuatro = "4821",
                    titular = "VLADIMIR YEPEZ CONTRERAS",
                    vencimiento = "09/29",
                    predeterminada = true
                ),
                TarjetaGuardadaAdapter.TarjetaGuardadaUi(
                    idTarjeta = 2,
                    alias = "Débito universitaria",
                    ultimosCuatro = "9014",
                    titular = "VLADIMIR YEPEZ CONTRERAS",
                    vencimiento = "04/28",
                    predeterminada = false
                )
            )
        )
        refrescarListaTarjetas()
    }

    private fun obtenerIniciales(nombre: String, apellidos: String): String {
        val ini1 = nombre.trim().firstOrNull()?.uppercaseChar() ?: 'U'
        val ini2 = apellidos.trim().firstOrNull()?.uppercaseChar() ?: 'V'
        return "$ini1$ini2"
    }

    private fun mostrarAlertaExito(mensaje: String) {
        binding.tvPerfilAlertaError.visibility = View.GONE
        binding.tvPerfilAlertaExito.text = mensaje
        binding.tvPerfilAlertaExito.visibility = View.VISIBLE
    }

    private fun mostrarAlertaError(mensaje: String) {
        binding.tvPerfilAlertaExito.visibility = View.GONE
        binding.tvPerfilAlertaError.text = mensaje
        binding.tvPerfilAlertaError.visibility = View.VISIBLE
    }

    private fun ocultarAlertas() {
        binding.tvPerfilAlertaExito.visibility = View.GONE
        binding.tvPerfilAlertaError.visibility = View.GONE
    }
}