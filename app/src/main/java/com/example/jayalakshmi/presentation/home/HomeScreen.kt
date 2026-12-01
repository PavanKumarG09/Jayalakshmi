package com.example.jayalakshmi.presentation.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.BurgundyDark
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.SoftBeige
import com.example.jayalakshmi.ui.theme.WarmGrey
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private data class Stat(val label: String, val value: String)
private data class Quick(val label: String, val icon: ImageVector, val tab: Int)

@Composable
fun HomeScreen(name: String, onNavigate: (Int) -> Unit, onMenuClick: () -> Unit) {
    val today = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH))
    }
    val stats = listOf(
        Stat("Sarees Produced", "0"), Stat("Saree Designs", "0"),
        Stat("At Polishing", "0"), Stat("Ready for Collection", "0"),
        Stat("Material Expenses", "₹0"), Stat("Material Dues", "₹0"),
        Stat("Polishing Expenses", "₹0"), Stat("Polishing Dues", "₹0")
    )
    val quick = listOf(
        Quick("Production", Icons.Default.Build, 1),
        Quick("Polishing", Icons.Default.Star, 2),
        Quick("Sarees", Icons.Default.Favorite, 3),
        Quick("Materials", Icons.Default.ShoppingCart, 4)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ivory)
            .verticalScroll(rememberScrollState())
    ) {
        DashboardHeader(today = today, name = name, onMenuClick = onMenuClick)

        Spacer(Modifier.height(22.dp))

        Reveal(150) {
            Column {
                SectionTitle("Business Overview")
                stats.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { StatCard(it, Modifier.weight(1f)) }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        Reveal(300) {
            Column {
                SectionTitle("Loom Production")
                (1..6).toList().chunked(3).forEach { rowLooms ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowLooms.forEach { n -> LoomCard("Loom $n", "0", Modifier.weight(1f)) }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        Reveal(450) {
            Column {
                SectionTitle("Quick Actions")
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    quick.forEach { q -> QuickAction(q) { onNavigate(q.tab) } }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        Reveal(600) {
            Column {
                SectionTitle("Recent Activity")
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.width(28.dp).height(3.dp)
                                .clip(RoundedCornerShape(2.dp)).background(AntiqueGold)
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "No activity yet",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = Burgundy
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Actions by Pavan, Charan and Anitha will appear here.",
                            color = WarmGrey,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun Reveal(delayMs: Int, content: @Composable () -> Unit) {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        show = true
    }
    AnimatedVisibility(
        visible = show,
        enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 6 }
    ) {
        content()
    }
}

@Composable
private fun DashboardHeader(today: String, name: String, onMenuClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Brush.verticalGradient(listOf(Burgundy, BurgundyDark)))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val step = 38.dp.toPx()
            val r = 6.dp.toPx()
            var y = step / 2
            var row = 0
            while (y < size.height) {
                var x = step / 2 + if (row % 2 == 0) 0f else step / 2
                while (x < size.width) {
                    val p = Path().apply {
                        moveTo(x, y - r)
                        lineTo(x + r, y)
                        lineTo(x, y + r)
                        lineTo(x - r, y)
                        close()
                    }
                    drawPath(p, AntiqueGold.copy(alpha = 0.09f))
                    x += step
                }
                y += step / 2
                row++
            }
        }

        Row(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 26.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    today.uppercase(),
                    color = Color(0xFFE8CD94),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Welcome back",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    color = Ivory
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (name.isBlank()) " " else name,
                    color = Ivory.copy(alpha = 0.9f),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, AntiqueGold, CircleShape)
                    .clickable { onMenuClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Menu,
                    contentDescription = "Menu",
                    tint = AntiqueGold,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        color = Charcoal,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun StatCard(stat: Stat, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier.width(22.dp).height(3.dp)
                    .clip(RoundedCornerShape(2.dp)).background(AntiqueGold)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                stat.value,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                color = Burgundy
            )
            Spacer(Modifier.height(2.dp))
            Text(stat.label, fontSize = 12.sp, color = WarmGrey)
        }
    }
}

@Composable
private fun LoomCard(name: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = SoftBeige
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Charcoal)
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = Burgundy
            )
            Text("sarees", fontSize = 10.sp, color = WarmGrey)
        }
    }
}

@Composable
private fun QuickAction(q: Quick, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(58.dp).clip(CircleShape).background(SoftBeige),
            contentAlignment = Alignment.Center
        ) {
            Icon(q.icon, contentDescription = q.label, tint = Burgundy, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(q.label, fontSize = 12.sp, color = Charcoal, fontWeight = FontWeight.Medium)
    }
}