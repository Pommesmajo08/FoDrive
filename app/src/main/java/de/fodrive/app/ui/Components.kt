package de.fodrive.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.fodrive.app.ui.theme.Red
import de.fodrive.app.ui.theme.RedDeep
import de.fodrive.app.ui.theme.Surface2
import de.fodrive.app.ui.theme.Surface3
import de.fodrive.app.ui.theme.TitleStyle
import de.fodrive.app.ui.theme.scoreColor

val CardShape = RoundedCornerShape(22.dp)

/** Dunkle Karte mit feinem rotem Verlaufsrand */
fun Modifier.racingCard(): Modifier = this
    .clip(CardShape)
    .background(Brush.verticalGradient(listOf(Color(0xFF16161C), Color(0xFF0C0C10))))
    .border(
        1.dp,
        Brush.linearGradient(listOf(Red.copy(alpha = 0.55f), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.07f))),
        CardShape,
    )

@Composable
fun SectionTitle(title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(4.dp).height(14.dp).background(Red, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(8.dp))
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun SectionCard(title: String? = null, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().racingCard().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (title != null) SectionTitle(title)
        content()
    }
}

/** Großer Seitentitel im Racing-Stil */
@Composable
fun ScreenTitle(text: String) {
    Column(Modifier.padding(top = 4.dp, bottom = 4.dp)) {
        Text(text.uppercase(), style = TitleStyle, color = MaterialTheme.colorScheme.onSurface)
        Box(
            Modifier.width(44.dp).height(3.dp)
                .background(Brush.horizontalGradient(listOf(Red, Color.Transparent)), RoundedCornerShape(2.dp))
        )
    }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = Color.Unspecified) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Surface2, Color(0xFF131318))))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            label.uppercase(), style = MaterialTheme.typography.labelSmall, fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontSize = 20.sp,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Raster aus Kacheln mit [columns] Spalten */
@Composable
fun StatGrid(items: List<Pair<String, String>>, columns: Int = 3, colors: Map<String, Color> = emptyMap()) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (l, v) ->
                    StatTile(l, v, Modifier.weight(1f), colors[l] ?: Color.Unspecified)
                }
                repeat(columns - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

/** Fahrstil-Score als leuchtender Ring */
@Composable
fun ScoreBadge(score: Int, size: Int = 48) {
    val c = scoreColor(score)
    Box(Modifier.size(size.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size.dp)) {
            val sw = this.size.minDimension * 0.1f
            val inset = sw / 2 + 1f
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val tl = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(Surface3, 0f, 360f, false, tl, arcSize, style = Stroke(sw))
            drawArc(c.copy(alpha = 0.25f), -90f, 360f * score / 100f, false, tl, arcSize, style = Stroke(sw * 2.2f, cap = StrokeCap.Round))
            drawArc(c, -90f, 360f * score / 100f, false, tl, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
        }
        Text("$score", color = c, style = MaterialTheme.typography.titleMedium, fontSize = (size * 0.36).sp)
    }
}

/** Breiter Button mit rotem Verlauf */
@Composable
fun RedButton(text: String, icon: ImageVector?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(RedDeep, Red, Color(0xFFFF3B3B))))
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = Color.White)
            Spacer(Modifier.width(10.dp))
        }
        Text(text.uppercase(), color = Color.White, style = MaterialTheme.typography.titleMedium, fontSize = 18.sp, letterSpacing = 2.sp)
    }
}

/** Einzeiliger Text, der sich verkleinert, bis er passt (für lange Wörter in manchen Sprachen) */
@Composable
fun FitText(
    text: String,
    maxSize: Float,
    color: Color = Color.Unspecified,
    minSize: Float = 7f,
    letterSpacingEm: Float = 0.07f,
    fontFamily: androidx.compose.ui.text.font.FontFamily? = de.fodrive.app.ui.theme.RacingFont,
) {
    var size by remember(text, maxSize) { mutableStateOf(maxSize) }
    var ready by remember(text, maxSize) { mutableStateOf(false) }
    Text(
        text,
        color = color, fontFamily = fontFamily, fontSize = size.sp, letterSpacing = (size * letterSpacingEm).sp,
        maxLines = 1, softWrap = false,
        modifier = Modifier.drawWithContent { if (ready) drawContent() },
        onTextLayout = { r -> if (r.hasVisualOverflow && size > minSize) size -= 0.5f else ready = true },
    )
}
