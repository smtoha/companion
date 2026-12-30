package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PrayerLog
import com.example.data.TaskItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import com.example.ui.theme.AiOrbBlue
import com.example.ui.theme.AiOrbPink
import com.example.ui.theme.AiOrbViolet
import com.example.ui.theme.CompanionTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SkyMosqueHorizon
import com.example.ui.theme.SkyMosqueLeft
import com.example.ui.theme.SkyMosqueMid
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen app background for the active style: a soft vertical wash with two gentle glows.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    darkOverride: Boolean? = null
) {
    val c = CompanionTheme.colors
    val colors = if (darkOverride != null && darkOverride != c.isDark) {
        com.example.ui.theme.companionColorsFor(c.style, darkOverride)
    } else c
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(brush = Brush.verticalGradient(listOf(colors.bgPrimary, colors.bgSecondary)))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.glowA, Color.Transparent),
                center = Offset(w * 0.92f, h * 0.06f),
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = Offset(w * 0.92f, h * 0.06f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.glowB, Color.Transparent),
                center = Offset(w * 0.05f, h * 0.55f),
                radius = w * 0.80f
            ),
            radius = w * 0.80f,
            center = Offset(w * 0.05f, h * 0.55f)
        )
    }
}

/**
 * Background for the AI assistant: the style background with a stronger glow at the top.
 */
@Composable
fun LavenderAiGlassBackdrop(modifier: Modifier = Modifier) {
    val c = CompanionTheme.colors
    Box(modifier = modifier) {
        LiquidGlassBackdrop(modifier = Modifier.fillMaxSize())
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(c.fabColors.first().copy(alpha = if (c.isDark) 0.22f else 0.14f), Color.Transparent),
                    center = Offset(w * 0.5f, 0f),
                    radius = w * 0.9f
                ),
                radius = w * 0.9f,
                center = Offset(w * 0.5f, 0f)
            )
        }
    }
}

/**
 * Standard card for the active style: solid surface, thin border, soft shadow in light mode.
 * Pass [cornerRadius] to override the style's default corner size.
 */
@Composable
fun CompanionCard(
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    cornerRadius: Dp = Dp.Unspecified,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = CompanionTheme.colors
    val radius = if (cornerRadius == Dp.Unspecified) c.cardRadius else cornerRadius
    val shape = RoundedCornerShape(radius)
    val fill = if (containerColor != Color.Unspecified) containerColor else c.cardBg
    val stroke = if (borderColor != Color.Unspecified) borderColor.copy(alpha = 0.6f) else c.borderSubtle

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cardBounceScale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = if (c.isDark) 0.dp else 3.dp,
                shape = shape,
                clip = false,
                ambientColor = Color(0x14000000),
                spotColor = Color(0x1F3A2A10)
            )
            .clip(shape)
            .background(fill)
            .border(width = 1.dp, color = stroke, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.foundation.LocalIndication.current,
                        onClick = onClick
                    )
                } else Modifier
            )
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Tactile iOS spring bounce modifier for clickable pills and action chips.
 */
fun Modifier.bounceClick(onClick: () -> Unit): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bounceClickScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.foundation.LocalIndication.current,
            onClick = onClick
        )
}

/**
 * Circular iOS frosted glass icon button preserving the full 48.dp touch target.
 */
@Composable
fun GlassIconCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = CompanionTheme.colors.textPrimary,
    containerBrush: Brush? = null,
    borderColor: Color = CompanionTheme.colors.glassBorderTop
) {
    val c = CompanionTheme.colors
    val fill = containerBrush ?: Brush.linearGradient(
        listOf(c.cardBg, c.cardBg)
    )
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(fill)
                .border(1.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = CompanionTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = CompanionTheme.colors.accentBlue
                )
            }
        }
    }
}

/**
 * Hero artwork behind the big next-prayer card (and other hero cards). It draws the active style:
 * Emerald Noor = emerald gradient, gold star pattern and crescent; Midnight Aurora = violet-cyan glow;
 * Mati Clay = sunset with a warm sun and hills. A soft mosque silhouette sits on the right.
 */
@Composable
fun TwilightMosqueBackdrop(
    modifier: Modifier = Modifier
) {
    val c = CompanionTheme.colors
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.linearGradient(
                colors = c.heroColors,
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        when (c.heroDecor) {
            com.example.ui.theme.HeroDecor.STAR_PATTERN -> {
                val cell = 26.dp.toPx()
                val r = 7.dp.toPx()
                val starColor = c.heroAccent.copy(alpha = 0.16f)
                var y = cell * 0.6f
                while (y < h + cell) {
                    var x = cell * 0.6f
                    while (x < w + cell) {
                        drawOctagram(Offset(x, y), r, starColor, 1.dp.toPx())
                        x += cell * 2f
                    }
                    y += cell * 1.9f
                }
                // Crescent moon
                val mc = Offset(w - 26.dp.toPx(), 22.dp.toPx())
                drawCircle(color = c.heroAccent, radius = 9.dp.toPx(), center = mc)
                drawCircle(color = c.heroColors.first(), radius = 8.dp.toPx(), center = mc + Offset(4.dp.toPx(), -3.dp.toPx()))
                drawMosque(w, h, Color.White.copy(alpha = 0.13f))
            }
            com.example.ui.theme.HeroDecor.AURORA -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.35f), Color.Transparent),
                        center = Offset(w * 0.92f, 0f),
                        radius = w * 0.55f
                    ),
                    radius = w * 0.55f,
                    center = Offset(w * 0.92f, 0f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x7322D3EE), Color.Transparent),
                        center = Offset(w * 0.1f, h),
                        radius = w * 0.6f
                    ),
                    radius = w * 0.6f,
                    center = Offset(w * 0.1f, h)
                )
                drawMosque(w, h, Color.White.copy(alpha = 0.16f))
            }
            com.example.ui.theme.HeroDecor.SUNSET -> {
                val sun = Offset(w * 0.78f, h * 0.80f)
                drawCircle(color = c.heroAccent.copy(alpha = 0.45f), radius = h * 0.42f, center = sun)
                drawCircle(color = c.heroAccent.copy(alpha = 0.70f), radius = h * 0.28f, center = sun)
                val hill = Path().apply {
                    moveTo(0f, h * 0.82f)
                    quadraticTo(w * 0.25f, h * 0.70f, w * 0.5f, h * 0.80f)
                    quadraticTo(w * 0.75f, h * 0.90f, w, h * 0.76f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(hill, color = Color(0x597E3320))
                drawMosque(w, h, Color(0x595A2416))
            }
        }

        // Soft left vignette so white text stays easy to read
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Black.copy(alpha = 0.12f), Color.Transparent),
                startX = 0f,
                endX = w * 0.6f
            )
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawOctagram(
    center: Offset,
    r: Float,
    color: Color,
    strokeWidth: Float
) {
    val square = Path().apply {
        moveTo(center.x - r, center.y - r)
        lineTo(center.x + r, center.y - r)
        lineTo(center.x + r, center.y + r)
        lineTo(center.x - r, center.y + r)
        close()
    }
    val k = r * 1.414f
    val diamond = Path().apply {
        moveTo(center.x, center.y - k)
        lineTo(center.x + k, center.y)
        lineTo(center.x, center.y + k)
        lineTo(center.x - k, center.y)
        close()
    }
    drawPath(square, color = color, style = Stroke(width = strokeWidth))
    drawPath(diamond, color = color, style = Stroke(width = strokeWidth))
}

/** Mosque silhouette anchored to the bottom-right of a hero card (design units 150 x 90). */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMosque(w: Float, h: Float, color: Color) {
    val s = (w * 0.42f) / 150f
    val ox = w - 150f * s - w * 0.02f
    val oy = h - 90f * s
    fun X(v: Float) = ox + v * s
    fun Y(v: Float) = oy + v * s
    val p = Path().apply {
        moveTo(X(0f), Y(90f)); lineTo(X(0f), Y(60f)); lineTo(X(18f), Y(60f)); lineTo(X(18f), Y(30f))
        lineTo(X(22f), Y(18f)); lineTo(X(26f), Y(30f)); lineTo(X(26f), Y(60f)); lineTo(X(40f), Y(60f))
        lineTo(X(40f), Y(52f))
        cubicTo(X(40f), Y(40f), X(52f), Y(34f), X(60f), Y(30f))
        cubicTo(X(66f), Y(22f), X(75f), Y(4f), X(75f), Y(4f))
        cubicTo(X(75f), Y(4f), X(84f), Y(22f), X(90f), Y(30f))
        cubicTo(X(98f), Y(34f), X(110f), Y(40f), X(110f), Y(52f))
        lineTo(X(110f), Y(60f)); lineTo(X(124f), Y(60f)); lineTo(X(124f), Y(30f)); lineTo(X(128f), Y(18f))
        lineTo(X(132f), Y(30f)); lineTo(X(132f), Y(60f)); lineTo(X(150f), Y(60f)); lineTo(X(150f), Y(90f))
        close()
    }
    drawPath(p, color = color)
    drawCircle(color = color, radius = 3f * s, center = Offset(X(75f), Y(0f)))
}

@Composable
fun DeenMosqueArchBackdrop(modifier: Modifier = Modifier) {
    TwilightMosqueBackdrop(modifier = modifier)
}

/**
 * Cute mini smooth blue wave sparkline for Home's Monthly Spending tile (exact poster detail!).
 */
@Composable
fun MiniExpenseSparkline(modifier: Modifier = Modifier) {
    val lineColor = CompanionTheme.colors.primary
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val linePath = Path().apply {
            moveTo(0f, h * 0.78f)
            cubicTo(w * 0.22f, h * 0.72f, w * 0.28f, h * 0.45f, w * 0.48f, h * 0.56f)
            cubicTo(w * 0.68f, h * 0.68f, w * 0.76f, h * 0.16f, w, h * 0.22f)
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.33f), Color.Transparent))
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Cute mini teal bar sparkline for Home's Today's Tasks tile (exact poster detail!).
 */
@Composable
fun MiniTaskSparklineBars(modifier: Modifier = Modifier) {
    val barColor = CompanionTheme.colors.accentGold
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val heights = listOf(0.32f, 0.48f, 0.40f, 0.68f, 0.56f, 0.88f, 0.74f)
        val slot = w / heights.size
        val barW = slot * 0.54f
        heights.forEachIndexed { idx, frac ->
            val bh = h * frac
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(barColor, barColor.copy(alpha = 0.4f))),
                topLeft = Offset(idx * slot + (slot - barW) / 2f, h - bh),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

/**
 * Sleek Royal-Blue 3D Leather Wallet matching Money Management's Current Balance card in Companion v1.0 poster.
 */
@Composable
fun LeatherWalletArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Soft elevation shadow
        drawRoundRect(
            color = Color(0x281B3F8A),
            topLeft = Offset(w * 0.08f, h * 0.26f),
            size = Size(w * 0.84f, h * 0.68f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
        )
        // Top flap peek
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF4D7EE8), Color(0xFF2852B8))),
            topLeft = Offset(w * 0.10f, h * 0.08f),
            size = Size(w * 0.76f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
        // Main royal-blue leather body
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF568AF8), Color(0xFF3160D8), Color(0xFF1D41A6)),
                start = Offset(0f, h * 0.18f),
                end = Offset(w, h)
            ),
            topLeft = Offset(w * 0.06f, h * 0.20f),
            size = Size(w * 0.82f, h * 0.68f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
        )
        // Specular highlight top edge
        drawRoundRect(
            color = Color(0x4DFFFFFF),
            topLeft = Offset(w * 0.11f, h * 0.26f),
            size = Size(w * 0.72f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.13f, w * 0.13f),
            style = Stroke(width = 1.2.dp.toPx())
        )
        // Clasp strap
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF2249B0), Color(0xFF3E71EE))),
            topLeft = Offset(w * 0.62f, h * 0.42f),
            size = Size(w * 0.32f, h * 0.24f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )
        // Silver-white button
        drawCircle(
            color = Color(0xFFEAF3FF),
            radius = w * 0.055f,
            center = Offset(w * 0.76f, h * 0.54f)
        )
    }
}

@Composable
fun SavingsLaptopArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF4275E8), Color(0xFF2850B8))),
            topLeft = Offset(w * 0.14f, h * 0.14f),
            size = Size(w * 0.72f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFFAAD4FF), Color(0xFF6DA6FF))),
            topLeft = Offset(w * 0.20f, h * 0.20f),
            size = Size(w * 0.60f, h * 0.42f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        val cx = w * 0.50f
        val cy = h * 0.41f
        val sp = Path().apply {
            moveTo(cx, cy - h * 0.10f)
            lineTo(cx + w * 0.07f, cy)
            lineTo(cx, cy + h * 0.10f)
            lineTo(cx - w * 0.07f, cy)
            close()
        }
        drawPath(sp, color = Color.White)
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF3664D8), Color(0xFF5D92FF))),
            topLeft = Offset(w * 0.04f, h * 0.72f),
            size = Size(w * 0.92f, h * 0.14f),
            cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
        )
    }
}

fun categoryVisuals(category: String): Pair<ImageVector, Color> = when (category.lowercase()) {
    "food" -> Icons.Filled.Restaurant to Color(0xFF17A868)
    "transport" -> Icons.Filled.DirectionsCar to Color(0xFFE59624)
    "education", "university" -> Icons.Filled.School to Color(0xFF3B74FF)
    "shopping" -> Icons.Filled.ShoppingBag to Color(0xFF3B74FF)
    "entertainment" -> Icons.Filled.Movie to Color(0xFF8B6BFF)
    "bills" -> Icons.Filled.ReceiptLong to Color(0xFFE04556)
    "health" -> Icons.Filled.LocalHospital to Color(0xFFEA5992)
    "family" -> Icons.Filled.FamilyRestroom to Color(0xFFD89B2B)
    "salary", "freelance", "business", "allowance" -> Icons.Filled.AttachMoney to Color(0xFF17A868)
    "work" -> Icons.Filled.Work to Color(0xFF3B74FF)
    "important" -> Icons.Filled.Star to Color(0xFFE04556)
    "personal" -> Icons.Filled.Favorite to Color(0xFF8B6BFF)
    else -> Icons.Filled.AccountBalanceWallet to Color(0xFF64748B)
}

@Composable
fun CategoryIconBadge(
    category: String,
    size: Dp = 44.dp
) {
    val (icon, color) = categoryVisuals(category)
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(color.copy(alpha = 0.20f), color.copy(alpha = 0.10f))
                )
            )
            .border(1.dp, color.copy(alpha = 0.30f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = category,
            tint = color,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

data class BarDatum(
    val label: String,
    val value: Double,
    val secondaryValue: Double = 0.0
)

/**
 * Smooth Curved Area Spline Chart matching Money Management in Companion v1.0 poster!
 * Features smooth cubic Bezier curve, luminous sky-blue gradient fill, glowing emerald peak dot,
 * and floating dark-navy tooltip bubble above the highest spending point.
 */
@Composable
fun AnalyticsBarChart(
    data: List<BarDatum>,
    currencySymbol: String = "৳",
    primaryColor: Color = Color(0xFF3B74FF),
    highlightColor: Color = Color(0xFF17A868),
    secondaryColor: Color = CompanionTheme.colors.success,
    showSecondary: Boolean = false,
    modifier: Modifier = Modifier
) {
    val maxVal = data.maxOfOrNull { maxOf(it.value, if (showSecondary) it.secondaryValue else 0.0) }
        ?.takeIf { it > 0.0 } ?: 1.0
    val peakIndex = data.indices.maxByOrNull { data[it].value } ?: -1
    val peakItem = if (peakIndex in data.indices && data[peakIndex].value > 0.0) data[peakIndex] else null
    val labelColor = CompanionTheme.colors.textSecondary
    val gridColor = CompanionTheme.colors.borderSubtle.copy(alpha = 0.45f)
    val c = CompanionTheme.colors

    Column(modifier = modifier.fillMaxWidth()) {
        // Floating dark-navy callout pill matching the poster's ৳2,800 bubble
        if (peakItem != null && !showSecondary) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF102247),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = "$currencySymbol${String.format("%,.0f", peakItem.value)} • ${peakItem.label}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            if (data.isEmpty()) return@Canvas
            val w = size.width
            val h = size.height - 10f
            val topPad = 14f

            // Subtle horizontal guide lines
            for (i in 0..3) {
                val y = topPad + (h - topPad) * (i / 3f)
                drawLine(color = gridColor, start = Offset(0f, y), end = Offset(w, y), strokeWidth = 1f)
            }

            if (showSecondary) {
                // Grouped smooth rounded comparison bars for Income vs Expense
                val slotW = w / data.size.toFloat()
                data.forEachIndexed { index, item ->
                    val centerX = slotW * index + slotW / 2f
                    val barW = (slotW * 0.28f).coerceIn(8f, 22f)
                    val h1 = ((item.value / maxVal).toFloat() * (h - topPad)).coerceAtLeast(4f)
                    val h2 = ((item.secondaryValue / maxVal).toFloat() * (h - topPad)).coerceAtLeast(4f)
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(secondaryColor, secondaryColor.copy(alpha = 0.45f))),
                        topLeft = Offset(centerX - barW - 2f, h - h2),
                        size = Size(barW, h2),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(primaryColor, primaryColor.copy(alpha = 0.45f))),
                        topLeft = Offset(centerX + 2f, h - h1),
                        size = Size(barW, h1),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            } else {
                // Smooth Cubic Bezier Area Spline matching Companion v1.0 Money Management
                val stepX = if (data.size > 1) w / (data.size - 1).toFloat() else w / 2f
                val points = data.mapIndexed { idx, item ->
                    val x = if (data.size > 1) idx * stepX else w / 2f
                    val ratio = (item.value / maxVal).toFloat().coerceIn(0f, 1f)
                    val y = h - (ratio * (h - topPad - 6f))
                    Offset(x, y)
                }

                val curvePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.lastIndex) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val ctrlX = (p0.x + p1.x) / 2f
                        cubicTo(ctrlX, p0.y, ctrlX, p1.y, p1.x, p1.y)
                    }
                }

                val areaPath = Path().apply {
                    addPath(curvePath)
                    lineTo(points.last().x, h)
                    lineTo(points.first().x, h)
                    close()
                }

                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0x664B89FF), Color(0x186AA4FF), Color.Transparent),
                        startY = topPad,
                        endY = h
                    )
                )
                drawPath(
                    path = curvePath,
                    brush = Brush.horizontalGradient(listOf(Color(0xFF538EFF), Color(0xFF2D64F0), Color(0xFF538EFF))),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                // Subtle vertical drop indicator + glowing emerald-ring peak dot
                if (peakIndex in points.indices && data[peakIndex].value > 0.0) {
                    val pk = points[peakIndex]
                    drawLine(
                        color = primaryColor.copy(alpha = 0.28f),
                        start = Offset(pk.x, pk.y),
                        end = Offset(pk.x, h),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    drawCircle(color = highlightColor.copy(alpha = 0.25f), radius = 12.dp.toPx(), center = pk)
                    drawCircle(color = Color.White, radius = 6.5.dp.toPx(), center = pk)
                    drawCircle(color = highlightColor, radius = 4.dp.toPx(), center = pk)
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            data.forEachIndexed { idx, item ->
                val isPeak = idx == peakIndex && item.value > 0 && !showSecondary
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Medium,
                    color = if (isPeak) c.textPrimary else labelColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun CategoryBreakdownDonut(
    slices: List<Pair<String, Double>>,
    centerTitle: String,
    centerSubtitle: String,
    modifier: Modifier = Modifier
) {
    val total = slices.sumOf { it.second }.takeIf { it > 0.0 } ?: 1.0
    val emptyRingColor = CompanionTheme.colors.borderSubtle

    Box(
        modifier = modifier.size(144.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val strokeW = 16.dp.toPx()
            val arcSize = Size(size.width - strokeW, size.height - strokeW)
            val topLeft = Offset(strokeW / 2f, strokeW / 2f)

            if (slices.isEmpty() || slices.sumOf { it.second } <= 0.0) {
                drawArc(
                    color = emptyRingColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            } else {
                var startAngle = -90f
                slices.forEach { (cat, value) ->
                    val sweep = ((value / total) * 360.0).toFloat().coerceAtLeast(2f)
                    val color = categoryVisuals(cat).second
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = (sweep - 3f).coerceAtLeast(1.5f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    startAngle += sweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CompanionTheme.colors.textPrimary,
                maxLines = 1
            )
            Text(
                text = centerSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = CompanionTheme.colors.textSecondary,
                maxLines = 1
            )
        }
    }
}

enum class AiOrbExpression {
    SMILING,   // Cute happy curved eyes (Home / Greeting state — center phone of reference)
    LISTENING, // Tall glowing pill eyes (Active voice listening state — left phone of reference)
    THINKING   // Expressive energetic eyes with swirling rim (Analyzing response)
}

/**
 * Interactive 3D Translucent Purple-Blue Jelly Orb Character matching the user's Interactive AI reference!
 * Features soft floating ground shadow, glossy glass refraction, inner fluid wave ribbon,
 * and expressive animated eyes that respond to idle, listening, thinking, and tap interactions.
 */
@Composable
fun InteractiveAiOrb(
    expression: AiOrbExpression,
    floatPhase: Float,
    pulseScale: Float,
    modifier: Modifier = Modifier
) {
    val orbPink = CompanionTheme.colors.fabColors.first()
    val orbViolet = CompanionTheme.colors.heroColors.first()
    val orbBlue = CompanionTheme.colors.heroColors.last()
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val bobY = sin(floatPhase * 2.0 * PI).toFloat() * (h * 0.032f)
        val cy = h * 0.45f + bobY
        val baseR = size.minDimension * 0.34f * (1f + if (expression != AiOrbExpression.SMILING) pulseScale * 0.05f else 0f)

        // Soft floating lavender ground shadow beneath orb
        val shadowScale = 1f - (bobY / (h * 0.18f))
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x457C76D6), Color.Transparent),
                center = Offset(cx, h * 0.90f),
                radius = baseR * 0.95f * shadowScale
            ),
            topLeft = Offset(cx - baseR * 0.85f * shadowScale, h * 0.85f),
            size = Size(baseR * 1.70f * shadowScale, h * 0.09f)
        )

        // Outer luminous pastel aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x44A27CFF), Color(0x186F8CFF), Color.Transparent),
                center = Offset(cx, cy),
                radius = baseR * (1.48f + pulseScale * 0.14f)
            ),
            radius = baseR * (1.48f + pulseScale * 0.14f),
            center = Offset(cx, cy)
        )

        // Translucent frosted glass outer shell ring
        drawCircle(
            color = Color(0x66FFFFFF),
            radius = baseR * 1.07f,
            center = Offset(cx, cy),
            style = Stroke(width = 3.dp.toPx())
        )

        // Main glossy 3D violet-to-electric-blue sphere
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to orbPink,
                    0.42f to orbViolet,
                    0.78f to orbBlue,
                    1.0f to Color(0xFF4258E8)
                ),
                center = Offset(cx - baseR * 0.22f, cy - baseR * 0.28f),
                radius = baseR * 1.35f
            ),
            radius = baseR,
            center = Offset(cx, cy)
        )

        // Flowing translucent glass energy ribbon curving across lower sphere (exact reference detail!)
        val ribbon = Path().apply {
            moveTo(cx - baseR * 0.94f, cy + baseR * 0.26f)
            cubicTo(
                cx - baseR * 0.30f, cy + baseR * 0.65f,
                cx + baseR * 0.26f, cy + baseR * 0.10f,
                cx + baseR * 0.94f, cy + baseR * 0.34f
            )
        }
        drawPath(
            path = ribbon,
            brush = Brush.horizontalGradient(listOf(Color(0x22FFFFFF), Color(0xB8FFFFFF), Color(0x22FFFFFF))),
            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
        )

        // Glossy top-left glass specular sheen
        drawOval(
            brush = Brush.verticalGradient(listOf(Color(0x78FFFFFF), Color.Transparent)),
            topLeft = Offset(cx - baseR * 0.62f, cy - baseR * 0.84f),
            size = Size(baseR * 1.24f, baseR * 0.56f)
        )

        // Soft luminous outer white glass rim
        drawCircle(
            brush = Brush.linearGradient(listOf(Color(0xCCFFFFFF), Color(0x33FFFFFF), Color(0xAAFFFFFF))),
            radius = baseR,
            center = Offset(cx, cy),
            style = Stroke(width = 2.2.dp.toPx())
        )

        // Expressive animated eyes!
        val eyeOffsetX = baseR * 0.25f
        when (expression) {
            AiOrbExpression.SMILING -> {
                // Cute happy curved smiling arcs (Center phone in Image 1!)
                val eyeY = cy - baseR * 0.02f
                val arcW = baseR * 0.24f
                val arcH = baseR * 0.18f
                val eyeStroke = Stroke(width = (baseR * 0.11f).coerceIn(3.dp.toPx(), 7.dp.toPx()), cap = StrokeCap.Round)
                drawArc(
                    color = Color.White,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - eyeOffsetX - arcW / 2f, eyeY - arcH / 2f),
                    size = Size(arcW, arcH),
                    style = eyeStroke
                )
                drawArc(
                    color = Color.White,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx + eyeOffsetX - arcW / 2f, eyeY - arcH / 2f),
                    size = Size(arcW, arcH),
                    style = eyeStroke
                )
            }

            AiOrbExpression.LISTENING, AiOrbExpression.THINKING -> {
                // Tall glowing pill eyes looking attentive (Left phone in Image 1!)
                val eyeY = cy + baseR * 0.16f
                val eyeW = (baseR * 0.16f).coerceIn(4.dp.toPx(), 12.dp.toPx())
                val blinkScale = if (expression == AiOrbExpression.THINKING) (0.7f + 0.3f * pulseScale) else 1f
                val eyeH = (baseR * 0.34f * blinkScale).coerceIn(6.dp.toPx(), 24.dp.toPx())
                val lookShift = if (expression == AiOrbExpression.THINKING) {
                    sin(floatPhase * 4.0 * PI).toFloat() * baseR * 0.08f
                } else 0f

                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(cx - eyeOffsetX - eyeW / 2f + lookShift, eyeY - eyeH / 2f),
                    size = Size(eyeW, eyeH),
                    cornerRadius = CornerRadius(eyeW / 2f, eyeW / 2f)
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(cx + eyeOffsetX - eyeW / 2f + lookShift, eyeY - eyeH / 2f),
                    size = Size(eyeW, eyeH),
                    cornerRadius = CornerRadius(eyeW / 2f, eyeW / 2f)
                )
            }
        }
    }
}

/**
 * Compact mini purple orb badge for the top-left of the Interactive AI Chat header (Right phone in Image 1!).
 */
@Composable
fun MiniAiOrbBadge(modifier: Modifier = Modifier) {
    val orbPink = CompanionTheme.colors.fabColors.first()
    val orbViolet = CompanionTheme.colors.heroColors.first()
    val orbBlue = CompanionTheme.colors.heroColors.last()
    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orbPink, orbViolet, orbBlue),
                center = Offset(c.x - r * 0.2f, c.y - r * 0.25f),
                radius = r * 1.3f
            ),
            radius = r,
            center = c
        )
        drawCircle(color = Color(0x88FFFFFF), radius = r, center = c, style = Stroke(width = 1.2.dp.toPx()))
        val ew = r * 0.18f
        val eh = r * 0.38f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(c.x - r * 0.28f - ew / 2f, c.y - eh / 2f),
            size = Size(ew, eh),
            cornerRadius = CornerRadius(ew / 2f, ew / 2f)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(c.x + r * 0.28f - ew / 2f, c.y - eh / 2f),
            size = Size(ew, eh),
            cornerRadius = CornerRadius(ew / 2f, ew / 2f)
        )
    }
}

@Composable
fun HorizontalVoiceWaveform(
    isListening: Boolean,
    phase: Float,
    modifier: Modifier = Modifier
) {
    val orbPink = CompanionTheme.colors.fabColors.first()
    val orbViolet = CompanionTheme.colors.heroColors.first()
    val orbBlue = CompanionTheme.colors.heroColors.last()
    Canvas(modifier = modifier) {
        val barCount = 9
        val w = size.width
        val h = size.height
        val spacing = w / barCount
        val barW = (spacing * 0.46f).coerceIn(2.5.dp.toPx(), 4.dp.toPx())
        for (i in 0 until barCount) {
            val envelope = sin(PI * (i + 0.5) / barCount).toFloat()
            val anim = if (isListening) {
                0.35f + 0.65f * kotlin.math.abs(sin((phase * 2.0 * PI) + i * 0.65)).toFloat()
            } else {
                0.28f + 0.22f * kotlin.math.abs(sin((phase * PI) + i * 0.5)).toFloat()
            }
            val barH = (h * envelope * anim).coerceIn(6.dp.toPx(), h)
            val x = i * spacing + (spacing - barW) / 2f
            val y = (h - barH) / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(orbViolet, orbBlue)),
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

/**
 * 7-Day Prayer & Task Consistency Heatmap with live streak badge.
 */
@Composable
fun StreakConsistencyCard(
    prayerLogs: List<PrayerLog>,
    tasks: List<TaskItem>,
    todayDateKey: String,
    isBangla: Boolean,
    modifier: Modifier = Modifier
) {
    val c = CompanionTheme.colors
    val logMap = remember(prayerLogs) { prayerLogs.associateBy { it.dateKey } }

    data class DayCell(
        val dateKey: String,
        val shortDay: String,
        val prayersDone: Int,
        val tasksDone: Int,
        val isToday: Boolean
    )

    val days = remember(prayerLogs, tasks, todayDateKey) {
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        val cal = Calendar.getInstance()
        try {
            val parsed = keyFmt.parse(todayDateKey)
            if (parsed != null) cal.time = parsed
        } catch (_: Exception) {
        }
        (6 downTo 0).map { offset ->
            val dCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = keyFmt.format(dCal.time)
            val pCount = logMap[key]?.completedCount ?: 0
            val tCount = tasks.count { it.dateKey == key && it.completed }
            DayCell(
                dateKey = key,
                shortDay = dayFmt.format(dCal.time).take(3),
                prayersDone = pCount,
                tasksDone = tCount,
                isToday = offset == 0
            )
        }
    }

    val activeStreak = remember(prayerLogs, tasks, todayDateKey) {
        var streak = 0
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        try {
            val parsed = keyFmt.parse(todayDateKey)
            if (parsed != null) cal.time = parsed
        } catch (_: Exception) {
        }
        for (i in 0 until 60) {
            val dCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -i) }
            val key = keyFmt.format(dCal.time)
            val prayers = logMap[key]?.completedCount ?: 0
            val doneTasks = tasks.count { it.dateKey == key && it.completed }
            if (prayers > 0 || doneTasks > 0) {
                streak++
            } else if (i > 0) {
                break
            }
        }
        streak
    }

    CompanionCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBangla) "৭ দিনের ধারাবাহিকতা" else "7-Day Consistency",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary
                )
                Text(
                    text = if (isBangla) "নামাজ ও দৈনিক কাজ" else "Prayers & completed tasks",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (activeStreak > 0) c.warning.copy(alpha = 0.16f) else c.cardBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        tint = if (activeStreak > 0) Color(0xFFEA580C) else c.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isBangla) "$activeStreak দিন" else "${activeStreak}d streak",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (activeStreak > 0) Color(0xFFEA580C) else c.textSecondary
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { day ->
                val prayerRatio = (day.prayersDone / 5f).coerceIn(0f, 1f)
                val cellColor = when {
                    day.prayersDone >= 5 -> Color(0xFF17A868)
                    day.prayersDone >= 3 -> Color(0xFF3B74FF)
                    day.prayersDone >= 1 || day.tasksDone > 0 -> Color(0xFF7FA6FF)
                    else -> c.borderSubtle.copy(alpha = 0.45f)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(cellColor.copy(alpha = if (day.prayersDone == 0 && day.tasksDone == 0) 0.4f else 0.18f))
                            .border(
                                width = if (day.isToday) 1.6.dp else 1.dp,
                                color = if (day.isToday) c.accentBlue else cellColor.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(11.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${day.prayersDone}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (day.prayersDone > 0) cellColor else c.textSecondary
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    // Tiny task progress dot
                    Box(
                        modifier = Modifier
                            .size(width = 16.dp, height = 3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (day.tasksDone > 0) Color(0xFF17A868)
                                else if (prayerRatio > 0f) c.accentBlue.copy(alpha = 0.4f)
                                else c.borderSubtle.copy(alpha = 0.35f)
                            )
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = day.shortDay,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (day.isToday) c.accentBlue else c.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

