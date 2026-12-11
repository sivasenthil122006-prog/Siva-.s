package com.example.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.repository.MediFindRepository
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.auth.signOutUser
import com.example.ui.screens.AppointmentsScreen
import com.example.ui.screens.BookingScreen
import com.example.ui.screens.DoctorProfileScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.viewmodel.MediFindViewModel
import com.example.ui.viewmodel.resolveDisplayName
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val APPOINTMENTS = "appointments"
    const val PROFILE = "profile"
    const val DOCTOR_PROFILE = "doctor_profile/{doctorId}"
    const val BOOKING = "booking/{doctorId}"

    fun doctorProfile(doctorId: String) = "doctor_profile/$doctorId"
    fun booking(doctorId: String) = "booking/$doctorId"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun MediFindAppShell(
    user: FirebaseUser,
    selectedLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MediFindViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MediFindViewModel(
                    repository = MediFindRepository(db),
                    currentUserId = user.uid,
                    userDisplayName = resolveDisplayName(user),
                    userEmail = user.email.orEmpty()
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val tabs = listOf(
        BottomTab(Routes.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home),
        BottomTab(Routes.SEARCH, strings.navSearch, Icons.Filled.Search, Icons.Outlined.Search),
        BottomTab(Routes.APPOINTMENTS, strings.navAppointments, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
        BottomTab(Routes.PROFILE, strings.navProfile, Icons.Filled.Person, Icons.Outlined.Person)
    )

    val showBottomBar = currentRoute in tabs.map { it.route }

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(windowInsets = WindowInsets.navigationBars) {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(tab.route) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("nav_${tab.route}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    viewModel = viewModel,
                    selectedLanguage = selectedLanguage,
                    onLanguageSelected = onLanguageSelected,
                    onOpenSearch = { navController.navigate(Routes.SEARCH) },
                    onSelectSymptom = { symptom ->
                        viewModel.applySymptomSuggestion(symptom)
                        navController.navigate(Routes.SEARCH)
                    },
                    onOpenDoctorProfile = { doctorId ->
                        navController.navigate(Routes.doctorProfile(doctorId))
                    },
                    contentPadding = innerPadding
                )
            }
            composable(Routes.SEARCH) {
                SearchScreen(
                    viewModel = viewModel,
                    selectedLanguage = selectedLanguage,
                    onOpenDoctorProfile = { doctorId ->
                        navController.navigate(Routes.doctorProfile(doctorId))
                    },
                    contentPadding = innerPadding
                )
            }
            composable(Routes.APPOINTMENTS) {
                AppointmentsScreen(
                    viewModel = viewModel,
                    selectedLanguage = selectedLanguage,
                    onOpenDoctorProfile = { doctorId ->
                        navController.navigate(Routes.doctorProfile(doctorId))
                    },
                    contentPadding = innerPadding
                )
            }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    viewModel = viewModel,
                    selectedLanguage = selectedLanguage,
                    onLanguageSelected = onLanguageSelected,
                    onSignOut = {
                        signOutUser(credentialManager, scope)
                    },
                    contentPadding = innerPadding
                )
            }
            composable(
                route = Routes.DOCTOR_PROFILE,
                arguments = listOf(navArgument("doctorId") { type = NavType.StringType })
            ) { entry ->
                val doctorId = entry.arguments?.getString("doctorId").orEmpty()
                DoctorProfileScreen(
                    doctorId = doctorId,
                    viewModel = viewModel,
                    selectedLanguage = selectedLanguage,
                    onBack = { navController.popBackStack() },
                    onBookAppointment = { id ->
                        navController.navigate(Routes.booking(id))
                    }
                )
            }
            composable(
                route = Routes.BOOKING,
                arguments = listOf(navArgument("doctorId") { type = NavType.StringType })
            ) { entry ->
                val doctorId = entry.arguments?.getString("doctorId").orEmpty()
                BookingScreen(
                    doctorId = doctorId,
                    viewModel = viewModel,
                    selectedLanguage = selectedLanguage,
                    onBack = { navController.popBackStack() },
                    onBookingConfirmed = {
                        navController.navigate(Routes.APPOINTMENTS) {
                            popUpTo(Routes.HOME) { saveState = false }
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    }
}
