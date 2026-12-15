package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.repository.OptiVisionRepository
import com.example.ui.components.OptiVisionLogo
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.JobFormScreen
import com.example.ui.screens.JobsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TrashScreen
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OpticalBlueContainer
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.HomeViewModel
import com.example.viewmodel.InventoryViewModel
import com.example.viewmodel.JobFormViewModel
import com.example.viewmodel.JobsViewModel
import com.example.viewmodel.OptiVisionViewModelFactory
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.TrashViewModel
import kotlinx.coroutines.launch

object OptiRoutes {
    const val HOME = "home"
    const val JOBS = "jobs"
    const val INVENTORY = "inventory"
    const val SETTINGS = "settings"
    const val TRASH = "trash"
    const val JOB_FORM_NEW = "job_form/new"
    const val JOB_FORM_EDIT = "job_form/{jobId}"

    fun editJobRoute(jobId: Long): String = "job_form/$jobId"
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(
        route = OptiRoutes.HOME,
        label = "Inicio",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home",
    ),
    TopLevelDestination(
        route = OptiRoutes.JOBS,
        label = "Trabajos",
        selectedIcon = Icons.Filled.Assignment,
        unselectedIcon = Icons.Outlined.Assignment,
        testTag = "nav_jobs",
    ),
    TopLevelDestination(
        route = OptiRoutes.INVENTORY,
        label = "Inventario",
        selectedIcon = Icons.Filled.Inventory2,
        unselectedIcon = Icons.Outlined.Inventory2,
        testTag = "nav_inventory",
    ),
    TopLevelDestination(
        route = OptiRoutes.SETTINGS,
        label = "Ajustes",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings",
    ),
)

@Composable
fun OptiVisionAppRoot(
    repository: OptiVisionRepository,
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showAboutDialog by remember { mutableStateOf(false) }

    val showPrimaryNav = currentDestination?.route in setOf(
        OptiRoutes.HOME,
        OptiRoutes.JOBS,
        OptiRoutes.INVENTORY,
        OptiRoutes.SETTINGS,
    )

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = showPrimaryNav,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(290.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(OpticalBlueContainer.copy(alpha = 0.35f))
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                ) {
                    OptiVisionLogo(compact = true)
                }
                HorizontalDivider()
                Spacer(modifier = Modifier.height(10.dp))

                topLevelDestinations.forEach { dest ->
                    val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                    NavigationDrawerItem(
                        selected = selected,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navigateToTopLevel(dest.route)
                        },
                        icon = {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label,
                            )
                        },
                        label = { Text(dest.label, fontWeight = FontWeight.Medium) },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = NavyContainer,
                            selectedIconColor = NavyPrimary,
                            selectedTextColor = NavyPrimary,
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                    )
                }

                NavigationDrawerItem(
                    selected = currentDestination?.route == OptiRoutes.TRASH,
                    onClick = {
                        scope.launch { drawerState.close() }
                        navController.navigate(OptiRoutes.TRASH)
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Papelera",
                        )
                    },
                    label = { Text("Papelera", fontWeight = FontWeight.Medium) },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                )

                Spacer(modifier = Modifier.weight(1f))
                HorizontalDivider()
                NavigationDrawerItem(
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        showAboutDialog = true
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Acerca de",
                        )
                    },
                    label = { Text("Acerca de Opti Visión") },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (showPrimaryNav && !useNavRail) {
                        NavigationBar(
                            containerColor = NavyPrimary,
                            contentColor = Color.White,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            topLevelDestinations.forEach { dest ->
                                val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NavyPrimary,
                                        selectedTextColor = Color.White,
                                        indicatorColor = Color.White,
                                        unselectedIconColor = Color.White.copy(alpha = 0.72f),
                                        unselectedTextColor = Color.White.copy(alpha = 0.72f),
                                    ),
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (showPrimaryNav && useNavRail) {
                        NavigationRail(
                            containerColor = NavyPrimary,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            topLevelDestinations.forEach { dest ->
                                val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = NavyPrimary,
                                        selectedTextColor = Color.White,
                                        indicatorColor = Color.White,
                                        unselectedIconColor = Color.White.copy(alpha = 0.72f),
                                        unselectedTextColor = Color.White.copy(alpha = 0.72f),
                                    ),
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = OptiRoutes.HOME,
                        modifier = Modifier.weight(1f),
                    ) {
                        composable(OptiRoutes.HOME) {
                            val vm: HomeViewModel = viewModel(
                                factory = OptiVisionViewModelFactory(repository),
                            )
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            HomeScreen(
                                uiState = state,
                                onOpenMenu = { scope.launch { drawerState.open() } },
                                onInitialRateChanged = vm::onInitialRateInputChanged,
                                onSaveInitialRate = vm::saveInitialExchangeRate,
                                onNewJobClick = { navController.navigate(OptiRoutes.JOB_FORM_NEW) },
                                onOpenInventory = { navigateToTopLevel(OptiRoutes.INVENTORY) },
                            )
                        }

                        composable(OptiRoutes.JOBS) {
                            val vm: JobsViewModel = viewModel(
                                factory = OptiVisionViewModelFactory(repository),
                            )
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            JobsScreen(
                                uiState = state,
                                onSearchQueryChanged = vm::onSearchQueryChanged,
                                onFilterChanged = vm::onFilterChanged,
                                onNewJobClick = { navController.navigate(OptiRoutes.JOB_FORM_NEW) },
                                onJobClick = { id -> navController.navigate(OptiRoutes.editJobRoute(id)) },
                            )
                        }

                        composable(OptiRoutes.INVENTORY) {
                            val vm: InventoryViewModel = viewModel(
                                factory = OptiVisionViewModelFactory(repository),
                            )
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            InventoryScreen(
                                viewModel = vm,
                                uiState = state,
                            )
                        }

                        composable(OptiRoutes.SETTINGS) {
                            val vm: SettingsViewModel = viewModel(
                                factory = OptiVisionViewModelFactory(repository),
                            )
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            SettingsScreen(
                                viewModel = vm,
                                uiState = state,
                                onOpenTrash = { navController.navigate(OptiRoutes.TRASH) },
                            )
                        }

                        composable(OptiRoutes.TRASH) {
                            val vm: TrashViewModel = viewModel(
                                factory = OptiVisionViewModelFactory(repository),
                            )
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            TrashScreen(
                                viewModel = vm,
                                uiState = state,
                                onNavigateBack = { navController.popBackStack() },
                            )
                        }

                        composable(OptiRoutes.JOB_FORM_NEW) {
                            val vm: JobFormViewModel = viewModel(
                                factory = OptiVisionViewModelFactory(repository, jobId = null),
                            )
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            JobFormScreen(
                                viewModel = vm,
                                uiState = state,
                                onNavigateBack = { navController.popBackStack() },
                            )
                        }

                        composable(
                            route = OptiRoutes.JOB_FORM_EDIT,
                            arguments = listOf(navArgument("jobId") { type = NavType.LongType }),
                        ) { backStackEntry ->
                            val jobId = backStackEntry.arguments?.getLong("jobId")
                            val vm: JobFormViewModel = viewModel(
                                factory = OptiVisionViewModelFactory(repository, jobId = jobId),
                            )
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            JobFormScreen(
                                viewModel = vm,
                                uiState = state,
                                onNavigateBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("Opti Visión") },
            text = {
                Text("Tu solución integral para tu vista.\n\nGestión local de trabajos, inventario y finanzas 100 % sin conexión.")
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Aceptar")
                }
            },
        )
    }
}
