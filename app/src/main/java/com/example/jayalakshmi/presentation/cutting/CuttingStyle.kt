@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.jayalakshmi.presentation.cutting

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

// Cutting uses its own colours for Total / Paid / Due (different from Raw Materials)
internal val CutTotalText = Color(0xFF3949AB)
internal val CutTotalTint = Color(0xFFE6E9F8)
internal val CutPaidText = Color(0xFF00796B)
internal val CutPaidTint = Color(0xFFDDF3F0)
internal val CutDueText = Color(0xFFC0392B)
internal val CutDueTint = Color(0xFFFBE4E1)
internal val CutBorder = Color(0xFFE6DAC6)
internal val CutSerif = FontFamily.Serif

private val monthTitleFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

fun YearMonth.title(): String = format(monthTitleFmt)

/** Burgundy banner with rounded bottom corners (same as Raw Materials). */
@Composable
fun CutHeader(title: String, subtitle: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Brush.verticalGradient(listOf(Burgundy, BurgundyDark)))
    ) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 22.dp, vertical = 24.dp)
        ) {
            Text(
                title,
                fontFamily = CutSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = Ivory
            )
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                color = AntiqueGold,
                fontSize = 12.sp,
                letterSpacing = 1.sp
            )
        }
    }
}

/** Top bar used on the full-screen Add / Edit / Detail pages. */
@Composable
fun CutTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Burgundy)
        }
        Text(
            title,
            fontFamily = CutSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = Burgundy
        )
    }
}

@Composable
fun CutPill(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Burgundy else SoftBeige)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (selected) Ivory else Charcoal,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun CutCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 4.dp
        ) { Column(content = content) }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 4.dp
        ) { Column(content = content) }
    }
}

@Composable
fun RowScope.CutStatCard(label: String, value: String, color: Color, tint: Color) {
    Surface(
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(18.dp),
        color = tint,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
            Text(label, color = WarmGrey, fontSize = 11.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                fontFamily = CutSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CutStatusPill(entry: CuttingEntry) {
    val paid = entry.isPaid
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (paid) CutPaidTint else CutDueTint)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            if (paid) "Paid" else "Balance Pending",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (paid) CutPaidText else CutDueText
        )
    }
}

@Composable
fun CutFieldLabel(text: String) {
    Text(text, fontSize = 12.sp, color = WarmGrey)
}

@Composable
fun CutField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    readOnly: Boolean = false,
    prefix: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        prefix = if (prefix != null) ({ Text(prefix) }) else null,
        singleLine = true,
        readOnly = readOnly,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedBorderColor = Burgundy,
            unfocusedBorderColor = CutBorder,
            focusedLabelColor = Burgundy,
            unfocusedLabelColor = WarmGrey,
            cursorColor = Burgundy
        ),
        modifier = modifier.fillMaxWidth()
    )
}

/** "‹   December 2026   ›" row used inside the Monthly cards. */
@Composable
fun CutMonthNav(month: YearMonth, onChange: (YearMonth) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onChange(month.minusMonths(1)) }) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Previous month",
                tint = Burgundy
            )
        }
        Text(
            month.title(),
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            color = Burgundy,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = { onChange(month.plusMonths(1)) }) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Next month",
                tint = Burgundy
            )
        }
    }
}

@Composable
fun CutLabelValue(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = WarmGrey)
        Text(
            value,
            fontSize = 13.sp,
            color = Charcoal,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

@Composable
fun RowScope.CutAmountCol(label: String, value: String, color: Color) {
    Column(modifier = Modifier.weight(1f)) {
        Text(label, color = WarmGrey, fontSize = 11.sp)
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            fontFamily = CutSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = color,
            maxLines = 1
        )
    }
}