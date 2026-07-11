package com.example.workspace

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.workspace.core.navigation.WorkspaceRoutes
import com.example.workspace.core.designsystem.LocalReduceMotion
import com.example.workspace.core.designsystem.WorkspaceMotion
import com.example.workspace.data.AppContainer
import com.example.workspace.feature.ai.AiRoute
import com.example.workspace.feature.database.DatabaseRoute
import com.example.workspace.core.model.DatabaseViewType
import com.example.workspace.core.model.PageTemplate
import com.example.workspace.feature.editor.EditorRoute
import com.example.workspace.feature.home.ActivityRoute
import com.example.workspace.feature.home.HomeRoute
import com.example.workspace.feature.search.SearchRoute
import com.example.workspace.feature.settings.SettingsRoute
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun WorkspaceApp(
    container: AppContainer,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val reduceMotion = LocalReduceMotion.current
    val appScope = rememberCoroutineScope()
    val backStackEntry = navController.currentBackStackEntryAsState().value
    val currentRoute = backStackEntry?.destination?.hierarchy?.firstOrNull()?.route
    val topLevelRoutes = listOf(WorkspaceRoutes.Home, WorkspaceRoutes.Ai, WorkspaceRoutes.Activity)
    fun openTopLevel(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
            restoreState = true
            popUpTo(WorkspaceRoutes.Home) {
                saveState = true
            }
        }
    }

    fun swipeTopLevel(direction: Int) {
        val currentIndex = topLevelRoutes.indexOf(currentRoute).takeIf { it >= 0 } ?: return
        val targetIndex = (currentIndex + direction).coerceIn(topLevelRoutes.indices)
        if (targetIndex != currentIndex) {
            openTopLevel(topLevelRoutes[targetIndex])
        }
    }

    fun openNewAiChat() {
        navController.navigate(WorkspaceRoutes.AiNewChat) {
            launchSingleTop = false
            restoreState = false
            popUpTo(WorkspaceRoutes.Home) {
                saveState = true
            }
        }
    }

    LaunchedEffect(container) {
        container.workspaceRepository.ensureSeedData()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .topLevelSwipe(
                enabled = currentRoute in topLevelRoutes,
                onSwipeLeft = { swipeTopLevel(1) },
                onSwipeRight = { swipeTopLevel(-1) },
            ),
    ) {
        NavHost(
            navController = navController,
            startDestination = WorkspaceRoutes.Home,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                if (reduceMotion || isImmediateTopLevelTransition(initialState.destination.route, targetState.destination.route)) {
                    EnterTransition.None
                } else {
                    fadeIn(tween(WorkspaceMotion.Standard, easing = WorkspaceMotion.EaseOut)) +
                        slideInHorizontally(
                            animationSpec = tween(WorkspaceMotion.Standard, easing = WorkspaceMotion.EaseOut),
                            initialOffsetX = { width -> width / 32 },
                        )
                }
            },
            exitTransition = {
                if (reduceMotion || isImmediateTopLevelTransition(initialState.destination.route, targetState.destination.route)) {
                    ExitTransition.None
                } else {
                    fadeOut(tween(WorkspaceMotion.Quick))
                }
            },
            popEnterTransition = {
                if (reduceMotion || isImmediateTopLevelTransition(initialState.destination.route, targetState.destination.route)) {
                    EnterTransition.None
                } else {
                    fadeIn(tween(WorkspaceMotion.Standard, easing = WorkspaceMotion.EaseOut)) +
                        slideInHorizontally(
                            animationSpec = tween(WorkspaceMotion.Standard, easing = WorkspaceMotion.EaseOut),
                            initialOffsetX = { width -> -width / 32 },
                        )
                }
            },
            popExitTransition = {
                if (reduceMotion || isImmediateTopLevelTransition(initialState.destination.route, targetState.destination.route)) {
                    ExitTransition.None
                } else {
                    fadeOut(tween(WorkspaceMotion.Quick)) +
                        slideOutHorizontally(
                            animationSpec = tween(WorkspaceMotion.Quick),
                            targetOffsetX = { width -> width / 48 },
                        )
                }
            },
        ) {
        composable(WorkspaceRoutes.Home) {
            HomeRoute(
                repository = container.workspaceRepository,
                settingsRepository = container.settingsRepository,
                onOpenPage = { pageId ->
                    navController.navigate(WorkspaceRoutes.editor(pageId))
                },
                onOpenSearch = { openTopLevel(WorkspaceRoutes.Search) },
                onOpenAi = { openTopLevel(WorkspaceRoutes.Ai) },
                onOpenAiChat = { openNewAiChat() },
                onOpenActivity = { openTopLevel(WorkspaceRoutes.Activity) },
                onOpenSettings = { openTopLevel(WorkspaceRoutes.Settings) },
                onOpenDatabase = { databaseId ->
                    navController.navigate(WorkspaceRoutes.database(databaseId))
                },
            )
        }
        composable(
            route = WorkspaceRoutes.EditorPattern,
            arguments = listOf(navArgument("pageId") { type = NavType.StringType }),
        ) { entry ->
            val pageId = checkNotNull(entry.arguments?.getString("pageId"))
            EditorRoute(
                pageId = pageId,
                repository = container.workspaceRepository,
                aiRepository = container.aiRepository,
                backupRepository = container.backupRepository,
                onBack = { navController.popBackStack() },
                onOpenDatabase = { databaseId, view ->
                    navController.navigate(WorkspaceRoutes.database(databaseId, view))
                },
                onOpenPage = { targetPageId ->
                    navController.navigate(WorkspaceRoutes.editor(targetPageId))
                },
                onOpenWorkspaceAi = { targetPageId ->
                    navController.navigate(WorkspaceRoutes.aiContext(targetPageId))
                },
            )
        }
        composable(WorkspaceRoutes.Search) {
            SearchRoute(
                repository = container.workspaceRepository,
                onBack = { navController.popBackStack() },
                onOpenPage = { pageId ->
                    navController.navigate(WorkspaceRoutes.editor(pageId))
                },
                onOpenAi = { openTopLevel(WorkspaceRoutes.Ai) },
            )
        }
        composable(
            route = WorkspaceRoutes.DatabasePattern,
            arguments = listOf(
                navArgument("databaseId") { type = NavType.StringType },
                navArgument("view") {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { entry ->
            val databaseId = checkNotNull(entry.arguments?.getString("databaseId"))
            val initialView = when (entry.arguments?.getString("view")) {
                "List" -> DatabaseViewType.List
                "Kanban" -> DatabaseViewType.Kanban
                "Table" -> DatabaseViewType.Table
                else -> DatabaseViewType.Table
            }
            DatabaseRoute(
                databaseId = databaseId,
                repository = container.workspaceRepository,
                onBack = { navController.popBackStack() },
                onOpenPage = { pageId ->
                    navController.navigate(WorkspaceRoutes.editor(pageId))
                },
                initialView = initialView,
            )
        }
        composable(WorkspaceRoutes.Ai) {
            AiRoute(
                aiRepository = container.aiRepository,
                onBack = { navController.popBackStack() },
                onOpenPage = { pageId ->
                    navController.navigate(WorkspaceRoutes.editor(pageId))
                },
                onOpenHome = { openTopLevel(WorkspaceRoutes.Home) },
                onOpenActivity = { openTopLevel(WorkspaceRoutes.Activity) },
                onOpenSearch = { openTopLevel(WorkspaceRoutes.Search) },
                onOpenSettings = { openTopLevel(WorkspaceRoutes.Settings) },
            )
        }
        composable(WorkspaceRoutes.AiNewChat) {
            AiRoute(
                aiRepository = container.aiRepository,
                onBack = { navController.popBackStack() },
                onOpenPage = { pageId ->
                    navController.navigate(WorkspaceRoutes.editor(pageId))
                },
                startNewChat = true,
                onOpenHome = { openTopLevel(WorkspaceRoutes.Home) },
                onOpenActivity = { openTopLevel(WorkspaceRoutes.Activity) },
                onOpenSearch = { openTopLevel(WorkspaceRoutes.Search) },
                onOpenSettings = { openTopLevel(WorkspaceRoutes.Settings) },
            )
        }
        composable(
            route = WorkspaceRoutes.AiContextPattern,
            arguments = listOf(navArgument("pageId") { type = NavType.StringType }),
        ) { entry ->
            val contextPageId = checkNotNull(entry.arguments?.getString("pageId"))
            AiRoute(
                aiRepository = container.aiRepository,
                onBack = { navController.popBackStack() },
                onOpenPage = { pageId -> navController.navigate(WorkspaceRoutes.editor(pageId)) },
                startNewChat = true,
                initialContextPageId = contextPageId,
                onOpenHome = { openTopLevel(WorkspaceRoutes.Home) },
                onOpenActivity = { openTopLevel(WorkspaceRoutes.Activity) },
                onOpenSearch = { openTopLevel(WorkspaceRoutes.Search) },
                onOpenSettings = { openTopLevel(WorkspaceRoutes.Settings) },
            )
        }
        composable(WorkspaceRoutes.Activity) {
            ActivityRoute(
                onOpenHome = { openTopLevel(WorkspaceRoutes.Home) },
                onOpenAi = { openTopLevel(WorkspaceRoutes.Ai) },
                onOpenAiChat = { openNewAiChat() },
                onOpenSearch = { openTopLevel(WorkspaceRoutes.Search) },
                onOpenSettings = { openTopLevel(WorkspaceRoutes.Settings) },
                onNewPage = {
                    appScope.launch {
                        val pageId = container.workspaceRepository.createPage(
                            parentPageId = null,
                            template = PageTemplate.Empty,
                        )
                        navController.navigate(WorkspaceRoutes.editor(pageId))
                    }
                },
            )
        }
        composable(WorkspaceRoutes.Settings) {
            SettingsRoute(
                settingsRepository = container.settingsRepository,
                aiRepository = container.aiRepository,
                backupRepository = container.backupRepository,
                workspaceRepository = container.workspaceRepository,
                onBack = { navController.popBackStack() },
            )
        }
        }
    }
}

private fun isImmediateTopLevelTransition(from: String?, to: String?): Boolean {
    val topLevel = setOf(
        WorkspaceRoutes.Home,
        WorkspaceRoutes.Ai,
        WorkspaceRoutes.AiNewChat,
        WorkspaceRoutes.Activity,
    )
    return from in topLevel && to in topLevel
}

private fun Modifier.topLevelSwipe(
    enabled: Boolean,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
): Modifier = if (!enabled) {
    this
} else {
    pointerInput(onSwipeLeft, onSwipeRight) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var deltaX = 0f
            var deltaY = 0f
            var consumedByHorizontalChild = false
            do {
                val event = awaitPointerEvent(PointerEventPass.Final)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                deltaX = change.position.x - down.position.x
                deltaY = change.position.y - down.position.y
                if (
                    change.isConsumed &&
                    abs(deltaX) > 24f &&
                    abs(deltaX) > abs(deltaY) * 1.1f
                ) {
                    consumedByHorizontalChild = true
                }
            } while (change.pressed)

            val isIntentionalHorizontalSwipe = abs(deltaX) > 96f && abs(deltaX) > abs(deltaY) * 1.2f
            if (isIntentionalHorizontalSwipe && !consumedByHorizontalChild) {
                if (deltaX < 0f) onSwipeLeft() else onSwipeRight()
            }
        }
    }
}
