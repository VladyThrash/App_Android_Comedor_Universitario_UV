package mx.uv.comedor.ui.admin

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.R
import mx.uv.comedor.databinding.ItemAdminBecadoBinding

/**
 * Adaptador de lista para el padrón de estudiantes pre-aprobados con beca alimenticia
 * (`item_admin_becado.xml`).
 *
 * Muestra cada registro autorizado con:
 * - Nombre completo, matrícula institucional y correo `@estudiantes.uv.mx`.
 * - Insignia cromática de tipo de beca (`COMPLETA` en verde o `PARCIAL` en azul).
 * - Cuota de comidas semanales asignadas, fecha límite de vigencia y notas opcionales.
 * - Botones de acción para extender la vigencia o revocar la autorización del padrón.
 *
 * @property onActualizarVigenciaClick Callback disparado al pulsar `Actualizar vigencia`.
 * @property onRevocarClick Callback disparado al pulsar `Revocar`.
 */
class AdminBecadoAdapter(
    private val onActualizarVigenciaClick: (BecadoAutorizadoUi) -> Unit,
    private val onRevocarClick: (BecadoAutorizadoUi) -> Unit
) : ListAdapter<AdminBecadoAdapter.BecadoAutorizadoUi, AdminBecadoAdapter.BecadoViewHolder>(
    BecadoDiffCallback()
) {

    /**
     * Modelo de presentación de un estudiante dentro de la lista de becados autorizados.
     *
     * @property idAutorizacion Identificador único del registro en la tabla de pre-aprobados.
     * @property matricula Matrícula universitaria normalizada en mayúsculas (ej. `ZS22000145`).
     * @property emailInstitucional Correo electrónico institucional del estudiante.
     * @property nombreCompleto Nombre completo del beneficiario.
     * @property tipoBeca Modalidad otorgada (`Completa` o `Parcial`).
     * @property comidasPorSemana Número máximo de comidas subsidiadas por semana.
     * @property vigenciaHasta Fecha límite de validez en formato ISO (`YYYY-MM-DD`).
     * @property notas Observaciones administrativas opcionales sobre la convocatoria o estatus.
     * @property vigente `true` si la fecha de vigencia no ha expirado; `false` si ya venció.
     */
    data class BecadoAutorizadoUi(
        val idAutorizacion: Int,
        val matricula: String,
        val emailInstitucional: String,
        val nombreCompleto: String,
        val tipoBeca: String,
        val comidasPorSemana: Int,
        val vigenciaHasta: String,
        val notas: String? = null,
        val vigente: Boolean = true
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BecadoViewHolder {
        // Inflar el layout XML `item_admin_becado.xml` mediante ViewBinding
        val binding = ItemAdminBecadoBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return BecadoViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BecadoViewHolder, position: Int) {
        // Vincular el elemento de la posición solicitada con su ViewHolder correspondiente
        holder.vincular(getItem(position))
    }

    /**
     * ViewHolder que enlaza los datos de [BecadoAutorizadoUi] con las vistas de `item_admin_becado.xml`.
     *
     * @property binding Referencia tipada a los componentes visuales de la tarjeta.
     */
    inner class BecadoViewHolder(
        private val binding: ItemAdminBecadoBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        /**
         * Puebla los textos, colores de insignias, notas opcionales y listeners de cada tarjeta.
         *
         * @param item Instancia de [BecadoAutorizadoUi] con los datos del estudiante autorizado.
         */
        fun vincular(item: BecadoAutorizadoUi) {
            val context = binding.root.context
            val esCompleta = item.tipoBeca.equals("Completa", ignoreCase = true)

            // 1. Asignar nombre, matrícula y correo institucional
            binding.tvAdminBecadoNombre.text = item.nombreCompleto
            binding.tvAdminBecadoCorreoMatricula.text =
                "${item.matricula.uppercase()} · ${item.emailInstitucional}"

            // 2. Estilizar insignia de modalidad de beca (verde para Completa, azul para Parcial)
            binding.tvAdminBecadoTipoBadge.text = item.tipoBeca.uppercase()
            if (esCompleta) {
                binding.tvAdminBecadoTipoBadge.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.uv_verde_light))
                binding.tvAdminBecadoTipoBadge.setTextColor(
                    ContextCompat.getColor(context, R.color.uv_verde_dark)
                )
            } else {
                binding.tvAdminBecadoTipoBadge.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.uv_azul_light))
                binding.tvAdminBecadoTipoBadge.setTextColor(
                    ContextCompat.getColor(context, R.color.uv_azul_dark)
                )
            }

            // 3. Formatear cuota semanal y estado de vigencia
            binding.tvAdminBecadoCuotaVigencia.text =
                "${item.comidasPorSemana} comidas/sem · Vigencia: ${item.vigenciaHasta}"

            if (item.vigente) {
                binding.cardAdminBecado.alpha = 1.0f
                binding.tvAdminBecadoEstadoBadge.text = "AUTORIZADO"
                binding.tvAdminBecadoEstadoBadge.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.uv_verde_light))
                binding.tvAdminBecadoEstadoBadge.setTextColor(
                    ContextCompat.getColor(context, R.color.uv_verde_dark)
                )
            } else {
                // Atenuar tarjetas cuya fecha de vigencia haya vencido
                binding.cardAdminBecado.alpha = 0.74f
                binding.tvAdminBecadoEstadoBadge.text = "VENCIDA"
                binding.tvAdminBecadoEstadoBadge.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.uv_amarillo_light))
                binding.tvAdminBecadoEstadoBadge.setTextColor(
                    ContextCompat.getColor(context, R.color.uv_amarillo_texto)
                )
            }

            // 4. Mostrar bloque de notas administrativas solo si existe texto registrado
            val notasLimpias = item.notas?.trim().orEmpty()
            if (notasLimpias.isNotEmpty()) {
                binding.tvAdminBecadoNotas.visibility = View.VISIBLE
                binding.tvAdminBecadoNotas.text = "Nota: $notasLimpias"
            } else {
                binding.tvAdminBecadoNotas.visibility = View.GONE
            }

            // 5. Registrar listeners de actualización de vigencia y revocación del padrón
            binding.btnAdminBecadoRenovar.setOnClickListener {
                onActualizarVigenciaClick(item)
            }
            binding.btnAdminBecadoRevocar.setOnClickListener {
                onRevocarClick(item)
            }
        }
    }

    /**
     * Comparador DiffUtil para calcular diferencias puntuales al agregar, renovar o revocar becados.
     */
    private class BecadoDiffCallback : DiffUtil.ItemCallback<BecadoAutorizadoUi>() {
        override fun areItemsTheSame(
            oldItem: BecadoAutorizadoUi,
            newItem: BecadoAutorizadoUi
        ): Boolean = oldItem.idAutorizacion == newItem.idAutorizacion

        override fun areContentsTheSame(
            oldItem: BecadoAutorizadoUi,
            newItem: BecadoAutorizadoUi
        ): Boolean = oldItem == newItem
    }
}