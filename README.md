# Lore — Gestor Académico Gamificado (Android)

**Versión actual:** `v1.0-evaluacion4`  
**Paquete Android:** `com.javierrfg.lore`

**Lore** es una aplicación nativa para Android desarrollada en **Kotlin** y **Jetpack Compose** que convierte la organización universitaria en una aventura. Combina gestión académica *offline-first* (**Room** + sincronización y restauración automática en **Cloud Firestore**), un **Grimorio de Estudio** con bibliografía real (**Open Library API**), visor integrado **PDF/EPUB** y **Santuarios GPS** inteligentes, un **Tablero Medieval** interactivo, la capa social **El Gremio** en tiempo real con **notificaciones push FCM**, recordatorios locales con **WorkManager**, retroalimentación audiovisual/háptica y accesibilidad integral.

---

## Tabla de Contenidos

1. [Arquitectura y Estructura del Proyecto](#arquitectura-y-estructura-del-proyecto)
2. [Funcionalidades Principales](#funcionalidades-principales)
3. [Modelo de Datos y Seguridad en Cloud Firestore](#modelo-de-datos-y-seguridad-en-cloud-firestore)
4. [Stack Tecnológico](#stack-tecnológico)
5. [Requisitos y Guía para Compilar y Probar](#requisitos-y-guía-para-compilar-y-probar)
6. [Estado del Desarrollo y Hoja de Ruta](#estado-del-desarrollo-y-hoja-de-ruta)

---

## Arquitectura y Estructura del Proyecto

La aplicación implementa **MVVM (Model–View–ViewModel)** con flujo de datos reactivo unidireccional (`StateFlow`, `Flow`, `callbackFlow`), separación estricta por capas (**UI Compose → ViewModel → Repository → Data Sources**) e inyección transversal de diseño/preferencias mediante `CompositionLocal` (`LocalLoreColors`, `LocalLorePreferencias`, `LocalLoreIdioma` y `LocalLoreFeedback`).

```text
Lore/
├── firestore.rules                # Reglas de seguridad versionadas de Cloud Firestore
└── app/src/main/java/com/javierrfg/lore/
    ├── MainActivity.kt            # Inicialización de canales (WorkManager/FCM), permisos e inyección de dependencias
    ├── audio/                     # SoundPool (.ogg), patrones hápticos y alarma obligatoria en 00:00
    ├── components/                # ItemCard, TutorialInteractivoDialog, DueloDadosDialog
    ├── data/
    │   ├── location/              # ProveedorUbicacionGps (FusedLocation + Geocoder + distancias)
    │   ├── remote/                # OpenLibraryApi y OpenLibraryClient (Retrofit + OkHttp)
    │   └── ...                    # Room Database v4 (Item, ProgresoUsuario, ItemDao, AppDatabase)
    ├── model/                     # PerfilUsuario, CronicaGrimorio, TableroModel, GremioModel, PreferenciasLore
    ├── navigation/                # AppNavigation, rutas, banners globales (Nivel/Trofeo) y diálogos de botín
    ├── notifications/             # LoreFirebaseMessagingService, FcmTokenManager, PushNotificationSender, NotificacionesLoreScheduler
    ├── repository/                # AppRepository, GrimorioRepository, TableroRepository, GremioRepository, PreferenciasRepository
    ├── screens/                   # Pantallas Compose (Auth, Inicio, Listado, Detalle, Calendario, Formulario, Tablero, Grimorio, Lector, Gremio/Chat, Perfil, Recompensas)
    ├── ui/theme/                  # Sistema de diseño (Pergamino / Nocturno / Alto Contraste), primarioHero, BarraProgresoLore y LoreIcons
    ├── util/                      # GrimorioDocumentoHelper (PDF/EPUB), ProximidadGpsHelper
    └── viewmodel/                 # AppViewModel, AuthViewModel, GrimorioViewModel, TableroViewModel, GremioViewModel, PreferenciasViewModel
```

---

## Funcionalidades Principales

### 1. Autenticación, Verificación y Seguridad de Cuenta
- **Acceso flexible (`LoginScreen`, `AuthViewModel`):** inicio de sesión con `@usuario` Lore o correo electrónico + contraseña, y acceso en un toque con **Google Sign-In** (Android **Credential Manager**).
- **Registro en 2 pasos (`RegistroScreen`):** validación de `@usuario` único contra `usernames/{clave}`, correo real, contraseña segura y configuración inicial de perfil y privacidad.
- **Verificación y recuperación (`VerificarCorreoScreen`):** envío automático de enlace de verificación (`sendEmailVerification()`), comprobación con `reload()` y recuperación de contraseña (`sendPasswordResetEmail()`).
- **Eliminación permanente con reautenticación (`PerfilScreen`):** limpia Cloud Firestore, Room, almacenamiento local, token FCM y tareas de WorkManager antes de eliminar la cuenta en Firebase Auth.

### 2. Grimorio de Estudio (API Open Library + GPS + Lector PDF/EPUB + Firestore)
- **Bibliografía real (`GrimorioFormularioScreen`, `OpenLibraryApi`):** consulta a Open Library con carga de portadas reales (caché `LruCache`), filtro **`Solo leíbles`**, badges de disponibilidad (**`Lectura libre`** / **`Préstamo web`**), enlace directo a lectura online, manejo de carga, vacío, error de red y botón explícito **Reintentar**.
- **Santuarios de Estudio con GPS (`ProveedorUbicacionGps`, `GrimorioScreen`):**
  - Captura de coordenadas con permisos en tiempo de ejecución y autodetección automática del lugar mediante **`Geocoder`**.
  - Acceso directo **`Mapa`** para abrir la ubicación exacta en Google Maps.
  - Filtros rápidos (**`Todas` · `Con libro` · `Con GPS` · `En este lugar`**) con cálculo de distancia en vivo (`Location.distanceBetween`) y manejo controlado de permisos denegados o GPS desactivado (con botón **Reintentar** y acceso a **Ajustes GPS**).
- **Lector integrado PDF / EPUB (`LectorGrimorioScreen`):** renderizado nativo de PDF (`PdfRenderer`) con zoom recortado (`clipToBounds`), salto de página y slider optimizado sin escrituras redundantes; visor EPUB con ajuste tipográfico (`A-`/`A+`), índice de capítulos y sincronización automática del progreso de lectura en Cloud Firestore.
- **CRUD en tiempo real (`GrimorioRepository`):** creación, edición, lectura y eliminación aisladas por usuario en `usuarios/{uid}/cronicas`.

### 3. Notificaciones Push (FCM) y Recordatorios Locales (WorkManager)
- **Firebase Cloud Messaging (`LoreFirebaseMessagingService`, `FcmTokenManager`):**
  - Gestión de permiso `POST_NOTIFICATIONS` (Android 13+), ícono monocromático vectorial (`ic_notificacion_lore`) y 3 canales de alta prioridad: **`lore_avisos_generales`**, **`lore_chat_gremio`** y **`lore_social_gremio`**.
  - Registro automático del token FCM por usuario (`usuarios_privados/{uid}/fcmTokens`) y desvinculación segura al cerrar sesión.
  - Recepción verificada en segundo plano con apertura directa de la app al tocar la notificación y supresión inteligente si el chat ya está abierto.
- **Recordatorios locales (`NotificacionesLoreScheduler`):** programación con WorkManager para entregas a 2 días, el mismo día y misiones atrasadas.

### 4. Gestión Académica, Batallas de Enfoque y Calendario
- **Tablero de Misiones (`ListadoScreen`, `DetalleScreen`, `CalendarioScreen`):** persistencia híbrida Room + Firestore con restauración automática, búsqueda/filtros por rango y estado, alerta modal de atrasos y calendario en zona horaria de Chile (`America/Santiago`).
- **Batalla contra el Jefe:** temporizador con barra de HP, Apuesta de Honor en XP, penalización anti-distracción (`ON_PAUSE`) y alarma háptica garantizada en `00:00`.

### 5. Tablero Medieval y Economía Compartida
- **Mapa interactivo (`TableroScreen`, `TableroViewModel`):** 4 biomas renderizados con `drawWithCache`, botón rápido *"Mi ficha"*, bifurcaciones con **Puerta Sellada** (consume Llaves compartidas), **Taberna del Mercader**, duelos de dados (`DueloDadosDialog`), bloques de enfoque con reloj sin deriva (`elapsedRealtime`) y `keepScreenOn`, y jefes de Ciudadela escalados por nivel.
- **Santuario del Héroe y Logros (`PerfilScreen`, `RecompensasScreen`):** Cofre del Gremio, Tienda con rotación cada 2 días, inventario compartido (monedas, llaves, escudos), tutorial interactivo de 4 pasos y 16 trofeos.

### 6. El Gremio — Capa Social en Tiempo Real
- **Tablón de Hazañas (`GremioScreen`, `GremioRepository`):** feed privado de tus hazañas y las de tus amigos con aplausos y confirmaciones de borrado.
- **Solicitudes mutuas y Chat (`ChatGremioScreen`):** gestión de amistades con `WriteBatch` atómico, mensajería en tiempo real con `WriteBatch` atómico, contadores rojos de no leídos y recuperación de borrador ante fallos de red.
- **Radar de Campus:** descubrimiento de compañeros cercanos con privacidad *opt-in* (ventana de 24 h y borrado inmediato al desactivar).

### 7. Accesibilidad, Temas, Audio e Idioma
- **Persistencia en DataStore (`PreferenciasLore`):** temas **Pergamino Medieval**, **Modo Nocturno** y **Alto Contraste** con tokens semánticos (`primarioHero`, `superficieElevada`, `bordeSutilDp`), escalado de texto, **Reducir animaciones**, cambio en vivo **Español / Inglés** (`LocalLoreIdioma`), 8 efectos `.ogg` con `SoundPool` y vibración háptica diferenciada.

---

## Modelo de Datos y Seguridad en Cloud Firestore

Las reglas completas se encuentran versionadas en [`firestore.rules`](./firestore.rules) y publicadas en Firebase Console.

| Ruta en Firestore | Contenido | Política de Seguridad (`firestore.rules`) |
| :--- | :--- | :--- |
| `usernames/{clave}` | Reserva única de `@usuario`, `uid` y correo | `get` puntual para disponibilidad; `list` bloqueado; escritura solo por dueño (`uid`). |
| `usuarios_publicos/{uid}` | Perfil público filtrado por privacidad, `amigosUids` y ubicación aproximada opt-in | Lectura autenticada; escritura propia bloqueando campos sensibles; actualización mutua de `amigosUids` validada contra solicitud pendiente. |
| `usuarios_privados/{uid}` | Datos personales, privacidad, inventario, `progresoAcademico`, `fcmTokens` y respaldo `/misiones` | Lectura y escritura exclusivas del propietario (`request.auth.uid == uid`). |
| `usuarios/{uid}/cronicas/{id}` | Crónicas del Grimorio (notas, libro Open Library, GPS, adjunto y progreso de lectura) | Acceso exclusivo del dueño (`request.auth.uid == uid`) + validación de `uidUsuario == request.auth.uid` y `titulo.size() >= 3`. |
| `usuarios/{uid}/tablero/estado` | Estado del Tablero Medieval | Lectura y escritura exclusivas del propietario (`request.auth.uid == uid`). |
| `gremio_hazanas/{id}` | Publicaciones del Tablón y `aplausosUids` | Lectura autenticada; creación/borrado por `autorUid`; actualización restringida a `aplausosUids` o nombre/foto del autor. |
| `solicitudes_amistad/{id}` | Solicitudes mutuas de amistad | Lectura/gestión restringida únicamente al emisor (`deUid`) y receptor (`paraUid`). |
| `gremio_chats/{chatId}` y `/mensajes/{id}` | Conversaciones privadas 1 a 1 | Lectura y envío permitidos solo a los 2 participantes del chat; edición/borrado de mensajes bloqueados. |

---

## Stack Tecnológico

| Capa | Tecnologías |
| :--- | :--- |
| **Lenguaje y UI** | Kotlin, Jetpack Compose, Material 3, Navigation Compose, Coil (`AsyncImage`) |
| **Arquitectura** | MVVM, Coroutines, `StateFlow` / `Flow`, Repository, `CompositionLocal` |
| **Persistencia Local** | Room (v4), Jetpack DataStore Preferences, almacenamiento interno |
| **Backend Firebase** | Firebase Authentication (Email/Password + Google Credential Manager), Cloud Firestore, Firebase Cloud Messaging (FCM), Firebase Storage |
| **Red y Hardware** | Retrofit + OkHttp + Open Library API, Fused Location Provider + Geocoder (GPS), `PdfRenderer` |
| **Segundo Plano y Feedback** | WorkManager, `SoundPool` (.ogg), `Vibrator` háptico |

---

## Requisitos y Guía para Compilar y Probar

### Compilación
1. Abrir el proyecto en **Android Studio** con **JDK 17** y sincronizar Gradle.
2. Verificar la presencia de `app/google-services.json` vinculado al proyecto Firebase (con **Authentication**, **Cloud Firestore**, **Storage** y **Cloud Messaging** habilitados).
3. Verificar la huella **SHA-1** en Firebase Console y el recurso `lore_web_client_id` en `app/src/main/res/values/strings.xml` para Google Sign-In.
4. Publicar el contenido de [`firestore.rules`](./firestore.rules) en **Firebase Console → Firestore Database → Reglas**.
5. Compilar y ejecutar con **Build → Make Project** (`Ctrl + F9`) y **Run 'app'** (`Shift + F10`) en dispositivo físico o emulador (API 26+, recomendado API 33+).

### Verificación rápida del flujo principal (Evaluación 4)
1. **Autenticación:** iniciar sesión con correo/`@usuario` o Google y verificar acceso a `InicioScreen`.
2. **Grimorio (API + GPS + CRUD):** entrar a **Grimorio → Nueva Crónica**, buscar un libro en **Open Library** (probar el filtro *Solo leíbles*), capturar ubicación **GPS** (en emulador: *Extended Controls → Location*) y guardar. Editar la crónica, cerrar completamente la app, reabrir y comprobar persistencia desde Firestore.
3. **Notificación Push FCM en segundo plano:** copiar el token desde Logcat filtrando por `LoreFCM`, minimizar la app y enviar un mensaje de prueba desde **Firebase Console → Ejecutar → Messaging**. Verificar la llegada del aviso y la apertura de Lore al tocarlo.

---

## Estado del Desarrollo y Hoja de Ruta

### Completado (`v1.0-evaluacion4`)
- [x] **Fases 1–4 — Base Académica y Gamificación:** Gestión de misiones (Room + Firestore), Calendario en zona horaria de Chile, Batallas de Enfoque con detección `ON_PAUSE`, Tablero Medieval, Duelos de dados, Economía compartida y 16 Trofeos.
- [x] **Fases 5–6 — Accesibilidad, Audio y Háptica:** Temas dinámicos (Pergamino / Nocturno / Alto Contraste), escalado global de texto, reducción de animaciones, cambio en vivo ES/EN, persistencia en DataStore, `SoundPool` (8 `.ogg`) y vibración diferenciada.
- [x] **Fase 7 — Identidad y Grimorio Completo:** Auth + Google Sign-In + verificación + eliminación segura, foto de perfil en la nube, privacidad granular, **Open Library** (portadas, lectura libre/préstamo web y filtro *Solo leíbles*), **Lector integrado PDF/EPUB** con progreso sincronizado y **Santuarios GPS** (`Geocoder`, mapa y filtro *En este lugar*).
- [x] **Fase 8 — El Gremio y Push en Tiempo Real:** Tablón de Hazañas, solicitudes mutuas, chats 1 a 1 con `WriteBatch`, **Notificaciones Push FCM** y **Radar de Campus GPS**.
- [x] **Auditoría Senior y Optimización:** Renderizado con `drawWithCache`, formateo inmutable con `DateTimeFormatter`, escritura atómica con `WriteBatch`, contraste nocturno unificado (`primarioHero`) y blindaje anti-doble toque.

### Próximas Fases (Hoja de Ruta Post-Entrega)

- [ ] **Fase 9 — El Oráculo del Grimorio (IA Contextual y Escáner OCR):**
  - Misiones generadas con IA según ubicación GPS, asignaturas activas y fechas de entrega (modo individual).
  - Escáner de pizarras y guías con **Google ML Kit Document Scanner + OCR on-device** convertido en notas editables dentro de cada crónica.
  - **Combate de Preguntas IA:** micro-evaluaciones de 3 preguntas generadas desde apuntes o páginas del PDF para derrotar al Jefe demostrando dominio real.
  - Capa de IA desacoplada mediante backend propio agnóstico de proveedor, compatible con modelos autoalojados (**Ollama**) y APIs en la nube.

- [ ] **Fase 10 — El Reino del Saber (FOMO, Hábito Diario, Cooperativo y Hardware):**
  - **Widgets interactivos (`Jetpack Glance`):** widget de racha en pantalla de inicio con estado de urgencia y acceso directo a enfoque.
  - **Progreso en vivo en pantalla de bloqueo (*Live Updates*):** `ForegroundService` con barra en tiempo real del bloque de enfoque y HP del Jefe.
  - **Modo Escudo Real:** activación opcional de *No Molestar* durante las batallas contra Jefes.
  - **Presencia en vivo (*Body Doubling*):** indicador *"Estudiando ahora"* en El Gremio para unirse a bloques paralelos con amigos y ganar bonos cooperativos.
  - **Ligas Semanales, Toques de Racha y Jefe Mundial:** ranking semanal por XP, botón *"Despertar aliado"* vía FCM, eventos comunitarios de fin de semana con recompensas exclusivas de temporada y tarjeta compartible **Lore Wrapped** (9:16 generada localmente con `GraphicsLayer.toImageBitmap()`).
  - **Misiones grupales, Raids y NFC:** retos grupales contextuales con IA (*opt-in*), Raids cooperativas con barra de HP compartida e integración **NFC opcional** (*Llave de Mazmorra* y *Party Raid* con HCE).

- [ ] **Fase 11 — Modelo Freemium y Suscripción *Lore Pro*:**
  - **Gratis (hábito y red social sin recortes):** núcleo académico completo, PDF/EPUB locales ilimitados, 5 escaneos OCR/mes, 2–3 consultas diarias al Oráculo IA (recarga diaria) y experiencia social base en El Gremio.
  - **Lore Pro:** sincronización en la nube de PDFs/EPUBs entre dispositivos, escáner OCR y Oráculo IA ilimitados (incluyendo Combate de Preguntas sobre PDFs), 2 Escudos de Racha automáticos/mes + **Rescate de Racha** (ventana de 24 h), Modo Escudo Real, sonidos ambientales, temas/marcos exclusivos y *Lore Wrapped* sin marca de agua.
  - **Planes y crecimiento:** suscripción Mensual, **Pase Semestral** universitario, Anual, prueba de 7 días (*Pacto del Gremio*), disparadores contextuales de FOMO ético y programa viral *"Invita a un compañero y desbloquea 7 días de Lore Pro"*.
  - **Arquitectura y seguridad anti-fraude:** **Google Play Billing Library (`billing-ktx` v7+)** encapsulada en `BillingRepository`, estado transversal `LocalLorePlan`, `PaywallProSheet` contextual y validación server-side de *entitlements* vía Cloud Function + Google Play Developer API (escritura restringida al servidor en `firestore.rules` y caché offline en DataStore).

- [ ] **Fase 12 — Limpieza de Marca y Preproducción:**
  - Limpieza de marca interna: migración del proyecto Firebase y renombrado de referencias heredadas (`StudyQuestTheme`, `Theme.StudyQuest`, `studyquest_database`) a `Lore`, más limpieza de datos de demostración (`esPerfilJavier`).
  - Migraciones explícitas en Room (sustituir `fallbackToDestructiveMigration()`).
  - Verificación OTP de 6 dígitos y **2FA** vía backend / Cloud Functions.
  - Suite de pruebas automatizadas (**JUnit** y **Compose UI Testing**) y empaquetado firmado (**AAB**) con política de privacidad para distribución en Google Play.