package com.macat.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.macat.app.R
import com.macat.app.ui.theme.MacatMotion
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType

/**
 * The "chunky" toy-like surface (DESIGN_SYSTEM.md §7.2): a solid foot under the fill, no blur.
 * When pressed, the surface sinks onto its foot.
 */
@Composable
fun ChunkySurface(
    modifier: Modifier = Modifier,
    color: Color = MacatPalette.White,
    foot: Color = MacatPalette.Cream300,
    shape: Shape = RoundedCornerShape(20.dp),
    depth: Dp = 4.dp,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    contentAlignment: Alignment = Alignment.Center,
    /** Soft blurred drop shadow under the foot (Figma: 0 16 24 #12702E33 on the mint page). */
    glow: Color = Color.Transparent,
    glowElevation: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateDpAsState(
        targetValue = if (pressed && enabled) depth else 0.dp,
        animationSpec = if (pressed) MacatMotion.snappy() else MacatMotion.bouncy(),
        label = "press",
    )
    val scale by animateFloatAsState(if (pressed && enabled) 0.97f else 1f, MacatMotion.snappy(), label = "pressScale")
    val haptic = LocalHapticFeedback.current
    Box(
        modifier
            .padding(bottom = depth)
            .then(
                if (onClick != null) Modifier.clickable(interaction, indication = null, enabled = enabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    onClick()
                }.semantics { role = Role.Button } else Modifier
            ),
        contentAlignment = contentAlignment,
    ) {
        if (enabled && depth > 0.dp) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset { IntOffset(0, depth.roundToPx()) }
                    .then(if (glow.alpha > 0f) Modifier.shadow(glowElevation, shape, clip = false, ambientColor = glow, spotColor = glow) else Modifier)
                    .background(foot, shape)
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .offset { IntOffset(0, sink.roundToPx()) }
                .scale(scale)
                .background(if (enabled) color else MacatPalette.Cream200, shape),
        )
        Box(
            Modifier.offset { IntOffset(0, sink.roundToPx()) }.scale(scale),
            contentAlignment = contentAlignment,
            content = content,
        )
    }
}

enum class ButtonKind(val fill: Color, val foot: Color, val content: Color) {
    Primary(MacatPalette.Green400, MacatPalette.Green500, MacatPalette.White),
    Strong(MacatPalette.Ink900, MacatPalette.ShadowInk, MacatPalette.White),
    Brand(MacatPalette.Honey400, MacatPalette.Honey500, MacatPalette.Ink900),
    Soft(MacatPalette.White, MacatPalette.Green300, MacatPalette.Ink900),
    Danger(MacatPalette.Cherry, MacatPalette.Cherry600, MacatPalette.White),
    Light(MacatPalette.White, MacatPalette.Green300, MacatPalette.Ink900),
    /** White with a cream foot (sheets on white backgrounds). */
    Cream(MacatPalette.White, MacatPalette.Cream300, MacatPalette.Ink900),
}

@Composable
fun ChunkyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    height: Dp = 56.dp,
    @DrawableRes trailingIcon: Int? = null,
    @DrawableRes leadingIcon: Int? = null,
    enabled: Boolean = true,
    textStyle: TextStyle = MacatType.labelLg,
    shape: Shape = if (kind == ButtonKind.Primary) CircleShape else RoundedCornerShape(if (height >= 56.dp) 20.dp else 16.dp),
) {
    val contentColor = if (enabled) kind.content else MacatPalette.Ink300
    ChunkySurface(
        modifier = modifier.height(height + 4.dp),
        color = kind.fill,
        foot = kind.foot,
        shape = shape,
        depth = 4.dp,
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(
            Modifier.fillMaxWidth().height(height).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            leadingIcon?.let {
                Icon(painterResource(it), null, tint = contentColor, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, style = textStyle, color = contentColor, maxLines = 1)
            trailingIcon?.let {
                Spacer(Modifier.width(8.dp))
                Icon(painterResource(it), null, tint = contentColor, modifier = Modifier.size(20.dp))
            }
        }
    }
}

enum class IconButtonKind(val fill: Color, val foot: Color, val tint: Color, val depth: Dp) {
    White(MacatPalette.White, MacatPalette.Green300, MacatPalette.Ink900, 3.dp),
    /** White with a cream foot (e.g. the My Cats header gallery button). */
    Cream(MacatPalette.White, MacatPalette.Cream300, MacatPalette.Ink900, 3.dp),
    Honey(MacatPalette.Honey400, MacatPalette.Honey500, MacatPalette.Ink900, 3.dp),
    Danger(MacatPalette.Cherry, MacatPalette.Cherry600, MacatPalette.White, 3.dp),
    /** Translucent dark button used over the camera preview. */
    Glass(Color(0x59231A1F), Color.Transparent, MacatPalette.White, 0.dp),
    Flat(Color.Transparent, Color.Transparent, MacatPalette.White, 0.dp),
}

@Composable
fun ChunkyIconButton(
    @DrawableRes icon: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: IconButtonKind = IconButtonKind.White,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
    tint: Color? = kind.tint,
    enabled: Boolean = true,
) {
    ChunkySurface(
        modifier = modifier.size(size + kind.depth).alpha(if (enabled) 1f else 0.4f)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        color = kind.fill,
        foot = kind.foot,
        shape = RoundedCornerShape(16.dp),
        depth = kind.depth,
        onClick = onClick,
        enabled = enabled,
    ) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            if (tint != null) Icon(painterResource(icon), null, tint = tint, modifier = Modifier.size(iconSize))
            else androidx.compose.foundation.Image(painterResource(icon), null, modifier = Modifier.size(iconSize))
        }
    }
}

/** Static card: white surface, R24, green-300 foot + soft green shadow (lime theme). */
@Composable
fun ChunkyCard(
    modifier: Modifier = Modifier,
    color: Color = MacatPalette.White,
    radius: Dp = 24.dp,
    depth: Dp = 5.dp,
    onClick: (() -> Unit)? = null,
    foot: Color = MacatPalette.Green300,
    glow: Color = MacatPalette.GreenGlow,
    content: @Composable BoxScope.() -> Unit,
) = ChunkySurface(
    modifier = modifier,
    color = color,
    foot = foot,
    glow = glow,
    shape = RoundedCornerShape(radius),
    depth = depth,
    onClick = onClick,
    contentAlignment = Alignment.TopStart,
    content = content,
)
