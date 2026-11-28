package mx.uv.comedor.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import mx.uv.comedor.MainActivity
import mx.uv.comedor.R
import mx.uv.comedor.databinding.FragmentAdminMenuBinding

/**
 * Pantalla administrativa de gestión del catálogo de platillos (`fragment_admin_menu.xml`).
 *
 * Divide el catálogo en **Menú del Día** (`rvAdminMenuDia`) y **A la Carta** (`rvAdminCarta`),
 * permite alternar la disponibilidad de venta de cada platillo y recibe altas/ediciones desde
 * [AdminPlatilloFormFragment] mediante `FragmentResultListener`.
 */
class AdminMenuFragment : Fragment() {

    private var _binding: FragmentAdminMenuBinding? = null
    private val binding get() = _binding!!

    private lateinit var menuDiaAdapter: AdminPlatilloAdapter
    private lateinit var cartaAdapter: AdminPlatilloAdapter

    private val catalogoPlatillos = mutableListOf<AdminPlatilloAdapter.PlatilloAdminUi>()
    private var siguienteIdPlatillo: Int = 100

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminMenuBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarListasCatalogo()
        configurarResultadoFormulario()

        binding.btnAdminNuevoPlatillo.setOnClickListener {
            ocultarBanners()
            abrirFormularioPlatillo(platillo = null)
        }

        if (catalogoPlatillos.isEmpty()) {
            cargarCatalogoVistaPrevia()
        } else {
            refrescarSeccionesMenu()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun configurarListasCatalogo() {
        menuDiaAdapter = AdminPlatilloAdapter(
            onEditarClick = { platillo -> abrirFormularioPlatillo(platillo) },
            onToggleDisponibleClick = { platillo -> alternarDisponibilidadPlatillo(platillo) }
        )

        cartaAdapter = AdminPlatilloAdapter(
            onEditarClick = { platillo -> abrirFormularioPlatillo(platillo) },
            onToggleDisponibleClick = { platillo -> alternarDisponibilidadPlatillo(platillo) }
        )

        binding.rvAdminMenuDia.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = menuDiaAdapter
        }

        binding.rvAdminCarta.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = cartaAdapter
        }
    }

    /**
     * Escucha el resultado devuelto por [AdminPlatilloFormFragment] al guardar un platillo nuevo o editado.
     */
    private fun configurarResultadoFormulario() {
        parentFragmentManager.setFragmentResultListener(
            AdminPlatilloFormFragment.REQUEST_KEY_PLATILLO_FORM,
            viewLifecycleOwner
        ) { _, bundle ->
            val idRecibido = bundle.getInt(AdminPlatilloFormFragment.ARG_ID_PLATILLO, -1)
            val precioSubRaw = bundle.getDouble(AdminPlatilloFormFragment.ARG_PRECIO_SUBSIDIADO, -1.0)

            val platilloProcesado = AdminPlatilloAdapter.PlatilloAdminUi(
                idPlatillo = if (idRecibido > 0) idRecibido else siguienteIdPlatillo++,
                nombre = bundle.getString(AdminPlatilloFormFragment.ARG_NOMBRE).orEmpty(),
                descripcion = bundle.getString(AdminPlatilloFormFragment.ARG_DESCRIPCION).orEmpty(),
                tipo = bundle.getString(AdminPlatilloFormFragment.ARG_TIPO) ?: "Menú del Día",
                categoria = bundle.getString(AdminPlatilloFormFragment.ARG_CATEGORIA) ?: "Plato Fuerte",
                precioNormal = bundle.getDouble(AdminPlatilloFormFragment.ARG_PRECIO_NORMAL, 0.0),
                precioSubsidiado = if (precioSubRaw >= 0.0) precioSubRaw else null,
                tiempoPrepMin = bundle.getInt(AdminPlatilloFormFragment.ARG_TIEMPO_PREP, 15),
                imagenUrl = bundle.getString(AdminPlatilloFormFragment.ARG_IMAGEN_URL).orEmpty(),
                disponible = bundle.getBoolean(AdminPlatilloFormFragment.ARG_DISPONIBLE, true),
                calorias = bundle.getDoubleOrNull(AdminPlatilloFormFragment.ARG_CALORIAS),
                proteinas = bundle.getDoubleOrNull(AdminPlatilloFormFragment.ARG_PROTEINAS),
                carbohidratos = bundle.getDoubleOrNull(AdminPlatilloFormFragment.ARG_CARBOS),
                grasas = bundle.getDoubleOrNull(AdminPlatilloFormFragment.ARG_GRASAS),
                fibra = bundle.getDoubleOrNull(AdminPlatilloFormFragment.ARG_FIBRA),
                sodio = bundle.getDoubleOrNull(AdminPlatilloFormFragment.ARG_SODIO),
                azucar = bundle.getDoubleOrNull(AdminPlatilloFormFragment.ARG_AZUCAR),
                huellaCo2 = bundle.getDoubleOrNull(AdminPlatilloFormFragment.ARG_HUELLA_CO2),
                alergenos = bundle.getString(AdminPlatilloFormFragment.ARG_ALERGENOS).orEmpty(),
                esVegetariano = bundle.getBoolean(AdminPlatilloFormFragment.ARG_ES_VEGETARIANO, false),
                esVegano = bundle.getBoolean(AdminPlatilloFormFragment.ARG_ES_VEGANO, false),
                esSinGluten = bundle.getBoolean(AdminPlatilloFormFragment.ARG_ES_SIN_GLUTEN, false)
            )

            val idx = catalogoPlatillos.indexOfFirst { it.idPlatillo == platilloProcesado.idPlatillo }
            if (idx != -1) {
                catalogoPlatillos[idx] = platilloProcesado
                mostrarBannerExito("Platillo \"${platilloProcesado.nombre}\" actualizado.")
            } else {
                catalogoPlatillos.add(0, platilloProcesado)
                mostrarBannerExito("Platillo \"${platilloProcesado.nombre}\" agregado al catálogo.")
            }

            refrescarSeccionesMenu()
        }
    }

    /**
     * Navega hacia `nav_admin_platillo_form` en modo alta (`platillo == null`) o edición.
     */
    private fun abrirFormularioPlatillo(platillo: AdminPlatilloAdapter.PlatilloAdminUi?) {
        val args = if (platillo == null) {
            bundleOf(AdminPlatilloFormFragment.ARG_ID_PLATILLO to -1)
        } else {
            bundleOf(
                AdminPlatilloFormFragment.ARG_ID_PLATILLO to platillo.idPlatillo,
                AdminPlatilloFormFragment.ARG_NOMBRE to platillo.nombre,
                AdminPlatilloFormFragment.ARG_DESCRIPCION to platillo.descripcion,
                AdminPlatilloFormFragment.ARG_TIPO to platillo.tipo,
                AdminPlatilloFormFragment.ARG_CATEGORIA to platillo.categoria,
                AdminPlatilloFormFragment.ARG_PRECIO_NORMAL to platillo.precioNormal,
                AdminPlatilloFormFragment.ARG_PRECIO_SUBSIDIADO to (platillo.precioSubsidiado ?: -1.0),
                AdminPlatilloFormFragment.ARG_TIEMPO_PREP to platillo.tiempoPrepMin,
                AdminPlatilloFormFragment.ARG_IMAGEN_URL to platillo.imagenUrl,
                AdminPlatilloFormFragment.ARG_DISPONIBLE to platillo.disponible,
                AdminPlatilloFormFragment.ARG_ALERGENOS to platillo.alergenos,
                AdminPlatilloFormFragment.ARG_ES_VEGETARIANO to platillo.esVegetariano,
                AdminPlatilloFormFragment.ARG_ES_VEGANO to platillo.esVegano,
                AdminPlatilloFormFragment.ARG_ES_SIN_GLUTEN to platillo.esSinGluten
            ).apply {
                platillo.calorias?.let { putDouble(AdminPlatilloFormFragment.ARG_CALORIAS, it) }
                platillo.proteinas?.let { putDouble(AdminPlatilloFormFragment.ARG_PROTEINAS, it) }
                platillo.carbohidratos?.let { putDouble(AdminPlatilloFormFragment.ARG_CARBOS, it) }
                platillo.grasas?.let { putDouble(AdminPlatilloFormFragment.ARG_GRASAS, it) }
                platillo.fibra?.let { putDouble(AdminPlatilloFormFragment.ARG_FIBRA, it) }
                platillo.sodio?.let { putDouble(AdminPlatilloFormFragment.ARG_SODIO, it) }
                platillo.azucar?.let { putDouble(AdminPlatilloFormFragment.ARG_AZUCAR, it) }
                platillo.huellaCo2?.let { putDouble(AdminPlatilloFormFragment.ARG_HUELLA_CO2, it) }
            }
        }

        runCatching {
            findNavController().navigate(R.id.nav_admin_platillo_form, args)
        }
    }

    /**
     * Activa o desactiva la disponibilidad para venta de un platillo.
     */
    private fun alternarDisponibilidadPlatillo(platillo: AdminPlatilloAdapter.PlatilloAdminUi) {
        val idx = catalogoPlatillos.indexOfFirst { it.idPlatillo == platillo.idPlatillo }
        if (idx == -1) return

        val nuevoEstado = !platillo.disponible
        catalogoPlatillos[idx] = platillo.copy(disponible = nuevoEstado)
        refrescarSeccionesMenu()

        val estadoTexto = if (nuevoEstado) "habilitado" else "desactivado"
        val mensaje = "${platillo.nombre} $estadoTexto para venta."
        mostrarBannerExito(mensaje)
        (activity as? MainActivity)?.mostrarMensaje(
            mensaje,
            if (nuevoEstado) MainActivity.TipoMensaje.EXITO else MainActivity.TipoMensaje.AVISO
        )
    }

    private fun refrescarSeccionesMenu() {
        val delDia = catalogoPlatillos.filter {
            it.tipo.equals("Menú del Día", ignoreCase = true)
        }
        val aLaCarta = catalogoPlatillos.filterNot {
            it.tipo.equals("Menú del Día", ignoreCase = true)
        }

        binding.tvAdminMenuSubtitulo.text =
            "${catalogoPlatillos.size} platillos — ${delDia.size} del día · ${aLaCarta.size} a la carta"

        binding.tvAdminMenuDiaHeader.text = "Menú del Día (${delDia.size})"
        binding.tvAdminCartaHeader.text = "A la Carta (${aLaCarta.size})"

        menuDiaAdapter.submitList(delDia)
        cartaAdapter.submitList(aLaCarta)
    }

    private fun mostrarBannerExito(mensaje: String) {
        binding.tvAdminMenuError.visibility = View.GONE
        binding.tvAdminMenuExito.text = mensaje
        binding.tvAdminMenuExito.visibility = View.VISIBLE
    }

    private fun ocultarBanners() {
        binding.tvAdminMenuExito.visibility = View.GONE
        binding.tvAdminMenuError.visibility = View.GONE
    }

    private fun Bundle.getDoubleOrNull(key: String): Double? =
        if (containsKey(key)) getDouble(key) else null

    private fun cargarCatalogoVistaPrevia() {
        catalogoPlatillos.clear()
        catalogoPlatillos.addAll(
            listOf(
                AdminPlatilloAdapter.PlatilloAdminUi(
                    idPlatillo = 1,
                    nombre = "Chilaquiles Verdes con Pollo",
                    descripcion = "Totopos bañados en salsa verde con pechuga deshebrada, crema y queso fresco.",
                    tipo = "Menú del Día",
                    categoria = "Desayuno",
                    precioNormal = 35.00,
                    precioSubsidiado = 18.00,
                    tiempoPrepMin = 12,
                    disponible = true
                ),
                AdminPlatilloAdapter.PlatilloAdminUi(
                    idPlatillo = 2,
                    nombre = "Mole Poblano con Arroz Rojo",
                    descripcion = "Pieza de pollo bañada en mole tradicional acompañado de arroz rojo y tortillas.",
                    tipo = "Menú del Día",
                    categoria = "Plato Fuerte",
                    precioNormal = 45.00,
                    precioSubsidiado = 20.00,
                    tiempoPrepMin = 15,
                    disponible = true
                ),
                AdminPlatilloAdapter.PlatilloAdminUi(
                    idPlatillo = 3,
                    nombre = "Enfrijoladas Vegetarianas",
                    descripcion = "Tres tortillas rellenas de queso panela bañadas en salsa de frijol negro.",
                    tipo = "Menú del Día",
                    categoria = "Plato Fuerte",
                    precioNormal = 32.00,
                    precioSubsidiado = 16.00,
                    tiempoPrepMin = 10,
                    disponible = true,
                    esVegetariano = true
                ),
                AdminPlatilloAdapter.PlatilloAdminUi(
                    idPlatillo = 10,
                    nombre = "Club Sándwich Universitario",
                    descripcion = "Pan integral tostado con pechuga de pavo, queso manchego, lechuga y tomate.",
                    tipo = "A la Carta",
                    categoria = "Snacks",
                    precioNormal = 38.00,
                    precioSubsidiado = null,
                    tiempoPrepMin = 10,
                    disponible = true
                ),
                AdminPlatilloAdapter.PlatilloAdminUi(
                    idPlatillo = 11,
                    nombre = "Agua Fresca de Horchata (500 ml)",
                    descripcion = "Bebida artesanal de arroz con canela y un toque de vainilla.",
                    tipo = "A la Carta",
                    categoria = "Bebida",
                    precioNormal = 15.00,
                    precioSubsidiado = 8.00,
                    tiempoPrepMin = 2,
                    disponible = false,
                    esVegano = true
                )
            )
        )
        refrescarSeccionesMenu()
    }
}