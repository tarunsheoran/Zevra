package com.zevra.planner.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDeepLink
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import com.zevra.planner.model.PlannerData
import com.zevra.planner.ui.PlannerViewModel
import com.zevra.planner.ui.components.EmptyNote
import com.zevra.planner.ui.components.LocalPageScope
import com.zevra.planner.ui.components.LocalSharedScope
import com.zevra.planner.ui.screens.calendar.CalendarScreen
import com.zevra.planner.ui.screens.details.EventScreen
import com.zevra.planner.ui.screens.events.CreatedScreen
import com.zevra.planner.ui.screens.events.EditorScreen
import com.zevra.planner.ui.screens.events.EditorViewModel
import com.zevra.planner.ui.screens.events.EventsScreen
import com.zevra.planner.ui.screens.home.HomeScreen
import com.zevra.planner.ui.screens.notices.NoticesScreen
import com.zevra.planner.ui.screens.profile.AboutScreen
import com.zevra.planner.ui.screens.profile.AccountScreen
import com.zevra.planner.ui.screens.profile.HelpScreen
import com.zevra.planner.ui.screens.profile.NoticeSettingsScreen
import com.zevra.planner.ui.screens.profile.PrivacyScreen
import com.zevra.planner.ui.screens.profile.ProfileScreen
import com.zevra.planner.ui.screens.profile.ThemeScreen
import com.zevra.planner.ui.screens.team.TeamScreen
import com.zevra.planner.ui.screens.vendors.CompareScreen
import com.zevra.planner.ui.screens.vendors.VendorScreen
import com.zevra.planner.ui.theme.scheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppNav(vm: PlannerViewModel, onReplayIntro: () -> Unit) {
    val nav = rememberNavController()
    // Pages read this for themselves. Reading it here would rebuild the whole graph on every change.
    val state = vm.data.collectAsState()
    val entry by nav.currentBackStackEntryAsState()
    val here = entry?.destination
    val tab = Tab.entries.firstOrNull { t -> here?.hasRoute(t.route::class) == true }
    val snackbar = remember { SnackbarHostState() }
    val wide = LocalConfiguration.current.screenWidthDp >= 600

    LaunchedEffect(vm) {
        vm.messages.collect { m ->
            launch {
                // The newest message matters most, so it replaces one that is still showing.
                snackbar.currentSnackbarData?.dismiss()
                val answer = snackbar.showSnackbar(m.text, if (m.undo != null) "Undo" else null, duration = SnackbarDuration.Short)
                if (answer == SnackbarResult.ActionPerformed) m.undo?.invoke()
            }
        }
    }
    fun ready() = nav.currentBackStackEntry?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true
    val go: (Any) -> Unit = { if (ready()) nav.navigate(it) }
    val back: () -> Unit = { if (ready()) nav.popBackStack() }
    val pick: (Tab) -> Unit = { t ->
        nav.navigate(t.route) {
            popUpTo<HomeRoute> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Row(Modifier.fillMaxSize().background(scheme.background)) {
        if (wide) AnimatedVisibility(tab != null) { SideBar(tab ?: Tab.HOME, pick) }
        Box(Modifier.weight(1f).fillMaxHeight()) {
            SharedTransitionLayout {
                CompositionLocalProvider(LocalSharedScope provides this) {
                    NavHost(
                        nav, HomeRoute, enterTransition = { fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 24 } }, exitTransition = { fadeOut(tween(180)) },
                        popEnterTransition = { fadeIn(tween(260)) }, popExitTransition = { fadeOut(tween(180)) + slideOutVertically(tween(220)) { it / 24 } },
                    ) {
                        page<HomeRoute>(state) { data, _ -> HomeScreen(vm, data, go, pick) }
                        page<EventsRoute>(state) { data, _ -> EventsScreen(data, go) }
                        page<CalendarRoute>(state) { data, _ -> CalendarScreen(vm, data, go) }
                        page<TeamRoute>(state) { data, _ -> TeamScreen(vm, data, go) }
                        page<ProfileRoute>(state) { data, _ -> ProfileScreen(data, go) }
                        page<EventRoute>(state, listOf(navDeepLink<EventRoute>(basePath = "zevra://event"))) { data, e -> Found(data.event(e.toRoute<EventRoute>().id), back) { EventScreen(vm, data, it, go, back) } }
                        page<EditorRoute>(state) { data, e ->
                            val id = e.toRoute<EditorRoute>().id
                            val editor = viewModel { EditorViewModel(vm.data.value.event(id)) }
                            EditorScreen(editor, data.me, back) { event ->
                                vm.saveEvent(event, isNew = !editor.isEdit)
                                if (editor.isEdit) nav.popBackStack() else nav.navigate(CreatedRoute(event.id)) { popUpTo<EditorRoute> { inclusive = true } }
                            }
                        }
                        page<CreatedRoute>(state) { data, e -> Found(data.event(e.toRoute<CreatedRoute>().id), back) { event -> CreatedScreen(event, data.tasks.count { it.eventId == event.id }) { if (ready()) nav.navigate(EventRoute(event.id)) { popUpTo<CreatedRoute> { inclusive = true } } } } }
                        page<VendorRoute>(state) { data, e -> val v = data.vendors.firstOrNull { it.id == e.toRoute<VendorRoute>().id }; Found(v, back) { vendor -> data.event(vendor.eventId)?.let { VendorScreen(vm, data, vendor, it, back) } } }
                        page<CompareRoute>(state) { data, e -> val r = e.toRoute<CompareRoute>(); Found(data.event(r.eventId), back) { event -> CompareScreen(event, r.service, data.vendors.filter { it.eventId == r.eventId && it.service == r.service }, go, back) } }
                        page<NoticesRoute>(state) { data, _ -> NoticesScreen(vm, data, go, back) }
                        page<ThemeRoute>(state) { data, _ -> ThemeScreen(vm, data.events.firstOrNull(), back) }
                        page<NoticeSettingsRoute>(state) { _, _ -> NoticeSettingsScreen(vm, back) }
                        page<PrivacyRoute>(state) { _, _ -> PrivacyScreen(vm, back) }
                        page<AccountRoute>(state) { data, _ -> AccountScreen(vm, data.me, back) }
                        page<HelpRoute>(state) { _, _ -> HelpScreen(back) }
                        page<AboutRoute>(state) { _, _ -> AboutScreen(vm.settings.appearance.collectAsState().value.accent, onReplayIntro, back) }
                    }
                }
            }
            if (!wide) androidx.compose.animation.AnimatedVisibility(
                tab != null, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(),
            ) { BottomBar(tab ?: Tab.HOME, pick) }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(bottom = if (tab != null && !wide) 84.dp else 8.dp))
        }
    }
}

/** A page that can share its cover picture with the next one. */
private inline fun <reified T : Any> NavGraphBuilder.page(
    state: State<PlannerData>, links: List<NavDeepLink> = emptyList(), crossinline content: @Composable (PlannerData, NavBackStackEntry) -> Unit,
) {
    composable<T>(deepLinks = links) { entry -> CompositionLocalProvider(LocalPageScope provides this) { content(state.value, entry) } }
}

/** Shows [content] when the thing exists. After a delete, or with an old link, it offers a way back instead. */
@Composable
private fun <T : Any> Found(item: T?, back: () -> Unit, content: @Composable (T) -> Unit) {
    // Keeps drawing the last version while the page fades out after a delete.
    val last = remember { mutableStateOf(item) }
    if (item != null) last.value = item
    val shown = last.value
    if (shown != null) content(shown)
    else Box(Modifier.fillMaxSize(), Alignment.Center) { EmptyNote("This isn't here any more", "It may have been deleted, or the link is old.", action = "Go back", onAction = back) }
}
