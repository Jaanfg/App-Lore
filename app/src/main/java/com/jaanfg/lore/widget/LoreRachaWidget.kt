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

class LoreRachaWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val estado = LoreWidgetStateStore.leerEstado(context)
        val launchIntent = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
            ?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

        provideContent {
            GlanceTheme {
                ContenidoWidgetLore(
                    estado = estado,
                    launchIntent = launchIntent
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
    launchIntent: Intent?
) {
    val fondoHero = Color(0xFF1F163E)
    val superficieInterna = Color(0xFF2C2054)
    val oroMedieval = Color(0xFFE8B931)
    val textoClaro = Color(0xFFF8F4EC)
    val textoSuave = Color(0xFFD2C8EC)
    val alertaRacha = Color(0xFFD93838)
    val exitoVerde = Color(0xFF2E8B57)

    val modificadorBase = GlanceModifier
        .fillMaxSize()
        .cornerRadius(18.dp)
        .background(fondoHero)
        .let { mod ->
            if (launchIntent != null) mod.clickable(actionStartActivity(launchIntent)) else mod
        }
        .padding(14.dp)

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

        // Fila superior: Marca + Nivel + Píldora de Racha
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "LORE · NIVEL ${estado.nivelActual}",
                    style = TextStyle(
                        color = ColorProvider(oroMedieval),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "${estado.xpTotal} XP · Cofre ${estado.diasSemanaCumplidos}/5",
                    style = TextStyle(
                        color = ColorProvider(textoSuave),
                        fontSize = 11.sp
                    )
                )
            }

            val colorPildoraRacha = when {
                estado.rachaDias > 0 && estado.rachaAseguradaHoy -> exitoVerde
                estado.rachaDias > 0 -> alertaRacha
                else -> superficieInterna
            }
            val textoRacha = when {
                estado.rachaDias > 0 && estado.rachaAseguradaHoy -> "🔥 ${estado.rachaDias}d"
                estado.rachaDias > 0 -> "🔥 ${estado.rachaDias}d · Hoy!"
                else -> "Sin racha"
            }

            Box(
                modifier = GlanceModifier
                    .cornerRadius(10.dp)
                    .background(colorPildoraRacha)
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Text(
                    text = textoRacha,
                    style = TextStyle(
                        color = ColorProvider(textoClaro),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        // Bloque central: Cofre listo, próxima misión o CTA de enfoque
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
                        estado.cofreDomingoListo -> "COFRE DEL DOMINGO LISTO"
                        estado.proximaMisionTitulo.isNotBlank() -> "PRÓXIMA MISIÓN (${estado.pendientes} pendientes)"
                        else -> "SIN ENTREGAS PENDIENTES"
                    }
                    val principal = when {
                        estado.cofreDomingoListo -> "Toca para reclamar +200 XP y +1 Llave"
                        estado.proximaMisionTitulo.isNotBlank() -> estado.proximaMisionTitulo
                        else -> "Abre Lore para iniciar un bloque de enfoque"
                    }
                    Text(
                        text = etiqueta,
                        style = TextStyle(
                            color = ColorProvider(oroMedieval),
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
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                    if (!estado.cofreDomingoListo && estado.proximaMisionFecha.isNotBlank()) {
                        Text(
                            text = "Entrega: ${estado.proximaMisionFecha}",
                            style = TextStyle(
                                color = ColorProvider(textoSuave),
                                fontSize = 11.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = "→",
                    style = TextStyle(
                        color = ColorProvider(oroMedieval),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}