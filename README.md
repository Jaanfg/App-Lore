# Lore — Gestor Académico Gamificado (Android)

**Lore** es una aplicación nativa para Android desarrollada en **Kotlin** y **Jetpack Compose** que transforma la organización universitaria en una aventura. Combina gestión local de misiones académicas, crónicas de estudio en la nube con bibliografía real y geolocalización GPS, un tablero medieval interactivo con jefes escalados por nivel y un sistema de accesibilidad y personalización.

---

## Funcionalidades Principales

### 1. Gestión Académica y Combate de Enfoque (Room + MVVM)
* **Tablero de Misiones (`ListadoScreen`, `ItemCard`):** búsqueda en tiempo real y filtros por estado (*Todas, Pendientes, Completadas*) y rango (*Oro, Plata, Bronce*).
* **Batalla contra el Jefe (`DetalleScreen`):** temporizador de enfoque con barra de HP, **Apuesta de Honor** en XP y detección anti-distracción mediante ciclo de vida (`ON_PAUSE` dispara un contraataque del jefe).
* **Calendario Académico (`CalendarioScreen`, `FormularioScreen`):** vista mensual configurada en zona horaria de Chile (`America/Santiago`), indicadores visuales de pendientes/completadas y creación directa en fechas seleccionadas.

### 2. Grimorio de Estudio en la Nube (Firestore + Open Library + GPS)
* **Autenticación (`LoginScreen`, `RegistroScreen`):** registro e inicio de sesión con **Firebase Authentication**.
* **Bibliografía Real (`GrimorioFormularioScreen`):** consulta a la API pública de **Open Library** para vincular libros reales (título, autor y año) a cada crónica.
* **Santuarios con GPS:** captura de coordenadas de estudio mediante permisos en tiempo de ejecución con manejo controlado de errores y acceso directo a los ajustes de ubicación.
* **Respaldo en la Nube (`GrimorioScreen`):** CRUD sincronizado por usuario en **Cloud Firestore**.

### 3. Tablero Medieval y Progresión Unificada (Fase 4 y Fase 4.5)
* **Mapa de Campaña (`TableroScreen`):** 4 biomas (*Aldea de Inicio*, *Bosque de los Susurros*, *Pantano Maldito* y *Ciudadela del Jefe*) con bifurcaciones, atajos con llaves, taberna de objetos y bloques de enfoque.
* **Minijuego y Jefes de Ciudadela (`DueloDadosDialog`):** duelos de dados al mejor de 3 rondas y combates contra jefes que escalan según el nivel académico del estudiante.
* **Puente de Progresión:** las misiones académicas, el Grimorio y el Tablero comparten economía y progreso (XP, niveles, dados diarios, monedas, llaves, escudos y vitrina de trofeos en `RecompensasScreen` y `PerfilScreen`).

### 4. Accesibilidad, Temas e Idioma (Fase 5 — Completada)
* **Persistencia con Jetpack DataStore:** todas las preferencias se guardan localmente y se restauran automáticamente al abrir la app (`PreferenciasLore`, `PreferenciasRepository`, `PreferenciasViewModel`).
* **Sistema de Paleta Dinámica (`LocalLoreColors`):** cobertura del 100% de pantallas, componentes y diálogos con cambio instantáneo entre **Pergamino Medieval** y **Modo Nocturno**.
* **Controles Globales en el Santuario del Héroe (`PanelAccesibilidadLore`):**
    * **Modo Nocturno** y **Alto Contraste** (refuerzo de bordes y legibilidad).
    * **Tamaño de texto** escalado globalmente vía `LocalDensity`.
    * **Reducir animaciones** (desactiva rebotes de ficha, giro/sacudida de dados, scroll animado y transiciones de banners).
    * **Soporte bilingüe (Español / Inglés)** en tiempo real mediante `loreTexto(...)`.

---

## Stack Tecnológico

| Capa | Tecnologías |
| :--- | :--- |
| **Lenguaje y UI** | Kotlin, Jetpack Compose, Material 3, Navigation Compose |
| **Arquitectura** | MVVM, `StateFlow`, `CompositionLocal` (`LocalLoreColors`, `LocalLorePreferencias`) |
| **Persistencia Local** | Room (misiones y progreso base), Jetpack DataStore Preferences (accesibilidad y tema) |
| **Nube y Servicios** | Firebase Authentication, Cloud Firestore |
| **Red y Hardware** | API Open Library (bibliografía), Servicios de Ubicación / GPS |

---

## Estado del Desarrollo

- [x] **Fases 1 a 3:** Base académica en Room, calendario, batallas de enfoque, Auth, Firestore, API Open Library y GPS.
- [x] **Fase 4 y 4.5:** Tablero Medieval interactivo, duelos de dados, jefes por campaña y puente unificado de progresión.
- [x] **Fase 5:** Unificación visual completa con `LocalLoreColors`, Modo Nocturno, Alto Contraste, escalado de texto, reducción de movimiento, soporte ES/EN y persistencia en Jetpack DataStore.
- [ ] **Fase 6 (Siguiente):** Sistema de audio (`SoundPool`), retroalimentación háptica, micro-animaciones controladas por accesibilidad y pulido final.