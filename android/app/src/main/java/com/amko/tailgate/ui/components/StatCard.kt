package com.amko.tailgate.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amko.tailgate.ui.theme.CardWhite
import com.amko.tailgate.ui.theme.TextMain
import com.amko.tailgate.ui.theme.ThemeManager
import androidx.compose.ui.graphics.StrokeCap

@Composable
fun StatCard(label: String, value: String, progress: Float) {
    val distro by ThemeManager.currentDistro
    val primaryColor = ThemeManager.getPrimaryColor()
    val softColor = primaryColor.copy(alpha = 0.15f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = TextMain)
                Text(value, fontSize = 16.sp, color = primaryColor)
            }
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = primaryColor,
                trackColor = softColor,
                strokeCap=StrokeCap.Butt
            )
        }
    }
}