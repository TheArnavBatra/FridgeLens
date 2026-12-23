package com.cs407.fridgelens.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.cs407.fridgelens.ui.screens.additem.AddItemViewModel
import com.cs407.fridgelens.ui.screens.additem.ConfirmItemScreen
import com.cs407.fridgelens.ui.screens.additem.EditItemScreen
import com.cs407.fridgelens.ui.screens.additem.ManualEntryScreen
import com.cs407.fridgelens.ui.screens.additem.WhichDateScreen
import com.cs407.fridgelens.ui.screens.fridge.FridgeScreen
import com.cs407.fridgelens.ui.screens.household.HouseholdScreen
import com.cs407.fridgelens.ui.screens.household.HouseholdSetupScreen
import com.cs407.fridgelens.ui.screens.household.HouseholdSetupViewModel
import com.cs407.fridgelens.ui.screens.household.HouseholdUiState
import com.cs407.fridgelens.ui.screens.household.HouseholdViewModel
import com.cs407.fridgelens.ui.screens.household.InviteRoommatesScreen
import com.cs407.fridgelens.ui.screens.insights.InsightsScreen
import com.cs407.fridgelens.ui.screens.itemdetail.ItemAction
import com.cs407.fridgelens.ui.screens.itemdetail.ItemDetailScreen
import com.cs407.fridgelens.ui.screens.scan.ScanScreen
import com.cs407.fridgelens.ui.screens.settings.SettingsScreen

@Composable
fun FridgeLensNavHost(
    navController: NavHostController,
    householdViewModel: HouseholdViewModel,
    startDestination: String,
    modifier: Modifier = Modifier
) {
    // One draft item shared by the Which date?, Confirm item and Manual entry screens.
    val addItemViewModel: AddItemViewModel = viewModel(factory = AddItemViewModel.Factory)
    val backToFridge: () -> Unit = {
        // Drop the add-item screens and the scan behind them, and land on the Fridge tab.
        navController.navigate(Destination.Fridge.route) {
            popUpTo(Destination.Fridge.route)
            launchSingleTop = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(Destination.Fridge.route) { entry ->
            // A change made on the detail screen comes back here to be confirmed.
            val savedState = entry.savedStateHandle
            val itemAction by savedState.getStateFlow<ItemAction?>(ItemRoutes.RESULT_ACTION, null)
                .collectAsStateWithLifecycle()
            FridgeScreen(
                itemAction = itemAction,
                onItemActionShown = { savedState[ItemRoutes.RESULT_ACTION] = null },
                onScanClick = { navController.navigate(Destination.Scan.route) },
                onAddManuallyClick = {
                    addItemViewModel.startManual()
                    navController.navigate(ItemRoutes.MANUAL)
                },
                onItemClick = { id -> navController.navigate(ItemRoutes.detail(id)) }
            )
        }
        composable(Destination.Household.route) {
            HouseholdScreen(
                viewModel = householdViewModel,
                onInviteClick = { navController.navigate(HouseholdRoutes.INVITE) },
                onSetupClick = { navController.navigate(HouseholdRoutes.SETUP) },
                // After leaving (AC-41). Back returns to this tab, which then offers the same setup.
                onLeft = { navController.navigate(HouseholdRoutes.SETUP) { launchSingleTop = true } }
            )
        }
        composable(Destination.Scan.route) {
            ScanScreen(
                onContinue = { recognized, dates ->
                    addItemViewModel.startFromScan(recognized, dates)
                    // Several dates on the label means the user picks one first.
                    navController.navigate(
                        if (dates.size > 1) ItemRoutes.WHICH_DATE else ItemRoutes.CONFIRM
                    )
                },
                onEnterManually = {
                    addItemViewModel.startManual()
                    navController.navigate(ItemRoutes.MANUAL)
                }
            )
        }
        composable(Destination.Insights.route) {
            InsightsScreen(
                onOpenFridge = {
                    // Same as tapping the Fridge tab, so the bottom bar stays in step.
                    navController.navigate(Destination.Fridge.route) {
                        popUpTo(Destination.start.route) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
        composable(Destination.Settings.route) { SettingsScreen() }

        composable(
            route = ItemRoutes.DETAIL,
            arguments = listOf(navArgument(ItemRoutes.ARG_ITEM_ID) { type = NavType.StringType })
        ) { entry ->
            val itemId = entry.arguments?.getString(ItemRoutes.ARG_ITEM_ID)
            if (itemId != null) {
                ItemDetailScreen(
                    itemId = itemId,
                    onClose = { navController.popBackStack() },
                    onUpdated = { action ->
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set(ItemRoutes.RESULT_ACTION, action)
                        navController.popBackStack()
                    },
                    onEdit = { item ->
                        addItemViewModel.startEdit(item)
                        navController.navigate(ItemRoutes.EDIT)
                    }
                )
            }
        }
        composable(ItemRoutes.EDIT) {
            EditItemScreen(
                viewModel = addItemViewModel,
                // Back to the item's detail screen, which shows the new values.
                onSaved = { navController.popBackStack() },
                onCancel = { navController.popBackStack() }
            )
        }

        composable(ItemRoutes.WHICH_DATE) {
            WhichDateScreen(
                viewModel = addItemViewModel,
                onPicked = { navController.navigate(ItemRoutes.CONFIRM) }
            )
        }
        composable(ItemRoutes.CONFIRM) {
            ConfirmItemScreen(
                viewModel = addItemViewModel,
                onSaved = backToFridge,
                onCancel = { navController.popBackStack() }
            )
        }
        composable(ItemRoutes.MANUAL) {
            ManualEntryScreen(
                viewModel = addItemViewModel,
                onSaved = backToFridge,
                onCancel = { navController.popBackStack() }
            )
        }

        composable(HouseholdRoutes.SETUP) {
            HouseholdSetupScreen(
                onHouseholdReady = { navController.navigate(HouseholdRoutes.INVITE) }
            )
        }
        composable(HouseholdRoutes.INVITE) { entry ->
            // Reached from setup: show the household that was just created or
            // joined. Reached from the Household tab: show the current household.
            val setupEntry = remember(entry) {
                runCatching { navController.getBackStackEntry(HouseholdRoutes.SETUP) }.getOrNull()
            }
            val justJoined = setupEntry
                ?.let {
                    viewModel<HouseholdSetupViewModel>(it, factory = HouseholdSetupViewModel.Factory)
                        .uiState.collectAsStateWithLifecycle().value.household
                }
            val current = (householdViewModel.uiState.collectAsStateWithLifecycle().value as? HouseholdUiState.Present)
                ?.household
            val household = justJoined ?: current
            if (household != null) {
                InviteRoommatesScreen(
                    household = household,
                    onContinue = {
                        // Land on the Fridge tab with a clean back stack: setup may be the
                        // start destination, so clear everything rather than pop to a tab.
                        navController.navigate(Destination.Fridge.route) {
                            popUpTo(navController.graph.id) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    }
}
