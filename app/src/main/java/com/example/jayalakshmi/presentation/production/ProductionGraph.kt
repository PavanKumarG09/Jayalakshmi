package com.example.jayalakshmi.presentation.production

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.data.LoomEntry
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.SoftBeige
import com.example.jayalakshmi.ui.theme.StatusPaid
import com.example.jayalakshmi.ui.theme.StatusPending
import com.example.jayalakshmi.ui.theme.WarmGrey

@Composable
fun ProductionGraph(
    selectedLoom: Int,
    points: List<WeekPoint>,
    onSelectLoom: (Int) -> Unit,
    loomCount: Int = LoomEntry.LOOM_COUNT
) {
    val current = points.last().total
    val previous = points[points.size - 2].total
    val diff = current - previous
    val maxValue = maxOf(points.maxOf { it.total }, 1)

    val message: String
    val tone: Color
    val icon: ImageVector
    when {
        diff > 0 -> {
            message = "Increased by $diff sarees"
            tone = StatusPaid
            icon = Icons.Default.TrendingUp
        }
        diff < 0 -> {
            message = "Decreased by ${-diff} sarees"
            tone = StatusPending
            icon = Icons.Default.TrendingDown
        }
        else -> {
            message = "No change"
            tone = WarmGrey
            icon = Icons.Default.TrendingFlat
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {

            Text(
                "Weekly comparison",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Burgundy
            )
            Text(
                "Pick a loom to see its last 6 weeks",
                fontSize = 13.sp,
                color = WarmGrey
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (n in 1..loomCount) {
                    FilterChip(
                        selected = selectedLoom == n,
                        onClick = { onSelectLoom(n) },
                        label = { Text("Loom $n") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Burgundy,
                            selectedLabelColor = Ivory
                        )
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(tone.copy(alpha = 0.12f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, tint = tone)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        message,
                        color = tone,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        "Previous week: $previous  •  This week: $current",
                        color = Charcoal,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                points.forEachIndexed { i, p ->
                    val isCurrent = i == points.lastIndex
                    val isPrevious = i == points.lastIndex - 1
                    val barColor = when {
                        isCurrent -> Burgundy
                        isPrevious -> AntiqueGold
                        else -> SoftBeige
                    }
                    val target = (140f * p.total / maxValue).dp
                    val animated by animateDpAsState(
                        targetValue = target,
                        animationSpec = tween(500),
                        label = "bar"
                    )
                    val barHeight = if (animated < 4.dp) 4.dp else animated

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            p.total.toString(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Charcoal
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barHeight)
                                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                                .background(barColor)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            p.label,
                            fontSize = 10.sp,
                            color = WarmGrey,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                "Burgundy = selected week, Gold = week before. Labels show each week's Monday.",
                fontSize = 11.sp,
                color = WarmGrey
            )
        }
    }
}