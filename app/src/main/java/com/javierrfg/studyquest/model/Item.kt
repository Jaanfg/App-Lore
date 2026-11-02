package com.javierrfg.studyquest.model

data class Item(
    val id: Int,
    val titulo: String,
    val asignatura: String,
    val dificultad: String,
    val recompensaXp: Int,
    val descripcion: String,
    val fechaEntrega: String
)

// Lista de misiones de prueba para demostrar la aplicación
val listaMisionesIniciales = mutableListOf(
    Item(
        id = 1,
        titulo = "Derrotar al Jefe: Compose",
        asignatura = "Programación Apps Móviles",
        dificultad = "Oro (Difícil)",
        recompensaXp = 500,
        descripcion = "Implementar 5 pantallas en Jetpack Compose con NavHost, NavController y parámetros.",
        fechaEntrega = "Viernes 23:59 hrs"
    ),
    Item(
        id = 2,
        titulo = "Modelo Relacional",
        asignatura = "Base de Datos",
        dificultad = "Plata (Media)",
        recompensaXp = 300,
        descripcion = "Aplicar correctamente Claves Primarias (PK) y Claves Foráneas (FK) en el diagrama para ordenar las tablas del sistema.",
        fechaEntrega = "Lunes 18:00 hrs"
    ),
    Item(
        id = 3,
        titulo = "Rutas API",
        asignatura = "Programación Backend",
        dificultad = "Bronce (Fácil)",
        recompensaXp = 150,
        descripcion = "Documentar los endpoints principales y verificar códigos de respuesta HTTP.",
        fechaEntrega = "Miércoles 12:00 hrs"
    )
)
