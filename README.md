# Lore — Gestor Académico Gamificado (Android)

**Lore** es una aplicación nativa para Android desarrollada en **Kotlin** y **Jetpack Compose** que transforma la organización universitaria en una aventura. Combina gestión local de misiones académicas, crónicas de estudio en la nube con bibliografía real y geolocalización GPS, un tablero medieval interactivo con jefes escalados por nivel, retroalimentación audiovisual/háptica y un sistema completo de accesibilidad y personalización.

---

## Funcionalidades Principales

### 1. Gestión Académica y Combate de Enfoque (Room + MVVM)
- **Tablero de Misiones (`ListadoScreen`, `ItemCard`):** búsqueda en tiempo real y filtros por estado (*Todas, Pendientes, Completadas*) y rango (*Oro, Plata, Bronce*).
- **Batalla contra el Jefe (`DetalleScreen`):** temporizador de enfoque con barra de HP, **Apuesta de Honor** en XP y detección anti-distracción mediante ciclo de vida (`ON_PAUSE` dispara un contraataque del jefe).
- **Calendario Académico (`CalendarioScreen`, `FormularioScreen`):** vista mensual configurada en zona horaria de Chile (`America/Santiago`), indicadores visuales de pendientes/completadas y creación directa en fechas seleccionadas.

### 2. Grimorio de Estudio en la Nube (Firestore + Open Library + GPS)
- **Autenticación (`LoginScreen`, `RegistroScreen`):** registro e inicio de sesión con **Firebase Authentication**.
- **Bibliografía Real (`GrimorioFormularioScreen`):** consulta a la API pública de **Open Library** para vincular libros reales (título, autor y año) a cada crónica, con manejo de carga, resultados vacíos, errores y reintento.
- **Santuarios con GPS:** captura de latitud y longitud mediante servicios de localización con permisos en tiempo de ejecución, manejo controlado de rechazos o GPS apagado y acceso directo a los ajustes de ubicación.
- **Respaldo en la Nube (`GrimorioScreen`):** CRUD completo sincronizado por usuario en **Cloud Firestore**.

### 3. Tablero Medieval y Progresión Unificada (Fase 4 y Fase 4.5)
- **Mapa de Campaña (`TableroScreen`):** 4 biomas (*Aldea de Inicio*, *Bosque de los Susurros*, *Pantano Maldito* y *Ciudadela del Jefe*) con bifurcaciones, atajos con llaves, taberna de objetos y bloques de enfoque.
- **Minijuego y Jefes de Ciudadela (`DueloDadosDialog`):** duelos de dados al mejor de 3 rondas y combates contra jefes que escalan según el nivel académico del estudiante.
- **Puente de Progresión:** las misiones académicas, el Grimorio y el Tablero comparten economía y progreso (XP, niveles, dados diarios, monedas, llaves, escudos y vitrina de trofeos en `RecompensasScreen` y `PerfilScreen`).

### 4. Accesibilidad, Temas e Idioma (Fase 5 — Completada)
- **Persistencia con Jetpack DataStore:** todas las preferencias se guardan localmente y se restauran automáticamente al abrir la app (`PreferenciasLore`, `PreferenciasRepository`, `PreferenciasViewModel`).
- **Sistema de Paleta Dinámica (`LocalLoreColors`):** cobertura del 100% de pantallas, componentes y diálogos con cambio instantáneo entre **Pergamino Medieval** y **Modo Nocturno**.
- **Controles Globales en el Santuario del Héroe (`PanelAccesibilidadLore`):**
  - **Modo Nocturno** y **Alto Contraste** (refuerzo de bordes y legibilidad).
  - **Tamaño de texto** escalado globalmente vía `LocalDensity`.
  - **Reducir animaciones** (desactiva rebotes, giro/sacudida de dados, pulsos, barridos y transiciones visuales).
  - **Soporte bilingüe (Español / Inglés)** en tiempo real mediante `loreTexto(...)`.

### 5. Audio, Háptica y Micro-animaciones Accesibles (Fase 6 — Completada)
- **Motor de Feedback (`LoreFeedbackManager`, `LocalLoreFeedback`):** reproducción de baja latencia con `SoundPool` para 8 efectos `.ogg` en `app/src/main/res/raw/` (`sfx_clic`, `sfx_dado`, `sfx_golpe_jefe`, `sfx_cofre`, `sfx_victoria`, `sfx_derrota`, `sfx_nivel` y `sfx_trofeo`) combinada con patrones hápticos diferenciados (`LIGERO`, `EXITO`, `IMPACTO` y `ERROR`).
- **Controles Independientes en DataStore:** interruptores de **Sonidos de la app** y **Vibración / Háptica** integrados en `PanelAccesibilidadLore` con respuesta inmediata de prueba.
- **Micro-animaciones Accesibles:** llenado progresivo de barras de XP, HP del jefe, trofeos y atributos académicos, contadores dinámicos con `AnimatedContent`, rebote en trofeos obtenidos, pulso de escudo durante batallas activas y sacudida ante contraataques en `InicioScreen`, `RecompensasScreen`, `PerfilScreen` y `DetalleScreen`, respetando globalmente **Reducir animaciones**.

---

## Stack Tecnológico

| Capa | Tecnologías |
| :--- | :--- |
| **Lenguaje y UI** | Kotlin, Jetpack Compose, Material 3, Navigation Compose |
| **Arquitectura** | MVVM, `StateFlow`, Repository, `CompositionLocal` (`LocalLoreColors`, `LocalLorePreferencias`, `LocalLoreFeedback`) |
| **Persistencia Local** | Room (misiones y progreso base), Jetpack DataStore Preferences (accesibilidad, tema, audio y háptica) |
| **Nube y Servicios** | Firebase Authentication, Cloud Firestore |
| **Red y Hardware** | API Open Library (bibliografía), Servicios de Ubicación / GPS |
| **Audio y Animación** | `SoundPool` (`.ogg` en `res/raw`), retroalimentación háptica, Compose Animation APIs |

---

## Requisitos y Configuración para Compilar

1. **Entorno:** abrir el proyecto en **Android Studio** y sincronizar dependencias.
2. **Firebase:** asegurarse de contar con `app/google-services.json` vinculado a un proyecto con **Firebase Authentication** (correo/contraseña) y **Cloud Firestore** activos, con reglas de seguridad que restrinjan lectura y escritura al propietario autenticado (`request.auth.uid`). No se incluyen contraseñas personales ni credenciales administrativas en el repositorio.
3. **Ubicación (GPS):** en dispositivo físico, aceptar el permiso de ubicación con GPS activado; en emulador, configurar coordenadas desde *Extended Controls - Location*.
4. **Ejecución:** compilar y lanzar con **Run 'app'**.

---

## Estado del Desarrollo

- [x] **Fases 1 a 3:** Base académica en Room, calendario, batallas de enfoque, Auth, Firestore, API Open Library y GPS.
- [x] **Fase 4 y 4.5:** Tablero Medieval interactivo, duelos de dados, jefes por campaña y puente unificado de progresión.
- [x] **Fase 5:** Unificación visual completa con `LocalLoreColors`, Modo Nocturno, Alto Contraste, escalado de texto, reducción de movimiento, soporte ES/EN y persistencia en Jetpack DataStore.
- [x] **Fase 6:** Sistema de audio (`SoundPool` + 8 efectos `.ogg`), retroalimentación háptica, controles en DataStore y micro-animaciones accesibles.
- [ ] **Fase 7 (Siguiente):** Identidad del Héroe (registro en 2 pasos con datos académicos en Firestore, foto de perfil a elección del usuario —imagen propia o de internet— y saludo personalizado en `InicioScreen`).
- [ ] **Fase 8:** Capa social (amigos, búsqueda de compañeros por institución y recomendaciones por proximidad GPS en campus con privacidad *opt-in*).
- [ ] **Fase 9:** Expansión estratégica y gremios (*El Reino del Saber* y *El Oráculo del Grimorio*).