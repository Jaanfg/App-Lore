package com.jaanfg.lore.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jaanfg.lore.audio.EfectoSonidoLore
import com.jaanfg.lore.audio.LocalLoreFeedback
import com.jaanfg.lore.audio.PatronHapticoLore
import com.jaanfg.lore.model.CatalogoBeneficiosLorePro
import com.jaanfg.lore.model.EstadoSuscripcionLore
import com.jaanfg.lore.model.IdiomaLore
import com.jaanfg.lore.model.PlanLorePro
import com.jaanfg.lore.ui.theme.*
import com.jaanfg.lore.util.OcrEscanerHelper.encontrarActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoreProScreen(
    estado: EstadoSuscripcionLore,
    misionesCompletadas: Int = 0,
    onSuscribirse: (Activity, PlanLorePro) -> Unit,
    onRestaurarCompras: () -> Unit,
    onCanjearCodigoReferido: (String) -> Unit = {},
    onCompartirCodigoReferido: () -> Unit = {},
    onAlternarSimulacionDebug: (Boolean) -> Unit,
    onLimpiarMensajes: () -> Unit,
    onVolver: () -> Unit
) {
    val colores = LocalLoreColors.current
    val bordeSutil = colores.bordeSutilDp.dp
    val bordeDestacado = colores.bordeDestacadoDp.dp
    val esIngles = LocalLoreIdioma.current == IdiomaLore.INGLES
    val feedback = LocalLoreFeedback.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val esDebug = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    var planSeleccionado by remember(estado.planActivo) {
        mutableStateOf(estado.planActivo ?: PlanLorePro.SEMESTRAL)
    }
    var codigoAmigoInput by remember { mutableStateOf("") }
    var codigoCopiadoAviso by remember { mutableStateOf(false) }

    val fechaExpiraTexto = remember(estado.expiraEnMs) {
        if (estado.expiraEnMs > System.currentTimeMillis()) {
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(estado.expiraEnMs))
        } else {
            ""
        }
    }

    FondoPergaminoLore {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = colores.superficie,
                            titleContentColor = colores.textoPrincipal
                        ),
                        navigationIcon = {
                            IconButton(onClick = {
                                onLimpiarMensajes()
                                onVolver()
                            }) {
                                Icon(LoreIcons.Volver, loreTexto("Volver", "Back"), tint = colores.primario)
                            }
                        },
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = colores.acentoOro,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "Lore Pro",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colores.textoPrincipal
                                )
                            }
                        }
                    )
                    HorizontalDivider(thickness = bordeSutil, color = colores.borde.copy(alpha = 0.7f))
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. HERO DE MEMBRESÍA / PACTO DEL GREMIO (7 DÍAS DE PRUEBA)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(LoreRadios.Hero))
                        .background(Brush.linearGradient(listOf(colores.primarioHero, colores.primarioHeroFin)))
                        .border(bordeDestacado, colores.acentoOro.copy(alpha = 0.85f), RoundedCornerShape(LoreRadios.Hero))
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colores.acentoOro
                            ) {
                                Text(
                                    text = if (estado.esPro) {
                                        loreTexto("MEMBRESÍA ACTIVA", "ACTIVE MEMBERSHIP")
                                    } else {
                                        loreTexto("PACTO DEL GREMIO · 7 DÍAS DE PRUEBA", "GUILD PACT · 7-DAY TRIAL")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colores.sobreAcentoOro,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                                )
                            }
                            if (estado.validadoEnServidor) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = loreTexto("Verificado", "Verified"),
                                    tint = colores.acentoOro,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Text(
                            text = if (estado.esPro) {
                                loreTexto("Tu cuenta ya disfruta Lore Pro", "Your account has Lore Pro active")
                            } else {
                                loreTexto("Domina tu semestre sin límites", "Master your semester without limits")
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = colores.sobrePrimarioHero
                        )

                        val planActivo = estado.planActivo
                        Text(
                            text = if (estado.esPro) {
                                val origenLabel = when {
                                    estado.simulacionDebugActiva -> loreTexto("Simulador Debug", "Debug Simulator")
                                    estado.esProPorReferido -> loreTexto("Recompensa de Referidos", "Referral Reward")
                                    planActivo != null -> loreTexto(planActivo.tituloEs, planActivo.tituloEn)
                                    else -> "Lore Pro"
                                }
                                val vigencia = if (fechaExpiraTexto.isNotBlank()) {
                                    loreTexto(" · Vigente hasta el $fechaExpiraTexto", " · Active until $fechaExpiraTexto")
                                } else {
                                    ""
                                }
                                "$origenLabel$vigencia"
                            } else {
                                loreTexto(
                                    "Escáner OCR ilimitado, Oráculo IA sin tope diario, +25% XP y monedas, +2 Escudos/mes, Atlas Pro y Wrapped sin marca de agua.",
                                    "Unlimited OCR scanning, unlimited AI Oracle, +25% XP & coins, +2 monthly Shields, Pro Atlas, and watermark-free Wrapped."
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.sobrePrimarioHero.copy(alpha = 0.90f)
                        )
                    }
                }

                // Avisos de estado
                if (estado.mensajeFeedback != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(LoreRadios.Campo),
                        color = colores.exitoSuave,
                        border = BorderStroke(bordeDestacado, colores.exito)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(LoreIcons.Completado, null, tint = colores.exito, modifier = Modifier.size(18.dp))
                            Text(
                                text = estado.mensajeFeedback,
                                style = MaterialTheme.typography.labelMedium,
                                color = colores.exito,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onLimpiarMensajes, modifier = Modifier.size(24.dp)) {
                                Icon(LoreIcons.Cerrar, null, tint = colores.exito, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (estado.mensajeError != null) {
                    AvisoEstadoLore(mensaje = estado.mensajeError, esError = true)
                }

                // 2. SELECTOR DE PLANES
                Text(
                    text = loreTexto("Elige tu plan", "Choose your plan"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = colores.textoPrincipal
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PlanLorePro.entries.forEach { plan ->
                        val seleccionado = planSeleccionado == plan
                        val precio = estado.preciosRealesPlay[plan.productId]
                            ?: if (esIngles) plan.precioReferenciaEn else plan.precioReferenciaEs
                        val badgeAhorro = if (esIngles) plan.etiquetaAhorroEn else plan.etiquetaAhorroEs
                        val interaccion = remember { MutableInteractionSource() }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .loreSpringPress(interaccion, escalaPresionado = 0.98f)
                                .clip(RoundedCornerShape(LoreRadios.Tarjeta))
                                .clickable(
                                    interactionSource = interaccion,
                                    indication = ripple(),
                                    onClick = {
                                        feedback.vibrar(PatronHapticoLore.LIGERO)
                                        planSeleccionado = plan
                                    }
                                ),
                            shape = RoundedCornerShape(LoreRadios.Tarjeta),
                            color = if (seleccionado) colores.primarioSuave else colores.superficie,
                            border = BorderStroke(
                                width = if (seleccionado) 2.dp else bordeSutil,
                                color = if (seleccionado) colores.acentoOro else colores.borde.copy(alpha = 0.7f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (seleccionado) colores.acentoOro else colores.superficieSutil)
                                        .border(
                                            width = 1.6.dp,
                                            color = if (seleccionado) colores.acentoOro else colores.borde,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (seleccionado) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(colores.sobreAcentoOro)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = loreTexto(plan.tituloEs, plan.tituloEn),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = colores.textoPrincipal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (badgeAhorro.isNotBlank()) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (plan.destacado) colores.acentoOro else colores.primarioHero
                                            ) {
                                                Text(
                                                    text = badgeAhorro,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (plan.destacado) colores.sobreAcentoOro else colores.sobrePrimarioHero,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = loreTexto(plan.periodoEs, plan.periodoEn),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colores.textoSecundario
                                    )
                                }

                                Text(
                                    text = precio,
                                    style = MaterialTheme.typography.labelLarge.conNumerosTabulares(),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colores.primario
                                )
                            }
                        }
                    }
                }

                // Botón CTA principal + Restaurar compras
                LoreExpressivePrimaryButton(
                    texto = when {
                        estado.procesandoCompra -> loreTexto("Conectando con Google Play...", "Connecting to Google Play...")
                        estado.esPro && !estado.esProPorReferido -> loreTexto("Cambiar a ${planSeleccionado.tituloEs}", "Switch to ${planSeleccionado.tituloEn}")
                        else -> loreTexto("Activar ${planSeleccionado.tituloEs}", "Activate ${planSeleccionado.tituloEn}")
                    },
                    icono = Icons.Rounded.AutoAwesome,
                    enabled = !estado.procesandoCompra,
                    cargando = estado.procesandoCompra,
                    colorInicio = colores.acentoOro,
                    colorFin = LoreOroElectrico,
                    colorContenido = colores.sobreAcentoOro,
                    colorBordeDestacado = null,
                    altura = 54.dp,
                    onClick = {
                        val activity = context.encontrarActivity()
                        if (activity != null) {
                            feedback.feedbackEvento(EfectoSonidoLore.CLIC_BOTON, PatronHapticoLore.IMPACTO, 0.7f)
                            onSuscribirse(activity, planSeleccionado)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                LoreExpressiveTonalButton(
                    texto = loreTexto("Restaurar compras de Google Play", "Restore Google Play purchases"),
                    enabled = !estado.procesandoCompra,
                    colorFondo = colores.superficie,
                    colorContenido = colores.primario,
                    colorBorde = colores.borde.copy(alpha = 0.7f),
                    altura = 46.dp,
                    leadingContent = {
                        Icon(Icons.Rounded.Restore, null, tint = colores.primario, modifier = Modifier.size(17.dp))
                    },
                    onClick = {
                        feedback.vibrar(PatronHapticoLore.LIGERO)
                        onRestaurarCompras()
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // 3. TARJETA VIRAL DE REFERIDOS (+7 DÍAS PRO ACUMULABLES HASTA 30 DÍAS)
                LoreExpressiveCard(
                    modifier = Modifier.fillMaxWidth(),
                    radio = LoreRadios.Hero,
                    destacada = true,
                    colorBordeDestacado = colores.acentoOro,
                    elevacion = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colores.acentoOroSuave,
                                border = BorderStroke(1.dp, colores.acentoOro)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CardGiftcard,
                                    contentDescription = null,
                                    tint = colores.acentoOro,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = loreTexto("Invita y gana 7 días de Lore Pro", "Invite & earn 7 days of Lore Pro"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colores.textoPrincipal
                                )
                                Text(
                                    text = loreTexto(
                                        "Cuando tu compañero complete su primera misión y canjee tu código, ambos ganan 7 días gratis (hasta 30 días).",
                                        "When your friend completes their first quest and redeems your code, you both earn 7 free days (up to 30 days)."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colores.textoSecundario
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = loreTexto("Días Pro ganados por referidos", "Pro days earned via referrals"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colores.textoSecundario
                                )
                                Text(
                                    text = "${estado.diasReferidoGanados} / 30",
                                    style = MaterialTheme.typography.labelSmall.conNumerosTabulares(),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colores.primario
                                )
                            }
                            BarraProgresoLore(
                                progreso = (estado.diasReferidoGanados / 30f).coerceIn(0f, 1f),
                                alto = 8.dp,
                                colorIndicador = colores.acentoOro,
                                colorRiel = colores.primarioSuave,
                                degradadoIndicador = Brush.horizontalGradient(listOf(colores.acentoOro, LoreOroElectrico))
                            )
                        }

                        if (estado.codigoReferidoPropio.isNotBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(LoreRadios.Campo),
                                color = colores.primarioSuave,
                                border = BorderStroke(1.dp, colores.primario.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = loreTexto("TU CÓDIGO DE INVITACIÓN", "YOUR INVITE CODE"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colores.textoSecundario
                                        )
                                        Text(
                                            text = estado.codigoReferidoPropio,
                                            style = MaterialTheme.typography.titleMedium.conNumerosTabulares(),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = colores.primario
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilledTonalIconButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                clipboard?.setPrimaryClip(
                                                    ClipData.newPlainText("Código Lore", estado.codigoReferidoPropio)
                                                )
                                                feedback.vibrar(PatronHapticoLore.LIGERO)
                                                codigoCopiadoAviso = true
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = loreTexto("Copiar código", "Copy code"),
                                                tint = colores.primario,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        Button(
                                            onClick = {
                                                feedback.vibrar(PatronHapticoLore.LIGERO)
                                                onCompartirCodigoReferido()
                                            },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colores.primarioHero,
                                                contentColor = colores.sobrePrimarioHero
                                            ),
                                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = loreTexto("Invitar", "Invite"),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }

                            if (codigoCopiadoAviso) {
                                Text(
                                    text = loreTexto("Código copiado al portapapeles.", "Code copied to clipboard."),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colores.exito
                                )
                            }
                        }

                        HorizontalDivider(thickness = bordeSutil, color = colores.borde.copy(alpha = 0.65f))

                        if (estado.referidoCanjeado) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = colores.exito, modifier = Modifier.size(18.dp))
                                Text(
                                    text = loreTexto(
                                        "Ya canjeaste un código de invitación. ¡Sigue invitando amigos para sumar más días!",
                                        "You already redeemed an invite code. Keep inviting friends to earn more days!"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colores.exito
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = loreTexto("¿Te invitó un compañero?", "Were you invited by a classmate?"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colores.textoPrincipal
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = codigoAmigoInput,
                                        onValueChange = { codigoAmigoInput = it.uppercase(Locale.US).take(11) },
                                        placeholder = { Text("LORE-XXXXXX") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Characters,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                focusManager.clearFocus()
                                                if (codigoAmigoInput.isNotBlank()) {
                                                    onCanjearCodigoReferido(codigoAmigoInput)
                                                }
                                            }
                                        ),
                                        shape = RoundedCornerShape(LoreRadios.Campo),
                                        colors = loreTextFieldColors(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            focusManager.clearFocus()
                                            onCanjearCodigoReferido(codigoAmigoInput)
                                        },
                                        enabled = codigoAmigoInput.trim().length >= 6 && !estado.procesandoReferido,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colores.acentoOro,
                                            contentColor = colores.sobreAcentoOro
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        modifier = Modifier.height(52.dp)
                                    ) {
                                        if (estado.procesandoReferido) {
                                            CircularProgressIndicator(
                                                color = colores.sobreAcentoOro,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Text(
                                                text = loreTexto("Canjear", "Redeem"),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }

                                if (misionesCompletadas <= 0) {
                                    Text(
                                        text = loreTexto(
                                            "Requisito: completa tu primera misión académica para habilitar el canje de +7 días.",
                                            "Requirement: complete your first academic quest to unlock the +7 day reward."
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colores.textoSecundario
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. COMPARATIVA GRATIS VS. LORE PRO
                LoreExpressiveCard(
                    modifier = Modifier.fillMaxWidth(),
                    radio = LoreRadios.Tarjeta
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        Text(
                            text = loreTexto("Comparativa Gratis vs. Lore Pro", "Free vs. Lore Pro Comparison"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colores.textoPrincipal
                        )

                        CatalogoBeneficiosLorePro.comparativa.forEachIndexed { idx, item ->
                            if (idx > 0) {
                                HorizontalDivider(thickness = bordeSutil, color = colores.borde.copy(alpha = 0.6f))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(
                                    text = loreTexto(item.tituloEs, item.tituloEn),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colores.textoPrincipal
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(LoreRadios.Campo),
                                        color = colores.superficieSutil
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                            Text(
                                                text = loreTexto("GRATIS", "FREE"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colores.textoSecundario
                                            )
                                            Text(
                                                text = loreTexto(item.detalleFreeEs, item.detalleFreeEn),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colores.textoPrincipal,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(LoreRadios.Campo),
                                        color = colores.acentoOroSuave,
                                        border = BorderStroke(1.dp, colores.acentoOro)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                            Text(
                                                text = "LORE PRO",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = colores.primario
                                            )
                                            Text(
                                                text = loreTexto(item.detalleProEs, item.detalleProEn),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = colores.textoPrincipal,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. SIMULADOR EXCLUSIVO DE COMPILACIONES DEBUG
                if (esDebug) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(LoreRadios.Campo),
                        color = colores.primarioSuave,
                        border = BorderStroke(1.2.dp, colores.primario)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = loreTexto("Simulador Lore Pro (Solo Debug)", "Lore Pro Simulator (Debug Only)"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colores.primario
                                )
                                Text(
                                    text = loreTexto(
                                        "Activa o desactiva beneficios Pro localmente sin pasar por Google Play.",
                                        "Toggle Pro features locally without Google Play billing."
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colores.textoSecundario
                                )
                            }
                            Switch(
                                checked = estado.simulacionDebugActiva,
                                onCheckedChange = onAlternarSimulacionDebug
                            )
                        }
                    }
                }

                Text(
                    text = loreTexto(
                        "La suscripción se renueva automáticamente desde Google Play y puedes cancelarla en cualquier momento en Pagos y suscripciones.",
                        "Subscription auto-renews through Google Play and can be canceled anytime in Payments & subscriptions."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colores.textoSecundario,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                )
            }
        }
    }
}