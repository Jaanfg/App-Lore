package com.javierrfg.studyquest.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioScreen(
    onIrAListado: () -> Unit,
    onIrAFormulario: () -> Unit,
    onIrAPerfil: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("StudyQuest") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Bienvenido Aventurero!",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Transforma tus entregas académicas en misiones de rol, derrota la procrastinación y sube de nivel tu semestre.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(text = "Nivel Actual", style = MaterialTheme.typography.labelMedium)
                        Text(text = "Nivel 5 - Tecnólogo", fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = "Experiencia Total", style = MaterialTheme.typography.labelMedium)
                        Text(text = "1,450 / 2,000 XP", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onIrAListado,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Tablero de Misiones Activas")
            }

            Button(
                onClick = onIrAFormulario,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Crear Nueva Misión")
            }

            OutlinedButton(
                onClick = onIrAPerfil,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Santuario del Héroe")
            }
        }
    }
}