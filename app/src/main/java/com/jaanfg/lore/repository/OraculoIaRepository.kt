package com.jaanfg.lore.repository

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.jaanfg.lore.model.ConfiguracionOraculo
import com.jaanfg.lore.model.ContextoOraculoUsuario
import com.jaanfg.lore.model.CronicaGrimorio
import com.jaanfg.lore.model.MisionSugeridaOraculo
import com.jaanfg.lore.model.PreguntaCombateIa
import com.jaanfg.lore.model.ProveedorOraculo
import com.jaanfg.lore.model.ResultadoOraculo
import com.jaanfg.lore.util.GrimorioDocumentoHelper
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit

class OraculoIaRepository {

    private val gson = Gson()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(28, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val localeChile: Locale = Locale.Builder().setLanguage("es").setRegion("CL").build()
    private val zonaChile: TimeZone = TimeZone.getTimeZone("America/Santiago")

    private val stopwordsEs = setOf(
        "para", "como", "desde", "hasta", "sobre", "entre", "cuando", "donde",
        "porque", "aunque", "mientras", "tambien", "también", "puede", "pueden",
        "estos", "estas", "aquel", "aquella", "todos", "todas", "tiene", "tienen",
        "siendo", "hacer", "forma", "parte", "dentro", "fuera", "según", "segun",
        "través", "traves", "cada", "otro", "otra", "otros", "otras", "mismo",
        "misma", "antes", "después", "despues", "durante", "hacia", "mediante",
        "dicho", "dicha", "cuales", "quienes", "siempre", "nunca", "mucho", "poco"
    )

    suspend fun generarMisionesProgresivas(
        contexto: ContextoOraculoUsuario,
        config: ConfiguracionOraculo
    ): ResultadoOraculo<List<MisionSugeridaOraculo>> = withContext(Dispatchers.IO) {
        if (config.proveedor != ProveedorOraculo.SOLO_LOCAL) {
            val prompt = construirPromptMisiones(contexto)
            val respuestaRemota = consultarProveedorRemoto(
                config = config,
                tarea = "misiones",
                prompt = prompt
            )
            if (respuestaRemota != null) {
                val parseadas = parsearMisionesDesdeJson(respuestaRemota, contexto)
                if (parseadas.isNotEmpty()) {
                    val etiqueta = if (config.proveedor == ProveedorOraculo.OLLAMA_LOCAL) {
                        "Ollama (${config.modeloOllama})"
                    } else {
                        "Oráculo IA"
                    }
                    return@withContext ResultadoOraculo(
                        datos = parseadas,
                        fuenteUsada = etiqueta,
                        usoRespaldoLocal = false
                    )
                }
            }
        }

        val locales = generarMisionesHeuristicas(contexto)
        ResultadoOraculo(
            datos = locales,
            fuenteUsada = "Modo rápido local",
            usoRespaldoLocal = config.proveedor != ProveedorOraculo.SOLO_LOCAL
        )
    }

    suspend fun generarPreguntasCombate(
        context: Context,
        cronica: CronicaGrimorio,
        config: ConfiguracionOraculo
    ): ResultadoOraculo<List<PreguntaCombateIa>> = withContext(Dispatchers.IO) {
        val textoFuente = extraerTextoFuenteCronica(context, cronica)

        if (config.proveedor != ProveedorOraculo.SOLO_LOCAL && textoFuente.length >= 60) {
            val prompt = construirPromptPreguntas(cronica, textoFuente)
            val respuestaRemota = consultarProveedorRemoto(
                config = config,
                tarea = "combate_preguntas",
                prompt = prompt
            )
            if (respuestaRemota != null) {
                val parseadas = parsearPreguntasDesdeJson(respuestaRemota)
                if (parseadas.size >= 3) {
                    val etiqueta = if (config.proveedor == ProveedorOraculo.OLLAMA_LOCAL) {
                        "Ollama (${config.modeloOllama})"
                    } else {
                        "Oráculo IA"
                    }
                    return@withContext ResultadoOraculo(
                        datos = parseadas.take(5),
                        fuenteUsada = etiqueta,
                        usoRespaldoLocal = false
                    )
                }
            }
        }

        val locales = generarPreguntasHeuristicas(cronica, textoFuente)
        ResultadoOraculo(
            datos = locales,
            fuenteUsada = "Modo rápido local",
            usoRespaldoLocal = config.proveedor != ProveedorOraculo.SOLO_LOCAL
        )
    }

    private suspend fun consultarProveedorRemoto(
        config: ConfiguracionOraculo,
        tarea: String,
        prompt: String
    ): String? {
        return when (config.proveedor) {
            ProveedorOraculo.CLOUD_PROXY -> llamarProxyVercel(config.urlProxy, tarea, prompt)
            ProveedorOraculo.OLLAMA_LOCAL -> llamarOllamaLocal(config.urlOllama, config.modeloOllama, prompt)
            ProveedorOraculo.SOLO_LOCAL -> null
        }
    }

    private suspend fun llamarProxyVercel(
        urlProxy: String,
        tarea: String,
        prompt: String
    ): String? {
        val urlLimpia = urlProxy.trim()
        if (!urlLimpia.startsWith("http")) return null

        val idToken = runCatching {
            FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()?.token
        }.getOrNull().orEmpty()

        val payload = JsonObject().apply {
            addProperty("tarea", tarea)
            addProperty("prompt", prompt)
        }

        val requestBuilder = Request.Builder()
            .url(urlLimpia)
            .post(gson.toJson(payload).toRequestBody(jsonMediaType))
            .header("Content-Type", "application/json")

        if (idToken.isNotBlank()) {
            requestBuilder.header("Authorization", "Bearer $idToken")
        }

        return runCatching {
            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                val json = runCatching { JsonParser.parseString(body).asJsonObject }.getOrNull()
                json?.get("contenido")?.takeIf { !it.isJsonNull }?.asString
                    ?: json?.get("text")?.takeIf { !it.isJsonNull }?.asString
                    ?: body
            }
        }.getOrNull()
    }

    private fun llamarOllamaLocal(
        urlOllama: String,
        modelo: String,
        prompt: String
    ): String? {
        val urlLimpia = urlOllama.trim()
        if (!urlLimpia.startsWith("http")) return null

        val payload = mapOf(
            "model" to modelo.trim().ifBlank { "llama3.2:3b" },
            "stream" to false,
            "format" to "json",
            "messages" to listOf(
                mapOf(
                    "role" to "system",
                    "content" to "Eres el Oráculo académico de la app Lore. Responde SIEMPRE en español y exclusivamente con JSON válido sin markdown."
                ),
                mapOf("role" to "user", "content" to prompt)
            )
        )

        val request = Request.Builder()
            .url(urlLimpia)
            .post(gson.toJson(payload).toRequestBody(jsonMediaType))
            .build()

        return runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                val obj = JsonParser.parseString(body).asJsonObject
                obj.getAsJsonObject("message")?.get("content")?.asString
                    ?: obj.get("response")?.asString
            }
        }.getOrNull()
    }

    private fun construirPromptMisiones(ctx: ContextoOraculoUsuario): String {
        val fechaHoy = fechaRelativa(0)
        val ramos = if (ctx.asignaturasCursando.isNotEmpty()) {
            ctx.asignaturasCursando.joinToString(", ")
        } else {
            ctx.carrera.ifBlank { "Estudio general" }
        }
        val entregas = if (ctx.entregasProximas.isNotEmpty()) {
            ctx.entregasProximas.take(5).joinToString(" | ")
        } else {
            "Sin entregas registradas aún"
        }
        val lugar = ctx.lugarActual.ifBlank { "No indicado" }
        val enfoque = ctx.enfoquePrompt.trim()
        val bloqueEnfoque = if (enfoque.isNotBlank()) {
            "\nPrioridad declarada por el estudiante ahora: \"$enfoque\". Enfoca las misiones directamente en este objetivo."
        } else {
            ""
        }

        return """
Hoy es $fechaHoy. El estudiante está en Nivel ${ctx.nivelActual}, carrera: "${ctx.carrera.ifBlank { "No especificada" }}".
Asignaturas en curso: $ramos.
Entregas próximas: $entregas.
Lugar actual (GPS): $lugar.$bloqueEnfoque

Genera exactamente 4 misiones progresivas de estudio (de menor a mayor complejidad) adaptadas a estas asignaturas y contexto.
Devuelve SOLO un JSON válido con esta estructura exacta:
{
  "misiones": [
    {
      "titulo": "Título concreto (máx 60 caracteres)",
      "asignatura": "Nombre exacto de una de las asignaturas",
      "dificultad": "Bronce (Fácil)" | "Plata (Media)" | "Oro (Difícil)",
      "diasDesdeHoy": 2,
      "descripcion": "Acción clara y verificable de estudio",
      "motivo": "Por qué se recomienda ahora"
    }
  ]
}
        """.trimIndent()
    }

    private fun construirPromptPreguntas(cronica: CronicaGrimorio, textoFuente: String): String {
        val recorte = textoFuente.take(4500)
        return """
Tema: "${cronica.titulo}" (Asignatura: "${cronica.asignatura.ifBlank { "Lectura libre" }}").
Material de estudio del estudiante:
\"\"\"
$recorte
\"\"\"

Crea exactamente 5 preguntas de opción múltiple (4 alternativas cada una) basadas estrictamente en este material para un combate de repaso.
Devuelve SOLO un JSON válido con esta estructura exacta:
{
  "preguntas": [
    {
      "pregunta": "Enunciado claro",
      "opciones": ["Alternativa A", "Alternativa B", "Alternativa C", "Alternativa D"],
      "indiceCorrecto": 0,
      "explicacion": "Breve explicación de la respuesta correcta"
    }
  ]
}
        """.trimIndent()
    }

    private fun limpiarBloqueJson(textoCrudo: String): String {
        val sinFences = textoCrudo
            .replace(Regex("(?i)```json"), "")
            .replace("```", "")
            .trim()
        val inicio = sinFences.indexOf('{')
        val fin = sinFences.lastIndexOf('}')
        return if (inicio >= 0 && fin > inicio) {
            sinFences.substring(inicio, fin + 1)
        } else {
            sinFences
        }
    }

    private fun parsearMisionesDesdeJson(
        textoCrudo: String,
        ctx: ContextoOraculoUsuario
    ): List<MisionSugeridaOraculo> {
        return runCatching {
            val limpio = limpiarBloqueJson(textoCrudo)
            val raiz = JsonParser.parseString(limpio).asJsonObject
            val arreglo = raiz.getAsJsonArray("misiones") ?: return@runCatching emptyList()
            val ramoRespaldo = ctx.asignaturasCursando.firstOrNull()
                ?: ctx.carrera.ifBlank { "Estudio General" }

            arreglo.mapIndexedNotNull { idx, elem ->
                val obj = elem.asJsonObject
                val titulo = obj.get("titulo")?.asString?.trim().orEmpty()
                if (titulo.length < 3) return@mapIndexedNotNull null
                val asignatura = obj.get("asignatura")?.asString?.trim().orEmpty().ifBlank { ramoRespaldo }
                val difRaw = obj.get("dificultad")?.asString.orEmpty()
                val dificultad = when {
                    difRaw.contains("Oro", ignoreCase = true) -> "Oro (Difícil)"
                    difRaw.contains("Plata", ignoreCase = true) -> "Plata (Media)"
                    else -> "Bronce (Fácil)"
                }
                val dias = obj.get("diasDesdeHoy")?.asInt?.coerceIn(1, 21) ?: (idx * 2 + 2)
                val descripcion = obj.get("descripcion")?.asString?.trim().orEmpty()
                    .ifBlank { "Sesión progresiva sugerida por el Oráculo para $asignatura." }
                val motivo = obj.get("motivo")?.asString?.trim().orEmpty()

                MisionSugeridaOraculo(
                    idTemporal = UUID.randomUUID().toString(),
                    titulo = titulo.take(72),
                    asignatura = asignatura,
                    dificultad = dificultad,
                    fechaEntrega = fechaRelativa(dias),
                    descripcion = descripcion,
                    motivoContexto = motivo,
                    seleccionada = true
                )
            }.take(6)
        }.getOrDefault(emptyList())
    }

    private fun parsearPreguntasDesdeJson(textoCrudo: String): List<PreguntaCombateIa> {
        return runCatching {
            val limpio = limpiarBloqueJson(textoCrudo)
            val raiz = JsonParser.parseString(limpio).asJsonObject
            val arreglo = raiz.getAsJsonArray("preguntas") ?: return@runCatching emptyList()

            arreglo.mapNotNull { elem ->
                val obj = elem.asJsonObject
                val enunciado = obj.get("pregunta")?.asString?.trim().orEmpty()
                val opcionesJson = obj.getAsJsonArray("opciones") ?: return@mapNotNull null
                val opciones = opcionesJson.mapNotNull { it.asString?.trim()?.takeIf { s -> s.isNotBlank() } }
                if (enunciado.length < 8 || opciones.size < 2) return@mapNotNull null
                val indice = (obj.get("indiceCorrecto")?.asInt ?: 0).coerceIn(0, opciones.lastIndex)
                val explicacion = obj.get("explicacion")?.asString?.trim().orEmpty()
                    .ifBlank { "Respuesta correcta: ${opciones[indice]}." }

                PreguntaCombateIa(
                    id = UUID.randomUUID().toString(),
                    pregunta = enunciado,
                    opciones = opciones.take(4),
                    indiceCorrecto = indice.coerceIn(0, opciones.take(4).lastIndex),
                    explicacion = explicacion
                )
            }.take(5)
        }.getOrDefault(emptyList())
    }

    private suspend fun extraerTextoFuenteCronica(
        context: Context,
        cronica: CronicaGrimorio
    ): String {
        val sb = StringBuilder()
        if (cronica.notas.isNotBlank()) {
            sb.append(cronica.notas.trim()).append("\n\n")
        }

        if (cronica.tieneDocumentoAdjunto && File(cronica.documentoRutaLocal).exists()) {
            val archivo = File(cronica.documentoRutaLocal)
            when (cronica.documentoTipo.uppercase(Locale.ROOT)) {
                GrimorioDocumentoHelper.TIPO_PDF -> {
                    runCatching {
                        PDFBoxResourceLoader.init(context.applicationContext)
                        PDDocument.load(archivo).use { doc ->
                            val stripper = PDFTextStripper().apply {
                                startPage = 1
                                endPage = doc.numberOfPages.coerceAtMost(6)
                            }
                            val textoPdf = stripper.getText(doc).orEmpty().trim()
                            if (textoPdf.isNotBlank()) {
                                sb.append(textoPdf.take(5000))
                            }
                        }
                    }
                }
                GrimorioDocumentoHelper.TIPO_EPUB -> {
                    GrimorioDocumentoHelper.leerEpub(archivo).onSuccess { epub ->
                        val textoEpub = epub.capitulos
                            .take(4)
                            .joinToString("\n\n") { "${it.titulo}\n${it.contenido}" }
                            .take(5000)
                        if (textoEpub.isNotBlank()) {
                            sb.append(textoEpub)
                        }
                    }
                }
            }
        }

        return sb.toString().trim()
    }

    private fun generarMisionesHeuristicas(ctx: ContextoOraculoUsuario): List<MisionSugeridaOraculo> {
        val ramosBase = ctx.asignaturasCursando.ifEmpty {
            listOf(ctx.carrera.ifBlank { "Estudio General" })
        }
        val ramo1 = ramosBase[0]
        val ramo2 = ramosBase.getOrElse(1) { ramo1 }
        val ramo3 = ramosBase.getOrElse(2) { ramo1 }

        val enfoque = ctx.enfoquePrompt.trim()
        val focoCorto = enfoque.take(38)

        val notaLugar = if (ctx.lugarActual.isNotBlank()) {
            "Ideal para estudiar en ${ctx.lugarActual}."
        } else {
            "Adaptada a tu Nivel ${ctx.nivelActual}."
        }

        val entregaRef = ctx.entregasProximas.firstOrNull()

        return if (enfoque.isNotBlank()) {
            listOf(
                MisionSugeridaOraculo(
                    idTemporal = UUID.randomUUID().toString(),
                    titulo = "Mapa clave: $focoCorto",
                    asignatura = ramo1,
                    dificultad = "Bronce (Fácil)",
                    fechaEntrega = fechaRelativa(1),
                    descripcion = "Organiza en 1 hoja los conceptos, fórmulas y definiciones esenciales sobre \"$enfoque\".",
                    motivoContexto = "Paso 1 · Base rápida enfocada en tu prioridad. $notaLugar"
                ),
                MisionSugeridaOraculo(
                    idTemporal = UUID.randomUUID().toString(),
                    titulo = "Ejercicios aplicados: $focoCorto",
                    asignatura = ramo1,
                    dificultad = "Plata (Media)",
                    fechaEntrega = fechaRelativa(2),
                    descripcion = "Resuelve 3 a 5 ejercicios o casos tipo evaluación sobre \"$enfoque\" sin mirar la pauta.",
                    motivoContexto = "Paso 2 · Práctica activa para detectar puntos débiles."
                ),
                MisionSugeridaOraculo(
                    idTemporal = UUID.randomUUID().toString(),
                    titulo = "Simulacro cronometrado: $focoCorto",
                    asignatura = ramo1,
                    dificultad = "Oro (Difícil)",
                    fechaEntrega = fechaRelativa(3),
                    descripcion = "Completa un bloque de 25 minutos simulando condiciones reales de prueba sobre \"$enfoque\".",
                    motivoContexto = "Paso 3 · Consolidación bajo tiempo límite."
                ),
                MisionSugeridaOraculo(
                    idTemporal = UUID.randomUUID().toString(),
                    titulo = "Repaso final y dudas de $ramo2",
                    asignatura = ramo2,
                    dificultad = "Bronce (Fácil)",
                    fechaEntrega = fechaRelativa(5),
                    descripcion = "Revisa los errores del simulacro y deja listas 2 preguntas clave para aclarar en cátedra.",
                    motivoContexto = "Paso 4 · Cierre y retención previa a la entrega."
                )
            )
        } else {
            listOf(
                MisionSugeridaOraculo(
                    idTemporal = UUID.randomUUID().toString(),
                    titulo = "Mapa conceptual y síntesis de $ramo1",
                    asignatura = ramo1,
                    dificultad = "Bronce (Fácil)",
                    fechaEntrega = fechaRelativa(1),
                    descripcion = "Resume en una hoja las 5 ideas centrales y definiciones clave vistas recientemente en $ramo1.",
                    motivoContexto = "Paso 1 · Base rápida. $notaLugar"
                ),
                MisionSugeridaOraculo(
                    idTemporal = UUID.randomUUID().toString(),
                    titulo = "Práctica guiada de ejercicios en $ramo2",
                    asignatura = ramo2,
                    dificultad = "Plata (Media)",
                    fechaEntrega = fechaRelativa(3),
                    descripcion = "Resuelve al menos 3 ejercicios o casos aplicados de $ramo2 sin mirar la solución y anota tus errores.",
                    motivoContexto = "Paso 2 · Consolidación activa en $ramo2."
                ),
                MisionSugeridaOraculo(
                    idTemporal = UUID.randomUUID().toString(),
                    titulo = if (!entregaRef.isNullOrBlank()) {
                        "Simulacro previo: ${entregaRef.take(38)}"
                    } else {
                        "Autoevaluación cronometrada de $ramo3"
                    },
                    asignatura = ramo3,
                    dificultad = "Oro (Difícil)",
                    fechaEntrega = fechaRelativa(5),
                    descripcion = "Realiza un bloque de 25 minutos explicando en voz alta o por escrito los temas críticos de $ramo3.",
                    motivoContexto = if (!entregaRef.isNullOrBlank()) {
                        "Paso 3 · Refuerzo dirigido hacia tu entrega próxima."
                    } else {
                        "Paso 3 · Desafío de dominio para subir de nivel."
                    }
                ),
                MisionSugeridaOraculo(
                    idTemporal = UUID.randomUUID().toString(),
                    titulo = "Repaso espaciado y dudas clave de $ramo1",
                    asignatura = ramo1,
                    dificultad = "Bronce (Fácil)",
                    fechaEntrega = fechaRelativa(7),
                    descripcion = "Revisa tu síntesis anterior, marca los conceptos débiles y prepara 2 preguntas concretas para clase.",
                    motivoContexto = "Paso 4 · Retención a largo plazo."
                )
            )
        }
    }

    private fun generarPreguntasHeuristicas(
        cronica: CronicaGrimorio,
        textoFuente: String
    ): List<PreguntaCombateIa> {
        val oraciones = textoFuente
            .replace("\n", ". ")
            .split(Regex("[.!?]+"))
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { it.length in 38..210 }
            .distinct()

        val vocabulario = textoFuente
            .split(Regex("[^\\p{L}]+"))
            .map { it.trim() }
            .filter { it.length >= 6 && it.lowercase(Locale.ROOT) !in stopwordsEs }
            .distinctBy { it.lowercase(Locale.ROOT) }

        val preguntas = mutableListOf<PreguntaCombateIa>()
        val usadas = mutableSetOf<String>()

        for (oracion in oraciones) {
            if (preguntas.size >= 5) break
            val palabrasOracion = oracion
                .split(Regex("[^\\p{L}]+"))
                .filter { it.length >= 6 && it.lowercase(Locale.ROOT) !in stopwordsEs }
            val objetivo = palabrasOracion.maxByOrNull { it.length } ?: continue
            val clave = objetivo.lowercase(Locale.ROOT)
            if (!usadas.add(clave)) continue

            val distractores = vocabulario
                .filter { !it.equals(objetivo, ignoreCase = true) }
                .shuffled()
                .take(3)
                .toMutableList()

            val respaldoDistractores = listOf("Contexto", "Metodología", "Estructura", "Análisis", "Principio")
            for (alt in respaldoDistractores) {
                if (distractores.size >= 3) break
                if (distractores.none { it.equals(alt, ignoreCase = true) } && !alt.equals(objetivo, ignoreCase = true)) {
                    distractores.add(alt)
                }
            }

            val opciones = (distractores.take(3) + objetivo).shuffled()
            val idxCorrecto = opciones.indexOfFirst { it.equals(objetivo, ignoreCase = true) }.coerceAtLeast(0)
            val enunciadoHueco = oracion.replaceFirst(objetivo, "______", ignoreCase = true)

            preguntas.add(
                PreguntaCombateIa(
                    id = UUID.randomUUID().toString(),
                    pregunta = "¿Qué concepto completa correctamente esta idea de tus apuntes?\n\n\"$enunciadoHueco\"",
                    opciones = opciones,
                    indiceCorrecto = idxCorrecto,
                    explicacion = "En tu material aparece: \"$oracion\"."
                )
            )
        }

        val tema = cronica.titulo.ifBlank { "este tema" }
        val preguntasBase = listOf(
            PreguntaCombateIa(
                id = UUID.randomUUID().toString(),
                pregunta = "¿Cuál es la técnica más efectiva para consolidar lo estudiado en \"$tema\"?",
                opciones = listOf(
                    "Explicar el concepto con tus propias palabras sin mirar el apunte",
                    "Releer el texto pasivamente una sola vez antes de dormir",
                    "Subrayar todas las líneas de la página por igual",
                    "Memorizar el título sin revisar ejemplos"
                ),
                indiceCorrecto = 0,
                explicacion = "La recuperación activa (explicar sin mirar) fortalece mucho más la memoria que la relectura pasiva."
            ),
            PreguntaCombateIa(
                id = UUID.randomUUID().toString(),
                pregunta = "Al repasar \"$tema\", ¿qué conviene hacer apenas detectas un concepto que no recuerdas bien?",
                opciones = listOf(
                    "Saltarlo para ahorrar tiempo",
                    "Anotarlo como duda prioritaria y practicarlo en el siguiente bloque",
                    "Copiar el párrafo completo cinco veces sin analizarlo",
                    "Esperar al día del examen para revisarlo"
                ),
                indiceCorrecto = 1,
                explicacion = "Focalizar los puntos débiles en sesiones cortas y espaciadas acelera el dominio real del ramo."
            ),
            PreguntaCombateIa(
                id = UUID.randomUUID().toString(),
                pregunta = "¿Por qué dividir el estudio de \"$tema\" en bloques cronometrados mejora el rendimiento?",
                opciones = listOf(
                    "Porque evita el estudio profundo",
                    "Porque mantiene la atención alta y reduce la fatiga mental",
                    "Porque elimina la necesidad de hacer ejercicios",
                    "Porque reemplaza la asistencia a clases"
                ),
                indiceCorrecto = 1,
                explicacion = "Los bloques de enfoque sostenido maximizan la concentración y facilitan consolidar la información."
            )
        )

        var i = 0
        while (preguntas.size < 3 && i < preguntasBase.size) {
            preguntas.add(preguntasBase[i])
            i++
        }

        return preguntas
    }

    private fun fechaRelativa(diasExtra: Int): String {
        val cal = Calendar.getInstance(zonaChile, localeChile).apply {
            add(Calendar.DAY_OF_YEAR, diasExtra)
        }
        return String.format(
            localeChile,
            "%02d-%d-%04d",
            cal.get(Calendar.DAY_OF_MONTH),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.YEAR)
        )
    }
}