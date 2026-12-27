package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.navigation.*
import com.example.ui.screens.*
import com.example.ui.theme.AureliaLogoAvatar
import com.example.ui.theme.AureliaPastelBackground
import com.example.ui.theme.AureliaTheme
import com.example.ui.theme.LocalAureliaPalette
import com.example.ui.theme.LocalAureliaStrings
import com.example.ui.viewmodel.AureliaViewModel
import kotlinx.coroutines.delay

private data class BottomNavTab(
    val route: Any,
    val labelProvider: (com.example.core.AureliaStrings) -> String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val tag: String
)

private val mainTabs = listOf(
    BottomNavTab(DashboardRoute, { it.navHome }, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    BottomNavTab(CalendarRoute, { it.navCalendar }, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_calendar"),
    BottomNavTab(TasksRoute, { it.navTasks }, Icons.Filled.TaskAlt, Icons.Outlined.TaskAlt, "nav_tasks"),
    BottomNavTab(SafeRoute, { it.navSafe }, Icons.Filled.Shield, Icons.Outlined.Shield, "nav_safe")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialSharedImageUri = extractSharedImageUri(intent)

        setContent {
            val vm: AureliaViewModel = viewModel()
            val prefs by vm.preferences.collectAsState()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(initialSharedImageUri) {
                if (initialSharedImageUri != null) {
                    vm.handleIncomingSharedImage(initialSharedImageUri)
                }
            }

            LaunchedEffect(Unit) {
                vm.uiMessage.collect { msg ->
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(msg)
                }
            }

            AureliaTheme(
                appTheme = prefs.theme,
                darkMode = prefs.darkMode,
                language = prefs.language,
                appStickersEnabled = prefs.appStickersEnabled
            ) {
                AureliaRootApp(
                    vm = vm,
                    snackbarHostState = snackbarHostState,
                    hasSharedImage = initialSharedImageUri != null
                )
            }
        }
    }

    private fun extractSharedImageUri(intent: Intent?): Uri? {
        if (intent?.action != Intent.ACTION_SEND) return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }
}

@Composable
private fun AureliaRootApp(
    vm: AureliaViewModel,
    snackbarHostState: SnackbarHostState,
    hasSharedImage: Boolean
) {
    val s = LocalAureliaStrings.current
    val palette = LocalAureliaPalette.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    // Short non-blocking splash fade directly into Dashboard (Zero Login / Zero Auth / Zero Lock)
    var showSplash by remember { mutableStateOf(!hasSharedImage) }
    LaunchedEffect(Unit) {
        if (showSplash) {
            delay(1300L)
            showSplash = false
        }
    }

    LaunchedEffect(hasSharedImage) {
        if (hasSharedImage) {
            navController.navigate(StyleStudioRoute) { launchSingleTop = true }
        }
    }

    val isTopLevelTab = mainTabs.any { tab -> currentDest?.hasRoute(tab.route::class) == true }

    val navigateTo: (Any) -> Unit = { route ->
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    val navigateTab: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(DashboardRoute) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val safePopBack: () -> Unit = {
        val popped = if (navController.previousBackStackEntry != null) {
            navController.popBackStack()
        } else {
            false
        }
        if (!popped && currentDest?.hasRoute(DashboardRoute::class) != true) {
            navController.navigate(DashboardRoute) {
                popUpTo(DashboardRoute) { inclusive = false }
                launchSingleTop = true
            }
        }
    }

    AureliaPastelBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpandedScreen = maxWidth >= 840.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpandedScreen && isTopLevelTab) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        modifier = Modifier.statusBarsPadding().navigationBarsPadding()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        AureliaLogoAvatar(size = 42.dp)
                        Spacer(Modifier.height(16.dp))
                        mainTabs.forEach { tab ->
                            val selected = currentDest?.hasRoute(tab.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = tab.labelProvider(s)
                                    )
                                },
                                label = { Text(tab.labelProvider(s)) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (!isExpandedScreen && isTopLevelTab) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                tonalElevation = 4.dp
                            ) {
                                mainTabs.forEach { tab ->
                                    val selected = currentDest?.hasRoute(tab.route::class) == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTab(tab.route) },
                                        alwaysShowLabel = true,
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                                contentDescription = tab.labelProvider(s)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.labelProvider(s),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        },
                                        modifier = Modifier.testTag(tab.tag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = DashboardRoute,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 960.dp)
                        ) {
                            composable<DashboardRoute> {
                                DashboardScreen(vm = vm, onNavigate = navigateTo)
                            }
                            composable<CalendarRoute> {
                                CalendarScreen(vm = vm, onBack = safePopBack)
                            }
                            composable<TasksRoute> {
                                TasksScreen(vm = vm, onBack = safePopBack)
                            }
                            composable<SafeRoute> {
                                SafeScreen(vm = vm)
                            }
                            composable<ExploreRoute> {
                                ExploreScreen(vm = vm, onNavigate = navigateTo)
                            }
                            composable<StyleStudioRoute> {
                                StyleStudioScreen(vm = vm, onBack = safePopBack)
                            }
                            composable<TravelRoute> {
                                TravelScreen(vm = vm, onBack = safePopBack)
                            }
                            composable<HealthCareRoute> {
                                HealthCareScreen(vm = vm, onBack = safePopBack)
                            }
                            composable<ExerciseRoute> {
                                ExerciseScreen(vm = vm, onBack = safePopBack)
                            }
                            composable<NutritionRoute> {
                                NutritionScreen(vm = vm, onBack = safePopBack)
                            }
                            composable<WalletRoute> {
                                WalletScreen(vm = vm, onBack = safePopBack)
                            }
                            composable<MemoryRoute> {
                                MemoryScreen(vm = vm, onBack = safePopBack)
                            }
                            composable<PersonalSpaceRoute> {
                                PersonalSpaceScreen(vm = vm, onBack = safePopBack)
                            }
                            composable<SettingsRoute> {
                                SettingsScreen(
                                    vm = vm,
                                    onBack = safePopBack,
                                    onNavigateBackup = { navigateTo(BackupRestoreRoute) }
                                )
                            }
                            composable<ProfileRoute> {
                                ProfileScreen(
                                    vm = vm,
                                    onBack = safePopBack
                                )
                            }
                            composable<BackupRestoreRoute> {
                                BackupRestoreScreen(vm = vm, onBack = safePopBack)
                            }
                        }
                    }
                }
            }

            // Direct-entry feminine floral splash overlay (auto-fades directly into Dashboard)
            AnimatedVisibility(
                visible = showSplash,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(palette.signaturePinkSurface, MaterialTheme.colorScheme.background)
                            )
                        )
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painter = painterResource(id = R.drawable.img_aurelia_logo),
                            contentDescription = s.appName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(136.dp)
                                .clip(RoundedCornerShape(36.dp))
                        )
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = s.appName,
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.signaturePinkAccent
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = s.tagline,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }
    }
}
