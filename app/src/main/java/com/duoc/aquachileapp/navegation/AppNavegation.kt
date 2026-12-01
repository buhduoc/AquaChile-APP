package com.duoc.aquachileapp.navegation

import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.foundation.Image
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import com.duoc.aquachileapp.R
import com.duoc.aquachileapp.ui.screens.PerfilScreen
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.duoc.aquachileapp.ui.components.FondoBarra
import com.duoc.aquachileapp.ui.components.colorItemDrawer
import com.duoc.aquachileapp.ui.components.iconoDe
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import com.duoc.aquachileapp.ui.components.recordarSinInternet
import com.duoc.aquachileapp.ui.components.colorItemNav
import com.duoc.aquachileapp.ui.theme.Morado
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.duoc.aquachileapp.model.AppSection
import com.duoc.aquachileapp.ui.screens.*
import com.duoc.aquachileapp.viewmodel.CuentasViewModel
import com.duoc.aquachileapp.viewmodel.HistorialViewModel
import com.duoc.aquachileapp.viewmodel.HomeViewModel
import com.duoc.aquachileapp.viewmodel.BitacoraViewModel
import com.duoc.aquachileapp.viewmodel.NuevoViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(
    vm: HomeViewModel = viewModel(),
    historial: HistorialViewModel = viewModel(),
    cuentas: CuentasViewModel = viewModel(),
    nuevo: NuevoViewModel = viewModel(),
    bitacora: BitacoraViewModel = viewModel()
) {

    val contextoSesion = androidx.compose.ui.platform.LocalContext.current
    val navController = rememberNavController()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val rutaActual = backStackEntry?.destination?.route

    val mostrarMenu = rutaActual != null && rutaActual != "login" && rutaActual != "registro"

    val drawerState = rememberDrawerState(
        initialValue = DrawerValue.Closed
    )

    val scope = rememberCoroutineScope()
    val sinInternet = recordarSinInternet()

    LaunchedEffect(rutaActual) {
        if (rutaActual == "home" || rutaActual == "login") drawerState.close()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = mostrarMenu,

        drawerContent = {

            if (mostrarMenu) {
                ModalDrawerSheet(
                    drawerContainerColor = Color.White,
                    windowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)
                ) {

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (sinInternet) Brush.horizontalGradient(listOf(Color(0xFF475569), Color(0xFF94A3B8))) else FondoBarra)
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 24.dp)
                    ) {
                        Text(
                            text = "AquaCheck Buceo",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = vm.usuario?.nombre ?: "",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 13.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    AppSection.entries.filter { item ->
                        if (item == AppSection.APROBACIONES || item == AppSection.BITACORA) {
                            vm.usuario?.esSupervisor == true
                        } else {
                            true
                        }
                    }.forEach { item ->

                        NavigationDrawerItem(
                            icon = { Icon(iconoDe(item), contentDescription = null) },
                            colors = colorItemDrawer(),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                            label = {
                                Text(item.seccion)
                            },

                            selected = when (item) {
                                AppSection.PRECHEQUEO ->
                                    rutaActual == "prechequeo"

                                AppSection.BITACORA ->
                                    rutaActual == "bitacora"

                                AppSection.HISTORIAL ->
                                    rutaActual == "historial"

                                AppSection.APROBACIONES ->
                                    rutaActual == "aprobaciones"

                                AppSection.RESUMEN ->
                                    rutaActual == "resumen"

                                AppSection.SESION -> false
                            },

                            onClick = {

                                vm.seleccionar(item)

                                scope.launch {

                                    drawerState.close()

                                    when (item) {

                                        AppSection.PRECHEQUEO -> {
                                            navController.navigate("prechequeo")
                                        }

                                        AppSection.BITACORA -> {
                                            if (vm.usuario?.esSupervisor == true) navController.navigate("bitacora")
                                        }

                                        AppSection.HISTORIAL -> {
                                            navController.navigate("historial")
                                        }

                                        AppSection.APROBACIONES -> {
                                            navController.navigate("aprobaciones")
                                        }

                                        AppSection.RESUMEN -> {
                                            navController.navigate("resumen")
                                        }

                                        AppSection.SESION -> {
                                            vm.cerrarSesion()
                                            historial.cambiarUsuario(null)
                                            bitacora.registrosBitacora.clear()
                                            com.duoc.aquachileapp.sync.SyncManager.cancelar(contextoSesion)
                                            nuevo.limpiar()
                                            navController.navigate("login") {
                                                popUpTo("home") {
                                                    inclusive = true
                                                }
                                                launchSingleTop = true
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    ) {

        Scaffold(

            topBar = {

                if (mostrarMenu) {

                    TopAppBar(
                        modifier = Modifier.background(
                            if (sinInternet) Brush.horizontalGradient(listOf(Color(0xFF475569), Color(0xFF94A3B8)))
                            else FondoBarra
                        ),
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = Color.Transparent,
                            titleContentColor = Color.White,
                            navigationIconContentColor = Color.White
                        ),
                        title = {
                            Text(
                                text = if (sinInternet) "Modo Offline" else "Hola, ${vm.usuario?.nombre ?: "Usuario"}",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        actions = {
                            if (rutaActual?.startsWith("prechequeo") == true) {

                                val bloqueado =
                                    sinInternet || nuevo.bloqueadoEft

                                val observado =
                                    nuevo.evaluacionEft.advertencias.isNotEmpty() ||
                                    nuevo.validacion.advertencias.isNotEmpty()

                                val estado = when {
                                    bloqueado -> "BLOQUEADO"
                                    observado -> "OBSERVADO"
                                    else -> "CORRECTO"
                                }

                                val fondo = when {
                                    bloqueado -> Color(0xFFFEE2E2)
                                    observado -> Color(0xFFFEF3C7)
                                    else -> Color(0xFFDCFCE7)
                                }

                                val color = when {
                                    bloqueado -> Color(0xFFB91C1C)
                                    observado -> Color(0xFF92400E)
                                    else -> Color(0xFF166534)
                                }

                                Surface(
                                    modifier = Modifier.padding(end = 12.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = fondo
                                ) {
                                    Text(
                                        text = estado,
                                        modifier = Modifier.padding(
                                            horizontal = 10.dp,
                                            vertical = 7.dp
                                        ),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = color
                                    )
                                }
                            }
                        },
                        navigationIcon = {

                            IconButton(
                                onClick = {
                                    scope.launch {
                                        drawerState.open()
                                    }
                                }
                            ) {

                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = "Abrir menú"
                                )
                            }
                        }
                    )
                }
            },

            bottomBar = {

                if (mostrarMenu) {

                    NavigationBar(
                        containerColor = Color.White,
                        tonalElevation = 0.dp,
                        modifier = Modifier.shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                        )
                    ) {

                        NavigationBarItem(
                            colors = colorItemNav(),

                            icon = {
                                Icon(
                                    Icons.Default.Home,
                                    contentDescription = "Inicio",
                                    modifier = Modifier.size(20.dp)
                                )
                            },

                            label = {
                                Text("Inicio")
                            },

                            selected = rutaActual == "home",

                            onClick = {
                                navController.navigate("home") {
                                    popUpTo("home"){
                                        inclusive = false
                                    }
                                    launchSingleTop = true
                                }
                            }
                        )

                        NavigationBarItem(
                            colors = colorItemNav(),

                            icon = {
                                Icon(
                                    Icons.Default.List,
                                    contentDescription = "Pre-chequeo",
                                    modifier = Modifier.size(20.dp)
                                )
                            },

                            label = {
                                Text("Pre-chequeo")
                            },

                            selected = rutaActual == "historial" || rutaActual?.startsWith("detalle") == true,

                            onClick = {
                                navController.navigate("historial") {
                                    launchSingleTop = true
                                    popUpTo("home") {
                                        saveState = true
                                    }
                                    restoreState = true
                                }
                            }
                        )

                        NavigationBarItem(
                            colors = colorItemNav(),

                            icon = {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = "Perfil",
                                    modifier = Modifier.size(20.dp)
                                )
                            },

                            label = {
                                Text("Perfil")
                            },

                            selected = rutaActual == "perfil",

                            onClick = {
                                navController.navigate("perfil") {
                                    launchSingleTop = true
                                    popUpTo("home") {
                                        saveState = true
                                    }
                                    restoreState = true
                                }
                            }
                        )

                    }
                }
            }

        ) { padding ->

            NavHost(
                navController = navController,
                startDestination = if (vm.usuario != null) "home" else "login",
                modifier = if (mostrarMenu) Modifier.padding(padding) else Modifier
            ) {

                composable("home") {
                    HomeScreen(
                        navController = navController,
                        nombreUsuario = vm.usuario?.nombre ?: "usuario",
                        esSupervisor = vm.usuario?.esSupervisor == true,
                        historial = historial,
                        cuentas = cuentas
                    )
                }

                composable("prechequeo") {
                    PreChequeoScreen(
                        vm = nuevo,
                        usuario = vm.usuario,
                        onGuardar = { preChequeo ->
                            historial.agregar(preChequeo)
                            nuevo.limpiar()
                            navController.navigate("historial") {
                                popUpTo("home")
                            }
                        }
                    )
                }

                composable("bitacora") {

                    if (vm.usuario?.esSupervisor != true) {
                        LaunchedEffect(Unit) {
                            navController.navigate("home") {
                                popUpTo("bitacora") {
                                    inclusive = true
                                }
                            }
                        }
                        return@composable
                    }


                    LaunchedEffect(Unit) {
                        bitacora.cargarDesdeServidor()
                    }
                    BitacoraScreen(
                        vm = bitacora,

                        nombreBuzo =
                            if (vm.usuario?.esSupervisor == false) {
                                vm.usuario?.nombre
                            } else {
                                null
                            },
                        nombreSupervisor =
                            if (vm.usuario?.esSupervisor == true) {
                                vm.usuario?.nombre
                            } else {
                                null
                            }
                    )
                }

                composable("checklist") {
                    ChecklistScreen(
                        onGuardar = { items, observaciones, fotos ->
                            historial.guardar(
                                items = items,
                                supervisor = vm.usuario?.nombre ?: "Sin supervisor",
                                observaciones = observaciones,
                                fotos = fotos
                            )
                            navController.navigate("historial") {
                                popUpTo("home")
                            }
                        }
                    )
                }

                composable("historial") {
                    HistorialScreen(
                        vm = historial,
                        onDetalle = { id ->
                            navController.navigate("detalle/$id")
                        }
                    )
                }

                composable(
                    route = "detalle/{id}",
                    arguments = listOf(
                        navArgument("id") {
                            type = NavType.IntType
                        }
                    )
                ) { entrada ->

                    DetalleScreen(
                        vm = historial,
                        id = entrada.arguments
                                ?.getInt("id")
                                ?: 0,

                        esSupervisor = vm.usuario?.esSupervisor == true,

                        // NUEVO
                        onEditar = { id ->

                            // Limpiamos posibles datos
                            // de un formulario anterior
                            nuevo.limpiar()

                            navController.navigate(
                                "editar_prechequeo/$id"
                            )
                        },


                        onVolver = {
                            navController.popBackStack()
                        }
                    )
                }

                composable(
                    route = "editar_prechequeo/{id}",

                    arguments = listOf(
                        navArgument("id") {
                            type = NavType.IntType
                        }
                    )
                ) { entrada ->


                    val id =
                        entrada.arguments
                            ?.getInt("id")
                            ?: 0


                    val preChequeo =
                        historial.buscar(id)


                    if (preChequeo != null) {

                        /*
                         * Cargamos una sola vez los datos
                         * existentes en NuevoViewModel.
                         */
                        LaunchedEffect(id) {

                            nuevo.cargarParaEditar(
                                preChequeo
                            )
                        }


                        /*
                         * Esperamos hasta que el ViewModel
                         * realmente haya cargado ese registro.
                         */
                        if (nuevo.idEnEdicion == id) {

                            PreChequeoScreen(
                                vm = nuevo,

                                usuario = vm.usuario,

                                onGuardar = { actualizado ->

                                    // Aquí NO usamos agregar()
                                    // porque ya existe.
                                    historial.actualizar(
                                        actualizado
                                    )


                                    // Limpiar modo edición
                                    nuevo.limpiar()


                                    // Volver al detalle
                                    navController.popBackStack()
                                }
                            )
                        }

                    } else {

                        Text(
                            text = "No se encontró el pre-chequeo"
                        )
                    }
                }


                composable("aprobaciones") {
                    if (vm.usuario?.esSupervisor == true) {
                        AprobacionesScreen(
                            cuentas = cuentas,
                            historial = historial
                        )
                    } else {
                        Text("Solo el supervisor tiene permisos para acceder a esta sección de gestión.")
                    }
                }

                composable("resumen") {
                    ResumenScreen(
                        historial = historial,
                        onDetalle = { id ->
                            navController.navigate("detalle/$id")
                        }
                    )
                }

                composable("perfil"){
                    PerfilScreen(
                        usuario = vm.usuario,
                        cuentas = cuentas,
                        onActualizarPerfil = { usuarioActualizado ->
                            vm.iniciarSesion(usuarioActualizado)
                        }
                    )
                }

                composable("registro") {
                    RegistroScreen(
                        cuentas = cuentas,
                        onVolver = {
                            navController.popBackStack()
                        }
                    )
                }

                composable("login") {
                    LoginScreen(
                        cuentas = cuentas,
                        onCrearCuenta = {
                            navController.navigate("registro")
                        },
                        onLoginExitoso = { usuario ->
                            vm.iniciarSesion(usuario)
                            historial.cambiarUsuario(usuario)
                            com.duoc.aquachileapp.sync.SyncManager.programar(contextoSesion)
                            navController.navigate("home") {
                                popUpTo("login") {
                                    inclusive = true
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}
