package com.javierrfg.studyquest.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.javierrfg.studyquest.model.Item

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioScreen(
    onGuardarMision: (Item) -> Unit,
    onVolver: () -> Unit
) {
    var titulo by remember { mutableStateOf("") }
    var asignatura by remember { mutableStateOf("") }
    var dificultad by remember { mutableStateOf("Plata (Media)") }
    var descripcion by remember { mutableStateOf("") }
    var mostrarError by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Registrar Nueva Misión") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Ingresa los datos de tu evaluación o sesión de estudio:",
                style = MaterialTheme.typography.bodyMedium
            )

            OutlinedTextField(
                value = titulo,
                onValueChange = {
                    titulo = it
                    mostrarError = false
                },
                label = { Text("Título de la misión *") },
                isError = mostrarError && titulo.isBlank(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = asignatura,
                onValueChange = {
                    asignatura = it
                    mostrarError = false
                },
                label = { Text("Asignatura *") },
                isError = mostrarError && asignatura.isBlank(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = dificultad,
                onValueChange = { dificultad = it },
                label = { Text("Rango de Dificultad (Bronce, Plata, Oro)") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = descripcion,
                onValueChange = { descripcion = it },
                label = { Text("Descripción de los objetivos") },
                modifier = Modifier.fillMaxWidth()
            )

            if (mostrarError) {
                Text(
                    text = "El título y la asignatura son obligatorios para crear la misión.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onVolver,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar")
                }

                Button(
                    onClick = {
                        if (titulo.isBlank() || asignatura.isBlank()) {
                            mostrarError = true
                        } else {
                            val nuevaMision = Item(
                                id = (100..999).random(),
                                titulo = titulo,
                                asignatura = asignatura,
                                dificultad = dificultad.ifBlank { "Plata (Media)" },
                                recompensaXp = 250,
                                descripcion = descripcion.ifBlank { "Completar los objetivos de estudio propuestos." },
                                fechaEntrega = "Próxima semana"
                            )
                            onGuardarMision(nuevaMision)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Guardar Misión")
                }
            }
        }
    }
}