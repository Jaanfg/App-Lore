package com.javierrfg.lore.model

enum class BiomaTablero(
    val titulo: String,
    val subtitulo: String
) {
    ALDEA_INICIO("Aldea de Inicio", "Primeros pasos de tu campaña académica"),
    BOSQUE_SUSURROS("Bosque de los Susurros", "Rutas bifurcadas entre seguridad y botín"),
    PANTANO_MALDITO("Pantano Maldito", "Bruma espesa y atajo por Puerta Sellada"),
    CIUDADELA_JEFE("Ciudadela del Jefe", "Asalto final al guardián del semestre")
}

enum class TipoCasilla(
    val titulo: String,
    val descripcion: String
) {
    CAMINO_REAL("Camino Real", "Avance seguro con recompensa base de monedas."),
    COFRE_GREMIO("Cofre del Gremio", "Entrega monedas, objetos útiles o un dado adicional."),
    PUERTA_SELLADA("Puerta Sellada", "Atajo directo hacia la Ciudadela. Exige 1 Llave."),
    TRAMPA_FOSO("Trampa de Foso", "Hace retroceder casillas o descuenta monedas. Se evita con Escudo."),
    PANTANO_MALDICION("Pantano Maldito", "Aplica Ralentizado: reduce a la mitad tu próximo dado."),
    EMBOSCADA_BANDIDOS("Emboscada de Bandidos", "Dispara un duelo rápido de dados para defender tu botín."),
    TABERNA_MERCADER("Taberna del Mercader", "Tienda temporal para comprar Escudos, Pociones, Llaves o Dados."),
    CASILLA_DUELO("Arena de Duelo", "Desafío de dados con gran recompensa extra si ganas."),
    CIUDADELA_JEFE("Ciudadela del Jefe", "Desafía al Jefe de la campaña según tu nivel académico.")
}

enum class ItemTaberna(
    val nombre: String,
    val descripcion: String,
    val costoMonedas: Int
) {
    ESCUDO("Escudo del Gremio", "Bloquea automáticamente una Trampa de Foso.", 35),
    POCION("Poción Purificadora", "Limpia al instante el estado Ralentizado del Pantano.", 30),
    LLAVE("Llave de Atajo", "Permite cruzar la Puerta Sellada del Pantano Maldito.", 55),
    DADO_CARGADO("Dado Cargado", "Asegura un tiro alto (4, 5 o 6) en tu siguiente avance.", 45)
}

data class JefeCiudadela(
    val campanaNumero: Int,
    val nombre: String,
    val titulo: String,
    val nivelRequerido: Int,
    val vidaMaxima: Int
)

object CatalogoJefesCiudadela {

    /**
     * Si el Jefe supera al estudiante por 3 o mas niveles, lo derrota con facilidad
     * y lo obliga a subir de nivel completando misiones en sus asignaturas.
     */
    const val MARGEN_DERROTA_AUTOMATICA = 3

    fun obtenerJefeParaCampana(campanasCompletadas: Int): JefeCiudadela {
        val numeroCampana = campanasCompletadas + 1
        return when (campanasCompletadas) {
            0 -> JefeCiudadela(
                campanaNumero = 1,
                nombre = "Centinela del Umbral",
                titulo = "Guardián de la Primera Entrega",
                nivelRequerido = 3,
                vidaMaxima = 100
            )
            1 -> JefeCiudadela(
                campanaNumero = 2,
                nombre = "Vigía de los Susurros",
                titulo = "Custodio del Semestre Medio",
                nivelRequerido = 6,
                vidaMaxima = 130
            )
            2 -> JefeCiudadela(
                campanaNumero = 3,
                nombre = "Señor de la Procrastinación",
                titulo = "Tirano del Pantano",
                nivelRequerido = 9,
                vidaMaxima = 160
            )
            3 -> JefeCiudadela(
                campanaNumero = 4,
                nombre = "Archiduque del Semestre",
                titulo = "Señor de la Ciudadela",
                nivelRequerido = 11,
                vidaMaxima = 200
            )
            else -> {
                val extra = campanasCompletadas - 3
                JefeCiudadela(
                    campanaNumero = numeroCampana,
                    nombre = "Soberano del Examen Final",
                    titulo = "Leyenda de la Campaña #$numeroCampana",
                    nivelRequerido = 11 + (extra * 2),
                    vidaMaxima = 200 + (extra * 35)
                )
            }
        }
    }
}

data class CasillaTablero(
    val id: Int,
    val nombre: String,
    val bioma: BiomaTablero,
    val tipo: TipoCasilla,
    val x: Float,
    val y: Float,
    val siguientes: List<Int>,
    val anterior: Int? = null,
    val requiereLlave: Boolean = false
)

/**
 * Estado persistente del tablero en Cloud Firestore:
 * usuarios/{uid}/tablero/estado
 */
data class EstadoTablero(
    val uidUsuario: String = "",
    val casillaActualId: Int = 0,
    val dadosDisponibles: Int = 2,
    val dadosGanadosHoy: Int = 0,
    val fechaUltimoRegistroDia: String = "",
    val monedas: Int = 60,
    val escudos: Int = 1,
    val pociones: Int = 1,
    val llaves: Int = 1,
    val dadosCargados: Int = 0,
    val ralentizado: Boolean = false,
    val vidaJefeActual: Int = 100,
    val vidaJefeMaxima: Int = 100,
    val campanasCompletadas: Int = 0,
    val bloquesEnfoqueCompletados: Int = 0,
    // Metricas para desbloquear trofeos en RecompensasScreen
    val duelosGanados: Int = 0,
    val puertasSelladasAbiertas: Int = 0,
    val biomaMaximoAlcanzado: Int = 0,
    val misionesAportadas: Int = 0,
    val ultimaActualizacion: Long = 0L
)

/**
 * Eventos que pueden ocurrir en el tablero durante el juego que la interfaz y los minijuegos consumen
 * sin depender de la logica de Firestore.
 */
sealed class EventoTablero {
    data object Ninguno : EventoTablero()

    data class ElegirBifurcacion(
        val casillaOrigenId: Int,
        val opcionesIds: List<Int>,
        val pasosRestantes: Int
    ) : EventoTablero()

    data class MinijuegoDuelo(
        val titulo: String,
        val nombreRival: String,
        val monedasEnJuego: Int,
        val esDueloEspecial: Boolean
    ) : EventoTablero()

    data class TabernaAbierta(
        val nombreTaberna: String
    ) : EventoTablero()

    data class EncuentroJefe(
        val jefe: JefeCiudadela,
        val vidaActual: Int,
        val nivelJugador: Int,
        val ultimoGolpeDetalle: String? = null
    ) : EventoTablero()

    data class DerrotaPorNivel(
        val jefe: JefeCiudadela,
        val nivelJugador: Int,
        val monedasPerdidas: Int,
        val casillaRetiradaNombre: String
    ) : EventoTablero()

    data class ResultadoCasilla(
        val titulo: String,
        val detalle: String,
        val esPositivo: Boolean
    ) : EventoTablero()
}

/**
 * Grafo del mapa medieval de Lore,
 * 4 biomas y 2 bifurcaciones.
 */
object MapaMedievalLore {

    const val CASILLA_INICIO_ID = 0
    const val CASILLA_CAMPAMENTO_PRE_CIUDADELA_ID = 27
    const val CASILLA_JEFE_ID = 35
    const val TOPE_DADOS_DIARIOS = 6

    val casillas: List<CasillaTablero> = listOf(
        // BIOMA 1: ALDEA DE INICIO (0 a 7)
        CasillaTablero(0, "Puerta de la Aldea", BiomaTablero.ALDEA_INICIO, TipoCasilla.CAMINO_REAL, 0.50f, 0.035f, listOf(1), null),
        CasillaTablero(1, "Plaza del Estudio", BiomaTablero.ALDEA_INICIO, TipoCasilla.CAMINO_REAL, 0.30f, 0.068f, listOf(2), 0),
        CasillaTablero(2, "Cofre del Aprendiz", BiomaTablero.ALDEA_INICIO, TipoCasilla.COFRE_GREMIO, 0.18f, 0.102f, listOf(3), 1),
        CasillaTablero(3, "Sendero de Piedra", BiomaTablero.ALDEA_INICIO, TipoCasilla.CAMINO_REAL, 0.36f, 0.132f, listOf(4), 2),
        CasillaTablero(4, "Taberna del Búho", BiomaTablero.ALDEA_INICIO, TipoCasilla.TABERNA_MERCADER, 0.58f, 0.158f, listOf(5), 3),
        CasillaTablero(5, "Molino de los Libros", BiomaTablero.ALDEA_INICIO, TipoCasilla.CAMINO_REAL, 0.78f, 0.186f, listOf(6), 4),
        CasillaTablero(6, "Puente Quebradizo", BiomaTablero.ALDEA_INICIO, TipoCasilla.TRAMPA_FOSO, 0.64f, 0.218f, listOf(7), 5),
        CasillaTablero(7, "Cruce del Bosque", BiomaTablero.ALDEA_INICIO, TipoCasilla.CAMINO_REAL, 0.50f, 0.252f, listOf(8, 12), 6),

        // BIOMA 2: BOSQUE DE LOS SUSURROS (8 a 17)
        CasillaTablero(8, "Senda Tranquila", BiomaTablero.BOSQUE_SUSURROS, TipoCasilla.CAMINO_REAL, 0.26f, 0.292f, listOf(9), 7),
        CasillaTablero(9, "Claro Dorado", BiomaTablero.BOSQUE_SUSURROS, TipoCasilla.COFRE_GREMIO, 0.17f, 0.338f, listOf(10), 8),
        CasillaTablero(10, "Arroyo de Tinta", BiomaTablero.BOSQUE_SUSURROS, TipoCasilla.CAMINO_REAL, 0.21f, 0.386f, listOf(11), 9),
        CasillaTablero(11, "Niebla Espesa", BiomaTablero.BOSQUE_SUSURROS, TipoCasilla.PANTANO_MALDICION, 0.30f, 0.432f, listOf(16), 10),

        CasillaTablero(12, "Emboscada del Roble", BiomaTablero.BOSQUE_SUSURROS, TipoCasilla.EMBOSCADA_BANDIDOS, 0.74f, 0.292f, listOf(13), 7),
        CasillaTablero(13, "Reliquia Oculta", BiomaTablero.BOSQUE_SUSURROS, TipoCasilla.COFRE_GREMIO, 0.83f, 0.338f, listOf(14), 12),
        CasillaTablero(14, "Arena del Guardián", BiomaTablero.BOSQUE_SUSURROS, TipoCasilla.CASILLA_DUELO, 0.79f, 0.386f, listOf(15), 13),
        CasillaTablero(15, "Tesoro del Bosque", BiomaTablero.BOSQUE_SUSURROS, TipoCasilla.COFRE_GREMIO, 0.70f, 0.432f, listOf(16), 14),

        CasillaTablero(16, "Posada de Susurros", BiomaTablero.BOSQUE_SUSURROS, TipoCasilla.TABERNA_MERCADER, 0.50f, 0.470f, listOf(17), 11),
        CasillaTablero(17, "Linde del Pantano", BiomaTablero.BOSQUE_SUSURROS, TipoCasilla.CAMINO_REAL, 0.50f, 0.506f, listOf(18), 16),

        // BIOMA 3: PANTANO MALDITO (18 a 27)
        CasillaTablero(18, "Encrucijada de Bruma", BiomaTablero.PANTANO_MALDITO, TipoCasilla.CAMINO_REAL, 0.50f, 0.542f, listOf(19, 25), 17),

        CasillaTablero(19, "Ciénaga Lenta", BiomaTablero.PANTANO_MALDITO, TipoCasilla.PANTANO_MALDICION, 0.26f, 0.580f, listOf(20), 18),
        CasillaTablero(20, "Foso de Raíces", BiomaTablero.PANTANO_MALDITO, TipoCasilla.TRAMPA_FOSO, 0.16f, 0.618f, listOf(21), 19),
        CasillaTablero(21, "Acecho del Pantano", BiomaTablero.PANTANO_MALDITO, TipoCasilla.EMBOSCADA_BANDIDOS, 0.22f, 0.656f, listOf(22), 20),
        CasillaTablero(22, "Cofre Hundido", BiomaTablero.PANTANO_MALDITO, TipoCasilla.COFRE_GREMIO, 0.36f, 0.688f, listOf(23), 21),
        CasillaTablero(23, "Bruma Oscura", BiomaTablero.PANTANO_MALDITO, TipoCasilla.PANTANO_MALDICION, 0.22f, 0.722f, listOf(24), 22),
        CasillaTablero(24, "Salida del Fango", BiomaTablero.PANTANO_MALDITO, TipoCasilla.CAMINO_REAL, 0.34f, 0.752f, listOf(27), 23),

        CasillaTablero(25, "Puerta Sellada", BiomaTablero.PANTANO_MALDITO, TipoCasilla.PUERTA_SELLADA, 0.76f, 0.618f, listOf(26), 18, requiereLlave = true),
        CasillaTablero(26, "Bóveda del Atajo", BiomaTablero.PANTANO_MALDITO, TipoCasilla.COFRE_GREMIO, 0.76f, 0.696f, listOf(27), 25),

        CasillaTablero(27, "Campamento Real", BiomaTablero.PANTANO_MALDITO, TipoCasilla.TABERNA_MERCADER, 0.50f, 0.782f, listOf(28), 24),

        // BIOMA 4: CIUDADELA DEL JEFE (28 a 35)
        CasillaTablero(28, "Muralla Exterior", BiomaTablero.CIUDADELA_JEFE, TipoCasilla.CAMINO_REAL, 0.28f, 0.815f, listOf(29), 27),
        CasillaTablero(29, "Foso de Fortaleza", BiomaTablero.CIUDADELA_JEFE, TipoCasilla.TRAMPA_FOSO, 0.18f, 0.854f, listOf(30), 28),
        CasillaTablero(30, "Armería Real", BiomaTablero.CIUDADELA_JEFE, TipoCasilla.COFRE_GREMIO, 0.34f, 0.888f, listOf(31), 29),
        CasillaTablero(31, "Guardia de la Torre", BiomaTablero.CIUDADELA_JEFE, TipoCasilla.EMBOSCADA_BANDIDOS, 0.56f, 0.875f, listOf(32), 30),
        CasillaTablero(32, "Escalinata de Piedra", BiomaTablero.CIUDADELA_JEFE, TipoCasilla.CAMINO_REAL, 0.78f, 0.865f, listOf(33), 31),
        CasillaTablero(33, "Antesala del Duelo", BiomaTablero.CIUDADELA_JEFE, TipoCasilla.CASILLA_DUELO, 0.82f, 0.908f, listOf(34), 32),
        CasillaTablero(34, "Umbral del Trono", BiomaTablero.CIUDADELA_JEFE, TipoCasilla.CAMINO_REAL, 0.70f, 0.946f, listOf(35), 33),
        CasillaTablero(35, "Ciudadela del Jefe", BiomaTablero.CIUDADELA_JEFE, TipoCasilla.CIUDADELA_JEFE, 0.46f, 0.972f, emptyList(), 34)
    )

    private val mapaPorId: Map<Int, CasillaTablero> = casillas.associateBy { it.id }

    fun obtenerCasilla(id: Int): CasillaTablero {
        return mapaPorId[id] ?: casillas.first()
    }
}