package com.example.jayalakshmi.presentation.home

import android.widget.Toast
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
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Menu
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.BurgundyDark
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.SoftBeige
import com.example.jayalakshmi.ui.theme.WarmGrey
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class Stat(val label: String, val value: String, val caption: String)

private val INDIA: Locale = Locale.Builder().setLanguage("en").setRegion("IN").build()
private fun inr(v: Long): String = "₹" + NumberFormat.getNumberInstance(INDIA).format(v)
private fun num(v: Int): String = NumberFormat.getNumberInstance(INDIA).format(v)

@Composable
fun HomeScreen(
    name: String,
    onMenuClick: () -> Unit,
    onOpenOtherProduction: (() -> Unit)? = null,
    onOpenCalculations: (() -> Unit)? = null,
    vm: HomeViewModel = viewModel()
) {
    val o by vm.overview.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(20_000)
            val now = LocalDate.now()
            if (now != today) today = now
        }
    }
    val todayText = today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH))

    val stats = listOf(
        Stat("Sarees Produced", num(o.producedToday), "Today"),
        Stat("Saree Designs", num(o.designs), "In catalogue"),
        Stat("At Polishing", num(o.atPolishing), "Sarees at the shop"),
        Stat("Ready for Collection", num(o.readyForCollection), "Sarees ready"),
        Stat("Material Expenses", inr(o.materialExpenseToday), "Today"),
        Stat("Material Dues", inr(o.materialDues), "Outstanding"),
        Stat("Polishing Expenses", inr(o.polishingExpenseToday), "Today"),
        Stat("Polishing Dues", inr(o.polishingDues), "Outstanding")
    )

    fun soon() {
        Toast.makeText(context, "Coming in the next step", Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ivory)
            .verticalScroll(rememberScrollState())
    ) {
        DashboardHeader(today = todayText, name = name, onMenuClick = onMenuClick)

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
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    shadowElevation = 4.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Today's production",
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = Burgundy
                                )
                                Text("All 6 looms together", fontSize = 13.sp, color = WarmGrey)
                            }
                            Text(
                                num(o.producedToday),
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 34.sp,
                                color = AntiqueGold
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        o.producedTodayByLoom.withIndex().toList().chunked(3).forEach { rowLooms ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowLooms.forEach { (i, v) ->
                                    LoomCard("Loom ${i + 1}", num(v), Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        Reveal(450) {
            Column {
                SectionTitle("Records & Calculations")
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ToolTile(
                        title = "Other Production",
                        subtitle = "Outside looms, weekly",
                        icon = Icons.Default.DateRange,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenOtherProduction?.invoke() ?: soon() }
                    )
                    ToolTile(
                        title = "Calculations",
                        subtitle = "Loom-wise totals",
                        icon = Icons.Default.Create,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenCalculations?.invoke() ?: soon() }
                    )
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
                fontSize = 24.sp,
                color = Burgundy,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(stat.label, fontSize = 13.sp, color = Charcoal, fontWeight = FontWeight.Medium)
            Text(stat.caption, fontSize = 11.sp, color = WarmGrey)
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
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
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
private fun ToolTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier.size(46.dp).clip(CircleShape).background(SoftBeige),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Burgundy, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                title,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Burgundy
            )
            Text(subtitle, fontSize = 12.sp, color = WarmGrey)
        }
    }
}