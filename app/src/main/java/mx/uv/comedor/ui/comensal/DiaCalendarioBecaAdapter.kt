package mx.uv.comedor.ui.comensal

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import mx.uv.comedor.R
import mx.uv.comedor.databinding.ItemDiaCalendarioBecaBinding

/**
 * Adaptador para las 5 tarjetas de días hábiles (Lunes a Viernes) del calendario de beca
 * alimenticia (`item_dia_calendario_beca.xml`).
 *
 * Permite apartar o liberar turnos de Desayuno y Comida respetando el cupo semanal
 * y deshabilitando turnos de días que ya transcurrieron.
 */
class DiaCalendarioBecaAdapter(
    private val onToggleTurno: (DiaCalendarioBecaUi, String) -> Unit
) : ListAdapter<DiaCalendarioBecaAdapter.DiaCalendarioBecaUi, DiaCalendarioBecaAdapter.DiaViewHolder>(
    DiaDiffCallback()
) {

    /**
     * Modelo de estado diario de apartados de beca.
     */
    data class DiaCalendarioBecaUi(
        val fechaIso: String,
        val nombreDia: String,
        val fechaCorta: String,
        val esHoy: Boolean = false,
        val esPasado: Boolean = false,
        val desayunoApartado: Boolean = false,
        val comidaApartada: Boolean = false
    )

    companion object {
        const val TURNO_DESAYUNO = "DESAYUNO"
        const val TURNO_COMIDA = "COMIDA"
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DiaViewHolder {
        val binding = ItemDiaCalendarioBecaBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DiaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DiaViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    inner class DiaViewHolder(
        private val binding: ItemDiaCalendarioBecaBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun vincular(dia: DiaCalendarioBecaUi) {
            val context = binding.root.context
            binding.tvDiaNombre.text = if (dia.esHoy) "${dia.nombreDia} • HOY" else dia.nombreDia
            binding.tvDiaFecha.text = dia.fechaCorta

            val colorCabecera = when {
                dia.esHoy -> R.color.uv_verde_dark
                dia.esPasado -> R.color.uv_gris_500
                else -> R.color.uv_azul
            }
            binding.layoutDiaHeader.setBackgroundColor(ContextCompat.getColor(context, colorCabecera))

            configurarBotonTurno(
                boton = binding.btnSlotDesayuno,
                apartado = dia.desayunoApartado,
                esPasado = dia.esPasado
            )
            configurarBotonTurno(
                boton = binding.btnSlotComida,
                apartado = dia.comidaApartada,
                esPasado = dia.esPasado
            )

            binding.btnSlotDesayuno.setOnClickListener {
                if (!dia.esPasado) {
                    onToggleTurno(dia, TURNO_DESAYUNO)
                }
            }
            binding.btnSlotComida.setOnClickListener {
                if (!dia.esPasado) {
                    onToggleTurno(dia, TURNO_COMIDA)
                }
            }
        }

        private fun configurarBotonTurno(
            boton: MaterialButton,
            apartado: Boolean,
            esPasado: Boolean
        ) {
            val context = boton.context
            boton.isEnabled = !esPasado
            boton.alpha = if (esPasado) 0.55f else 1.0f

            if (apartado) {
                boton.text = "Apartado"
                boton.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.uv_verde_light))
                boton.setTextColor(ContextCompat.getColor(context, R.color.uv_verde_dark))
            } else {
                boton.text = if (esPasado) "Cerrado" else "+ Apartar"
                boton.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.uv_gris_200))
                boton.setTextColor(ContextCompat.getColor(context, R.color.uv_gris_700))
            }
        }
    }

    private class DiaDiffCallback : DiffUtil.ItemCallback<DiaCalendarioBecaUi>() {
        override fun areItemsTheSame(
            oldItem: DiaCalendarioBecaUi,
            newItem: DiaCalendarioBecaUi
        ): Boolean = oldItem.fechaIso == newItem.fechaIso

        override fun areContentsTheSame(
            oldItem: DiaCalendarioBecaUi,
            newItem: DiaCalendarioBecaUi
        ): Boolean = oldItem == newItem
    }
}