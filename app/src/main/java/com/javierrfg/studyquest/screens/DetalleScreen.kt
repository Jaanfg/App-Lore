package com.javierrfg.studyquest.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.javierrfg.studyquest.model.Item

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleScreen(
    itemId: Int,
    misiones: List<Item>,
    onVolver: () -> Unit
) {
    val mision = misiones.find { it.id == itemId }
    var misionCompletada by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle de Misión #$itemId") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (mision != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "ID = ${mision.id}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = mision.titulo,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Asignatura: ${mision.asignatura}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "Dificultad: ${mision.dificultad}")
                        Text(text = "Fecha límite: ${mision.fechaEntrega}")
                        Text(
                            text = "Recompensa: +${mision.recompensaXp} XP",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Descripción del encargo:",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(text = mision.descripcion)
                    }
                }

                if (misionCompletada) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Misión Completada! Has reclamado +${mision.recompensaXp} XP para tu perfil.",
                            modifier = Modifier.padding(16.dp),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Button(
                    onClick = { misionCompletada = true },
                    enabled = !misionCompletada,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (misionCompletada) "Recompensa Reclamada" else "Marcar Misión como Completada")
                }
            } else {
                Text("No se encontró la misión con ID $itemId")
            }

            OutlinedButton(
                onClick = onVolver,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Regresar al Listado")
            }
        }
    }
}