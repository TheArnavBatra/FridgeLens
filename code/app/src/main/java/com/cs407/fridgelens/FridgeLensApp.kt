package com.cs407.fridgelens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cs407.fridgelens.data.sync.ActivitySync
import com.cs407.fridgelens.data.sync.ItemSync
import com.cs407.fridgelens.ui.components.FridgeLensBottomBar
import com.cs407.fridgelens.ui.components.RunwayBackdrop
import com.cs407.fridgelens.ui.navigation.AccountScope
import com.cs407.fridgelens.ui.navigation.AuthNavHost
import com.cs407.fridgelens.ui.navigation.Destination
import com.cs407.fridgelens.ui.navigation.FridgeLensNavHost
import com.cs407.fridgelens.notifications.ReminderTarget
import com.cs407.fridgelens.ui.navigation.HouseholdRoutes
import com.cs407.fridgelens.ui.navigation.ItemRoutes
import com.cs407.fridgelens.ui.screens.conflict.ItemConflictHost
import com.cs407.fridgelens.ui.screens.household.HouseholdUiState
import com.cs407.fridgelens.ui.screens.household.HouseholdViewModel
import com.cs407.fridgelens.ui.session.SessionViewModel

/**
 * Root of the UI. Signed out shows the welcome and sign-in flow; signed in
 * shows the tabbed app. Each side gets its own NavController, so signing out
 * clears the main back stack. A signed-in user without a household starts on
 * the household setup screen (AC-08).
 */
@Composable
fun FridgeLensApp(
    reminderTarget: ReminderTarget? = null,
    onReminderTargetHandled: () -> Unit = {}
) {
    val session: SessionViewModel = viewModel()
    val uid by session.uid.collectAsStateWithLifecycle()

    // Each account has its own data on the phone (see FridgeLensDatabase);
    // its screens' ViewModels live only while it is signed in.
    RunwayBackdrop {
        AccountScope(uid) {
            if (uid == null) SignedOutApp() else SignedInApp(reminderTarget, onReminderTargetHandled)
        }
    }
}

@Composable
private fun SignedOutApp() {
    val navController = rememberNavController()
    Scaffold(modifier = Modifier.fillMaxSize(), containerColor = Color.Transparent) { innerPadding ->
        AuthNavHost(
            navController = navController,
            modifier = Modifier.padding(innerPadding)
        )
    }
}

@Composable
private fun SignedInApp(reminderTarget: ReminderTarget?, onReminderTargetHandled: () -> Unit) {
    val householdViewModel: HouseholdViewModel = viewModel(factory = HouseholdViewModel.Factory)
    val household by householdViewModel.uiState.collectAsStateWithLifecycle()

    // Decide the first screen once, as soon as the household is known: no
    // household goes to setup, otherwise the Fridge.
    var startRoute by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(household) {
        if (startRoute == null) {
            startRoute = when (household) {
                HouseholdUiState.Loading -> null
                HouseholdUiState.None -> HouseholdRoutes.SETUP
                is HouseholdUiState.Present -> Destination.start.route
            }
        }
    }

    ItemSyncEffect(household)

    val start = startRoute
    if (start == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    } else {
        MainShell(householdViewModel, start, reminderTarget, onReminderTargetHandled)
    }
}

/**
 * Keeps items and household activity in step with the household's Firestore
 * data while the user is signed in and in a household. Signing out or leaving
 * removes this from the composition, which stops the sync.
 */
@Composable
private fun ItemSyncEffect(household: HouseholdUiState) {
    val context = LocalContext.current.applicationContext
    val householdId = (household as? HouseholdUiState.Present)?.household?.id
    DisposableEffect(householdId) {
        val itemSync = householdId?.let { id -> ItemSync.create(context).also { it.start(id) } }
        val activitySync = householdId?.let { id -> ActivitySync.create(context).also { it.start(id) } }
        onDispose {
            itemSync?.stop()
            activitySync?.stop()
        }
    }
}

@Composable
private fun MainShell(
    householdViewModel: HouseholdViewModel,
    startRoute: String,
    reminderTarget: ReminderTarget?,
    onReminderTargetHandled: () -> Unit
) {
    val navController = rememberNavController()

    // Tapping a reminder (AC-19): the item's detail screen, or the Fridge tab for several items.
    // The Fridge sits under the detail screen, so Back from it lands on the Fridge. This runs
    // after the NavHost below is composed, so it also works when the app was closed.
    LaunchedEffect(reminderTarget) {
        val target = reminderTarget ?: return@LaunchedEffect
        navController.navigate(Destination.Fridge.route) {
            // A clean stack: the start destination may be household setup, not a tab.
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
        if (target is ReminderTarget.Item) navController.navigate(ItemRoutes.detail(target.id))
        onReminderTargetHandled()
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val current = Destination.fromRoute(backStackEntry?.destination?.route)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            // Setup and invite screens aren't tabs, so they hide the bar.
            if (current != null) {
                FridgeLensBottomBar(
                    current = current,
                    onSelect = { destination ->
                        navController.navigate(destination.route) {
                            // Keep one copy of each tab on the back stack and
                            // remember its state when switching, like a normal tabbed app.
                            popUpTo(Destination.start.route) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        FridgeLensNavHost(
            navController = navController,
            householdViewModel = householdViewModel,
            startDestination = startRoute,
            modifier = Modifier.padding(innerPadding)
        )
    }

    // Over every screen: two phones saved different versions of one item (AC-43).
    ItemConflictHost()
}
