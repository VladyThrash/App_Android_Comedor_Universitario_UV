package mx.uv.comedor.ui.admin

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.uv.comedor.R
import mx.uv.comedor.databinding.ItemAdminUsuarioBinding

/**
 * Adaptador de lista para el directorio administrativo de usuarios (`item_admin_usuario.xml`).
 *
 * Renderiza cada cuenta institucional con:
 * - Avatar circular con iniciales (`tvUsuarioItemIniciales`).
 * - Nombre completo (`tvUsuarioItemNombre`) y correo (`tvUsuarioItemEmail`).
 * - Insignia cromática de rol (`tvUsuarioItemRolBadge`) y etiqueta de estado (`tvUsuarioItemEstado`).
 * - Botón `Detalle` (`btnUsuarioItemDetalle`) para abrir `fragment_admin_usuario_detalle.xml`.
 *
 * @property onVerDetalleClick Callback disparado al pulsar `Detalle` o la fila del usuario.
 */
class AdminUsuarioAdapter(
    private val onVerDetalleClick: (AdminUsuarioUi) -> Unit
) : ListAdapter<AdminUsuarioAdapter.AdminUsuarioUi, AdminUsuarioAdapter.AdminUsuarioViewHolder>(
    AdminUsuarioDiffCallback()
) {

    /**
     * Modelo de presentación de una cuenta de usuario dentro del módulo de Administración.
     */
    data class AdminUsuarioUi(
        val idUsuario: Int,
        val iniciales: String,
        val nombreCompleto: String,
        val correo: String,
        val identificadorYDependencia: String,
        val rol: String,
        val telefono: String = "2291234567",
        val fechaRegistro: String = "2026-08-14",
        val activo: Boolean = true
    )

    companion object {
        const val ROL_ESTUDIANTE = "ESTUDIANTE"
        const val ROL_BECADO = "BECADO"
        const val ROL_DOCENTE = "DOCENTE"
        const val ROL_EMPLEADO = "EMPLEADO"
        const val ROL_ADMIN = "ADMIN"
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AdminUsuarioViewHolder {
        // Inflar el layout XML `item_admin_usuario.xml` mediante ViewBinding
        val binding = ItemAdminUsuarioBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return AdminUsuarioViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AdminUsuarioViewHolder, position: Int) {
        holder.vincular(getItem(position))
    }

    /**
     * ViewHolder que enlaza los datos de [AdminUsuarioUi] con `item_admin_usuario.xml`.
     */
    inner class AdminUsuarioViewHolder(
        private val binding: ItemAdminUsuarioBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        /**
         * Puebla el avatar, nombre, correo, badge de rol, estado operativo y acción `Detalle`.
         */
        fun vincular(usuario: AdminUsuarioUi) {
            val context = binding.root.context
            val rolNorm = usuario.rol.uppercase()

            binding.tvUsuarioItemIniciales.text = usuario.iniciales
            binding.tvUsuarioItemNombre.text = usuario.nombreCompleto
            binding.tvUsuarioItemEmail.text = usuario.correo
            binding.tvUsuarioItemRolBadge.text = rolNorm

            // Seleccionar esquema cromático de la insignia según el rol
            val (fondoRol, textoRol) = when (rolNorm) {
                ROL_BECADO -> Pair(R.color.uv_verde_light, R.color.uv_verde_dark)
                ROL_DOCENTE -> Pair(R.color.uv_amarillo_light, R.color.uv_amarillo_texto)
                ROL_EMPLEADO -> Pair(R.color.uv_gris_200, R.color.uv_gris_900)
                ROL_ADMIN -> Pair(R.color.uv_rojo_light, R.color.uv_rojo_dark)
                else -> Pair(R.color.uv_azul_light, R.color.uv_azul)
            }

            binding.tvUsuarioItemRolBadge.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(context, fondoRol))
            binding.tvUsuarioItemRolBadge.setTextColor(
                ContextCompat.getColor(context, textoRol)
            )

            // Mostrar estado Activo (verde) o Suspendido (rojo)
            if (usuario.activo) {
                binding.root.alpha = 1.0f
                binding.tvUsuarioItemEstado.text = "Activo"
                binding.tvUsuarioItemEstado.setTextColor(
                    ContextCompat.getColor(context, R.color.uv_verde)
                )
            } else {
                binding.root.alpha = 0.72f
                binding.tvUsuarioItemEstado.text = "Suspendido"
                binding.tvUsuarioItemEstado.setTextColor(
                    ContextCompat.getColor(context, R.color.uv_rojo)
                )
            }

            // Abrir pantalla de detalle de usuario (`fragment_admin_usuario_detalle.xml`)
            binding.btnUsuarioItemDetalle.setOnClickListener {
                onVerDetalleClick(usuario)
            }
            binding.root.setOnClickListener {
                onVerDetalleClick(usuario)
            }
        }
    }

    private class AdminUsuarioDiffCallback : DiffUtil.ItemCallback<AdminUsuarioUi>() {
        override fun areItemsTheSame(
            oldItem: AdminUsuarioUi,
            newItem: AdminUsuarioUi
        ): Boolean = oldItem.idUsuario == newItem.idUsuario

        override fun areContentsTheSame(
            oldItem: AdminUsuarioUi,
            newItem: AdminUsuarioUi
        ): Boolean = oldItem == newItem
    }
}