package com.macat.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.macat.app.R
import com.macat.app.ui.theme.MacatMotion
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType

enum class MainTab(val label: String, @DrawableRes val icon: Int) {
    Camera("Kamera", R.drawable.ic_tab_camera),
    Cats("My Cats", R.drawable.ic_tab_cats),
    PatPat("PatPat", R.drawable.ic_tab_patpat),
    Map("Peta", R.drawable.ic_tab_map),
    Templates("Templates", R.drawable.ic_tab_templates),
    Stats("Statistik", R.drawable.ic_tab_stats),
}

/** Floating bottom nav (R28, H72). The active tab gets a sliding honey pill behind both icon and label; both turn ink. */
@Composable
fun FloatingBottomNav(
    current: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    catsBadge: Int = 0,
    bounceKey: Int = 0,
) {
    ChunkySurface(
        modifier = modifier.fillMaxWidth().height(76.dp),
        color = MacatPalette.White,
        foot = MacatPalette.Cream300,
        shape = RoundedCornerShape(28.dp),
        depth = 4.dp,
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(72.dp)) {
            val tabW = maxWidth / MainTab.entries.size
            val pillW = tabW - 6.dp
            val pillX by animateDpAsState(tabW * current.ordinal + (tabW - pillW) / 2, MacatMotion.bouncy(), label = "pill")
            Box(Modifier.offset(x = pillX, y = 6.dp).size(pillW, 60.dp).background(MacatPalette.Honey400, RoundedCornerShape(20.dp)))
            Row(Modifier.fillMaxWidth().fillMaxHeight()) {
                MainTab.entries.forEach { tab ->
                    val active = tab == current
                    val bounce = remember { Animatable(1f) }
                    if (tab == MainTab.Cats) {
                        LaunchedEffect(bounceKey) {
                            if (bounceKey > 0) { bounce.snapTo(1.3f); bounce.animateTo(1f, MacatMotion.bouncy()) }
                        }
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(indication = null, interactionSource = null) { onSelect(tab) }
                            .semantics { role = Role.Tab; selected = active },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(Modifier.height(13.dp))
                        Box {
                            Icon(
                                painterResource(tab.icon), tab.label,
                                tint = if (active) MacatPalette.Ink900 else MacatPalette.Ink400,
                                modifier = Modifier.size(24.dp).scale(bounce.value),
                            )
                            if (tab == MainTab.Cats && catsBadge > 0) {
                                MacatBadge("+$catsBadge", modifier = Modifier.align(Alignment.TopEnd).offset(x = 14.dp, y = (-8).dp))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            tab.label,
                            // Six tabs: slightly tighter label so "Templates" still fits on narrow phones.
                            style = MacatType.labelSm.copy(fontSize = 11.sp, letterSpacing = 0.sp),
                            color = if (active) MacatPalette.Ink900 else MacatPalette.Ink400,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}
