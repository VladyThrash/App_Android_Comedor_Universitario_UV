package com.example.comedor_universitario_uv.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.comedor_universitario_uv.R
import com.example.comedor_universitario_uv.data.CartManager
import com.example.comedor_universitario_uv.data.SessionManager
import com.example.comedor_universitario_uv.data.model.PlatilloItem
import com.example.comedor_universitario_uv.databinding.FragmentDetallePlatilloBinding
import kotlinx.serialization.json.Json
import java.util.Locale

class DetallePlatilloFragment : Fragment(R.layout.fragment_detalle_platillo) {

    private var cantidad = 1

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentDetallePlatilloBinding.bind(view)

        val platilloJson = arguments?.getString("platillo_json")
        val platillo = platilloJson?.let { runCatching { Json.decodeFromString<PlatilloItem>(it) }.getOrNull() }

        if (platillo == null) {
            findNavController().popBackStack()
            return
        }

        binding.tvNombreDetalle.text = platillo.nombrePlatillo
        binding.tvCategoriaDetalle.text = platillo.turnoMenu ?: platillo.categoriaPlatillo
        binding.tvDescripcionDetalle.text = buildString {
            append(platillo.descripcion ?: "Preparado al momento en el Comedor Universitario UV.")
            if (platillo.calorias != null) append("\n\nCalorías: ${platillo.calorias.toInt()} kcal")
            if (!platillo.alergenos.isNullOrBlank()) append("\nAlérgenos: ${platillo.alergenos}")
        }

        val tieneBeca = SessionManager.usuarioActual.value?.tieneBecaActiva == true
        val precioMostrar = if (tieneBeca && platillo.tipo == "MENU" && platillo.precioSubsidiado != null) {
            platillo.precioSubsidiado
        } else {
            platillo.precio
        }
        binding.tvPrecioDetalle.text = String.format(Locale.US, "$%.2f", precioMostrar)

        binding.btnMenosDetalle.setOnClickListener {
            if (cantidad > 1) {
                cantidad--
                binding.tvCantidadDetalle.text = cantidad.toString()
            }
        }

        binding.btnMasDetalle.setOnClickListener {
            if (cantidad < 10) {
                cantidad++
                binding.tvCantidadDetalle.text = cantidad.toString()
            }
        }

        binding.btnAgregarCarrito.setOnClickListener {
            val notas = binding.etNotas.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            CartManager.agregar(platillo, cantidad, notas)
            Toast.makeText(requireContext(), "Agregado al carrito", Toast.LENGTH_SHORT).show()
            findNavController().navigate(R.id.carritoFragment)
        }
    }
}