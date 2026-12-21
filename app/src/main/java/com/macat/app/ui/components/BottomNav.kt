package com.macat.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.macat.app.R
import com.macat.app.ui.theme.MacatMotion
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType

/**
 * Bottom nav tabs (Figma "Bottom Nav · badan MauMau, kamera tengah").
 * [icon] is the idle icon, [activeIcon] the active one; when [tintable] the icon is one colour and is tinted instead.
 */
enum class MainTab(val label: String, @DrawableRes val icon: Int, @DrawableRes val activeIcon: Int, val tintable: Boolean) {
    Cats("My Cats", R.drawable.ic_nav_cats, R.drawable.ic_nav_cats_active, false),
    PatPat("PatPat", R.drawable.ic_nav_patpat, R.drawable.ic_nav_patpat, true),
    Camera("Kamera", R.drawable.ic_nav_camera, R.drawable.ic_nav_camera, false),
    Map("Peta", R.drawable.ic_nav_map, R.drawable.ic_nav_map_active, false),
    Share("Bagikan", R.drawable.ic_nav_share, R.drawable.ic_nav_share, true),
}

// Geometry from Figma, in a 370 dp wide bar.
private const val NAV_W = 370f
private const val TAB_W = 62f
private const val TAB_X0 = 16f
private const val TAB_STEP = 69f
/** Room above the bar for the ears, tail and raised camera button. */
private val OVERHANG = 36.dp

/**
 * Floating bottom nav: MauMau's dark body as the bar, ears popping up above the active tab, the tail curling
 * at the end and a raised honey camera "head" in the middle.
 */
@Composable
fun FloatingBottomNav(
    current: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    catsBadge: Int = 0,
    bounceKey: Int = 0,
) {
    BoxWithConstraints(modifier.fillMaxWidth().height(OVERHANG + 72.dp + 5.dp)) {
        val u = maxWidth / NAV_W
        fun tabX(i: Int) = u * (TAB_X0 + TAB_STEP * i)
        val earsX by animateDpAsState(tabX(current.ordinal) - u * 5f, MacatMotion.bouncy(), label = "ears")
        val tailOnLeft = current == MainTab.Share
        val tailX by animateDpAsState(if (tailOnLeft) u * 10f else u * 310f, MacatMotion.gentle(), label = "tail")

        // Tail (50 x 58.5, curls up behind the bar), mirrored when the ears sit on the right-most tab.
        Image(
            painterResource(R.drawable.nav_tail), null,
            Modifier.offset(x = tailX, y = OVERHANG + 2.dp - 34.dp).size(50.dp, 58.5.dp)
                .graphicsLayer { scaleX = if (tailOnLeft) -1f else 1f },
        )
        // Ears follow the active tab (hidden behind the camera head when the camera is active).
        if (current != MainTab.Camera) {
            Image(painterResource(R.drawable.nav_ears), null, Modifier.offset(x = earsX, y = OVERHANG + 2.dp - 18.dp).size(72.dp, 28.dp))
        }
        // Bar: ink body, green foot, soft green shadow.
        Box(
            Modifier.offset(y = OVERHANG + 2.dp + 5.dp).fillMaxWidth().height(68.dp)
                .shadow(14.dp, RoundedCornerShape(30.dp), clip = false, ambientColor = MacatPalette.NavGlow, spotColor = MacatPalette.NavGlow)
                .background(MacatPalette.Green300, RoundedCornerShape(30.dp))
        )
        Box(Modifier.offset(y = OVERHANG + 2.dp).fillMaxWidth().height(68.dp).background(MacatPalette.Ink900, RoundedCornerShape(30.dp)))

        MainTab.entries.forEachIndexed { i, tab ->
            val active = tab == current
            val bounce = remember { Animatable(1f) }
            if (tab == MainTab.Cats) {
                LaunchedEffect(bounceKey) {
                    if (bounceKey > 0) { bounce.snapTo(1.3f); bounce.animateTo(1f, MacatMotion.bouncy()) }
                }
            }
            Column(
                Modifier
                    .offset(x = tabX(i), y = OVERHANG + 10.dp)
                    .size(u * TAB_W, 52.dp)
                    .clickable(indication = null, interactionSource = null) { onSelect(tab) }
                    .semantics { role = Role.Tab; selected = active; contentDescription = tab.label },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (tab == MainTab.Camera) Arrangement.Bottom else Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
            ) {
                if (tab != MainTab.Camera) {
                    Box {
                        val res = if (active) tab.activeIcon else tab.icon
                        if (tab.tintable) {
                            Icon(painterResource(res), null, tint = if (active) MacatPalette.Honey400 else MacatPalette.Ink300,
                                modifier = Modifier.size(26.dp).scale(bounce.value))
                        } else {
                            Image(painterResource(res), null, Modifier.size(26.dp).scale(bounce.value))
                        }
                        if (tab == MainTab.Cats && catsBadge > 0) {
                            MacatBadge("+$catsBadge", modifier = Modifier.align(Alignment.TopEnd).offset(x = 14.dp, y = (-8).dp))
                        }
                    }
                }
                Text(
                    tab.label,
                    style = MacatType.labelSm,
                    color = if (active) MacatPalette.Honey300 else MacatPalette.Ink300,
                    maxLines = 1,
                    softWrap = false,
                    modifier = if (tab == MainTab.Camera) Modifier.padding(bottom = 4.dp) else Modifier,
                )
            }
        }

        // Raised camera head (66 x 61.6) with the camera glyph; tapping it opens the camera.
        val camInteraction = remember { MutableInteractionSource() }
        val pressed by camInteraction.collectIsPressedAsState()
        val sink by animateDpAsState(if (pressed) 4.dp else 0.dp, MacatMotion.snappy(), label = "camSink")
        Box(
            Modifier
                .offset(x = maxWidth / 2 - 33.dp, y = OVERHANG + 2.dp - 29.dp)
                .size(66.dp, 66.dp)
                .clickable(camInteraction, indication = null) { onSelect(MainTab.Camera) }
                .semantics { role = Role.Tab; selected = current == MainTab.Camera; contentDescription = MainTab.Camera.label },
        ) {
            // The vector keeps the Figma shadow box: 86.5 x 81.5 with the head at (10.56, 1).
            // Foot: the same head in honey-500, 4.4 dp lower (Figma drop shadow 0/4.4/0).
            Image(
                painterResource(R.drawable.nav_camera_button), null,
                Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).offset(x = (-10.56).dp, y = (-0.75).dp + 4.4.dp).size(86.54.dp, 81.46.dp),
                colorFilter = ColorFilter.tint(MacatPalette.Honey500),
            )
            Box(Modifier.offset(y = sink)) {
                Image(
                    painterResource(R.drawable.nav_camera_button), null,
                    Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).offset(x = (-10.56).dp, y = (-0.75).dp).size(86.54.dp, 81.46.dp),
                )
                Image(painterResource(R.drawable.ic_nav_camera), null, Modifier.offset(x = 18.dp, y = 20.dp).size(30.dp))
            }
        }
    }
}
