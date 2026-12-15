package com.cadence.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cadence.app.ui.BottomTab
import com.cadence.app.ui.CadenceViewModel
import com.cadence.app.ui.CalendarViewMode
import com.cadence.app.ui.components.ItemEditorSheet
import com.cadence.app.ui.components.SearchOverlay
import com.cadence.app.ui.screens.CalendarScreen
import com.cadence.app.ui.screens.ManageScreen
import com.cadence.app.ui.screens.RemindersScreen
import com.cadence.app.ui.theme.CadenceColors
import com.cadence.app.ui.theme.CadenceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val db = (application as CadenceApp).database

        setContent {
            CadenceTheme {
                val vm: CadenceViewModel = viewModel(factory = CadenceViewModel.Factory(db))
                CadenceRoot(vm = vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CadenceRoot(vm: CadenceViewModel) {
    val uiState by vm.uiState.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = CadenceColors.Canvas,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = CadenceColors.Canvas,
                        titleContentColor = CadenceColors.TextPrimary
                    ),
                    title = {
                        Text(
                            text = when (uiState.activeTab) {
                                BottomTab.CALENDAR -> "Cadence"
                                BottomTab.REMINDERS -> "Reminders"
                                BottomTab.MANAGE -> "Manage"
                            },
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    actions = {
                        if (uiState.activeTab == BottomTab.CALENDAR) {
                            IconButton(onClick = { vm.toggleCalendarViewMode() }) {
                                Icon(
                                    imageVector = if (uiState.calendarViewMode == CalendarViewMode.MONTH)
                                        Icons.Rounded.ViewDay else Icons.Rounded.CalendarMonth,
                                    contentDescription = "Switch Month/Day View",
                                    tint = CadenceColors.AccentIndigo
                                )
                            }
                        }
                        IconButton(onClick = { vm.setSearchOpen(true) }) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search",
                                tint = CadenceColors.TextPrimary
                            )
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = CadenceColors.SurfaceNav
                ) {
                    BottomTab.entries.forEach { tab ->
                        val icon = when (tab) {
                            BottomTab.CALENDAR -> Icons.Rounded.CalendarMonth
                            BottomTab.REMINDERS -> Icons.Rounded.NotificationsNone
                            BottomTab.MANAGE -> Icons.Rounded.Tune
                        }
                        NavigationBarItem(
                            selected = uiState.activeTab == tab,
                            onClick = { vm.selectTab(tab) },
                            icon = { Icon(icon, contentDescription = tab.label) },
                            label = { Text(tab.label, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = CadenceColors.AccentIndigo,
                                selectedTextColor = CadenceColors.AccentIndigo,
                                indicatorColor = CadenceColors.AccentIndigoDim,
                                unselectedIconColor = CadenceColors.TextSecondary,
                                unselectedTextColor = CadenceColors.TextSecondary
                            )
                        )
                    }
                }
            },
            floatingActionButton = {
                if (uiState.activeTab != BottomTab.MANAGE) {
                    FloatingActionButton(
                        onClick = { vm.openNewItemSheet() },
                        shape = CircleShape,
                        containerColor = CadenceColors.AccentIndigo,
                        contentColor = CadenceColors.Canvas
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add Item")
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (uiState.activeTab) {
                    BottomTab.CALENDAR -> CalendarScreen(
                        uiState = uiState,
                        onPrevMonth = { vm.changeMonth(-1) },
                        onNextMonth = { vm.changeMonth(1) },
                        onPrevDay = { vm.changeDay(-1) },
                        onNextDay = { vm.changeDay(1) },
                        onJumpToday = { vm.jumpToToday() },
                        onDayClickedInMonth = { vm.selectDateAndOpenDayView(it) },
                        onToggleComplete = { id, date, done -> vm.toggleCompletion(id, date, done) },
                        onEditItem = { vm.openEditItemSheet(it) }
                    )
                    BottomTab.REMINDERS -> RemindersScreen(
                        uiState = uiState,
                        onToggleComplete = { id, date, done -> vm.toggleCompletion(id, date, done) },
                        onEditItem = { vm.openEditItemSheet(it) }
                    )
                    BottomTab.MANAGE -> ManageScreen(
                        uiState = uiState,
                        onAddCategory = { name, hex -> vm.addCategory(name, hex) },
                        onToggleVisibility = { vm.toggleCategoryVisibility(it) },
                        onDeleteCategory = { vm.deleteCategory(it) }
                    )
                }
            }
        }

        if (uiState.isSearchOpen) {
            SearchOverlay(
                uiState = uiState,
                onQueryChange = { vm.updateSearchQuery(it) },
                onToggleCategory = { vm.toggleSearchCategory(it) },
                onTogglePriority = { vm.toggleSearchPriority(it) },
                onClose = { vm.setSearchOpen(false) },
                onToggleComplete = { id, date, done -> vm.toggleCompletion(id, date, done) },
                onEditItem = {
                    vm.setSearchOpen(false)
                    vm.openEditItemSheet(it)
                }
            )
        }

        if (uiState.isEditorOpen) {
            ItemEditorSheet(
                initialDate = uiState.selectedDate,
                editingItem = uiState.editingItem,
                categories = uiState.categories,
                onDismiss = { vm.closeItemSheet() },
                onDelete = { vm.deleteItem(it) },
                onSave = { id, title, notes, type, date, start, end, catId, prio, chk, rec, interval ->
                    vm.saveItem(id, title, notes, type, date, start, end, catId, prio, chk, rec, interval)
                }
            )
        }
    }
}
