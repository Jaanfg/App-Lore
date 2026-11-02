package com.javierrfg.studyquest.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.javierrfg.studyquest.components.ItemCard
import com.javierrfg.studyquest.model.Item

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListadoScreen(
    misiones: List<Item>,
    onSeleccionarMision: (Int) -> Unit,
    onIrAFormulario: () -> Unit,
    onVolver: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tablero de Misiones") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onVolver,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Volver al Inicio")
                }
                Button(
                    onClick = onIrAFormulario,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+ Nueva Misión")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                items(misiones) { mision ->
                    ItemCard(
                        mision = mision,
                        onVerDetalleClick = { idSeleccionado ->
                            onSeleccionarMision(idSeleccionado)
                        }
                    )
                }
            }
        }
    }
}