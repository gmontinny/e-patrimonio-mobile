package br.gov.mt.saude.cuiaba.e_patrimonio.ui.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Usuario
import br.gov.mt.saude.cuiaba.e_patrimonio.di.AppContainer
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.DashboardStats
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.RbacPermissions
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.SyncState
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformBarcodeScannerScreen
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.decodeBase64ImageBitmap
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.decodeLocalImageBitmap
import br.gov.mt.saude.cuiaba.e_patrimonio.resources.Res
import br.gov.mt.saude.cuiaba.e_patrimonio.resources.baixa
import br.gov.mt.saude.cuiaba.e_patrimonio.resources.brasao_mt
import br.gov.mt.saude.cuiaba.e_patrimonio.resources.grupo
import br.gov.mt.saude.cuiaba.e_patrimonio.resources.home
import br.gov.mt.saude.cuiaba.e_patrimonio.resources.marca
import br.gov.mt.saude.cuiaba.e_patrimonio.resources.material
import br.gov.mt.saude.cuiaba.e_patrimonio.resources.modelo
import br.gov.mt.saude.cuiaba.e_patrimonio.resources.patrimonio
import br.gov.mt.saude.cuiaba.e_patrimonio.resources.sair
import br.gov.mt.saude.cuiaba.e_patrimonio.resources.subgrupo
import br.gov.mt.saude.cuiaba.e_patrimonio.resources.transferencia
import br.gov.mt.saude.cuiaba.e_patrimonio.resources.user_image
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.baixa.BaixaScreen
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.baixa.BaixaViewModel
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.cadastro.CadastroViewModel
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.cadastro.GrupoScreen
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.cadastro.MarcaScreen
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.cadastro.MaterialScreen
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.cadastro.ModeloScreen
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.cadastro.SubGrupoScreen
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.AdaptiveWindowSizeClass
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.ConfirmActionDialog
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.ConnectivitySyncBanner
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.EmptyListState
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.MtFlagAccentBar
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.ServerConfigDialog
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.calculateWindowSizeClass
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.home.HomeScreen
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.imoveis.ImoveisScreen
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.imoveis.ImoveisViewModel
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.inventario.InventarioScreen
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.inventario.InventarioViewModel
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.navigation.AppSection
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.navigation.ScannerRoute
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.patrimonio.PatrimonioScreen
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.patrimonio.PatrimonioViewModel
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.sync.SyncCenterScreen
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.sync.SyncCenterViewModel
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.theme.LocalInstitutionalPalette
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.transferencia.TransferenciaScreen
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.transferencia.TransferenciaViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShell(
    container: AppContainer,
    usuario: Usuario
) {
    val mainViewModel: MainViewModel = viewModel {
        MainViewModel(
            authRepository = container.authRepository,
            syncRepository = container.syncRepository,
            patrimonioRepository = container.patrimonioRepository,
            serverConfigRepository = container.serverConfigRepository
        )
    }
    val cadastroViewModel: CadastroViewModel = viewModel {
        CadastroViewModel(container.patrimonioRepository)
    }
    val patrimonioViewModel: PatrimonioViewModel = viewModel {
        PatrimonioViewModel(container.patrimonioRepository, container.apiClient, container.fileStorage)
    }
    val imoveisViewModel: ImoveisViewModel = viewModel {
        ImoveisViewModel(container.patrimonioRepository, container.apiClient, container.fileStorage)
    }
    val baixaViewModel: BaixaViewModel = viewModel {
        BaixaViewModel(container.patrimonioRepository)
    }
    val transferenciaViewModel: TransferenciaViewModel = viewModel {
        TransferenciaViewModel(container.patrimonioRepository, container.apiClient)
    }
    val inventarioViewModel: InventarioViewModel = viewModel {
        InventarioViewModel(container.patrimonioRepository, container.apiClient)
    }
    val syncCenterViewModel: SyncCenterViewModel = viewModel {
        SyncCenterViewModel(container.syncRepository)
    }

    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val stats by mainViewModel.dashboardStats.collectAsState()
    val rbacPermissions by mainViewModel.rbacPermissions.collectAsState()
    val serverUrl by mainViewModel.serverUrl.collectAsState()
    val tilesUrl by mainViewModel.tilesUrl.collectAsState()
    val syncState by mainViewModel.syncState.collectAsState()
    val isOnline = container.isOnline()

    var showServerDialog by remember { mutableStateOf(false) }
    var showSyncConfirmDialog by remember { mutableStateOf(false) }
    var showTransmitConfirmDialog by remember { mutableStateOf(false) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }

    val currentBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStack?.destination?.route ?: AppSection.HOME.route
    val isScannerScreen = currentRoute.startsWith(ScannerRoute.BASE)
    val currentSection = AppSection.entries.firstOrNull { it.route == currentRoute } ?: AppSection.HOME

    val showMessage: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    fun navigateToSection(section: AppSection) {
        scope.launch { drawerState.close() }
        navController.navigate(section.route) {
            popUpTo(AppSection.HOME.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Diálogos globais
    if (showServerDialog) {
        ServerConfigDialog(
            currentUrl = serverUrl,
            currentTilesUrl = tilesUrl,
            onSave = {
                mainViewModel.updateServerUrl(it)
                showServerDialog = false
                showMessage("URL da API atualizada.")
            },
            onSaveWithTiles = { api, tiles ->
                mainViewModel.updateServerAndTilesUrl(api, tiles)
                showServerDialog = false
                showMessage("URLs da API v1 e do servidor de tiles atualizadas.")
            },
            onResetDefault = {
                mainViewModel.resetServerUrl()
                showServerDialog = false
                showMessage("URLs restauradas para o padrão.")
            },
            onDismiss = { showServerDialog = false }
        )
    }

    if (showSyncConfirmDialog) {
        ConfirmActionDialog(
            title = "Sincronizar Dados",
            message = "Deseja baixar os dados atualizados do servidor ($serverUrl)? As pendências locais não enviadas serão preservadas.",
            confirmText = "Sincronizar",
            onConfirm = {
                showSyncConfirmDialog = false
                mainViewModel.sincronizarAgora()
            },
            onDismiss = { showSyncConfirmDialog = false }
        )
    }

    if (showTransmitConfirmDialog) {
        ConfirmActionDialog(
            title = "Transmitir Pendências",
            message = "Deseja enviar ${stats.pendingSummary.total} registro(s) pendente(s) para o servidor?",
            confirmText = "Transmitir",
            onConfirm = {
                showTransmitConfirmDialog = false
                mainViewModel.transmitirAgora()
            },
            onDismiss = { showTransmitConfirmDialog = false }
        )
    }

    if (showLogoutConfirmDialog) {
        ConfirmActionDialog(
            title = "Sair do Aplicativo",
            message = "Deseja encerrar a sessão atual?",
            confirmText = "Sair",
            isDestructive = true,
            onConfirm = {
                showLogoutConfirmDialog = false
                mainViewModel.logout()
            },
            onDismiss = { showLogoutConfirmDialog = false }
        )
    }

    SyncStateModal(
        syncState = syncState,
        onClear = mainViewModel::clearSyncState,
        onSyncNow = {
            mainViewModel.clearSyncState()
            mainViewModel.sincronizarAgora()
        }
    )

    val drawerMenuContent: @Composable () -> Unit = {
        DrawerHeader(usuario = usuario)
        DrawerNavigationList(
            currentSection = currentSection,
            isScannerScreen = isScannerScreen,
            pendingTotal = stats.pendingSummary.total,
            onSelectSection = { navigateToSection(it) },
            onSyncClick = {
                scope.launch { drawerState.close() }
                showSyncConfirmDialog = true
            },
            onTransmitClick = {
                scope.launch { drawerState.close() }
                showTransmitConfirmDialog = true
            },
            onServerConfigClick = {
                scope.launch { drawerState.close() }
                showServerDialog = true
            },
            onLogoutClick = {
                scope.launch { drawerState.close() }
                showLogoutConfirmDialog = true
            }
        )
    }

    val mainContent: @Composable (Boolean) -> Unit = { showHamburger ->
        MainScaffoldContent(
            currentSection = currentSection,
            isScannerScreen = isScannerScreen,
            showHamburger = showHamburger,
            isOnline = isOnline,
            stats = stats,
            snackbarHostState = snackbarHostState,
            onOpenDrawer = { scope.launch { drawerState.open() } },
            onOpenQuickScanner = { navController.navigate(ScannerRoute.create("patrimonio_form")) },
            onSyncClick = { showSyncConfirmDialog = true },
            onTransmitClick = { showTransmitConfirmDialog = true },
            onOpenSyncCenter = { navigateToSection(AppSection.SYNC_CENTER) },
            content = {
                MainNavHost(
                    navController = navController,
                    usuario = usuario,
                    stats = stats,
                    rbacPermissions = rbacPermissions,
                    serverUrl = serverUrl,
                    tilesUrl = tilesUrl,
                    isOnline = isOnline,
                    cadastroViewModel = cadastroViewModel,
                    patrimonioViewModel = patrimonioViewModel,
                    imoveisViewModel = imoveisViewModel,
                    baixaViewModel = baixaViewModel,
                    transferenciaViewModel = transferenciaViewModel,
                    inventarioViewModel = inventarioViewModel,
                    syncCenterViewModel = syncCenterViewModel,
                    onNavigateSection = ::navigateToSection,
                    onSincronizarClick = { showSyncConfirmDialog = true },
                    onTransmitirClick = { showTransmitConfirmDialog = true },
                    onOpenServerDialog = { showServerDialog = true },
                    onShowMessage = showMessage
                )
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        when (calculateWindowSizeClass(maxWidth)) {
            AdaptiveWindowSizeClass.EXPANDED -> {
                if (isScannerScreen) {
                    mainContent(false)
                } else {
                    PermanentNavigationDrawer(
                        drawerContent = {
                            PermanentDrawerSheet(modifier = Modifier.width(280.dp)) {
                                drawerMenuContent()
                            }
                        }
                    ) {
                        mainContent(false)
                    }
                }
            }

            AdaptiveWindowSizeClass.MEDIUM -> {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    gesturesEnabled = !isScannerScreen,
                    drawerContent = {
                        ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
                            drawerMenuContent()
                        }
                    }
                ) {
                    if (isScannerScreen) {
                        mainContent(false)
                    } else {
                        Row(modifier = Modifier.fillMaxSize()) {
                            TabletNavigationRail(
                                currentSection = currentSection,
                                pendingTotal = stats.pendingSummary.total,
                                onOpenFullMenu = { scope.launch { drawerState.open() } },
                                onOpenScanner = { navController.navigate(ScannerRoute.create("patrimonio_form")) },
                                onSelectSection = ::navigateToSection
                            )
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                mainContent(false)
                            }
                        }
                    }
                }
            }

            AdaptiveWindowSizeClass.COMPACT -> {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    gesturesEnabled = !isScannerScreen,
                    drawerContent = {
                        ModalDrawerSheet {
                            drawerMenuContent()
                        }
                    }
                ) {
                    mainContent(true)
                }
            }
        }
    }
}

@Composable
private fun TabletNavigationRail(
    currentSection: AppSection,
    pendingTotal: Int,
    onOpenFullMenu: () -> Unit,
    onOpenScanner: () -> Unit,
    onSelectSection: (AppSection) -> Unit
) {
    val primarySections = listOf(
        AppSection.HOME,
        AppSection.PATRIMONIO,
        AppSection.IMOVEIS,
        AppSection.INVENTARIO,
        AppSection.TRANSFERENCIA,
        AppSection.BAIXA,
        AppSection.SYNC_CENTER
    )

    NavigationRail(
        header = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
            ) {
                IconButton(onClick = onOpenFullMenu) {
                    Icon(Icons.Default.Menu, contentDescription = "Menu completo")
                }
                FloatingActionButton(
                    onClick = onOpenScanner,
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = "Ler código de barras/QR")
                }
            }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            primarySections.forEach { section ->
                NavigationRailItem(
                    selected = currentSection == section,
                    onClick = { onSelectSection(section) },
                    icon = {
                        if (section == AppSection.SYNC_CENTER && pendingTotal > 0) {
                            BadgedBox(badge = { Badge { Text(pendingTotal.toString()) } }) {
                                SectionIconView(section)
                            }
                        } else {
                            SectionIconView(section)
                        }
                    },
                    label = {
                        Text(
                            text = section.shortLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScaffoldContent(
    currentSection: AppSection,
    isScannerScreen: Boolean,
    showHamburger: Boolean,
    isOnline: Boolean,
    stats: DashboardStats,
    snackbarHostState: SnackbarHostState,
    onOpenDrawer: () -> Unit,
    onOpenQuickScanner: () -> Unit,
    onSyncClick: () -> Unit,
    onTransmitClick: () -> Unit,
    onOpenSyncCenter: () -> Unit,
    content: @Composable () -> Unit
) {
    val palette = LocalInstitutionalPalette.current

    Scaffold(
        topBar = {
            if (!isScannerScreen) {
                Column {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = currentSection.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = palette.institutionalName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        navigationIcon = {
                            if (showHamburger) {
                                IconButton(onClick = onOpenDrawer) {
                                    Icon(Icons.Default.Menu, contentDescription = "Abrir menu")
                                }
                            }
                        },
                        actions = {
                            IconButton(onClick = onOpenQuickScanner) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = "Leitor rápido")
                            }
                            IconButton(onClick = onSyncClick) {
                                Icon(Icons.Default.CloudDownload, contentDescription = "Sincronizar")
                            }
                            IconButton(onClick = onTransmitClick) {
                                if (stats.pendingSummary.total > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = MaterialTheme.colorScheme.tertiary,
                                                contentColor = MaterialTheme.colorScheme.onTertiary
                                            ) {
                                                Text(stats.pendingSummary.total.toString())
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.CloudUpload, contentDescription = "Transmitir")
                                    }
                                } else {
                                    Icon(Icons.Default.CloudUpload, contentDescription = "Transmitir")
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = palette.brandGradientStart,
                            titleContentColor = Color.White,
                            navigationIconContentColor = Color.White,
                            actionIconContentColor = Color.White
                        )
                    )
                    MtFlagAccentBar(height = 3.dp)
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!isScannerScreen) {
                ConnectivitySyncBanner(
                    isOnline = isOnline,
                    pendingCount = stats.pendingSummary.total,
                    conflictCount = stats.pendingSummary.conflitos,
                    onOpenSyncCenter = onOpenSyncCenter
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun MainNavHost(
    navController: NavHostController,
    usuario: Usuario,
    stats: DashboardStats,
    rbacPermissions: RbacPermissions,
    serverUrl: String,
    tilesUrl: String,
    isOnline: Boolean,
    cadastroViewModel: CadastroViewModel,
    patrimonioViewModel: PatrimonioViewModel,
    imoveisViewModel: ImoveisViewModel,
    baixaViewModel: BaixaViewModel,
    transferenciaViewModel: TransferenciaViewModel,
    inventarioViewModel: InventarioViewModel,
    syncCenterViewModel: SyncCenterViewModel,
    onNavigateSection: (AppSection) -> Unit,
    onSincronizarClick: () -> Unit,
    onTransmitirClick: () -> Unit,
    onOpenServerDialog: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = AppSection.HOME.route
    ) {
        composable(AppSection.HOME.route) {
            HomeScreen(
                userName = usuario.nomusuario.ifBlank { usuario.cpfusuario },
                userRole = usuario.roleNome.orEmpty(),
                stats = stats,
                serverUrl = serverUrl,
                onSincronizarClick = onSincronizarClick,
                onTransmitirClick = onTransmitirClick,
                onNovoPatrimonioClick = { onNavigateSection(AppSection.PATRIMONIO) },
                onLerCodigoClick = { navController.navigate(ScannerRoute.create("patrimonio_form")) },
                onInventarioClick = { onNavigateSection(AppSection.INVENTARIO) },
                onSyncCenterClick = { onNavigateSection(AppSection.SYNC_CENTER) }
            )
        }
        composable(AppSection.PATRIMONIO.route) {
            PatrimonioScreen(
                viewModel = patrimonioViewModel,
                tilesBaseUrl = tilesUrl,
                rbacPermissions = rbacPermissions,
                onOpenScannerForForm = { navController.navigate(ScannerRoute.create("patrimonio_form")) },
                onOpenScannerForSearch = { navController.navigate(ScannerRoute.create("patrimonio_search")) },
                onShowMessage = onShowMessage
            )
        }
        composable(AppSection.IMOVEIS.route) {
            ImoveisScreen(
                viewModel = imoveisViewModel,
                tilesBaseUrl = tilesUrl,
                rbacPermissions = rbacPermissions,
                onShowMessage = onShowMessage
            )
        }
        composable(AppSection.INVENTARIO.route) {
            InventarioScreen(
                viewModel = inventarioViewModel,
                onOpenScanner = { navController.navigate(ScannerRoute.create("inventario")) },
                onShowMessage = onShowMessage
            )
        }
        composable(AppSection.SYNC_CENTER.route) {
            SyncCenterScreen(
                viewModel = syncCenterViewModel,
                serverUrl = serverUrl,
                tilesUrl = tilesUrl,
                isOnline = isOnline,
                onSincronizarClick = onSincronizarClick,
                onTransmitirClick = onTransmitirClick,
                onConfigurarServidorClick = onOpenServerDialog,
                onShowMessage = onShowMessage
            )
        }
        composable(AppSection.GRUPO.route) {
            GrupoScreen(viewModel = cadastroViewModel, rbacPermissions = rbacPermissions, onShowMessage = onShowMessage)
        }
        composable(AppSection.SUBGRUPO.route) {
            SubGrupoScreen(viewModel = cadastroViewModel, rbacPermissions = rbacPermissions, onShowMessage = onShowMessage)
        }
        composable(AppSection.MATERIAL.route) {
            MaterialScreen(viewModel = cadastroViewModel, rbacPermissions = rbacPermissions, onShowMessage = onShowMessage)
        }
        composable(AppSection.MARCA.route) {
            MarcaScreen(viewModel = cadastroViewModel, rbacPermissions = rbacPermissions, onShowMessage = onShowMessage)
        }
        composable(AppSection.MODELO.route) {
            ModeloScreen(viewModel = cadastroViewModel, rbacPermissions = rbacPermissions, onShowMessage = onShowMessage)
        }
        composable(AppSection.BAIXA.route) {
            BaixaScreen(
                viewModel = baixaViewModel,
                onOpenScanner = { navController.navigate(ScannerRoute.create("baixa")) },
                onShowMessage = onShowMessage
            )
        }
        composable(AppSection.TRANSFERENCIA.route) {
            TransferenciaScreen(
                viewModel = transferenciaViewModel,
                tilesBaseUrl = tilesUrl,
                onOpenScanner = { navController.navigate(ScannerRoute.create("transferencia")) },
                onShowMessage = onShowMessage
            )
        }
        composable(
            route = ScannerRoute.PATTERN,
            arguments = listOf(navArgument(ScannerRoute.ARG_TARGET) { type = NavType.StringType })
        ) { backStackEntry ->
            val target = backStackEntry.arguments?.getString(ScannerRoute.ARG_TARGET).orEmpty()
            PlatformBarcodeScannerScreen(
                onBarcodeScanned = { code ->
                    when (target) {
                        "patrimonio_form" -> {
                            patrimonioViewModel.aplicarCodigoEscaneado(code, paraPesquisa = false)
                            navController.popBackStack()
                            navController.navigate(AppSection.PATRIMONIO.route) {
                                launchSingleTop = true
                            }
                        }
                        "patrimonio_search" -> {
                            patrimonioViewModel.aplicarCodigoEscaneado(code, paraPesquisa = true)
                            navController.popBackStack()
                        }
                        "baixa" -> {
                            baixaViewModel.aplicarCodigoEscaneado(code)
                            navController.popBackStack()
                        }
                        "transferencia" -> {
                            transferenciaViewModel.aplicarCodigoEscaneado(code)
                            navController.popBackStack()
                        }
                        "inventario" -> {
                            inventarioViewModel.processarLeituraCodigo(code)
                            navController.popBackStack()
                        }
                        else -> navController.popBackStack()
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
private fun DrawerNavigationList(
    currentSection: AppSection,
    isScannerScreen: Boolean,
    pendingTotal: Int,
    onSelectSection: (AppSection) -> Unit,
    onSyncClick: () -> Unit,
    onTransmitClick: () -> Unit,
    onServerConfigClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
    ) {
        AppSection.entries.forEach { section ->
            NavigationDrawerItem(
                icon = { SectionIconView(section) },
                label = {
                    Text(
                        if (section == AppSection.SYNC_CENTER && pendingTotal > 0) {
                            "${section.title} ($pendingTotal)"
                        } else {
                            section.title
                        }
                    )
                },
                selected = currentSection == section && !isScannerScreen,
                onClick = { onSelectSection(section) },
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        NavigationDrawerItem(
            icon = { Icon(Icons.Default.CloudDownload, contentDescription = null) },
            label = { Text("Sincronizar Servidor") },
            selected = false,
            onClick = onSyncClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Default.CloudUpload, contentDescription = null) },
            label = { Text("Transmitir ($pendingTotal)") },
            selected = false,
            onClick = onTransmitClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            label = { Text("Configurar Servidor API") },
            selected = false,
            onClick = onServerConfigClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            icon = {
                Image(
                    painter = painterResource(Res.drawable.sair),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
            },
            label = { Text("Sair") },
            selected = false,
            onClick = onLogoutClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}

@Composable
private fun SyncStateModal(
    syncState: SyncState,
    onClear: () -> Unit,
    onSyncNow: () -> Unit
) {
    when (syncState) {
        is SyncState.Loading -> {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Aguarde", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(syncState.message)
                        if (syncState.progress != null) {
                            LinearProgressIndicator(
                                progress = { syncState.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                },
                confirmButton = {}
            )
        }
        is SyncState.Success -> {
            AlertDialog(
                onDismissRequest = onClear,
                title = { Text("Concluído", fontWeight = FontWeight.Bold) },
                text = { Text(syncState.message) },
                confirmButton = {
                    if (syncState.suggestSyncAfterUpload) {
                        TextButton(onClick = onSyncNow) {
                            Text("Sincronizar Agora", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        TextButton(onClick = onClear) {
                            Text("OK")
                        }
                    }
                },
                dismissButton = if (syncState.suggestSyncAfterUpload) {
                    {
                        TextButton(onClick = onClear) {
                            Text("Depois")
                        }
                    }
                } else null
            )
        }
        is SyncState.Error -> {
            AlertDialog(
                onDismissRequest = onClear,
                title = { Text("Erro de Comunicação", fontWeight = FontWeight.Bold) },
                text = { Text(syncState.message) },
                confirmButton = {
                    TextButton(onClick = onClear) {
                        Text("Fechar")
                    }
                }
            )
        }
        SyncState.Idle -> Unit
    }
}

@Composable
private fun DrawerHeader(usuario: Usuario) {
    val palette = LocalInstitutionalPalette.current
    val decodedPhoto = remember(usuario.localAvatarPath, usuario.imagemusuario) {
        usuario.localAvatarPath?.takeIf { it.isNotBlank() }?.let { decodeLocalImageBitmap(it) }
            ?: usuario.imagemusuario?.takeIf { it.isNotBlank() }?.let { decodeBase64ImageBitmap(it) }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(palette.brandGradientStart, palette.brandGradientEnd)
                    )
                )
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(Res.drawable.brasao_mt),
                        contentDescription = "Brasão MT",
                        modifier = Modifier.size(34.dp),
                        contentScale = ContentScale.Fit
                    )
                    Column {
                        Text(
                            text = palette.appTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = palette.institutionalName,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (decodedPhoto != null) {
                        Image(
                            bitmap = decodedPhoto,
                            contentDescription = "Foto do usuário",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Image(
                            painter = painterResource(Res.drawable.user_image),
                            contentDescription = "Foto padrão",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = usuario.nomusuario.ifBlank { "Usuário" },
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = usuario.emailusuario.ifBlank { usuario.cpfusuario },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        MtFlagAccentBar(height = 4.dp)
    }
}

@Composable
private fun SectionIconView(section: AppSection) {
    when (section) {
        AppSection.IMOVEIS -> Icon(
            imageVector = Icons.Default.Map,
            contentDescription = null,
            modifier = Modifier.size(22.dp)
        )
        AppSection.INVENTARIO -> Icon(
            imageVector = Icons.AutoMirrored.Filled.FactCheck,
            contentDescription = null,
            modifier = Modifier.size(22.dp)
        )
        AppSection.SYNC_CENTER -> Icon(
            imageVector = Icons.Default.Sync,
            contentDescription = null,
            modifier = Modifier.size(22.dp)
        )
        else -> {
            val res = sectionDrawable(section)
            if (res != null) {
                Image(
                    painter = painterResource(res),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

private fun sectionDrawable(section: AppSection): DrawableResource? = when (section) {
    AppSection.HOME -> Res.drawable.home
    AppSection.PATRIMONIO -> Res.drawable.patrimonio
    AppSection.GRUPO -> Res.drawable.grupo
    AppSection.SUBGRUPO -> Res.drawable.subgrupo
    AppSection.MATERIAL -> Res.drawable.material
    AppSection.MARCA -> Res.drawable.marca
    AppSection.MODELO -> Res.drawable.modelo
    AppSection.BAIXA -> Res.drawable.baixa
    AppSection.TRANSFERENCIA -> Res.drawable.transferencia
    AppSection.IMOVEIS, AppSection.INVENTARIO, AppSection.SYNC_CENTER -> null
}
