package com.pastillasaria.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.pastillasaria.app.Reminders
import com.pastillasaria.app.Schedule
import com.pastillasaria.app.Store
import kotlinx.coroutines.delay
import java.time.LocalDateTime

enum class Screen { ONBOARDING, REDO, HOME, LIST, SETTINGS }

@Composable
fun AriaApp(resumeKey: Int) {
    val ctx = LocalContext.current
    val store = remember { Store(ctx) }
    var screen by rememberSaveable {
        mutableStateOf(if (store.onboarded && store.config() != null) Screen.HOME else Screen.ONBOARDING)
    }
    var refresh by remember { mutableIntStateOf(0) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000)
            now = LocalDateTime.now()
            refresh++
        }
    }
    LaunchedEffect(resumeKey) {
        now = LocalDateTime.now()
        refresh++
    }

    val cfg = remember(refresh, screen) { store.config() }
    val given = remember(refresh, screen) { store.given() }
    val doses = remember(cfg) { cfg?.let { Schedule.build(it) } ?: emptyList() }

    val give: (Int) -> Unit = { i ->
        store.markGiven(i)
        Reminders.cancelNotifications(ctx)
        Reminders.reschedule(ctx)
        now = LocalDateTime.now()
        refresh++
    }
    val undo: (Int) -> Unit = { i ->
        store.unmark(i)
        Reminders.reschedule(ctx)
        now = LocalDateTime.now()
        refresh++
    }

    when {
        screen == Screen.ONBOARDING || cfg == null && screen != Screen.REDO ->
            Onboarding(store, resumeKey, isRedo = false, onDone = { screen = Screen.HOME; refresh++ }, onCancel = null)

        screen == Screen.REDO ->
            Onboarding(store, resumeKey, isRedo = true, onDone = { screen = Screen.HOME; refresh++ }, onCancel = { screen = Screen.SETTINGS })

        screen == Screen.LIST ->
            DosesScreen(doses, given, now, onBack = { screen = Screen.HOME }, onGive = give, onUndo = undo)

        screen == Screen.SETTINGS && cfg != null ->
            SettingsScreen(store, cfg, resumeKey, onBack = { screen = Screen.HOME }, onChanged = { refresh++ }, onRedo = { screen = Screen.REDO })

        else ->
            HomeScreen(
                doses, given, now,
                onGive = give, onUndo = undo,
                onOpenList = { screen = Screen.LIST },
                onOpenSettings = { screen = Screen.SETTINGS },
            )
    }
}
