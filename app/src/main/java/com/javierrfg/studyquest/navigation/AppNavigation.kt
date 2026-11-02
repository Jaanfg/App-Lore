package com.javierrfg.studyquest.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.javierrfg.studyquest.model.listaMisionesIniciales
import com.javierrfg.studyquest.screens.*

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val misiones = remember {
        mutableStateListOf(*listaMisionesIniciales.toTypedArray())
    }

    NavHost(
        navController = navController,
        startDestination = Rutas.INICIO
    ) {
        // Pantalla Inicio
        composable(Rutas.INICIO) {
            InicioScreen(
                onIrAListado = { navController.navigate(Rutas.LISTADO) },
                onIrAFormulario = { navController.navigate(Rutas.FORMULARIO) },
                onIrAPerfil = { navController.navigate(Rutas.PERFIL) }
            )
        }

        // Pantalla Listado
        composable(Rutas.LISTADO) {
            ListadoScreen(
                misiones = misiones,
                onSeleccionarMision = { idMision ->
                    navController.navigate(Rutas.crearRutaDetalle(idMision))
                },
                onIrAFormulario = { navController.navigate(Rutas.FORMULARIO) },
                onVolver = { navController.popBackStack() }
            )
        }

        // Pantalla Formulario
        composable(Rutas.FORMULARIO) {
            FormularioScreen(
                onGuardarMision = { nuevaMision ->
                    misiones.add(0, nuevaMision)
                    navController.popBackStack()
                },
                onVolver = { navController.popBackStack() }
            )
        }

        // Pantalla Detalle
        composable(
            route = Rutas.DETALLE,
            arguments = listOf(navArgument("itemId") { type = NavType.IntType })
        ) { backStackEntry ->
            val itemId = backStackEntry.arguments?.getInt("itemId") ?: 1
            DetalleScreen(
                itemId = itemId,
                misiones = misiones,
                onVolver = { navController.popBackStack() }
            )
        }

        // Pantalla Funcionalidades del Perfil
        composable(Rutas.PERFIL) {
            PerfilScreen(
                totalMisiones = misiones.size,
                onVolver = { navController.popBackStack() }
            )
        }
    }
}