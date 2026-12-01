package com.example.jayalakshmi.presentation.production

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.data.LoomEntry
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.WarmGrey
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val shortDate: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

fun LazyListScope.historyItems(
    history: List<LoomEntry>,
    filterLoom: Int?,
    filterFrom: LocalDate?,
    filterTo: LocalDate?,
    onFilterLoom: (Int?) -> Unit,
    onFilterRange: (LocalDate?, LocalDate?) -> Unit,
    onClear: () -> Unit,
    onEdit: (LoomEntry) -> Unit
) {
    item {
        HistoryFilters(
            filterLoom = filterLoom,
            filterFrom = filterFrom,
            filterTo = filterTo,
            onFilterLoom = onFilterLoom,
            onFilterRange = onFilterRange,
            onClear = onClear
        )
    }

    if (history.isEmpty()) {
        item {
            Text(
                "No entries found.",
                color = WarmGrey,
                fontSize = 14.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }

    items(history, key = { it.id }) { entry ->
        HistoryRow(entry = entry, onEdit = onEdit)
    }
}

@Composable
private fun HistoryFilters(
    filterLoom: Int?,
    filterFrom: LocalDate?,
    filterTo: LocalDate?,
    onFilterLoom: (Int?) -> Unit,
    onFilterRange: (LocalDate?, LocalDate?) -> Unit,
    onClear: () -> Unit
) {
    var showFrom by remember { mutableStateOf(false) }
    var showTo by remember { mutableStateOf(false) }
    val anyFilter = filterLoom != null || filterFrom != null || filterTo != null

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "Production history",
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = Burgundy
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filterLoom == null,
                onClick = { onFilterLoom(null) },
                label = { Text("All looms") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Burgundy,
                    selectedLabelColor = Ivory
                )
            )
            for (n in 1..LoomEntry.LOOM_COUNT) {
                FilterChip(
                    selected = filterLoom == n,
                    onClick = { onFilterLoom(n) },
                    label = { Text("Loom $n") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Burgundy,
                        selectedLabelColor = Ivory
                    )
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { showFrom = true },
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    filterFrom?.format(shortDate) ?: "From date",
                    color = Burgundy,
                    fontSize = 13.sp
                )
            }
            OutlinedButton(
                onClick = { showTo = true },
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    filterTo?.format(shortDate) ?: "To date",
                    color = Burgundy,
                    fontSize = 13.sp
                )
            }
            if (anyFilter) {
                TextButton(onClick = onClear) {
                    Text("Clear", color = WarmGrey)
                }
            }
        }
    }

    if (showFrom) {
        PickDateDialog(
            initial = filterFrom,
            onPicked = { onFilterRange(it, filterTo) },
            onDismiss = { showFrom = false }
        )
    }
    if (showTo) {
        PickDateDialog(
            initial = filterTo,
            onPicked = { onFilterRange(filterFrom, it) },
            onDismiss = { showTo = false }
        )
    }
}

@Composable
private fun HistoryRow(
    entry: LoomEntry,
    onEdit: (LoomEntry) -> Unit
) {
    val dateText = runCatching {
        LocalDate.parse(entry.date).format(entryDateFormat)
    }.getOrDefault(entry.date)

    Surface(
        onClick = { onEdit(entry) },
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    dateText,
                    color = Charcoal,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Loom ${entry.loomNumber}  •  by ${entry.updatedBy}",
                    color = WarmGrey,
                    fontSize = 12.sp
                )
            }
            Text(
                "${entry.sarees}",
                color = Burgundy,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                fontFamily = FontFamily.Serif
            )
            Spacer(Modifier.padding(start = 10.dp))
            Icon(
                Icons.Default.Edit,
                contentDescription = "Edit",
                tint = WarmGrey
            )
        }
    }
}

