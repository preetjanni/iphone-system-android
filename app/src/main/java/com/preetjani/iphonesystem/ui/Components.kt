package com.preetjani.iphonesystem.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Squircle app-icon tile drawn by us in iOS style (gradient + white glyph). */
@Composable
fun IOSIconTile(
    glyph: ImageVector,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    size: Dp = 60.dp,
    glyphColor: Color = Color.White,
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(2.dp, RoundedCornerShape(size * 0.225f))
            .clip(RoundedCornerShape(size * 0.225f))
            .background(Brush.verticalGradient(colors)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(glyph, contentDescription = null, tint = glyphColor, modifier = Modifier.size(size * 0.55f))
    }
}

/** Icon + label as on the iPhone home screen. */
@Composable
fun IOSAppIcon(
    label: String,
    modifier: Modifier = Modifier,
    labelColor: Color = Color.White,
    icon: @Composable () -> Unit,
) {
    Column(modifier = modifier.width(76.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        icon()
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            color = labelColor,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/** Glass material: translucent fill + light border (see THEME.md). */
fun Modifier.glass(radius: Dp = 24.dp): Modifier = this
    .clip(RoundedCornerShape(radius))
    .background(IOS.GlassLight)

@Composable
fun GlassPanel(modifier: Modifier = Modifier, radius: Dp = 24.dp, content: @Composable () -> Unit) {
    Box(modifier = modifier.glass(radius)) { content() }
}

/** iOS large-title header with optional back chevron. */
@Composable
fun IOSHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = IOS.Blue,
                modifier = Modifier.size(28.dp).clickable { onBack() },
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(title, style = MaterialTheme.typography.displayLarge, modifier = Modifier.weight(1f))
        if (trailing != null) trailing()
    }
}

/** iOS grouped-list section card. */
@Composable
fun IOSGroup(
    modifier: Modifier = Modifier,
    header: String? = null,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        if (header != null) {
            Text(
                header.uppercase(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 6.dp),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface),
        ) { content() }
    }
}

@Composable
fun IOSRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 16.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
    )
}

/** iOS settings-style row. Every row must do a real action. */
@Composable
fun IOSRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    icon: ImageVector? = null,
    iconColors: List<Color> = listOf(IOS.Blue, IOS.Indigo),
    showChevron: Boolean = true,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            IOSIconTile(icon, iconColors, size = 30.dp)
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (value != null) {
            Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (showChevron && onClick != null) {
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = IOS.Gray3)
        }
    }
}

@Composable
fun IOSSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconColors: List<Color> = listOf(IOS.Green, Color(0xFF248A3D)),
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            IOSIconTile(icon, iconColors, size = 30.dp)
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = IOS.Green,
                checkedThumbColor = Color.White,
                uncheckedTrackColor = IOS.Gray5,
                uncheckedThumbColor = Color.White,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

/** Honest empty state (never fake data). */
@Composable
fun IOSEmptyState(title: String, message: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Real battery glyph with fill level. */
@Composable
fun BatteryGlyph(percent: Int, charging: Boolean, modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier.size(width = 27.dp, height = 13.dp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = color.copy(alpha = 0.4f),
            topLeft = Offset(0f, 0f),
            size = androidx.compose.ui.geometry.Size(w - 4f, h),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f),
        )
        val fillW = (w - 10f) * (percent.coerceIn(0, 100) / 100f)
        drawRoundRect(
            color = if (charging) IOS.Green else if (percent <= 20) IOS.Red else color,
            topLeft = Offset(3f, 3f),
            size = androidx.compose.ui.geometry.Size(fillW, h - 6f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5f, 2.5f),
        )
        drawRoundRect(
            color = color.copy(alpha = 0.4f),
            topLeft = Offset(w - 2.5f, h * 0.32f),
            size = androidx.compose.ui.geometry.Size(2.5f, h * 0.36f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5f, 1.5f),
        )
    }
}

/** Real signal bars glyph (level 0..4). */
@Composable
fun SignalGlyph(level: Int, modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier.size(width = 18.dp, height = 12.dp)) {
        val barW = size.width / 7f
        for (i in 0 until 4) {
            val bh = size.height * (0.35f + 0.22f * i)
            drawRoundRect(
                color = if (i < level) color else color.copy(alpha = 0.3f),
                topLeft = Offset(i * barW * 1.8f, size.height - bh),
                size = androidx.compose.ui.geometry.Size(barW, bh),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5f, 1.5f),
            )
        }
    }
}
