package com.cadence.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadence.app.data.CalendarItemEntity
import com.cadence.app.data.Priority
import com.cadence.app.ui.CadenceUiState
import com.cadence.app.ui.theme.CadenceColors
import java.time.LocalDate

@Composable
fun SearchOverlay(
    uiState: CadenceUiState,
    onQueryChange: (String) -> Unit,
    onToggleCategory: (Long) -> Unit,
    onTogglePriority: (Priority) -> Unit,
    onClose: () -> Unit,
    onToggleComplete: (Long, LocalDate, Boolean) -> Unit,
    onEditItem: (CalendarItemEntity) -> Unit
) {
    val results = uiState.searchResults()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CadenceColors.Canvas)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Search events, assignments, notes...", color = CadenceColors.TextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = CadenceColors.TextSecondary) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CadenceColors.AccentIndigo,
                    unfocusedBorderColor = CadenceColors.BorderSubtle,
                    focusedTextColor = CadenceColors.TextPrimary,
                    unfocusedTextColor = CadenceColors.TextPrimary
                )
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close search", tint = CadenceColors.TextPrimary)
            }
        }

        // Priority & Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Priority.entries.forEach { prio ->
                FilterChip(
                    selected = uiState.searchPriority == prio,
                    onClick = { onTogglePriority(prio) },
                    label = { Text(prio.label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CadenceColors.AccentIndigo,
                        selectedLabelColor = CadenceColors.Canvas,
                        containerColor = CadenceColors.SurfaceCard,
                        labelColor = CadenceColors.TextSecondary
                    )
                )
            }
            uiState.categories.forEach { cat ->
                FilterChip(
                    selected = uiState.searchCategoryId == cat.id,
                    onClick = { onToggleCategory(cat.id) },
                    label = { Text(cat.name, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CadenceColors.AccentIndigo,
                        selectedLabelColor = CadenceColors.Canvas,
                        containerColor = CadenceColors.SurfaceCard,
                        labelColor = CadenceColors.TextSecondary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (results.isEmpty()) {
            Text(
                text = "No matching items.",
                color = CadenceColors.TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 24.dp)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(results, key = { "srch_${it.item.id}" }) { resolved ->
                    CadenceItemCard(
                        resolved = resolved,
                        showDateBadge = true,
                        onToggleComplete = {
                            onToggleComplete(resolved.item.id, resolved.occurrenceDate, resolved.isCompleted)
                        },
                        onClick = { onEditItem(resolved.item) }
                    )
                }
            }
        }
    }
}
