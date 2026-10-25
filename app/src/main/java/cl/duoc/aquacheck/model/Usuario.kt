package cl.duoc.aquacheck.model

// Eliminamos la declaración del enum class Rol de aquí
// porque ya existe en Enums.kt

data class Usuario(
    val nombre: String,
    val rol: Rol
)