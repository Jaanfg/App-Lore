package com.jaanfg.lore.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.jaanfg.lore.util.EstadoUrgenciaRacha
import com.jaanfg.lore.util.TemporadaSemanalHelper

class LoreRachaWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val estado = LoreWidgetStateStore.leerEstado(context)
        val urgencia = TemporadaSemanalHelper.evaluarUrgenciaRacha(
            rachaDias = estado.rachaDias,
            rachaAseguradaHoy = estado.rachaAseguradaHoy
        )

        val launchIntent = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
            ?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

        val enfoqueIntent = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
            ?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(LoreWidgetStateStore.EXTRA_DESTINO_WIDGET, LoreWidgetStateStore.DESTINO_ENFOQUE)
            }

        provideContent {
            GlanceTheme {
                ContenidoWidgetLore(
                    estado = estado,
                    urgencia = urgencia,
                    launchIntent = launchIntent,
                    enfoqueIntent = enfoqueIntent
                )
            }
        }
    }
}

class LoreRachaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LoreRachaWidget()
}

@Composable
private fun ContenidoWidgetLore(
    estado: EstadoWidgetLore,
    urgencia: EstadoUrgenciaRacha,
    launchIntent: Intent?,
    enfoqueIntent: Intent?
) {
    val enUrgencia = estado.autenticado && urgencia.enUrgencia

    val fondoHero = if (enUrgencia) Color(0xFF3A0F1B) else Color(0xFF1F163E)
    val superficieInterna = if (enUrgencia) Color(0xFF521828) else Color(0xFF2C2054)
    val oroMedieval = Color(0xFFE8B931)
    val textoOscuroOro = Color(0xFF1A122B)
    val textoClaro = Color(0xFFF8F4EC)
    val textoSuave = if (enUrgencia) Color(0xFFF5CBD4) else Color(0xFFD2C8EC)
    val alertaRacha = Color(0xFFD93838)
    val exitoVerde = Color(0xFF2E8B57)

    val modificadorBase = GlanceModifier
        .fillMaxSize()
        .cornerRadius(18.dp)
        .background(fondoHero)
        .let { mod ->
            if (launchIntent != null) mod.clickable(actionStartActivity(launchIntent)) else mod
        }
        .padding(13.dp)

    Column(
        modifier = modificadorBase,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!estado.autenticado) {
            Text(
                text = "LORE",
                style = TextStyle(
                    color = ColorProvider(oroMedieval),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = "Inicia sesión para ver tu racha y próximas entregas.",
                style = TextStyle(
                    color = ColorProvider(textoClaro),
                    fontSize = 13.sp
                )
            )
            return@Column
        }

        // Fila superior: Marca + Nivel + Píldora de Racha (o alerta < 3 h)
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = if (enUrgencia) {
                        "⚠ RACHA EN RIESGO · < ${urgencia.horasParaMedianoche}H"
                    } else {
                        "LORE · NIVEL ${estado.nivelActual}"
                    },
                    style = TextStyle(
                        color = ColorProvider(if (enUrgencia) Color(0xFFFFC107) else oroMedieval),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                val resumenXp = if (estado.xpSemanal > 0) {
                    "${estado.xpSemanal} XP sem · Cofre ${estado.diasSemanaCumplidos}/5"
                } else {
                    "${estado.xpTotal} XP · Cofre ${estado.diasSemanaCumplidos}/5"
                }
                Text(
                    text = resumenXp,
                    style = TextStyle(
                        color = ColorProvider(textoSuave),
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }

            val colorPildoraRacha = when {
                enUrgencia -> alertaRacha
                estado.rachaDias > 0 && estado.rachaAseguradaHoy -> exitoVerde
                estado.rachaDias > 0 -> alertaRacha
                else -> superficieInterna
            }
            val textoRacha = when {
                enUrgencia -> "🔥 ${estado.rachaDias}d · ¡YA!"
                estado.rachaDias > 0 && estado.rachaAseguradaHoy -> "🔥 ${estado.rachaDias}d"
                estado.rachaDias > 0 -> "🔥 ${estado.rachaDias}d · Hoy!"
                else -> "Sin racha"
            }

            Box(
                modifier = GlanceModifier
                    .cornerRadius(10.dp)
                    .background(colorPildoraRacha)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = textoRacha,
                    style = TextStyle(
                        color = ColorProvider(textoClaro),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        // Bloque central + Botón directo de Enfoque
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .cornerRadius(12.dp)
                .background(superficieInterna)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    val etiqueta = when {
                        enUrgencia -> "QUEDAN ${urgencia.minutosParaMedianoche} MIN PARA MEDIANOCHE"
                        estado.cofreDomingoListo -> "COFRE DEL DOMINGO LISTO"
                        estado.proximaMisionTitulo.isNotBlank() -> "PRÓXIMA MISIÓN (${estado.pendientes} pend.)"
                        else -> "LISTO PARA ESTUDIAR"
                    }
                    val principal = when {
                        enUrgencia -> "Completa 1 bloque para salvar tu racha"
                        estado.cofreDomingoListo -> "Reclama +200 XP y +1 Llave"
                        estado.proximaMisionTitulo.isNotBlank() -> estado.proximaMisionTitulo
                        else -> "Inicia una sesión de enfoque"
                    }
                    Text(
                        text = etiqueta,
                        style = TextStyle(
                            color = ColorProvider(if (enUrgencia) Color(0xFFFFD54F) else oroMedieval),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    Text(
                        text = principal,
                        style = TextStyle(
                            color = ColorProvider(textoClaro),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                    if (!enUrgencia && !estado.cofreDomingoListo && estado.proximaMisionFecha.isNotBlank()) {
                        Text(
                            text = "Entrega: ${estado.proximaMisionFecha}",
                            style = TextStyle(
                                color = ColorProvider(textoSuave),
                                fontSize = 10.sp
                            ),
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.width(8.dp))

                // Botón directo a bloque de enfoque
                val modBotonEnfoque = GlanceModifier
                    .cornerRadius(10.dp)
                    .background(oroMedieval)
                    .let { mod ->
                        val intent = enfoqueIntent ?: launchIntent
                        if (intent != null) mod.clickable(actionStartActivity(intent)) else mod
                    }
                    .padding(horizontal = 10.dp, vertical = 7.dp)

                Box(
                    modifier = modBotonEnfoque,
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (enUrgencia) "🔥 Salvar" else "⚡ Enfoque",
                        style = TextStyle(
                            color = ColorProvider(textoOscuroOro),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}