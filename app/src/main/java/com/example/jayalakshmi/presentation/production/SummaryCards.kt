package com.example.jayalakshmi.presentation.production

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.SoftBeige
import com.example.jayalakshmi.ui.theme.WarmGrey

@Composable
fun SummaryCard(
    title: String,
    range: String,
    totals: List<Int>,
    canGoNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        title,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Burgundy
                    )
                    Text(range, fontSize = 13.sp, color = WarmGrey)
                }
                IconButton(onClick = onPrev) {
                    Icon(Icons.Default.ChevronLeft, "Previous", tint = Burgundy)
                }
                IconButton(onClick = onNext, enabled = canGoNext) {
                    Icon(
                        Icons.Default.ChevronRight,
                        "Next",
                        tint = if (canGoNext) Burgundy else WarmGrey.copy(alpha = 0.4f)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = SoftBeige)

            totals.forEachIndexed { i, value ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Loom ${i + 1}", color = Charcoal, fontSize = 15.sp)
                    Text(
                        "%,d".format(value),
                        color = Charcoal,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
                HorizontalDivider(color = SoftBeige)
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SoftBeige)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Total",
                    color = Burgundy,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    "%,d".format(totals.sum()),
                    color = Burgundy,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )

            }
        }
    }
}

