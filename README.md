# Lore — Gestor Académico Gamificado (Android)

**Lore** es una aplicación nativa para Android desarrollada en **Kotlin** y **Jetpack Compose** que convierte la organización universitaria en una aventura RPG. Combina gestión académica con respaldo híbrido (local *offline-first* en **Room** + sincronización y restauración automática en **Cloud Firestore**), un **Grimorio de Estudio** con bibliografía real y geolocalización GPS, un **Tablero Medieval** interactivo con jefes escalados por nivel, la capa social **El Gremio** en tiempo real, recordatorios inteligentes con **WorkManager**, retroalimentación audiovisual/háptica y un sistema integral de accesibilidad, privacidad y seguridad de cuenta.

---

## Tabla de Contenidos

1. [Arquitectura y Estructura del Proyecto](#arquitectura-y-estructura-del-proyecto)
2. [Funcionalidades Principales](#funcionalidades-principales)
  - [Autenticación, Verificación y Ciclo de Vida de Cuenta](#1-autenticación-verificación-y-ciclo-de-vida-de-cuenta)
  - [Onboarding y Tutorial Interactivo](#2-onboarding-y-tutorial-interactivo)
  - [Pantalla Principal y Navegación](#3-pantalla-principal-y-navegación)
  - [Gestión Académica, Batallas de Enfoque y Alertas](#4-gestión-académica-batallas-de-enfoque-y-alertas)
  - [Santuario del Héroe, Economía y Privacidad](#5-santuario-del-héroe-economía-y-privacidad)
  - [El Gremio — Capa Social en Tiempo Real](#6-el-gremio--capa-social-en-tiempo-real)
  - [Tablero Medieval y Progresión Unificada](#7-tablero-medieval-y-progresión-unificada)
  - [Grimorio de Estudio en la Nube](#8-grimorio-de-estudio-en-la-nube)
  - [Accesibilidad, Temas, Audio y Háptica](#9-accesibilidad-temas-audio-y-háptica)
3. [Modelo de Datos y Seguridad en Cloud Firestore](#modelo-de-datos-y-seguridad-en-cloud-firestore)
4. [Stack Tecnológico](#stack-tecnológico)
5. [Requisitos y Configuración para Compilar](#requisitos-y-configuración-para-compilar)
6. [Estado del Desarrollo y Hoja de Ruta](#estado-del-desarrollo-y-hoja-de-ruta)

---

## Arquitectura y Estructura del Proyecto

La aplicación sigue el patrón **MVVM (Model–View–ViewModel)** con flujo de datos reactivo unidireccional (`StateFlow`, `Flow` y `combine`), separación por capas y estado transversal inyectado mediante `CompositionLocal` (`LocalLoreColors`, `LocalLorePreferencias` y `LocalLoreFeedback`).

```text
com.javierrfg.lore/
├── audio/          # Motor SoundPool (.ogg), patrones hápticos y vibración de fin de temporizador
├── components/     # Componentes reutilizables (ItemCard, TutorialInteractivoDialog, DueloDadosDialog)
├── data/           # Room Database v4 (Item, ProgresoUsuario, ItemDao, AppDatabase), GPS y API Open Library
├── model/          # Modelos de dominio (PerfilUsuario, TableroModel, CronicaGrimorio, GremioModel, PreferenciasLore)
├── navigation/     # Grafo de rutas, banners globales (Nivel/Trofeo), diálogos de botín y AppNavigation
├── notifications/  # Programación de recordatorios locales con WorkManager (NotificacionesLoreScheduler)
├── repository/     # AppRepository (Room + respaldo Firestore), TableroRepository, GrimorioRepository, GremioRepository, PreferenciasRepository
├── screens/        # Pantallas Jetpack Compose (Login, Registro, VerificarCorreo, Inicio, Listado, Detalle, Calendario, Formulario, Tablero, Grimorio, Gremio, ChatGremio, Perfil, Recompensas)
├── ui/theme/       # Paleta dinámica (Pergamino Medieval / Modo Nocturno / Alto Contraste), tipografía e íconos (LoreIcons)
└── viewmodel/      # AppViewModel, AuthViewModel, TableroViewModel, GrimorioViewModel, GremioViewModel, PreferenciasViewModel
```

---

## Funcionalidades Principales

### 1. Autenticación, Verificación y Ciclo de Vida de Cuenta
- **Acceso flexible (`LoginScreen`, `AuthViewModel`):** inicio de sesión mediante `@usuario` Lore o correo electrónico + contraseña, y acceso con un toque mediante **Google Sign-In** (Android **Credential Manager**).
- **Registro guiado en 2 pasos (`RegistroScreen`):**
  - *Paso 1 (Cuenta):* nombre de usuario único con validación estricta en tiempo real (3–20 caracteres, sin espacios, al menos 1 minúscula, 1 mayúscula, 1 número y 1 signo permitido), comprobación de disponibilidad contra `usernames/{clave}`, **correo electrónico real** y contraseña (mínimo 8 caracteres).
  - *Paso 2 (Perfil y Privacidad):* foto de perfil opcional, datos personales y académicos (nombre, apellido, fecha de nacimiento con cálculo automático de edad, país, ciudad, carrera e institución) y controles iniciales de privacidad.
  - Los usuarios que ingresan por primera vez con Google pasan directamente al flujo de completar perfil.
- **Verificación de correo electrónico (`VerificarCorreoScreen`):** al crear una cuenta con correo real, Firebase envía automáticamente un enlace de confirmación (`sendEmailVerification()`). El acceso al panel principal queda retenido en esta pantalla hasta validar `isEmailVerified` tras `reload()`, con opción de reenvío y cambio de cuenta (manteniendo compatibilidad con cuentas Google y cuentas legacy).
- **Recuperación de contraseña:** opción **¿Olvidaste tu contraseña?** en `LoginScreen` que resuelve tanto correos electrónicos como `@usuario` y envía el enlace oficial de restablecimiento (`sendPasswordResetEmail()`).
- **Eliminación permanente de cuenta (`PerfilScreen`):** disponible en la zona de peligro de *Ajustes y Privacidad* con doble confirmación y **reautenticación obligatoria** (contraseña actual o revalidación de Google). Ejecuta el borrado en orden seguro antes de llamar a `user.delete()`:
  1. Limpieza en Cloud Firestore (`usuarios_privados/{uid}/misiones`, `usuarios_privados/{uid}`, `usuarios_publicos/{uid}`, liberación de `usernames/{clave}`, `usuarios/{uid}/tablero/estado`, `usuarios/{uid}/cronicas`, `usuarios/{uid}` y hazañas propias en `gremio_hazanas`).
  2. Limpieza local en Room (`ItemDao`), eliminación de foto de perfil almacenada y cancelación de tareas de WorkManager.
  3. Eliminación definitiva del usuario en Firebase Authentication.

### 2. Onboarding y Tutorial Interactivo
- **Guía práctica de 4 pasos (`TutorialInteractivoDialog`):** se despliega automáticamente en el primer ingreso a `InicioScreen` sin bloquear al usuario (incluye botón **Saltar** en todo momento):
  1. Aceptar una misión de ejemplo.
  2. Atacar y derrotar a un Jefe de Distracción de prueba.
  3. Lanzar un dado simulado y avanzar por un mini tablero hasta el Cofre.
  4. Resumen del Grimorio de Estudio, El Gremio y la recompensa de bienvenida.
- **Recompensa única:** completar el tutorial por primera vez desbloquea el **Trofeo de Bronce *"Tutorial Completado"*** (logro #16) y acredita **+1 Dado de bienvenida** en el Tablero Medieval (sin consumir el tope diario).
- **Persistencia y rejugabilidad:** los flags `tutorialVisto` y `tutorialCompletado` se guardan en Room y se respaldan en Firestore (`progresoAcademico`). Si el usuario lo saltó, puede abrirlo en cualquier momento desde **Santuario del Héroe → Ajustes → Ver tutorial interactivo** para ver la guía o reclamar el premio pendiente.

### 3. Pantalla Principal y Navegación
- **Rediseño de `InicioScreen`:**
  - Tarjeta de bienvenida interactiva con avatar circular, saludo personalizado y acceso directo al **Santuario del Héroe**.
  - Tarjeta de **Nivel Actual**, **Título del Héroe** y barra de experiencia animada con progresión escalonada (`500 + (nivel - 1) * 250` XP por nivel).
  - Indicadores rápidos animados: misiones **Pendientes**, **Completadas** y **Crónicas** sincronizadas en la nube.
  - Accesos jerarquizados al **Tablero Medieval** (con contador de dados disponibles), **Grimorio de Estudio**, **El Gremio** (con contador de amigos), **Tablero de Misiones**, **Calendario** y **Logros**.
- **Banners y celebraciones globales (`AppNavigation`):** notificaciones flotantes animadas al subir de nivel o desbloquear un trofeo (con publicación automática en El Gremio) y diálogos animados al recibir una Llave o abrir un Cofre del Gremio.

### 4. Gestión Académica, Batallas de Enfoque y Alertas
- **Tablero de Misiones (`ListadoScreen`, `ItemCard`):** búsqueda instantánea por título o asignatura y filtros por estado (*Todas, Pendientes, Completadas*) y rango (*Oro 500 XP, Plata 300 XP, Bronce 150 XP*).
- **Respaldo híbrido Room + Firestore (`AppRepository`, `AppViewModel`):** todas las misiones y el progreso académico se almacenan localmente en **Room** para respuesta inmediata y se respaldan en `usuarios_privados/{uid}/misiones` y `progresoAcademico`. Al reinstalar o cambiar de dispositivo, si Room está vacío, la app restaura automáticamente el historial desde la nube.
- **Alerta modal de misiones atrasadas:** al abrir `ListadoScreen`, si existen misiones pendientes con fecha límite vencida, se muestra un diálogo modal de alerta con el detalle de atrasos y confirmación para continuar.
- **Recordatorios locales con WorkManager (`NotificacionesLoreScheduler`):** programación automática (periódica y puntual) de notificaciones locales para entregas a **2 días**, **el mismo día** y **misiones atrasadas**, sincronizada con cambios en las misiones y cancelada al cerrar sesión o eliminar cuenta.
- **Batalla contra el Jefe (`DetalleScreen`):** temporizador de estudio con barra de HP del jefe, **Apuesta de Honor** en XP, detección anti-distracción mediante ciclo de vida (`ON_PAUSE` activa un contraataque del jefe) y opción de completar sin batalla con recompensa reducida.
- **Vibración garantizada en `00:00`:** al finalizar el temporizador de `DetalleScreen` o un bloque de enfoque en `TableroScreen`, `LoreFeedbackManager.vibrarFinTemporizador()` dispara una alarma háptica obligatoria aunque la vibración general esté apagada en ajustes.
- **Calendario Académico (`CalendarioScreen`, `FormularioScreen`):** vista mensual configurada en zona horaria de Chile (`America/Santiago`), marcadores de estado, creación prellenada en fechas elegidas y cálculo automático de racha diaria.

### 5. Santuario del Héroe, Economía y Privacidad
- **Vista organizada en 2 pestañas (`PerfilScreen`):**
  - *Botín y Tienda:* apertura animada del **Cofre del Gremio** (consume 1 Llave y entrega XP extra, monedas, escudos o títulos) y **Tienda del Gremio** con ofertas de rotación automática cada 2 días (`CatalogoTiendaGremio`).
  - *Mi Ficha:* **Atributos Académicos** calculados dinámicamente por asignatura según el XP acumulado en misiones completadas + atributo de *Concentración y Enfoque*, junto con la vista previa de tu **Ficha en El Gremio** y acceso rápido a privacidad.
- **Inventario compartido:** barra compacta sincronizada en vivo entre el Santuario y el Tablero Medieval (**Llaves**, **Monedas** y **Escudos de Racha**).
- **Gestión de perfil y privacidad granular (`SelectorPrivacidadCompacto`):** edición de datos y foto de perfil (almacenada localmente para fotos de galería); control independiente de nombre visible (`VisibilidadNombre`), edad visible (nunca fecha de nacimiento), país, ciudad, institución, carrera, asignaturas, estadísticas y trofeos.

### 6. El Gremio — Capa Social en Tiempo Real
- **Tablón de Hazañas (`GremioScreen`, `GremioViewModel`, `GremioRepository`):** feed en tiempo real filtrado para mostrar únicamente tus hazañas y las de tus amigos. Soporta publicaciones manuales, registros automáticos (trofeos, ascensos de nivel y jefes de misión derrotados), reacciones de **aplausos** (`aplausosUids`) y eliminación de publicaciones propias.
- **Red de Amigos:** buscador por `@usuario`, nombre visible o institución (con botón rápido *Buscar amigos* en el Tablón), gestión de amistades (`amigosUids`) y visor de perfil público respetando estrictamente la configuración de privacidad de cada usuario.
- **Chat privado 1 a 1 (`ChatGremioScreen`):** mensajería en tiempo real por conversación (`gremio_chats/{chatId}/mensajes`), lista ordenada por último mensaje y acceso directo al perfil del amigo.

### 7. Tablero Medieval y Progresión Unificada
- **Mapa de Campaña (`TableroScreen`, `TableroViewModel`, `TableroRepository`):** 4 biomas (*Aldea de Inicio*, *Bosque de los Susurros*, *Pantano Maldito* y *Ciudadela del Jefe*) sincronizados en `usuarios/{uid}/tablero/estado`.
- **Mecánicas tácticas:**
  - Avance mediante dados obtenidos al completar misiones académicas o bloques de enfoque (con tope diario configurable).
  - Bifurcaciones con **Puerta Sellada** (consume 1 Llave compartida para evitar el pantano), cofres de botín, trampas de foso (bloqueables con Escudos), maldición de ralentización (curable con Poción o completando una misión) y **Taberna del Mercader** (*Escudo*, *Poción*, *Dado Cargado*).
  - **Minijuego de Duelos (`DueloDadosDialog`):** emboscadas y desafíos de dados al mejor de 3 rondas.
  - **Jefes de Ciudadela por campaña:** combates que escalan en vida y nivel requerido; si el nivel académico del estudiante es inferior al margen permitido, el combate penaliza y motiva a subir nivel completando misiones.
- **Vitrina de Logros (`RecompensasScreen`):** **16 trofeos** (Bronce, Plata y Oro) divididos en categorías **Académico** (10 logros, incluido *"Tutorial Completado"*) y **Tablero** (6 logros).

### 8. Grimorio de Estudio en la Nube
- **Bibliografía real (`GrimorioFormularioScreen`):** consulta a la API pública de **Open Library** para vincular libros reales (título, autor, año y tema) a cada crónica, con manejo de carga, resultados vacíos, errores de red y reintento.
- **Santuarios con GPS:** captura de latitud y longitud mediante servicios de ubicación con permisos en tiempo de ejecución, manejo controlado de rechazos o GPS desactivado y acceso directo a ajustes de ubicación.
- **CRUD en tiempo real (`GrimorioScreen`, `GrimorioRepository`):** creación, edición y borrado de crónicas por usuario en `usuarios/{uid}/cronicas`.

### 9. Accesibilidad, Temas, Audio y Háptica
- **Persistencia en Jetpack DataStore (`PreferenciasLore`, `PreferenciasRepository`, `PreferenciasViewModel`):** restaura automáticamente todas las preferencias al iniciar la app.
- **Paleta dinámica (`LocalLoreColors`):** cobertura del 100% de pantallas y diálogos entre **Pergamino Medieval**, **Modo Nocturno** y **Alto Contraste** (refuerzo de bordes y contraste).
- **Accesibilidad visual e idioma:** escalado global de texto mediante `LocalDensity`, interruptor de **Reducir animaciones** y cambio en tiempo real entre **Español e Inglés** vía `loreTexto(...)`.
- **Motor de Audio y Háptica (`LoreFeedbackManager`, `LocalLoreFeedback`):** `SoundPool` de baja latencia con 8 efectos `.ogg` en `app/src/main/res/raw/` (`sfx_clic`, `sfx_dado`, `sfx_golpe_jefe`, `sfx_cofre`, `sfx_victoria`, `sfx_derrota`, `sfx_nivel`, `sfx_trofeo`) y patrones hápticos diferenciados (`LIGERO`, `EXITO`, `IMPACTO`, `ERROR`), con interruptores independientes y botón para restablecer preferencias.

---

## Modelo de Datos y Seguridad en Cloud Firestore

### Persistencia Local
- **Room Database (`studyquest_database`, versión 4):** tablas `misiones` (`Item`) y `progreso_usuario` (`ProgresoUsuario`, incluyendo `tutorialVisto` y `tutorialCompletado`).
- **Jetpack DataStore Preferences:** tema, contraste, escala de texto, reducción de animaciones, idioma, audio y háptica.
- **Almacenamiento interno (`filesDir/avatares` + `SharedPreferences`):** copia local de la foto de perfil por UID.

### Colecciones en Cloud Firestore y Reglas de Acceso

| Ruta en Firestore | Contenido | Política de Seguridad (`firestore.rules`) |
| :--- | :--- | :--- |
| `usernames/{clave}` | Reserva única de `@usuario`, `uid` y `correo` asociado | `get` público para verificar disponibilidad; `list` bloqueado; `create/update/delete` solo por su dueño (`uid`). |
| `usuarios_publicos/{uid}` | Perfil filtrado según privacidad (nombre visible, `@usuario`, estudios/ubicación opcionales, stats, trofeos, `amigosUids`) | Lectura autenticada; escritura solo por su dueño rechazando explícitamente campos privados (`fechaNacimiento`, `correo`, `apellido`, `nombreCompleto`, `monedas`, `llaves`, `escudos`, `escudosRacha`). |
| `usuarios_privados/{uid}` | Datos personales reales, privacidad, inventario, `progresoAcademico` y flags del tutorial | Lectura y escritura exclusivas del propietario (`request.auth.uid == uid`). |
| `usuarios_privados/{uid}/misiones/{id}` | Respaldo sincronizado de misiones locales de Room | Lectura y escritura exclusivas del propietario. |
| `usuarios/{uid}/tablero/estado` | Estado del Tablero Medieval (casilla, dados, bioma, inventario táctico, jefe y campañas) | Lectura y escritura exclusivas del propietario (`request.auth.uid == uid`). |
| `usuarios/{uid}/cronicas/{id}` | Crónicas del Grimorio (notas, libro de Open Library y coordenadas GPS) | Lectura y escritura exclusivas del propietario (`request.auth.uid == uid`). |
| `gremio_hazanas/{id}` | Publicaciones manuales y automáticas del Tablón de Hazañas y `aplausosUids` | Lectura autenticada; creación y borrado solo por `autorUid`; actualización restringida exclusivamente al campo `aplausosUids`. |
| `gremio_chats/{chatId}` y `/mensajes/{id}` | Conversaciones privadas 1 a 1 | Lectura y envío permitidos únicamente a los 2 UID participantes del chat; edición y borrado de mensajes deshabilitados. |

---

## Stack Tecnológico

| Capa | Tecnologías |
| :--- | :--- |
| **Lenguaje y UI** | Kotlin, Jetpack Compose, Material 3, Navigation Compose, Coil (`AsyncImage`) |
| **Arquitectura** | MVVM, Coroutines, `StateFlow` / `Flow`, Repository, `CompositionLocal` |
| **Persistencia Local** | Room (v4), Jetpack DataStore Preferences, SharedPreferences / almacenamiento interno |
| **Autenticación y Nube** | Firebase Authentication (Email/Password + Verificación + Reset), Google Sign-In (Android Credential Manager), Cloud Firestore |
| **Tareas en Segundo Plano** | WorkManager (`2.10.0`) y notificaciones locales Android (`POST_NOTIFICATIONS`) |
| **Red y Hardware** | Retrofit + Open Library API (bibliografía), Google Play Services Location / GPS |
| **Audio, Háptica y Animación** | `SoundPool` (8 efectos `.ogg` en `res/raw`), `Vibrator` / háptica, Compose Animation APIs |

---

## Requisitos y Configuración para Compilar

1. **Entorno:** abrir el proyecto en **Android Studio** (JDK 17 / Android SDK compatible con el `build.gradle.kts` del proyecto) y sincronizar Gradle.
2. **Proyecto Firebase:**
  - Colocar `app/google-services.json` correspondiente a tu proyecto en Firebase Console.
  - Habilitar en **Firebase Authentication** los proveedores **Correo electrónico/contraseña** y **Google**.
  - Configurar la huella **SHA-1** de depuración en Firebase Console y verificar el recurso `lore_web_client_id` en `app/src/main/res/values/strings.xml` para que Google Sign-In funcione correctamente.
  - Publicar las reglas de **Cloud Firestore** con aislamiento por usuario (`request.auth.uid`) y bloqueo de campos sensibles en `usuarios_publicos`.
3. **Permisos en dispositivo / emulador:**
  - **Notificaciones (Android 13+):** aceptar `POST_NOTIFICATIONS` al primer ingreso para recibir los recordatorios de WorkManager.
  - **Ubicación (GPS):** aceptar el permiso de ubicación en el Grimorio; en emulador, definir coordenadas desde *Extended Controls → Location*.
4. **Compilación y ejecución:** ejecutar **Build → Clean Project** y lanzar con **Run 'app'** (`Shift + F10`).

---

## Estado del Desarrollo y Hoja de Ruta

### Completado
- [x] **Fases 1 a 3 — Base Académica y Nube:** Gestión de misiones en Room, calendario en zona horaria de Chile (`America/Santiago`), batallas de enfoque con detección anti-distracción (`ON_PAUSE`), Firebase Auth, Cloud Firestore, bibliografía real con Open Library API y captura GPS en el Grimorio.
- [x] **Fases 4 y 4.5 — Tablero Medieval y Economía Unificada:** Mapa de 4 biomas, bifurcaciones con Puerta Sellada, taberna táctica, bloques de enfoque, duelos de dados, jefes de Ciudadela escalados por nivel/campaña y puente compartido de monedas, llaves, dados y trofeos.
- [x] **Fase 5 — Accesibilidad, Temas e Idioma:** Paleta dinámica `LocalLoreColors` (Pergamino Medieval / Modo Nocturno / Alto Contraste), escalado global de texto, reducción de animaciones, soporte bilingüe ES/EN y persistencia en Jetpack DataStore.
- [x] **Fase 6 — Audio, Háptica y Micro-animaciones:** Motor `SoundPool` (8 efectos `.ogg`), patrones hápticos diferenciados, controles independientes en DataStore y micro-animaciones accesibles.
- [x] **Fase 7 (Base) — Identidad, Respaldo y Seguridad de Cuenta:** Registro en 2 pasos con correo real y validación estricta de `@usuario`, Google Sign-In (Credential Manager), verificación de correo (`VerificarCorreoScreen`), recuperación de contraseña, eliminación permanente de cuenta con reautenticación, privacidad granular, foto de perfil local, respaldo/restauración de Room en Firestore y rediseño general de `InicioScreen` y `PerfilScreen`.
- [x] **Fase 8 (Base) — El Gremio, Alertas y Onboarding:** Tablón de Hazañas con aplausos, red de amigos, chat privado 1 a 1 en tiempo real, alerta modal de misiones atrasadas, recordatorios locales con WorkManager, vibración garantizada en `00:00` y tutorial interactivo de 4 pasos (trofeo *"Tutorial Completado"* + 1 Dado de bienvenida).

### Pendiente y Próximas Fases
- [ ] **Fase 7 (Pendiente — Identidad en la Nube):**
  - Sincronización de foto de perfil propia en la nube (**Firebase Storage**) o mediante imagen desde URL/internet, para que se conserve entre dispositivos y sea visible por amigos en El Gremio (actualmente las fotos elegidas desde galería se guardan solo localmente).
- [ ] **Fase 8 (Pendiente — Complemento Social):**
  - Detección y recomendaciones de compañeros por **proximidad GPS en campus** con privacidad *opt-in*.
  - Notificaciones push (**Firebase Cloud Messaging**) para nuevos mensajes en el chat 1 a 1, invitaciones y actividad de amigos.
- [ ] **Fase 9 — Lector del Grimorio e IA Contextual (*El Oráculo del Grimorio*):**
  - **Lector de libros en el Grimorio:** acceso a lectura en línea para obras de dominio público o préstamo digital (Open Library / Internet Archive) y visor integrado para libros y apuntes locales en PDF/EPUB vinculados a cada crónica, con seguimiento de progreso de lectura.
  - **Misiones generadas con IA según ubicación (modo individual):** creación asistida de misiones contextuales combinando el lugar de estudio (GPS), los ramos activos y las fechas de entrega.
  - **Capa de IA desacoplada:** integración mediante backend propio agnóstico de proveedor, compatible con modelos autoalojados (como **Ollama** en servidor propio o entorno de desarrollo) y API de IA en la nube.
- [ ] **Fase 10 — Cooperativo, Raids y Hardware (*El Reino del Saber*):**
  - **Misiones grupales contextuales:** retos generados con IA para grupos de amigos que estudian juntos o coinciden en un mismo lugar (*opt-in*).
  - **Raids cooperativas en tiempo real:** combates grupales en El Gremio contra jefes con barra de HP compartida, sincronizados en Firestore y coordinados con alertas push.
  - **Integración NFC opcional:** modo enfoque físico (*Llave de Mazmorra*) y sesiones cooperativas presenciales (*Party Raid* con Host Card Emulation).
- [ ] **Fase 11 — Seguridad Avanzada y Preproducción:**
  - Limpieza de datos de demostración internos (`esPerfilJavier`).
  - Migraciones explícitas en Room (sustituir `fallbackToDestructiveMigration()` para proteger datos en actualizaciones).
  - Verificación por código OTP de 6 dígitos y **2FA** mediante backend / Cloud Functions.
  - Suite de pruebas automatizadas (JUnit y Compose UI Testing) y empaquetado firmado (AAB) con política de privacidad para distribución.