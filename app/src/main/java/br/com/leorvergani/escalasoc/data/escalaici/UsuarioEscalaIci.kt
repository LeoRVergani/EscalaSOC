package br.com.leorvergani.escalasoc.data.escalaici

/** Espelha `usuarios/{login}` do Escala-ICI (`lib/modelos.ts`, `Usuario`). */
data class UsuarioEscalaIci(
    val login: String,
    val nome: String,
    val email: String,
    val cargo: String,
    val equipeId: String,
    val nivelHierarquico: Int,
    val turnoPadrao: String,
    val ativo: Boolean,
    val perfil: String?,
    val escopo: String?
)
