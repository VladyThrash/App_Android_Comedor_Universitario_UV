package com.example.comedor_universitario_uv.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.comedor_universitario_uv.R
import com.example.comedor_universitario_uv.data.CartManager
import com.example.comedor_universitario_uv.data.model.PlatilloItem
import com.example.comedor_universitario_uv.data.repository.MenuRepository
import com.example.comedor_universitario_uv.databinding.FragmentMenuBinding
import com.example.comedor_universitario_uv.ui.adapter.PlatilloAdapter
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MenuFragment : Fragment(R.layout.fragment_menu) {

    private val menuRepository = MenuRepository()
    private var platillosDia: List<PlatilloItem> = emptyList()
    private var platillosCarta: List<PlatilloItem> = emptyList()
    private lateinit var adapter: PlatilloAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentMenuBinding.bind(view)

        val formatoFecha = SimpleDateFormat("EEEE d 'de' MMMM", Locale("es", "MX"))
        binding.tvFecha.text = formatoFecha.format(Date()).replaceFirstChar { it.uppercase() }

        adapter = PlatilloAdapter(
            onPlatilloClick = { platillo ->
                val json = Json.encodeToString(platillo)
                findNavController().navigate(R.id.detallePlatilloFragment, bundleOf("platillo_json" to json))
            },
            onAgregarClick = { platillo ->
                CartManager.agregar(platillo, 1)
                Toast.makeText(requireContext(), "${platillo.nombrePlatillo} agregado al carrito", Toast.LENGTH_SHORT).show()
            }
        )

        binding.rvPlatillos.layoutManager = LinearLayoutManager(requireContext())
        binding.rvPlatillos.adapter = adapter

        binding.chipGroupCategorias.setOnCheckedStateChangeListener { _, checkedIds ->
            aplicarFiltro(binding, checkedIds.firstOrNull() ?: R.id.chipTodo)
        }

        cargarMenu(binding)
    }

    private fun cargarMenu(binding: FragmentMenuBinding) {
        binding.pbMenu.visibility = View.VISIBLE
        binding.tvVacio.visibility = View.GONE

        viewLifecycleOwner.lifecycleScope.launch {
            val resDia = async { menuRepository.obtenerMenuDelDia() }.await()
            val resCarta = async { menuRepository.obtenerMenuCarta() }.await()

            binding.pbMenu.visibility = View.GONE

            val error = resDia.exceptionOrNull() ?: resCarta.exceptionOrNull()
            if (error != null) {
                binding.tvVacio.text = "Error al cargar menú: ${error.message}"
                binding.tvVacio.visibility = View.VISIBLE
                return@launch
            }

            platillosDia = resDia.getOrDefault(emptyList())
            platillosCarta = resCarta.getOrDefault(emptyList())
            aplicarFiltro(binding, binding.chipGroupCategorias.checkedChipId)
        }
    }

    private fun aplicarFiltro(binding: FragmentMenuBinding, chipId: Int) {
        val filtrados = when (chipId) {
            R.id.chipDesayuno -> platillosDia.filter { it.turnoMenu == "DESAYUNO" }
            R.id.chipComida -> platillosDia.filter { it.turnoMenu == "COMIDA" }
            R.id.chipCarta -> platillosCarta
            else -> platillosDia + platillosCarta
        }
        adapter.submitList(filtrados)
        binding.tvVacio.visibility = if (filtrados.isEmpty()) View.VISIBLE else View.GONE
    }
}