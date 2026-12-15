package com.cadence.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cadence.app.data.CalendarItemEntity
import com.cadence.app.notifications.NotificationScheduler
import com.cadence.app.ui.*
import com.cadence.app.ui.theme.*

private enum class ActiveScreen { HOME, EDITOR, SEARCH, SETTINGS }

class MainActivity : ComponentActivity() {
    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationScheduler.ensureChannel(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            CadenceTheme {
                CadenceApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CadenceApp(vm: CadenceViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    var activeTab by remember { mutableIntStateOf(0) }
    var activeScreen by remember { mutableStateOf(ActiveScreen.HOME) }
    var editingItem by remember { mutableStateOf<CalendarItemEntity?>(null) }

    when (activeScreen) {
        ActiveScreen.EDITOR -> {
            ItemEditorScreen(
                existingItem = editingItem,
                defaultDate = state.selectedDate,
                tags = state.tags,
                onQuickCreateTag = { name, color -> vm.saveTag(name, color) },
                onSave = { vm.saveItem(it) },
                onDelete = editingItem?.let { item -> { vm.deleteItem(item) } },
                onClose = { editingItem = null; activeScreen = ActiveScreen.HOME }
            )
        }
        ActiveScreen.SEARCH -> {
            SearchScreen(
                state = state,
                onQueryChange = vm::setSearchQuery,
                onSelectTag = vm::setSearchTagFilter,
                onSelectPriority = vm::setSearchPriorityFilter,
                onToggleDone = vm::toggleCompletion,
                onEditItem = { item -> editingItem = item; activeScreen = ActiveScreen.EDITOR },
                onClose = { activeScreen = ActiveScreen.HOME }
            )
        }
        ActiveScreen.SETTINGS -> {
            SettingsScreen(
                state = state,
                vm = vm,
                onClose = { activeScreen = ActiveScreen.HOME }
            )
        }
        ActiveScreen.HOME -> {
            Scaffold(
                containerColor = ObsidianBg,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = ChromeSurface),
                        title = {
                            Text(
                                text = if (activeTab == 0) "Cadence" else "Reminders",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        actions = {
                            if (activeTab == 0) {
                                IconButton(onClick = vm::toggleCalendarMode) {
                                    Icon(
                                        imageVector = if (state.isDailyView) Icons.Rounded.CalendarMonth else Icons.Rounded.ViewAgenda,
                                        contentDescription = "Switch Month/Day",
                                        tint = TealAccent
                                    )
                                }
                            }
                            IconButton(onClick = { activeScreen = ActiveScreen.SEARCH }) {
                                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = TextPrimary)
                            }
                            IconButton(onClick = { activeScreen = ActiveScreen.SETTINGS }) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = TextPrimary)
                            }
                        }
                    )
                },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = { editingItem = null; activeScreen = ActiveScreen.EDITOR },
                        containerColor = TealAccent,
                        contentColor = Color(0xFF06201D)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add Item")
                    }
                },
                bottomBar = {
                    NavigationBar(containerColor = ChromeSurface) {
                        NavigationBarItem(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            icon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = "Calendar") },
                            label = { Text("Calendar") }
                        )
                        NavigationBarItem(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            icon = { Icon(Icons.Rounded.NotificationsActive, contentDescription = "Reminders") },
                            label = { Text("Reminders") }
                        )
                    }
                }
            ) { pad ->
                Box(modifier = Modifier.padding(pad)) {
                    if (activeTab == 0) {
                        CalendarTabScreen(
                            state = state,
                            onSelectDay = vm::selectDateAndOpenDay,
                            onChangeDate = vm::selectDate,
                            onToggleHoliday = vm::toggleDateHoliday,
                            onToggleDone = vm::toggleCompletion,
                            onEditItem = { item -> editingItem = item; activeScreen = ActiveScreen.EDITOR }
                        )
                    } else {
                        RemindersTabScreen(
                            state = state,
                            onToggleDone = vm::toggleCompletion,
                            onEditItem = { item -> editingItem = item; activeScreen = ActiveScreen.EDITOR }
                        )
                    }
                }
            }
        }
    }
}