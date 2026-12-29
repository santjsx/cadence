package com.tracker2027.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tracker2027.core.domain.GradeTone
import com.tracker2027.ui.navigation.AppTab
import com.tracker2027.ui.theme.TrackerTheme

/**
 * Elevated rounded surface matching the v5 Apple HIG Liquid Glass card aesthetic.
 */
@Composable
fun GroupedCard(
    modifier: Modifier = Modifier,
    borderColor: Color = TrackerTheme.colors.separator,
    backgroundColor: Color = TrackerTheme.colors.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = TrackerTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (!c.isDark) Modifier.shadow(6.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(alpha = 0.08f), spotColor = Color.Black.copy(alpha = 0.06f))
                else Modifier
            ),
        shape = RoundedCornerShape(20.dp),
        color = backgroundColor,
        border = BorderStroke(0.5.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.drawBehind {
                // Subtle top specular hairline rim matching CSS --rim
                drawLine(
                    color = c.rimHighlight,
                    start = Offset(20.dp.toPx(), 0.5f),
                    end = Offset(size.width - 20.dp.toPx(), 0.5f),
                    strokeWidth = 1f
                )
            },
            content = content
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    weightLabel: String? = null,
    trailing: String? = null
) {
    val c = TrackerTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = title.uppercase(),
                style = TrackerTheme.SectionHeader,
                color = c.inkSecondary
            )
            if (weightLabel != null) {
                Text(
                    text = weightLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.inkTertiary
                )
            }
        }
        if (trailing != null) {
            Text(
                text = trailing,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = c.inkTertiary,
                style = TrackerTheme.tabular(androidx.compose.ui.text.TextStyle(fontSize = 12.sp))
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    tone: GradeTone,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    val fg by animateColorAsState(c.colorFor(tone), tween(200), label = "pillFg")
    val bg by animateColorAsState(c.softFor(tone), tween(200), label = "pillBg")
    val brd by animateColorAsState(c.borderFor(tone), tween(200), label = "pillBrd")

    Box(
        modifier = modifier
            .height(22.dp)
            .clip(CircleShape)
            .background(bg)
            .border(0.5.dp, brd, CircleShape)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TrackerTheme.tabular(androidx.compose.ui.text.TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
        )
    }
}

/**
 * Self-drawing checkmark circle with spring bounce matching v5 .chk animation.
 */
@Composable
fun AnimatedCheckCircle(
    checked: Boolean,
    isGreenDay: Boolean,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    val drawProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = if (checked) 260 else 150),
        label = "checkDraw"
    )
    val fillColor by animateColorAsState(
        targetValue = when {
            checked && isGreenDay -> c.green
            checked -> c.ink
            else -> Color.Transparent
        },
        animationSpec = tween(180),
        label = "checkFill"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            checked && isGreenDay -> c.green
            checked -> c.ink
            else -> c.inkTertiary
        },
        animationSpec = tween(180),
        label = "checkBorder"
    )
    val scale = remember { Animatable(1f) }
    LaunchedEffect(checked) {
        if (checked) {
            scale.snapTo(0.84f)
            scale.animateTo(1.04f, spring(dampingRatio = 0.52f, stiffness = 520f))
            scale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 400f))
        } else {
            scale.animateTo(1f, tween(120))
        }
    }
    val checkColor = when {
        isGreenDay -> Color.White
        c.isDark -> Color.Black
        else -> Color.White
    }

    Box(
        modifier = modifier
            .size(26.dp)
            .scale(scale.value)
            .clip(CircleShape)
            .background(fillColor)
            .border(1.5.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(13.dp)) {
            if (drawProgress > 0f) {
                val path = Path().apply {
                    moveTo(size.width * 0.16f, size.height * 0.52f)
                    lineTo(size.width * 0.40f, size.height * 0.76f)
                    lineTo(size.width * 0.85f, size.height * 0.25f)
                }
                val outPath = Path()
                val pm = PathMeasure()
                pm.setPath(path, false)
                pm.getSegment(0f, pm.length * drawProgress, outPath, true)
                drawPath(
                    path = outPath,
                    color = checkColor,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

/**
 * Activity-style Daily Pulse Ring with odometer digit roll & concentric Green Day wave ripple.
 */
@Composable
fun ActivityPulseRing(
    pulse: Int,
    maxPulse: Int = 8,
    size: Dp = 78.dp,
    strokeWidth: Dp = 6.5.dp,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    val isGreen = pulse >= 5
    val sweep by animateFloatAsState(
        targetValue = (pulse.toFloat() / maxPulse.toFloat()).coerceIn(0f, 1f) * 360f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f),
        label = "ringSweep"
    )
    val arcColor by animateColorAsState(
        targetValue = if (isGreen) c.green else c.ink,
        animationSpec = tween(260),
        label = "ringColor"
    )

    // Concentric wave ripple when crossing 5/8 Green Day threshold
    val waveProgress = remember { Animatable(0f) }
    val prevPulse = remember { androidx.compose.runtime.mutableIntStateOf(pulse) }
    LaunchedEffect(pulse) {
        if (prevPulse.intValue < 5 && pulse >= 5) {
            waveProgress.snapTo(0f)
            waveProgress.animateTo(1f, tween(680))
        }
        prevPulse.intValue = pulse
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Wave ripple
            val wp = waveProgress.value
            if (wp > 0f && wp < 1f) {
                val radius = (this.size.minDimension / 2f) * (0.86f + wp * 0.42f)
                drawCircle(
                    color = c.green.copy(alpha = (1f - wp) * 0.7f),
                    radius = radius,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
            val sw = strokeWidth.toPx()
            // Track ring
            drawArc(
                color = c.fill,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(sw / 2f, sw / 2f),
                size = androidx.compose.ui.geometry.Size(this.size.width - sw, this.size.height - sw),
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
            // Active sweep arc
            if (sweep > 0f) {
                drawArc(
                    color = arcColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(sw / 2f, sw / 2f),
                    size = androidx.compose.ui.geometry.Size(this.size.width - sw, this.size.height - sw),
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedContent(
                targetState = pulse,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInVertically(tween(220)) { dir * it / 2 } + fadeIn(tween(180))) togetherWith
                        (slideOutVertically(tween(160)) { -dir * it / 2 } + fadeOut(tween(140)))
                },
                label = "odometer"
            ) { value ->
                Text(
                    text = value.toString(),
                    color = c.ink,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    style = TrackerTheme.tabular(
                        androidx.compose.ui.text.TextStyle(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.0).sp
                        )
                    )
                )
            }
            Text(
                text = "of $maxPulse",
                color = c.inkTertiary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Tactile stretching-thumb switch inspired by iOS / affectUI.
 */
@Composable
fun StretchingSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val trackColor by animateColorAsState(
        targetValue = if (checked) c.green else c.fillStrong,
        animationSpec = tween(200),
        label = "swTrack"
    )
    val thumbWidth by animateDpAsState(
        targetValue = if (pressed && enabled) 31.dp else 25.dp,
        animationSpec = tween(150),
        label = "swThumbW"
    )
    val thumbOffset by animateDpAsState(
        targetValue = when {
            checked && pressed && enabled -> 17.dp
            checked -> 23.dp
            else -> 3.dp
        },
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 500f),
        label = "swThumbX"
    )

    Box(
        modifier = modifier
            .width(51.dp)
            .height(31.dp)
            .clip(CircleShape)
            .background(trackColor.copy(alpha = if (enabled) 1f else 0.35f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(thumbWidth)
                .height(25.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/**
 * Instrument Segmented Control with recessed track and gliding lifted thumb cap.
 */
@Composable
fun InstrumentSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(c.fillSubtle)
            .border(0.5.dp, c.separatorSubtle, RoundedCornerShape(12.dp))
            .padding(3.dp)
    ) {
        val segWidth = maxWidth / options.size.coerceAtLeast(1)
        val thumbX by animateDpAsState(
            targetValue = segWidth * selectedIndex,
            animationSpec = spring(dampingRatio = 0.80f, stiffness = 420f),
            label = "segThumb"
        )

        // Lifted sliding thumb cap
        Box(
            modifier = Modifier
                .offset(x = thumbX)
                .width(segWidth)
                .fillMaxHeight()
                .then(
                    if (!c.isDark) Modifier.shadow(2.dp, RoundedCornerShape(9.dp))
                    else Modifier
                )
                .clip(RoundedCornerShape(9.dp))
                .background(if (c.isDark) Color(0xFF333338) else c.surfaceElevated)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, label ->
                val active = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onSelected(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) c.ink else c.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Floating Liquid-Glass 4-Tab Bar with sliding indicator pill matching v5 verbatim.
 */
@Composable
fun FloatingGlassTabBar(
    selectedTab: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    val tabs = remember {
        listOf(
            Triple(AppTab.TODAY, "Today", Icons.Rounded.RadioButtonChecked),
            Triple(AppTab.MONTH, "Month", Icons.Rounded.CalendarMonth),
            Triple(AppTab.YEAR, "Year", Icons.Rounded.BarChart),
            Triple(AppTab.AI, "AI", Icons.Rounded.Inventory2)
        )
    }
    val selectedIdx = tabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(60.dp)
            .shadow(16.dp, RoundedCornerShape(30.dp), ambientColor = Color.Black.copy(alpha = 0.4f), spotColor = Color.Black.copy(alpha = 0.35f))
            .clip(RoundedCornerShape(30.dp))
            .background(c.glassTab)
            .border(0.5.dp, c.glassBorder, RoundedCornerShape(30.dp))
            .padding(5.dp)
    ) {
        val tabW = maxWidth / tabs.size
        val pillX by animateDpAsState(
            targetValue = tabW * selectedIdx,
            animationSpec = spring(dampingRatio = 0.80f, stiffness = 400f),
            label = "tabPillX"
        )

        Box(
            modifier = Modifier
                .offset(x = pillX)
                .width(tabW)
                .fillMaxHeight()
                .clip(RoundedCornerShape(25.dp))
                .background(c.tabPill)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            tabs.forEach { (tab, label, icon: ImageVector) ->
                val active = tab == selectedTab
                val tint by animateColorAsState(
                    targetValue = if (active) c.ink else c.inkSecondary,
                    animationSpec = tween(180),
                    label = "tabTint"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(25.dp))
                        .clickable { onSelect(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Floating dark Undo / Action capsule toast matching v5 verbatim.
 */
@Composable
fun UndoToastPill(
    message: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .shadow(12.dp, CircleShape)
            .clip(CircleShape)
            .background(c.toastBg)
            .padding(start = 16.dp, end = if (actionLabel != null) 8.dp else 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = message,
            color = c.toastInk,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
                    .clickable { onAction() }
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = actionLabel,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(c.surface)
            .border(0.5.dp, c.separator, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) c.inkSecondary else c.inkQuaternary,
            modifier = Modifier.size(18.dp)
        )
    }
}
