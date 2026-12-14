package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.di.AppContainer
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalEffectiveLocale
import com.example.core.i18n.LocalizationRegistry
import com.example.ui.screens.care.*
import com.example.ui.screens.life.LifeScreen
import com.example.ui.screens.cloud.CloudScreen
import androidx.compose.ui.platform.LocalContext
import com.example.PawLifeApplication
import com.example.core.reminders.CareReminders
import com.example.ui.screens.calendar.CalendarScreen
import com.example.ui.screens.health.HealthScreen
import com.example.ui.screens.insights.InsightsScreen
import com.example.ui.screens.onboarding.OnboardingScreen
import com.example.ui.screens.petdetail.PetDetailScreen
import com.example.ui.screens.peteditor.PetEditorScreen
import com.example.ui.screens.peteditor.PetEditorViewModel
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.splash.SplashScreen
import com.example.ui.screens.today.TodayScreen
import com.example.ui.state.AppLaunchDestination
import com.example.ui.state.AppViewModel
import com.example.ui.theme.PawLifeTheme

object PawLifeRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val MAIN = "main"
    const val SETTINGS = "settings"
    const val CLOUD = "cloud"
    const val LIFE = "life/{petId}/{section}"
    fun life(petId:String,section:String="identity")="life/$petId/$section"
    const val PET_DETAIL = "pet_detail/{petId}"
    const val PET_EDITOR_NEW = "pet_editor"
    const val PET_EDITOR_EDIT = "pet_editor?petId={petId}"

    fun petDetail(petId: String) = "pet_detail/$petId"
    fun petEditor(petId: String? = null) = if (petId != null) "pet_editor?petId=$petId" else PET_EDITOR_NEW
}

enum class MainTab(
    val testTag: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("nav_tab_today", Icons.Rounded.Home, Icons.Outlined.Home),
    HEALTH("nav_tab_health", Icons.Rounded.MedicalServices, Icons.Outlined.MedicalServices),
    CALENDAR("nav_tab_calendar", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    INSIGHTS("nav_tab_insights", Icons.Rounded.Insights, Icons.Outlined.Insights),
    PROFILE("nav_tab_profile", Icons.Rounded.Pets, Icons.Outlined.Pets)
}

@Composable
fun PawLifeApp(
    container: AppContainer,
    modifier: Modifier = Modifier,
    requestedPetId: String? = null,
    onRequestConsumed: () -> Unit = {}
) {
    val appViewModel: AppViewModel = viewModel(
        factory = AppViewModel.Factory(
            petRepository = container.petRepository,
            settingsRepository = container.settingsRepository
        )
    )
    val uiState by appViewModel.uiState.collectAsStateWithLifecycle()

    val strings = remember(uiState.settings.language) {
        LocalizationRegistry.stringsFor(uiState.settings.language)
    }
    val effectiveLocale = remember(uiState.settings.language) {
        LocalizationRegistry.localeFor(uiState.settings.language)
    }

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalEffectiveLocale provides effectiveLocale
    ) {
        PawLifeTheme(themeMode = uiState.settings.themeMode) {
            val navController = rememberNavController()
            var selectedTab by rememberSaveable { mutableStateOf(MainTab.TODAY) }

            LaunchedEffect(requestedPetId,uiState.launchDestination) {
                if(requestedPetId!=null && uiState.launchDestination==AppLaunchDestination.Main) {
                    if(uiState.pets.any{it.id==requestedPetId}) {
                        appViewModel.setActivePet(requestedPetId)
                        selectedTab=MainTab.TODAY
                        if(navController.currentBackStackEntry?.destination?.route!=PawLifeRoutes.MAIN)
                            navController.navigate(PawLifeRoutes.MAIN){popUpTo(navController.graph.id){inclusive=true}}
                    }
                    onRequestConsumed()
                }
            }
            LaunchedEffect(uiState.launchDestination) {
                val currentRoute = navController.currentBackStackEntry?.destination?.route
                when (uiState.launchDestination) {
                    AppLaunchDestination.Loading -> Unit
                    AppLaunchDestination.Onboarding -> {
                        if (currentRoute != PawLifeRoutes.ONBOARDING) {
                            navController.navigate(PawLifeRoutes.ONBOARDING) {
                                popUpTo(navController.graph.id) { inclusive = true }
                            }
                        }
                    }
                    AppLaunchDestination.Main -> {
                        if (currentRoute == PawLifeRoutes.SPLASH || currentRoute == PawLifeRoutes.ONBOARDING) {
                            navController.navigate(PawLifeRoutes.MAIN) {
                                popUpTo(navController.graph.id) { inclusive = true }
                            }
                        }
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = PawLifeRoutes.SPLASH,
                modifier = modifier.fillMaxSize()
            ) {
                composable(PawLifeRoutes.SPLASH) {
                    SplashScreen()
                }

                composable(PawLifeRoutes.ONBOARDING) {
                    OnboardingScreen(
                        initialStep = uiState.onboardingState.lastViewedStep,
                        selectedLanguage = uiState.settings.language,
                        onLanguageSelected = appViewModel::updateLanguage,
                        onStepChanged = appViewModel::setOnboardingStep,
                        onSkip = { appViewModel.completeOnboarding() },
                        onCreateFirstPet = {
                            appViewModel.completeOnboarding()
                            navController.navigate(PawLifeRoutes.MAIN) {
                                popUpTo(PawLifeRoutes.ONBOARDING) { inclusive = true }
                            }
                            navController.navigate(PawLifeRoutes.petEditor(null))
                        },
                        onContinueToApp = { appViewModel.completeOnboarding() }
                    )
                }

                composable(PawLifeRoutes.MAIN) {
                    if (selectedTab != MainTab.TODAY) {
                        BackHandler { selectedTab = MainTab.TODAY }
                    }
                    MainShell(
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it }
                    ) { contentModifier ->
                        when (selectedTab) {
                            MainTab.TODAY -> TodayScreen(
                                pets = uiState.pets,
                                activePet = uiState.activePet,
                                settings = uiState.settings,
                                onSelectActivePet = appViewModel::setActivePet,
                                onAddPet = { navController.navigate(PawLifeRoutes.petEditor(null)) },
                                onEditPet = { petId -> navController.navigate(PawLifeRoutes.petEditor(petId)) },
                                onViewPetDetails = { petId -> navController.navigate(PawLifeRoutes.petDetail(petId)) },
                                onOpenSettings = { navController.navigate(PawLifeRoutes.SETTINGS) },
                                modifier = contentModifier,
                                careContent = if(container.careRepository != null && uiState.activePet != null) { { CareToday(requireNotNull(uiState.activePet),requireNotNull(container.careRepository),uiState.pets,uiState.settings.weightUnit) { selectedTab=MainTab.HEALTH } } } else null
                            )
                            MainTab.HEALTH -> container.careRepository?.let { CareHub(uiState.activePet,it,contentModifier) } ?: HealthScreen(modifier = contentModifier)
                            MainTab.CALENDAR -> container.careRepository?.let { CareCalendar(uiState.activePet,it,contentModifier) } ?: CalendarScreen(modifier = contentModifier)
                            MainTab.INSIGHTS -> container.careRepository?.let { CareInsights(uiState.activePet,it,contentModifier,uiState.settings.weightUnit) } ?: InsightsScreen(modifier = contentModifier)
                            MainTab.PROFILE -> ProfileScreen(
                                pets = uiState.pets,
                                activePetId = uiState.activePet?.id,
                                settings = uiState.settings,
                                onSelectActivePet = appViewModel::setActivePet,
                                onViewPetDetails = { petId -> navController.navigate(PawLifeRoutes.petDetail(petId)) },
                                onAddPet = { navController.navigate(PawLifeRoutes.petEditor(null)) },
                                onOpenSettings = { navController.navigate(PawLifeRoutes.SETTINGS) },
                                modifier = contentModifier
                            )
                        }
                    }
                }

                composable(
                    route = PawLifeRoutes.PET_DETAIL,
                    arguments = listOf(navArgument("petId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val petId = backStackEntry.arguments?.getString("petId")
                    val pet = uiState.pets.firstOrNull { it.id == petId }
                    PetDetailScreen(
                        pet = pet,
                        isActivePet = pet != null && pet.id == uiState.activePet?.id,
                        settings = uiState.settings,
                        onBack = { navController.popBackStack() },
                        onSetActive = appViewModel::setActivePet,
                        onEdit = { id -> navController.navigate(PawLifeRoutes.petEditor(id)) },
                        onOpenLife = if(container.lifeRepository!=null) { id -> navController.navigate(PawLifeRoutes.life(id)) } else null,
                        onDeleteConfirmed = { id ->
                            appViewModel.deletePet(id)
                            navController.popBackStack()
                        }
                    )
                }

                composable(PawLifeRoutes.LIFE,arguments=listOf(navArgument("petId"){type=NavType.StringType},navArgument("section"){type=NavType.StringType})) { entry ->
                    val pet=uiState.pets.firstOrNull{it.id==entry.arguments?.getString("petId")}
                    container.lifeRepository?.let{LifeScreen(pet,it,{navController.popBackStack()},entry.arguments?.getString("section")?:"identity")}
                }

                composable(
                    route = PawLifeRoutes.PET_EDITOR_EDIT,
                    arguments = listOf(
                        navArgument("petId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) { backStackEntry ->
                    val editingPetId = backStackEntry.arguments?.getString("petId")
                    val editorViewModel: PetEditorViewModel = viewModel(
                        factory = PetEditorViewModel.Factory(
                            editingPetId = editingPetId,
                            petRepository = container.petRepository,
                            settingsRepository = container.settingsRepository,
                            mediaRepository = container.mediaRepository
                        )
                    )
                    PetEditorScreen(
                        viewModel = editorViewModel,
                        dateFormatPreference = uiState.settings.dateFormat,
                        onCancel = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                composable(PawLifeRoutes.CLOUD) {
                    val backup=container.petBackup
                    val cloud=container.pawCloud
                    val context=LocalContext.current.applicationContext
                    if(backup!=null&&cloud!=null) CloudScreen(uiState.pets,backup,cloud,{navController.popBackStack()}) { id ->
                        appViewModel.setActivePet(id)
                        (context as? PawLifeApplication)?.let { CareReminders.refresh(it,it.container.careDatabase) }
                    }
                }
                composable(PawLifeRoutes.SETTINGS) {
                    SettingsScreen(
                        settings = uiState.settings,
                        onBack = { navController.popBackStack() },
                        onUpdateLanguage = appViewModel::updateLanguage,
                        onUpdateThemeMode = appViewModel::updateThemeMode,
                        onUpdateWeightUnit = appViewModel::updateWeightUnit,
                        onUpdateDateFormat = appViewModel::updateDateFormat,
                        onUpdateTimeFormat = appViewModel::updateTimeFormat,
                        onOpenCloud = if(container.petBackup!=null) { { navController.navigate(PawLifeRoutes.CLOUD) } } else null,
                        onDeleteAllData = {
                            appViewModel.deleteAllLocalData {
                                selectedTab = MainTab.TODAY
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MainShell(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    val strings = LocalAppStrings.current
    fun labelFor(tab: MainTab): String = when (tab) {
        MainTab.TODAY -> strings.navToday
        MainTab.HEALTH -> strings.navHealth
        MainTab.CALENDAR -> strings.navCalendar
        MainTab.INSIGHTS -> strings.navInsights
        MainTab.PROFILE -> strings.navProfile
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp
        if (useNavigationRail) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = labelFor(tab)
                                    )
                                },
                                label = {
                                    Text(
                                        text = labelFor(tab),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer, selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer, selectedTextColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                    content(Modifier.weight(1f))
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = labelFor(tab)
                                    )
                                },
                                label = {
                                    Text(
                                        text = labelFor(tab),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer, selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer, selectedTextColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                content(Modifier.padding(innerPadding))
            }
        }
    }
}
