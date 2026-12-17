package cl.duoc.syncpass.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.duoc.syncpass.data.Sesion
import cl.duoc.syncpass.data.model.Rol
import cl.duoc.syncpass.ui.components.AccesoDenegado
import cl.duoc.syncpass.ui.components.BannerConexion
import cl.duoc.syncpass.ui.screens.*
import cl.duoc.syncpass.ui.viewmodels.AuthViewModel
import cl.duoc.syncpass.ui.viewmodels.SyncPassViewModel

object Rutas {
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val INICIO = "inicio"
    const val SYNC = "sync"
    const val PERFIL = "perfil"
    const val ACTIVIDAD = "actividad/{id}"
    const val ASISTENCIA = "asistencia/{id}"
    const val QR_ACTIVIDAD = "qr-actividad/{id}"
    const val PASE = "pase/{id}"
    const val ENCUESTA = "encuesta/{id}"
    const val VOLUNTARIOS = "voluntarios/{id}"
    const val INDICADORES = "indicadores/{id}"
    const val PROYECTOS = "proyectos"
    const val PROYECTO_FORM = "proyecto-form?id={id}"
    const val ACTIVIDAD_FORM = "actividad-form?id={id}"

    fun con(ruta: String, id: Long) = ruta.replace("{id}", id.toString())

    val publicas = setOf(LOGIN, REGISTRO)
    val principales = setOf(INICIO, SYNC, PERFIL)

    val permisos: Map<String, Set<Rol>> = mapOf(
        INICIO to Rol.entries.toSet(),
        SYNC to Rol.entries.toSet(),
        PERFIL to Rol.entries.toSet(),
        ACTIVIDAD to Rol.entries.toSet(),
        ASISTENCIA to setOf(Rol.DOCENTE, Rol.ALUMNO),
        QR_ACTIVIDAD to setOf(Rol.DOCENTE, Rol.ALUMNO),
        PASE to setOf(Rol.ASISTENTE),
        ENCUESTA to setOf(Rol.ASISTENTE),
        VOLUNTARIOS to setOf(Rol.DOCENTE),
        INDICADORES to setOf(Rol.DOCENTE),
        PROYECTOS to setOf(Rol.DOCENTE),
        PROYECTO_FORM to setOf(Rol.DOCENTE),
        ACTIVIDAD_FORM to setOf(Rol.DOCENTE)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncPassApp(
    authViewModel: AuthViewModel = viewModel(),
    vm: SyncPassViewModel = viewModel()
) {
    val sesion by authViewModel.sesion.collectAsStateWithLifecycle()
    val enLinea by vm.enLinea.collectAsStateWithLifecycle()
    val cola by vm.cola.collectAsStateWithLifecycle()
    val sincronizando by vm.sincronizando.collectAsStateWithLifecycle()
    val ocupado = vm.isLoading
    val nav = rememberNavController()
    val entrada by nav.currentBackStackEntryAsState()
    val ruta = entrada?.destination?.route
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(vm.mensaje) {
        val texto = vm.mensaje
        if (texto != null) {
            snackbar.showSnackbar(texto)
            vm.limpiarMensaje()
        }
    }

    LaunchedEffect(sesion?.usuarioId, ruta) {
        val actual = nav.currentDestination?.route ?: return@LaunchedEffect
        if (sesion == null && actual !in Rutas.publicas) {
            nav.navigate(Rutas.LOGIN) { popUpTo(nav.graph.id) { inclusive = true }; launchSingleTop = true }
        } else if (sesion != null && actual in Rutas.publicas) {
            nav.navigate(Rutas.INICIO) { popUpTo(nav.graph.id) { inclusive = true }; launchSingleTop = true }
        }
    }

    val enAcceso = ruta == null || ruta in Rutas.publicas
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            if (!enAcceso) Column {
                TopAppBar(
                    title = { Text(tituloDe(ruta)) },
                    navigationIcon = {
                        if (ruta !in Rutas.principales) IconButton(onClick = { nav.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                        }
                    }
                )
                BannerConexion(enLinea, cola.total, sincronizando)
                if (ocupado) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
        bottomBar = {
            if (!enAcceso && ruta in Rutas.principales) NavigationBar {
                ItemMenu(nav, ruta, Rutas.INICIO, "Inicio", Icons.Default.Home)
                NavigationBarItem(
                    selected = ruta == Rutas.SYNC,
                    onClick = { irA(nav, Rutas.SYNC) },
                    icon = {
                        BadgedBox(badge = { if (cola.total > 0) Badge { Text(cola.total.toString()) } }) {
                            Icon(Icons.Default.Sync, null)
                        }
                    },
                    label = { Text("Sincronizar") }
                )
                ItemMenu(nav, ruta, Rutas.PERFIL, "Mi sesión", Icons.Default.Person)
            }
        }
    ) { espacio ->
        val inicio = remember { if (vm.sesion.value == null) Rutas.LOGIN else Rutas.INICIO }
        NavHost(
            navController = nav,
            startDestination = inicio,
            modifier = Modifier.padding(espacio)
        ) {
            composable(Rutas.LOGIN) {
                LoginScreen(authViewModel) { nav.navigate(Rutas.REGISTRO) { launchSingleTop = true } }
            }
            composable(Rutas.REGISTRO) {
                RegisterScreen(authViewModel) { nav.popBackStack() }
            }

            protegida(Rutas.INICIO, nav, vm) { s, _ ->
                HomeScreen(
                    vm, s,
                    onActividad = { nav.navigate(Rutas.con(Rutas.ACTIVIDAD, it)) },
                    onProyectos = { nav.navigate(Rutas.PROYECTOS) },
                    onNuevaActividad = { nav.navigate("actividad-form") },
                    onEncuesta = { nav.navigate(Rutas.con(Rutas.ENCUESTA, it)) }
                )
            }
            protegida(Rutas.SYNC, nav, vm) { _, _ -> SyncScreen(vm) }
            protegida(Rutas.PERFIL, nav, vm) { s, _ -> PerfilScreen(vm, authViewModel, s) }

            protegida(Rutas.ACTIVIDAD, nav, vm, conId = true) { s, e ->
                val id = e.idLargo()
                DetalleActividadScreen(
                    vm, s, id,
                    onAsistencia = { nav.navigate(Rutas.con(Rutas.ASISTENCIA, id)) },
                    onQrActividad = { nav.navigate(Rutas.con(Rutas.QR_ACTIVIDAD, id)) },
                    onVoluntarios = { nav.navigate(Rutas.con(Rutas.VOLUNTARIOS, id)) },
                    onIndicadores = { nav.navigate(Rutas.con(Rutas.INDICADORES, id)) },
                    onEditar = { nav.navigate("actividad-form?id=$id") },
                    onPase = { nav.navigate(Rutas.con(Rutas.PASE, id)) },
                    onEncuesta = { nav.navigate(Rutas.con(Rutas.ENCUESTA, id)) },
                    onEliminada = { nav.popBackStack() }
                )
            }
            protegida(Rutas.ASISTENCIA, nav, vm, conId = true) { _, e -> AsistenciaScreen(vm, e.idLargo()) }
            protegida(Rutas.QR_ACTIVIDAD, nav, vm, conId = true) { _, e -> QrActividadScreen(vm, e.idLargo()) }
            protegida(Rutas.PASE, nav, vm, conId = true) { s, e -> PaseScreen(vm, s, e.idLargo()) }
            protegida(Rutas.ENCUESTA, nav, vm, conId = true) { s, e ->
                EncuestaScreen(vm, s, e.idLargo()) { nav.popBackStack() }
            }
            protegida(Rutas.VOLUNTARIOS, nav, vm, conId = true) { _, e -> VoluntariosScreen(vm, e.idLargo()) }
            protegida(Rutas.INDICADORES, nav, vm, conId = true) { _, e -> IndicadoresScreen(vm, e.idLargo()) }

            protegida(Rutas.PROYECTOS, nav, vm) { _, _ ->
                ProyectosScreen(
                    vm,
                    onProyecto = { nav.navigate("proyecto-form?id=$it") },
                    onNuevo = { nav.navigate("proyecto-form") }
                )
            }
            protegida(Rutas.PROYECTO_FORM, nav, vm, idOpcional = true) { _, e ->
                ProyectoFormScreen(vm, e.idOpcional()) { nav.popBackStack() }
            }
            protegida(Rutas.ACTIVIDAD_FORM, nav, vm, idOpcional = true) { _, e ->
                ActividadFormScreen(vm, e.idOpcional()) { nav.popBackStack() }
            }
        }
    }
}

private fun androidx.navigation.NavGraphBuilder.protegida(
    ruta: String,
    nav: NavHostController,
    vm: SyncPassViewModel,
    conId: Boolean = false,
    idOpcional: Boolean = false,
    contenido: @Composable (Sesion, NavBackStackEntry) -> Unit
) {
    val argumentos = when {
        conId -> listOf(navArgument("id") { type = NavType.LongType })
        idOpcional -> listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null })
        else -> emptyList()
    }
    composable(ruta, argumentos) { entrada ->
        val sesion by vm.sesion.collectAsStateWithLifecycle()
        val s = sesion ?: return@composable
        if (s.rol in Rutas.permisos[ruta].orEmpty()) contenido(s, entrada)
        else AccesoDenegado { irA(nav, Rutas.INICIO) }
    }
}

private fun NavBackStackEntry.idLargo(): Long = arguments?.getLong("id") ?: 0L
private fun NavBackStackEntry.idOpcional(): Long? = arguments?.getString("id")?.toLongOrNull()

private fun irA(nav: NavHostController, ruta: String) {
    nav.navigate(ruta) {
        popUpTo(Rutas.INICIO) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun RowScope.ItemMenu(nav: NavHostController, actual: String?, ruta: String, texto: String, icono: ImageVector) {
    NavigationBarItem(
        selected = actual == ruta,
        onClick = { irA(nav, ruta) },
        icon = { Icon(icono, null) },
        label = { Text(texto) }
    )
}

private fun tituloDe(ruta: String?): String = when (ruta) {
    Rutas.INICIO -> "SyncPass"
    Rutas.SYNC -> "Sincronización"
    Rutas.PERFIL -> "Mi sesión"
    Rutas.ACTIVIDAD -> "Actividad"
    Rutas.ASISTENCIA -> "Registro de asistencia"
    Rutas.QR_ACTIVIDAD -> "QR de la actividad"
    Rutas.PASE -> "Mi pase"
    Rutas.ENCUESTA -> "Encuesta"
    Rutas.VOLUNTARIOS -> "Voluntarios"
    Rutas.INDICADORES -> "Indicadores"
    Rutas.PROYECTOS -> "Proyectos"
    Rutas.PROYECTO_FORM -> "Proyecto"
    Rutas.ACTIVIDAD_FORM -> "Actividad"
    else -> "SyncPass"
}
