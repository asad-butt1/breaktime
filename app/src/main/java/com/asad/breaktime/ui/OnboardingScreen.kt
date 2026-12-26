package com.asad.breaktime.ui

import com.asad.breaktime.data.Analytics

import android.widget.Toast
import android.os.Bundle
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.asad.breaktime.data.BreakStore
import com.asad.breaktime.service.BlockerService
import kotlinx.coroutines.delay

private const val PAGES = 3

/**
 * First run: Welcome → How it works → Choose apps. The app-lock permission is asked for later,
 * when the person taps Start for the first time and it's clear why it's needed.
 */
@Composable
fun OnboardingScreen(onFinish: (lockOn: Boolean) -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(enabled = page > 0) { page-- }
    val context = LocalContext.current
    val finish = { onFinish(BlockerService.isEnabled(context)) }
    LaunchedEffect(page) {
        Analytics.screen(context, listOf("welcome", "how_it_works", "choose_apps")[page.coerceAtMost(2)])
    }

    when (page) {
        0 -> WelcomePage(onNext = { page = 1 }, onSkip = { page = 2 })
        1 -> HowItWorksPage(onBack = { page = 0 }, onNext = { page = 2 })
        else -> AppsScreen(
            Modifier.background(Palette.Parchment).statusBarsPadding().navigationBarsPadding(),
            onDone = finish,
            onPremium = null,
            onBack = { page = 1 },
            onSkip = finish,
        )
    }
}

@Composable
private fun OnboardingFrame(
    pageIndex: Int?,
    onBack: (() -> Unit)?,
    bottom: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Parchment)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        val pill: @Composable () -> Unit = { if (pageIndex != null) StatusLabel("${pageIndex + 1} of $PAGES") }
        if (onBack == null) {
            BrandHeader { pill() }
        } else {
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.padding(start = 0.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Palette.DeepPine)
                }
                Spacer(Modifier.weight(1f))
                pill()
            }
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = 8.dp),
            content = content,
        )
        if (pageIndex != null) {
            PageDots(PAGES, pageIndex, Modifier.align(Alignment.CenterHorizontally).padding(vertical = 16.dp))
        } else {
            Spacer(Modifier.height(16.dp))
        }
        bottom()
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun WelcomePage(onNext: () -> Unit, onSkip: () -> Unit) {
    OnboardingFrame(
        pageIndex = 0,
        onBack = null,
        bottom = {
            PrimaryButton("Next", onNext, showArrow = true)
            TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
                Text("Skip", style = MaterialTheme.typography.labelLarge, color = Palette.DeepPine)
            }
        },
    ) {
        Landscape(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(24.dp)),
        ) {
            Text(
                "A LITTLE ROOM TO BREATHE",
                style = MaterialTheme.typography.labelSmall,
                color = Palette.DeepPine,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.85f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
        Spacer(Modifier.height(28.dp))
        Text(
            "Welcome to\nBreakTime",
            style = MaterialTheme.typography.headlineLarge,
            color = Palette.DeepPine,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Get a little time back from endless scrolling.",
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private data class HowStep(val icon: ImageVector, val tile: Color, val title: String, val body: String)

private val HOW_STEPS = listOf(
    HowStep(Icons.Rounded.GridView, Palette.SoftSage, "Pick your distracting apps", "Choose the feeds and AI apps you want to pause."),
    HowStep(Icons.Rounded.AccessTime, Palette.MorningSky, "Set a break timer", "Decide how much time to take for yourself."),
    HowStep(Icons.Rounded.Lock, Palette.SoftSage, "Your chosen apps stay locked", "They're paused for the length of your break."),
    HowStep(Icons.Rounded.Spa, Palette.Sunlight, "Go outside, breathe or reset", "Take a walk, stretch or enjoy a quiet moment."),
    HowStep(Icons.Rounded.WbSunny, Palette.SoftSage, "Unlock and build your streak", "Your apps unlock when the timer ends."),
)

@Composable
fun HowItWorksPage(onBack: () -> Unit, onNext: () -> Unit) {
    OnboardingFrame(
        pageIndex = 1,
        onBack = onBack,
        bottom = { PrimaryButton("Next", onNext, showArrow = true) },
    ) {
        ScreenTitle("How it works", "Five small steps to a real break.")
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HOW_STEPS.forEachIndexed { i, step ->
                AppCard(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        IconTile(step.icon, container = step.tile, size = 34.dp)
                        Column(Modifier.weight(1f)) {
                            Text(step.title, style = MaterialTheme.typography.titleSmall, color = Palette.DeepPine)
                            Text(step.body, style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                        }
                        Text("0${i + 1}", style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
                    }
                }
            }
        }
    }
}

@Composable
fun SetupPage(
    lockOn: Boolean,
    restricted: Boolean,
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onLater: () -> Unit,
    consented: Boolean = true,
    onConsent: () -> Unit = {},
    /** Set when the person came here by tapping Start: the break they're waiting to begin, in minutes. */
    pendingMinutes: Int? = null,
) {
    val breakName = pendingMinutes?.let { "${formatDuration(it)} break" }
    OnboardingFrame(
        pageIndex = null,
        onBack = onBack,
        bottom = {
            // While the permission explanation is showing, its own two buttons are the only choices.
            if (lockOn) {
                PrimaryButton(if (breakName != null) "Start my $breakName" else "Done", onDone)
            } else if (consented) {
                PrimaryButton("Open phone settings", onOpenAccessibility, showArrow = true)
                TextButton(onClick = onLater, modifier = Modifier.fillMaxWidth()) {
                    Text("Not now", style = MaterialTheme.typography.labelLarge, color = Palette.DeepPine)
                }
            }
        },
    ) {
        SetupContent(lockOn, restricted, onOpenAccessibility, onOpenAppInfo, consented, onConsent, onLater, breakName)
    }
}

/** The explanation + numbered steps for turning on app lock. */
@Composable
fun SetupContent(
    lockOn: Boolean,
    restricted: Boolean,
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
    consented: Boolean = true,
    onConsent: () -> Unit = {},
    onDecline: () -> Unit = {},
    breakName: String? = null,
) {
    when {
        breakName == null -> ScreenTitle("Set up app lock", "One quick permission lets BreakTime pause the apps you choose.")
        lockOn -> ScreenTitle("You're ready", "Your $breakName can start now.")
        else -> ScreenTitle("One last step", "Turn on app lock once, and your $breakName can start.")
    }
    Spacer(Modifier.height(16.dp))
    if (lockOn) {
        LockOnCard()
        if (isXiaomi()) {
            Spacer(Modifier.height(12.dp))
            XiaomiPopupCard()
        }
        return
    }
    if (!consented) {
        DisclosureCard(onAgree = onConsent, onDecline = onDecline)
        return
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Palette.MorningSky)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Rounded.VerifiedUser, null, tint = Palette.Forest, modifier = Modifier.size(18.dp))
        Text(
            "BreakTime never reads your screen, messages or passwords. Your app activity stays on this phone.",
            style = MaterialTheme.typography.bodySmall,
            color = Palette.DeepPine,
        )
    }
    Spacer(Modifier.height(12.dp))

    val steps = if (restricted) {
        listOf<Triple<String, String, Pair<String, () -> Unit>?>>(
            Triple("Find BreakTime", "Open Accessibility → Installed apps → BreakTime app lock. If it says \"Restricted setting\", tap OK.", "Open Accessibility" to onOpenAccessibility),
            Triple("Allow access if Android blocks it", "In App info, tap ⋮ at the top, then Allow restricted settings.", "Open app info" to onOpenAppInfo),
            Triple("Turn on the app lock", "Go back to Accessibility and switch on BreakTime app lock.", "Open Accessibility" to onOpenAccessibility),
        )
    } else {
        // Both steps happen on the same Settings screen, opened by the big button at the bottom.
        listOf<Triple<String, String, Pair<String, () -> Unit>?>>(
            Triple("Find BreakTime", "Tap the button below, then Installed apps → BreakTime app lock.", null),
            Triple("Turn on the app lock", "Switch it on, then tap Allow. BreakTime opens again by itself.", null),
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        steps.forEachIndexed { i, (title, body, action) ->
            AppCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Palette.SoftSage),
                        contentAlignment = Alignment.Center,
                    ) { Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = Palette.Forest) }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(title, style = MaterialTheme.typography.titleSmall, color = Palette.DeepPine)
                        Text(body, style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                        if (action != null) {
                            Spacer(Modifier.height(4.dp))
                            LinkPill(action.first, action.second)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Google Play "prominent disclosure": explains the Accessibility use and asks for
 * consent before the user is sent to Accessibility settings.
 */
@Composable
fun DisclosureCard(onAgree: () -> Unit, onDecline: () -> Unit) {
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconTile(Icons.Rounded.VerifiedUser, container = Palette.MorningSky, size = 36.dp)
                Text("Why BreakTime needs this", style = MaterialTheme.typography.titleMedium, color = Palette.DeepPine)
            }
            Text(
                "To pause apps like Instagram during your break, BreakTime needs one Android permission called Accessibility. Without it, BreakTime can't lock any apps.",
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.DeepPine,
            )
            DisclosurePoint("What it sees", "Only which app you open, like \"Instagram\". That's how it knows when to show the break screen.")
            DisclosurePoint("What it never sees", "What's on your screen, your messages, passwords or anything you type.")
            DisclosurePoint("Your privacy", "This stays on your phone. It's never saved or sent anywhere.")
            DisclosurePoint("You're in control", "You can turn it off any time in your phone's Settings.")
            Spacer(Modifier.height(4.dp))
            PrimaryButton("Agree and continue", onAgree)
            TextButton(onClick = onDecline, modifier = Modifier.fillMaxWidth()) {
                Text("Not now", style = MaterialTheme.typography.labelLarge, color = Palette.DeepPine)
            }

        }
    }
}

@Composable
private fun DisclosurePoint(title: String, body: String) {
    Column {
        Text(title, style = MaterialTheme.typography.titleSmall, color = Palette.DeepPine)
        Text(body, style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
    }
}

/** Xiaomi, Redmi and POCO phones hide the break screen unless background pop-ups are allowed. */
fun isXiaomi(): Boolean =
    Build.MANUFACTURER.lowercase() in setOf("xiaomi", "redmi", "poco")

@Composable
private fun XiaomiPopupCard() {
    val context = LocalContext.current
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("One more step on Xiaomi", style = MaterialTheme.typography.titleSmall, color = Palette.DeepPine)
            Text(
                "To show the break screen, open Other permissions and allow \"Display pop-up windows while running in the background\".",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.Muted,
            )
            Spacer(Modifier.height(4.dp))
            LinkPill("Open permissions") { openXiaomiPermissions(context) }
        }
    }
}

private fun openXiaomiPermissions(context: Context) {
    val miui = Intent("miui.intent.action.APP_PERM_EDITOR")
        .setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
        .putExtra("extra_pkgname", context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(miui)
    } catch (e: Exception) {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

@Composable
private fun LockOnCard() {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Palette.SoftSage)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Palette.Forest),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
        Spacer(Modifier.height(12.dp))
        Text("App lock is on", style = MaterialTheme.typography.titleLarge, color = Palette.DeepPine)
        Spacer(Modifier.height(4.dp))
        Text(
            "You're all set. BreakTime can now pause the apps you choose during a break.",
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.Muted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LinkPill(text: String, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(Palette.SoftSage)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = Palette.Forest)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Palette.Forest, modifier = Modifier.size(16.dp))
    }
}

// ---------------------------------------------------------------- Setup state helpers

class SetupState(
    val lockOn: Boolean,
    val restricted: Boolean,
    val consented: Boolean,
    val consent: () -> Unit,
    val openAccessibility: () -> Unit,
    val openAppInfo: () -> Unit,
)

/** Polls whether app lock is on, and works out whether Android will show the restricted-setting step. */
@Composable
fun rememberSetupState(): SetupState {
    val context = LocalContext.current
    var lockOn by remember { mutableStateOf(BlockerService.isEnabled(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = BlockerService.isEnabled(context)
            if (now && !lockOn) Analytics.track(context, "setup_lock_turned_on")
            lockOn = now
            delay(1000)
        }
    }
    val restricted = remember { Build.VERSION.SDK_INT >= 33 && !installedFromPlayStore(context) }
    val store = remember { BreakStore.get(context) }
    var consented by remember { mutableStateOf(store.accessibilityConsent) }
    return SetupState(
        lockOn = lockOn,
        restricted = restricted,
        consented = consented,
        consent = {
            Analytics.track(context, "setup_consent_given")
            store.accessibilityConsent = true
            consented = true
        },
        openAccessibility = {
            Analytics.track(context, "setup_open_accessibility")
            store.awaitingLockSetupAt = System.currentTimeMillis()
            // The ":settings:" extras make many phones (Pixel, Samsung, ...) scroll to and highlight
            // BreakTime in the list. Phones that don't support them just open the normal list.
            val key = ComponentName(context, BlockerService::class.java).flattenToString()
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(":settings:fragment_args_key", key)
                .putExtra(":settings:show_fragment_args", Bundle().apply { putString(":settings:fragment_args_key", key) })
            context.startActivity(intent)
            Toast.makeText(context, "Find BreakTime (it may be under Installed apps) and turn it on", Toast.LENGTH_LONG).show()
        },
        openAppInfo = {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        },
    )
}

private fun installedFromPlayStore(context: Context): Boolean = try {
    val installer = if (Build.VERSION.SDK_INT >= 30) {
        context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
    } else {
        @Suppress("DEPRECATION")
        context.packageManager.getInstallerPackageName(context.packageName)
    }
    installer == "com.android.vending"
} catch (e: Exception) {
    false
}
