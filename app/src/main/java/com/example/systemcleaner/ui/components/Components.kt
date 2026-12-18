package com.example.systemcleaner.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.systemcleaner.ui.theme.Accent
import com.example.systemcleaner.ui.theme.Bg
import com.example.systemcleaner.ui.theme.BlueAccent
import com.example.systemcleaner.ui.theme.Card
import com.example.systemcleaner.ui.theme.CardHigh
import com.example.systemcleaner.ui.theme.InkDark
import com.example.systemcleaner.ui.theme.Stroke
import com.example.systemcleaner.ui.theme.TextPrimary
import com.example.systemcleaner.ui.theme.TextSecondary
import com.example.systemcleaner.ui.theme.TextTertiary

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 14.dp, bottom = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Surface(
                shape = CircleShape,
                color = Card,
                border = BorderStroke(1.dp, Stroke),
                modifier = Modifier.size(42.dp).clip(CircleShape).clickable(onClick = onBack),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = TextPrimary, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2)
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary,
        modifier = modifier.padding(top = 6.dp, bottom = 10.dp),
    )
}

@Composable
fun CardSurface(
    modifier: Modifier = Modifier,
    padding: Dp = 18.dp,
    color: Color = Card,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = color,
        border = BorderStroke(1.dp, Stroke),
    ) {
        Box(Modifier.padding(padding)) { content() }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = Icons.Rounded.AutoAwesome,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Accent,
            contentColor = InkDark,
            disabledContainerColor = CardHigh,
            disabledContentColor = TextTertiary,
        ),
        contentPadding = PaddingValues(horizontal = 18.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = CardHigh,
        border = BorderStroke(1.dp, Stroke),
    ) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Accent, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(7.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        }
    }
}

@Composable
fun IconBadge(
    icon: ImageVector,
    tint: Color = Accent,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    background: Color = tint.copy(alpha = 0.13f),
) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(13.dp)).background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier,
    captionColor: Color = Accent,
    onClick: (() -> Unit)? = null,
) {
    val base = modifier.fillMaxWidth()
    Surface(
        modifier = if (onClick != null) base.clickable(onClick = onClick) else base,
        shape = RoundedCornerShape(18.dp),
        color = Card,
        border = BorderStroke(1.dp, Stroke),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 13.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(caption, style = MaterialTheme.typography.labelSmall, color = captionColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun LinearBar(
    progress: Float,
    color: Color = Accent,
    height: Dp = 6.dp,
    modifier: Modifier = Modifier,
) {
    val safe = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(99.dp)).background(CardHigh),
    ) {
        if (safe > 0f) {
            Box(
                Modifier.fillMaxWidth(safe).height(height).clip(RoundedCornerShape(99.dp)).background(color),
            )
        }
    }
}

@Composable
fun SegmentedBar(
    segments: List<Pair<Float, Color>>,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
) {
    val visible = segments.filter { it.first > 0f }
    val total = visible.sumOf { it.first.toDouble() }.coerceAtLeast(0.0001)
    Row(
        modifier = modifier.fillMaxWidth().height(height),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        visible.forEach { (value, color) ->
            Box(
                Modifier.weight((value / total).toFloat().coerceAtLeast(0.001f)).height(height)
                    .clip(RoundedCornerShape(99.dp)).background(color),
            )
        }
    }
}

@Composable
fun ScoreRing(
    score: Int,
    modifier: Modifier = Modifier,
    size: Dp = 92.dp,
    strokeWidth: Dp = 8.dp,
    label: String = "skor",
) {
    val fraction = (score / 100f).coerceIn(0f, 1f)
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = Color(0xFF22343A),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = Accent,
                startAngle = -90f,
                sweepAngle = 360f * fraction,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$score", style = MaterialTheme.typography.headlineMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
fun ListRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    tint: Color = Accent,
    trailingText: String? = null,
    trailingColor: Color = TextSecondary,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = onClick != null,
) {
    Surface(
        modifier = modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(18.dp),
        color = Card,
        border = BorderStroke(1.dp, Stroke),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(icon = icon, tint = tint, size = 38.dp, iconSize = 19.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (trailingText != null) {
                Spacer(Modifier.width(8.dp))
                Text(trailingText, style = MaterialTheme.typography.titleSmall, color = trailingColor)
            }
            if (showChevron) {
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun InfoBanner(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.AutoAwesome,
    tint: Color = Accent,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = tint.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.22f)),
    ) {
        Row(Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Spacer(Modifier.height(2.dp))
                Text(text, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}

@Composable
fun TrailingIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = Card,
        border = BorderStroke(1.dp, Stroke),
        modifier = Modifier.size(42.dp).clip(CircleShape).clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = Accent, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun LabelValueRow(label: String, value: String, valueColor: Color = TextPrimary) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleSmall, color = valueColor)
    }
}

@Composable
fun CheckTipRow(text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.Top) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(9.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}

@Composable
fun DividerLine() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Stroke.copy(alpha = 0.65f)))
}

@Composable
fun EmptyState(icon: ImageVector, title: String, text: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        IconBadge(icon = icon, tint = BlueAccent, size = 48.dp, iconSize = 22.dp)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
fun PillsRow(options: List<String>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val active = option == selected
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = if (active) Accent else Card,
                border = BorderStroke(1.dp, if (active) Accent else Stroke),
                modifier = Modifier.clip(RoundedCornerShape(99.dp)).clickable { onSelect(option) },
            ) {
                Text(
                    option,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (active) InkDark else TextSecondary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

enum class TaskStatus { PENDING, RUNNING, DONE }

data class TaskStep(
    val title: String,
    val status: TaskStatus = TaskStatus.PENDING,
    val detail: String? = null,
)

data class TaskResult(
    val title: String,
    val message: String,
    val lines: List<String> = emptyList(),
    val actionLabel: String? = null,
)

@Composable
fun TaskProgressDialog(
    title: String,
    subtitle: String,
    steps: List<TaskStep>,
    progress: Float,
    result: TaskResult?,
    onDismiss: () -> Unit,
    onResultAction: (() -> Unit)? = null,
) {
    Dialog(onDismissRequest = { if (result != null) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Card,
            border = BorderStroke(1.dp, Stroke),
        ) {
            Column(Modifier.fillMaxWidth().padding(22.dp)) {
                if (result == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.AutoAwesome, tint = Accent, size = 42.dp, iconSize = 22.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Spacer(Modifier.height(2.dp))
                            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Accent)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    LinearBar(progress = progress, color = Accent, height = 7.dp)
                    Spacer(Modifier.height(18.dp))
                    steps.forEachIndexed { index, step ->
                        TaskStepRow(step)
                        if (index != steps.lastIndex) Spacer(Modifier.height(11.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Proses berjalan nyata di perangkat. Jangan tutup aplikasi.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.CheckCircle, tint = Accent, size = 42.dp, iconSize = 22.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(result.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Spacer(Modifier.height(2.dp))
                            Text(result.message, style = MaterialTheme.typography.bodySmall, color = Accent)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    result.lines.forEach { line ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                            Box(
                                Modifier.padding(top = 6.dp).size(5.dp)
                                    .background(Accent, CircleShape)
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(line, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    if (!result.actionLabel.isNullOrBlank() && onResultAction != null) {
                        GhostButton(
                            text = result.actionLabel,
                            onClick = onResultAction,
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    PrimaryButton(text = "Selesai", onClick = onDismiss, icon = null)
                }
            }
        }
    }
}

@Composable
private fun TaskStepRow(step: TaskStep) {
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
            when (step.status) {
                TaskStatus.DONE -> Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = Accent,
                    modifier = Modifier.size(18.dp),
                )
                TaskStatus.RUNNING -> CircularProgressIndicator(
                    color = Accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                )
                TaskStatus.PENDING -> Box(
                    Modifier.size(12.dp).border(1.5.dp, TextTertiary, CircleShape)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                step.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (step.status == TaskStatus.PENDING) TextSecondary else TextPrimary,
            )
            if (!step.detail.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(step.detail, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
    }
}
