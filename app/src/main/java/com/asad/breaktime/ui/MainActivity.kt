package com.asad.breaktime.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.asad.breaktime.data.Ads
import com.asad.breaktime.data.Analytics
import androidx.compose.runtime.LaunchedEffect
import com.asad.breaktime.data.Billing
import com.asad.breaktime.data.BreakStore
import com.asad.breaktime.service.BlockerService
import com.asad.breaktime.service.BreakScheduler

private enum class Overlay { None, Setup, Premium, Schedules }

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Palette.Parchment.toArgb(), Palette.DeepPine.toArgb()),
            navigationBarStyle = SystemBarStyle.light(Palette.Parchment.toArgb(), Palette.DeepPine.toArgb()),
        )
        Ads.init(this)
        Analytics.init(this)
        setContent {
            BreakTimeTheme {
                val store = remember { BreakStore.get(this) }
                var onboarded by remember { mutableStateOf(store.onboardingDone) }
                if (!onboarded) {
                    OnboardingScreen(onFinish = { lockOn ->
                        Analytics.track(this, "onboarding_finished", mapOf("lock_on" to lockOn))
                        store.onboardingDone = true
                        onboarded = true
                    })
                } else {
                    MainApp(store)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        BreakScheduler.finishIfDue(this)
        Billing.refresh(this)
        BreakScheduler.syncSchedules(this)
    }
}

@Composable
private fun MainApp(store: BreakStore) {
    val context = LocalContext.current
    val version by store.changes.collectAsState()
    var tab by rememberSaveable { mutableStateOf(Tab.Break) }
    var overlay by rememberSaveable { mutableStateOf(Overlay.None) }
    // True while someone who tapped Start is finishing the missing steps (apps, then app lock).
    var startPending by rememberSaveable { mutableStateOf(false) }
    val celebrate = remember(version) { store.pendingCelebration }

    val closeOverlay = {
        overlay = Overlay.None
        startPending = false
    }
    BackHandler(enabled = overlay != Overlay.None) { closeOverlay() }

    val screenName = when {
        celebrate > 0 -> "break_complete"
        overlay != Overlay.None -> overlay.name.lowercase()
        else -> tab.name.lowercase()
    }
    LaunchedEffect(screenName) { Analytics.screen(context, screenName) }

    when {
        celebrate > 0 -> {
            val streak = remember(version) { store.currentStreak() }
            // After the 3rd completed break, while the person is feeling good,
            // ask Google Play to show its review box (once ever; Play may still skip it).
            LaunchedEffect(Unit) {
                if (!store.reviewAsked && store.history.count { it.completed } >= 3) {
                    context.findActivity()?.let { activity ->
                        store.reviewAsked = true
                        Analytics.track(context, "review_prompt_requested")
                        ReviewPrompt.show(activity)
                    }
                }
            }
            BreakCompleteContent(
                minutes = celebrate,
                streak = streak,
                onAnother = {
                    store.clearCelebration()
                    tab = Tab.Break
                },
                onDone = { store.clearCelebration() },
            )
        }
        overlay == Overlay.Setup -> {
            val setup = rememberSetupState()
            SetupPage(
                lockOn = setup.lockOn,
                restricted = setup.restricted,
                onOpenAccessibility = setup.openAccessibility,
                onOpenAppInfo = setup.openAppInfo,
                onBack = closeOverlay,
                onDone = {
                    val start = startPending
                    closeOverlay()
                    tab = Tab.Break
                    if (start && !store.isBreakActive()) startChosenBreak(context, store)
                },
                onLater = closeOverlay,
                pendingMinutes = if (startPending) store.lastMinutes else null,
                consented = setup.consented,
                onConsent = setup.consent,
            )
        }
        overlay == Overlay.Schedules -> SchedulesScreen(onBack = { overlay = Overlay.None })
        overlay == Overlay.Premium -> {
            val prices by Billing.prices.collectAsState()
            val premium = remember(version) { store.isPremium }
            PremiumContent(
                onClose = { overlay = Overlay.None },
                onStartTrial = { yearly ->
                    Analytics.track(context, "purchase_started", mapOf("plan" to if (yearly) "yearly" else "monthly"))
                    val activity = context.findActivity()
                    if (activity == null || !Billing.buy(activity, yearly)) {
                        Billing.refresh(context)
                        Toast.makeText(context, "Premium isn't available right now. Please try again in a moment.", Toast.LENGTH_SHORT).show()
                    }
                },
                onRestore = {
                    Billing.restore(context) { found ->
                        val msg = when (found) {
                            true -> "Premium restored. Welcome back!"
                            false -> "No Premium purchase found on this Google account."
                            null -> "Couldn't reach Google Play. Please try again."
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                },
                prices = prices,
                isPremium = premium,
                onRedeemCode = { code ->
                    store.redeemCode(code).also { ok ->
                        if (ok) Toast.makeText(context, "Premium unlocked", Toast.LENGTH_SHORT).show()
                    }
                },
                onPrivacyChoices = context.findActivity()
                    ?.takeIf { !premium && Ads.privacyOptionsRequired(it) }
                    ?.let { a -> { Ads.showPrivacyOptions(a) } },
            )
        }
        else -> Scaffold(
            containerColor = Palette.Parchment,
            bottomBar = {
                BottomNav(tab) {
                    tab = it
                    startPending = false
                }
            },
        ) { padding ->
            val modifier = Modifier
                .fillMaxSize()
                .background(Palette.Parchment)
                .padding(padding)
            when (tab) {
                Tab.Break -> BreakScreen(
                    modifier,
                    onPickApps = { tab = Tab.Apps },
                    onSetup = { overlay = Overlay.Setup },
                    onPremium = { overlay = Overlay.Premium },
                    onSchedules = { overlay = Overlay.Schedules },
                    onStartNeeds = { need ->
                        startPending = true
                        if (need == StartNeed.Apps) tab = Tab.Apps else overlay = Overlay.Setup
                    },
                )
                Tab.Apps -> AppsScreen(
                    modifier,
                    onDone = {
                        tab = Tab.Break
                        // Came here from Start: carry on to the app lock if that's still missing.
                        if (startPending && missingForStart(store.lockedApps.size, BlockerService.isEnabled(context)) == StartNeed.Lock) {
                            overlay = Overlay.Setup
                        } else {
                            startPending = false
                        }
                    },
                    onBack = {
                        tab = Tab.Break
                        startPending = false
                    },
                    onPremium = { overlay = Overlay.Premium },
                )
                Tab.Progress -> HistoryScreen(modifier)
            }
        }
    }
}
