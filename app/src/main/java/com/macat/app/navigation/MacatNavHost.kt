package com.macat.app.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.macat.app.container
import com.macat.app.feature.camera.CameraScreen
import com.macat.app.feature.map.MapScreen
import com.macat.app.feature.map.SpotGalleryScreen
import com.macat.app.feature.onboarding.CameraPermissionScreen
import com.macat.app.feature.onboarding.OnboardingScreen
import com.macat.app.feature.onboarding.SplashScreen
import com.macat.app.feature.patpat.PatPatScreen
import com.macat.app.feature.stats.StatsScreen
import com.macat.app.feature.stickers.MyCatsScreen
import com.macat.app.feature.stickers.StickerDetailScreen
import com.macat.app.feature.templates.CollageEditorScreen
import com.macat.app.feature.templates.ShareScreen
import com.macat.app.feature.templates.TemplatesScreen
import com.macat.app.ui.components.FloatingBottomNav
import com.macat.app.ui.components.MainTab

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val CAMERA_PERMISSION = "camera-permission"
    const val MAIN = "main?tab={tab}"
    fun main(tab: MainTab = MainTab.Camera) = "main?tab=${tab.name}"
    const val STICKER = "sticker/{id}"
    fun sticker(id: Long) = "sticker/$id"
    const val EDITOR = "editor?template={template}&sticker={sticker}"
    fun editor(templateId: String? = null, stickerId: Long? = null) =
        "editor?template=${templateId ?: ""}&sticker=${stickerId ?: -1}"
    const val SHARE = "share/{collageId}"
    fun share(id: Long) = "share/$id"
    const val SPOT_GALLERY = "spot-gallery/{spotId}?sticker={sticker}"
    fun spotGallery(spotId: Long, stickerId: Long? = null) = "spot-gallery/$spotId?sticker=${stickerId ?: -1}"
}

@Composable
fun MacatNavHost(nav: NavHostController = rememberNavController()) {
    NavHost(
        navController = nav,
        startDestination = Routes.SPLASH,
        enterTransition = { slideInHorizontally(tween(400)) { it / 3 } + fadeIn(tween(250)) },
        exitTransition = { slideOutHorizontally(tween(400)) { -it / 3 } + fadeOut(tween(200)) },
        popEnterTransition = { slideInHorizontally(tween(400)) { -it / 3 } + fadeIn(tween(250)) },
        popExitTransition = { slideOutHorizontally(tween(400)) { it / 3 } + fadeOut(tween(200)) },
    ) {
        composable(Routes.SPLASH, enterTransition = { fadeIn() }, exitTransition = { fadeOut(tween(300)) }) {
            SplashScreen(onDone = { onboarded ->
                nav.navigate(if (onboarded) Routes.main(MainTab.Cats) else Routes.ONBOARDING) {
                    popUpTo(Routes.SPLASH) { inclusive = true }
                }
            })
        }
        composable(Routes.ONBOARDING) {
            OnboardingScreen(onFinish = { nav.navigate(Routes.CAMERA_PERMISSION) { popUpTo(Routes.ONBOARDING) { inclusive = true } } })
        }
        composable(Routes.CAMERA_PERMISSION) {
            CameraPermissionScreen(
                onGranted = { nav.navigate(Routes.main(MainTab.Camera)) { popUpTo(0) { inclusive = true } } },
                onLater = { nav.navigate(Routes.main(MainTab.Cats)) { popUpTo(0) { inclusive = true } } },
            )
        }
        composable(
            Routes.MAIN,
            arguments = listOf(navArgument("tab") { type = NavType.StringType; defaultValue = MainTab.Camera.name }),
        ) { entry ->
            val initial = runCatching { MainTab.valueOf(entry.arguments?.getString("tab") ?: "") }.getOrDefault(MainTab.Camera)
            MainShell(nav, initial)
        }
        composable(Routes.STICKER, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            StickerDetailScreen(
                stickerId = entry.arguments!!.getLong("id"),
                onBack = { nav.popBackStack() },
                onUseInCollage = { id -> nav.navigate(Routes.editor(stickerId = id)) },
                onOpenSpot = { spotId, stickerId -> nav.navigate(Routes.spotGallery(spotId, stickerId)) },
            )
        }
        composable(
            Routes.EDITOR,
            arguments = listOf(
                navArgument("template") { type = NavType.StringType; defaultValue = "" },
                navArgument("sticker") { type = NavType.LongType; defaultValue = -1L },
            ),
        ) { entry ->
            CollageEditorScreen(
                templateId = entry.arguments?.getString("template")?.ifBlank { null },
                preselectStickerId = entry.arguments?.getLong("sticker")?.takeIf { it > 0 },
                onBack = { nav.popBackStack() },
                onSaved = { collageId -> nav.navigate(Routes.share(collageId)) },
            )
        }
        composable(Routes.SHARE, arguments = listOf(navArgument("collageId") { type = NavType.LongType })) { entry ->
            ShareScreen(
                collageId = entry.arguments!!.getLong("collageId"),
                onBack = { nav.popBackStack() },
                onDone = { nav.navigate(Routes.main(MainTab.Templates)) { popUpTo(0) { inclusive = true } } },
            )
        }
        composable(
            Routes.SPOT_GALLERY,
            arguments = listOf(
                navArgument("spotId") { type = NavType.LongType },
                navArgument("sticker") { type = NavType.LongType; defaultValue = -1L },
            ),
        ) { entry ->
            SpotGalleryScreen(
                spotId = entry.arguments!!.getLong("spotId"),
                initialStickerId = entry.arguments?.getLong("sticker")?.takeIf { it > 0 },
                onBack = { nav.popBackStack() },
                onOpenSticker = { nav.navigate(Routes.sticker(it)) },
            )
        }
    }
}

/** The bottom-nav tabs share one floating nav bar drawn over the content. */
@Composable
private fun MainShell(nav: NavHostController, initial: MainTab) {
    val context = LocalContext.current
    var tabName by rememberSaveable { mutableStateOf(initial.name) }
    val tab = MainTab.valueOf(tabName)
    val unseen by context.container.unseenStickers.collectAsState()
    val navHidden by context.container.navHidden.collectAsState()
    var bounceKey by remember { mutableIntStateOf(0) }

    fun select(t: MainTab) {
        if (t == MainTab.Cats) context.container.unseenStickers.value = 0
        tabName = t.name
    }

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = { (fadeIn(tween(210, 90)) + scaleIn(tween(210, 90), 0.96f)) togetherWith fadeOut(tween(90)) },
            label = "tabs",
        ) { t ->
            when (t) {
                MainTab.Camera -> CameraScreen(
                    onOpenSticker = { nav.navigate(Routes.sticker(it)) },
                    onOpenCats = { select(MainTab.Cats) },
                    onStickerLanded = { n -> context.container.unseenStickers.value += n; bounceKey++ },
                )
                MainTab.Cats -> MyCatsScreen(
                    onOpenSticker = { nav.navigate(Routes.sticker(it)) },
                    onOpenCamera = { select(MainTab.Camera) },
                )
                MainTab.PatPat -> PatPatScreen()
                MainTab.Map -> MapScreen(onOpenGallery = { spot, sticker -> nav.navigate(Routes.spotGallery(spot, sticker)) })
                MainTab.Templates -> TemplatesScreen(onOpenEditor = { id -> nav.navigate(Routes.editor(templateId = id)) })
                MainTab.Stats -> StatsScreen()
            }
        }
        if (!navHidden || tab != MainTab.Camera) FloatingBottomNav(
            current = tab,
            onSelect = ::select,
            catsBadge = if (tab == MainTab.Cats) 0 else unseen,
            bounceKey = bounceKey,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}
