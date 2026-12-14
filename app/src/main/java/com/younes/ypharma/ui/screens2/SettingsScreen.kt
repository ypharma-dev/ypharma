package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.AppLanguage
import com.younes.ypharma.AppSettings
import com.younes.ypharma.data.AuthStore
import com.younes.ypharma.data.TierRemote
import com.younes.ypharma.data.TierServer
import com.younes.ypharma.data.UserTierManager
import com.younes.ypharma.ui.components.MyAvatarState
import com.younes.ypharma.ui.components.RoleAvatars
import com.younes.ypharma.ui.components.UserIdentity
import com.younes.ypharma.ui.components.VerifiedBadge
import com.younes.ypharma.ui.components.YpBottomNav
import com.younes.ypharma.ui.components.YpIcon
import com.younes.ypharma.ui.components.YpIcons
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.LocalAppTheme
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.ar
import com.younes.ypharma.ui.theme.YpColor
import com.younes.ypharma.ui.theme.YpFont
import com.younes.ypharma.ui.theme.YpType
import com.younes.ypharma.ui.theme.ThemeMode as AppThemeMode

enum class AppStyle(val labelEn: String, val labelAr: String) {
    STANDARD("Standard", "الأساسي"),
    GLASS("Glass", "الزجاجي")
}

enum class ThemeMode(val labelEn: String, val labelAr: String) {
    AUTO("Auto", "تلقائي"),
    LIGHT("Light", "فاتح"),
    DARK("Dark", "داكن")
}

enum class BgStyle(val labelEn: String, val labelAr: String) {
    MESH("Mesh", "ألوان ناعمة"),
    SILK("Silk", "خطوط انسيابية"),
    PLAIN("Plain", "بسيط"),
    DOTS("Dots", "نقاط")
}

enum class ButtonShape(val labelEn: String, val labelAr: String) {
    PILL("Pill", "كبسولة"),
    ROUNDED("Rounded", "دائري"),
    SOFT_SQUARE("Soft square", "مربع ناعم")
}

/**
 * Settings & Appearance, rebuilt to Moa's mockup and spec of 10 Dec 2026.
 *
 * The screen draws from the same tokens as the drug details and home redesigns ([ddTokens], [DdCard],
 * [ddSt], [DdLtr]) so a card here and a card there cannot drift apart, and the four themes are the
 * app's own two axes (STANDARD/GLASS x LIGHT/DARK) rather than a fourth palette.
 *
 * Nothing in the ViewModel, the repository, DataStore, the scraping guard, the invite-code flow, talk
 * or sign-out changed: this file reads the same state it always read and calls the same callbacks.
 */
@Composable
fun SettingsScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenEditAccount: () -> Unit = {},
    onOpenCommunity: () -> Unit = {},
    onOpenVerification: () -> Unit = {},
    onOpenSupport: () -> Unit = {},
    onOpenUpdates: () -> Unit = {},
    onOpenPolicy: (String) -> Unit = {},
    onOpenBlocked: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onSelectTab: (String) -> Unit = {}
) {
    var verTick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        if (AuthStore.signedInId != null && AuthStore.refreshSession()) verTick++
    }

    // Appearance state is read from AppThemeState and written back to it, and nowhere else. It used to be
    // mirrored in local state, which meant a row could show one style while the screen drew another.
    val appStyle = if (AppThemeState.style == ThemeStyle.GLASS) AppStyle.GLASS else AppStyle.STANDARD
    val themeMode = when (AppThemeState.mode) {
        AppThemeMode.DARK -> ThemeMode.DARK
        AppThemeMode.AUTO -> ThemeMode.AUTO
        else -> ThemeMode.LIGHT
    }
    val bgStyle = BgStyle.values()[AppThemeState.bgStyle.coerceIn(0, BgStyle.values().lastIndex)]
    val selectedAccentColor = AppThemeState.accentIndex
    // The palette's own list: 0 mint, 1 cyan, 2 blue, 3 purple, 4 pink, 5 gold, in that order.
    val accentColors = AppThemeState.accents
    val setStyle: (AppStyle) -> Unit = { style ->
        AppThemeState.style = if (style == AppStyle.GLASS) ThemeStyle.GLASS else ThemeStyle.STANDARD
    }
    val setMode: (ThemeMode) -> Unit = { mode ->
        AppThemeState.mode = when (mode) {
            ThemeMode.DARK -> AppThemeMode.DARK
            ThemeMode.AUTO -> AppThemeMode.AUTO
            else -> AppThemeMode.LIGHT
        }
    }

    // Verification & notifications
    val notifCtx = androidx.compose.ui.platform.LocalContext.current
    var notificationsGranted by remember {
        mutableStateOf(androidx.core.app.NotificationManagerCompat.from(notifCtx).areNotificationsEnabled())
    }
    val openNotifSettings = {
        val i = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, notifCtx.packageName)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        try { notifCtx.startActivity(i) } catch (_: Exception) {}
    }
    val notifPermLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = androidx.core.app.NotificationManagerCompat.from(notifCtx).areNotificationsEnabled()
        if (!granted && !notificationsGranted) openNotifSettings()
    }
    val notifLifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(notifLifecycle) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME)
                notificationsGranted = androidx.core.app.NotificationManagerCompat.from(notifCtx).areNotificationsEnabled()
        }
        notifLifecycle.lifecycle.addObserver(obs)
        onDispose { notifLifecycle.lifecycle.removeObserver(obs) }
    }
    // Persisted, and read by the presence heartbeat: this switch used to change nothing.
    val onlineStatus = AppSettings.onlineStatus

    val tokens = ddTokens()
    // The accent the rest of the app is drawing right now (lightened in the dark themes so it reads on
    // black). Reading it from the resolved palette is what makes the bottom-nav indicator and the
    // controls on this screen change together when a swatch is picked.
    val accent = LocalAppTheme.current.accent
    val verified = verTick >= 0 && AuthStore.isVerified()
    val role = AuthStore.requestedRole()
    var showSignOut by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalDetailFont provides if (arabic) YpFont.Cairo else YpFont.Quicksand) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                YpBottomNav(
                    activeId = "more",
                    onSelect = onSelectTab,
                    arabic = arabic
                )
            }
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .background(tokens.canvas)
                    .ddGlassLights(tokens)
                    .settingsPattern(AppThemeState.bgStyle, accent, tokens.isDark)
                    .padding(padding)
            ) {
                SettingsHeader(arabic = arabic, tokens = tokens, onBack = onBack)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        SettingsProfileCard(
                            arabic = arabic,
                            tokens = tokens,
                            accent = accent,
                            verified = verified,
                            role = role,
                            onOpenProfile = onOpenProfile,
                            onOpenEditAccount = onOpenEditAccount
                        )
                    }
                    item {
                        SettingsAppearanceCard(
                            arabic = arabic,
                            tokens = tokens,
                            accent = accent,
                            appStyle = appStyle,
                            onStyle = setStyle,
                            themeMode = themeMode,
                            onMode = setMode,
                            bgStyle = bgStyle,
                            onBg = { bg -> AppThemeState.setBg(bg.ordinal) },
                            accentIndex = selectedAccentColor,
                            accentColors = accentColors,
                            onAccent = { index -> AppThemeState.setAccent(index) }
                        )
                    }
                    item { SettingsTierCard(arabic = arabic, tokens = tokens, accent = accent) }
                    item { SettingsLanguageCard(arabic = arabic, tokens = tokens, accent = accent) }
                    item {
                        SettingsNotificationsCard(
                            arabic = arabic,
                            tokens = tokens,
                            granted = notificationsGranted,
                            onOpen = {
                                if (notificationsGranted) openNotifSettings()
                                else if (android.os.Build.VERSION.SDK_INT >= 33)
                                    notifPermLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                else openNotifSettings()
                            }
                        )
                    }
                    item {
                        SettingsTalkCard(
                            arabic = arabic,
                            tokens = tokens,
                            accent = accent,
                            onlineStatus = onlineStatus,
                            verified = verified,
                            onOnlineChange = { AppSettings.updateOnlineStatus(it) },
                            onOpenCommunity = onOpenCommunity,
                            onOpenBlocked = onOpenBlocked,
                            onOpenNotifications = onOpenNotifications,
                            onOpenVerification = onOpenVerification
                        )
                    }
                    item { SettingsSupportCard(arabic = arabic, tokens = tokens, accent = accent, onOpen = onOpenSupport) }
                    item { SettingsStandardsCard(arabic = arabic, tokens = tokens, onOpenPolicy = onOpenPolicy) }
                    item { UpdateSectionCard(arabic = arabic, tokens = tokens, onOpenUpdates = onOpenUpdates) }
                    item {
                        Text(
                            text = if (arabic) "الخصوصية: تُرسل تقارير أخطاء تقنية تلقائيًا لتحسين التطبيق: طراز الجهاز، إصدار أندرويد والتطبيق، الشاشة والوقت فقط. لا تُرسل بيانات الحساب أو البحث. تعليق البلاغ اختياري ويصل للإدارة عند اتصال الإنترنت."
                            else "Privacy: automatic technical error reports include device model, Android/app version, screen and time only. Account details and search text are not sent. Report comments are optional and reach the admin team when online.",
                            style = ddSt(11f, FontWeight.Normal, tokens.textSecondary),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                    if (AuthStore.signedInId != null) {
                        item {
                            val danger = if (tokens.isDark) Color(0xFFFB7185) else Color(0xFFC81E42)
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFFC81E42).copy(alpha = 0.08f))
                                    .border(1.dp, Color(0xFFC81E42).copy(alpha = 0.40f), RoundedCornerShape(16.dp))
                                    .clickable { showSignOut = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    YpIcon(YpIcons.Logout, null, danger, size = 16.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (arabic) "تسجيل الخروج" else "Sign out",
                                        style = ddSt(12f, FontWeight.ExtraBold, danger)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showSignOut) {
            SignOutSheet(
                arabic = arabic,
                tokens = tokens,
                accountName = UserIdentity.name(
                    AuthStore.displayName(arabic) ?: (AuthStore.signedInId ?: ""),
                    arabic,
                    withTitle = AuthStore.signedInId != null && role in listOf("pharmacist", "doctor", "dentist")
                ),
                onDismiss = { showSignOut = false },
                onConfirm = {
                    showSignOut = false
                    AuthStore.signOut()
                    onSignOut()
                }
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Page chrome: the curved header and the background pattern
// ---------------------------------------------------------------------------------------------

/** The header: 28dp bottom curve, the 36dp back control, the title centred on the screen. */
@Composable
private fun SettingsHeader(arabic: Boolean, tokens: DdTokens, onBack: () -> Unit) {
    val shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
    Box(Modifier.fillMaxWidth().clip(shape).background(tokens.header)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                // Mirrored by hand, not by a left/right chevron: the arrow points the way the page goes.
                YpIcon(
                    if (arabic) YpIcons.ArrowRight else YpIcons.ArrowLeft,
                    if (arabic) "رجوع" else "Back",
                    tokens.headerInk,
                    size = 20.dp
                )
            }
            Text(
                text = if (arabic) "الإعدادات والمظهر" else "Settings & Appearance",
                style = ddSt(16f, FontWeight.ExtraBold, tokens.headerInk),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            // Same width as the back control, so the title sits on the screen's centre line.
            Spacer(Modifier.size(36.dp))
        }
        tokens.headerHairline?.let { hair ->
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(hair))
        }
    }
}

/**
 * The background-pattern layer the spec draws behind the list (spec §2).
 *
 * This screen paints its own page canvas, which covers the app-wide pattern pass in YpharmaTheme, so
 * the four choices would have looked like they did nothing on the one screen where they are chosen.
 * The four settings are the app's existing ones, in the spec's order:
 *   0 ألوان ناعمة (soft) · 1 خطوط انسيابية (lines) · 3 نقاط (dots) · 2 بسيط (minimal, nothing drawn)
 *
 * The spec gives the line colour at 16% and a further 0.28 opacity; multiplied, that is 4.5% emerald
 * on the light canvas and draws nothing, so the 16% is the drawn alpha. The dark themes damp it to
 * 0.28 of that: a loud pattern under a translucent dark sheet is noise, which is the same reason the
 * app-wide pass damps its pattern in dark.
 */
private fun Modifier.settingsPattern(style: Int, accent: Color, dark: Boolean): Modifier = this.drawBehind {
    if (style == 2) return@drawBehind
    when (style) {
        0 -> {
            drawRect(
                Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(size.width * 0.16f, size.height * 0.06f),
                    radius = size.width * 1.10f
                )
            )
            drawRect(
                Brush.radialGradient(
                    listOf(Color(0xFF10B981).copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.44f),
                    radius = size.width * 0.95f
                )
            )
        }
        1 -> {
            val step = 18.dp.toPx()
            val ink = accent.copy(alpha = 0.16f * (if (dark) 0.28f else 1f))
            val stroke = 1.dp.toPx()
            rotate(degrees = -35f) {
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(ink, Offset(x, -size.height), Offset(x, size.height * 2f), strokeWidth = stroke)
                    x += step
                }
            }
        }
        3 -> {
            val step = 16.dp.toPx()
            val ink = Color(0xFF94A3B8).copy(alpha = 0.35f * (if (dark) 0.6f else 1f))
            val r = 0.5.dp.toPx().coerceAtLeast(1f)
            var y = step / 2f
            while (y < size.height) {
                var x = step / 2f
                while (x < size.width) {
                    drawCircle(ink, radius = r, center = Offset(x, y))
                    x += step
                }
                y += step
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Cards
// ---------------------------------------------------------------------------------------------

@Composable
private fun SettingsProfileCard(
    arabic: Boolean,
    tokens: DdTokens,
    accent: Color,
    verified: Boolean,
    role: String,
    onOpenProfile: () -> Unit,
    onOpenEditAccount: () -> Unit
) {
    val nm = AuthStore.displayName(arabic)
    val shown = if (nm.isNullOrBlank())
        (AuthStore.signedInId?.substringBefore("@") ?: (if (arabic) "ضيف" else "Guest"))
    else nm
    val name = UserIdentity.name(
        shown, arabic,
        withTitle = AuthStore.signedInId != null && role in listOf("pharmacist", "doctor", "dentist")
    )
    // The badge's ring has to be the card's own colour or it reads as a floating dot on the sheet.
    val ring = if (tokens.isDark) Color(0xFF18181B) else Color.White
    DdCard(tokens, radius = 24.dp, padding = 0.dp, watermark = {
        SettingsWatermark(YpIcons.BadgeCheck, 80.dp, tokens.emerald.copy(alpha = 0.09f), Alignment.TopEnd)
    }) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onOpenProfile).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                SettingsAvatar(56.dp, 16.dp)
                if (verified) {
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 4.dp, y = 4.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(tokens.emerald)
                            .border(2.dp, ring, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        YpIcon(YpIcons.Check, null, Color.White, size = 11.dp)
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = ddSt(16f, FontWeight.ExtraBold, tokens.textPrimary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                // The address keeps its Latin order and its left edge inside an Arabic page.
                DdLtr {
                    Text(
                        text = AuthStore.signedInId ?: (if (arabic) "غير مسجّل" else "Not signed in"),
                        style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(6.dp))
                SettingsVerifiedPill(arabic = arabic, tokens = tokens, verified = verified, role = role)
            }
        }
        SettingsDivider(tokens)
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onOpenEditAccount).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.recessed)
                    .border(1.dp, tokens.recessedBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                YpIcon(YpIcons.User, null, accent, size = 16.dp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (arabic) "الملف العام" else "Public Profile",
                    style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary)
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = if (arabic) "اسم المستخدم، المكان، النبذة، والتخصصات"
                    else "Username, location, bio, and specialties",
                    style = ddSt(11f, FontWeight.Normal, tokens.textSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            SettingsChevron(arabic = arabic, tokens = tokens)
        }
    }
}

@Composable
private fun SettingsVerifiedPill(arabic: Boolean, tokens: DdTokens, verified: Boolean, role: String) {
    val label = if (verified) {
        if (arabic) {
            when (role) {
                "doctor" -> "طبيب موثق"
                "dentist" -> "طبيب أسنان موثق"
                "pharmacist" -> "صيدلي موثق"
                else -> "حساب موثق"
            }
        } else {
            when (role) {
                "doctor" -> "Verified doctor"
                "dentist" -> "Verified dentist"
                "pharmacist" -> "Verified pharmacist"
                else -> "Verified account"
            }
        }
    } else {
        if (arabic) "غير موثق" else "Not verified"
    }
    Row(
        Modifier
            .clip(CircleShape)
            .background(if (verified) tokens.emeraldSurface else tokens.recessed)
            .border(1.dp, if (verified) tokens.emeraldBorder else tokens.recessedBorder, CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (verified) {
            VerifiedBadge(11.dp)
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = label,
            style = ddSt(10f, FontWeight.ExtraBold, if (verified) tokens.emerald else tokens.textSecondary)
        )
    }
}

@Composable
private fun SettingsAppearanceCard(
    arabic: Boolean,
    tokens: DdTokens,
    accent: Color,
    appStyle: AppStyle,
    onStyle: (AppStyle) -> Unit,
    themeMode: ThemeMode,
    onMode: (ThemeMode) -> Unit,
    bgStyle: BgStyle,
    onBg: (BgStyle) -> Unit,
    accentIndex: Int,
    accentColors: List<Color>,
    onAccent: (Int) -> Unit
) {
    DdCard(tokens, radius = 24.dp, padding = 16.dp) {
        SettingsCardHeader(
            text = if (arabic) "المظهر والتخصيص البصري" else "Appearance & Customization",
            tokens = tokens,
            icon = YpIcons.Palette,
            tint = accent
        )
        Spacer(Modifier.height(14.dp))

        SettingsLabel(if (arabic) "النمط البصري" else "Visual Style", tokens)
        Spacer(Modifier.height(6.dp))
        RecessedSegments(
            labels = if (arabic) listOf("الأساسي", "الزجاجي") else listOf("Classic", "Glass"),
            selected = AppStyle.values().indexOf(appStyle),
            tokens = tokens,
            accent = accent,
            onPick = { onStyle(AppStyle.values()[it]) }
        )
        Spacer(Modifier.height(14.dp))

        SettingsLabel(if (arabic) "الوضع" else "Mode", tokens)
        Spacer(Modifier.height(6.dp))
        RecessedSegments(
            labels = if (arabic) listOf("تلقائي", "فاتح", "داكن") else listOf("Auto", "Light", "Dark"),
            selected = ThemeMode.values().indexOf(themeMode),
            tokens = tokens,
            accent = accent,
            onPick = { onMode(ThemeMode.values()[it]) }
        )
        Spacer(Modifier.height(14.dp))

        SettingsLabel(if (arabic) "نمط الخلفية" else "Background Pattern", tokens)
        Spacer(Modifier.height(6.dp))
        // The panel's own order, which is the spec's: soft, lines, dots, then simple.
        ChipSegments(
            labels = if (arabic) listOf("ألوان ناعمة", "خطوط انسيابية", "نقاط", "بسيط")
            else listOf("Soft Colors", "Flow Lines", "Dots", "Minimal"),
            selected = glassBgOrder.indexOf(bgStyle),
            tokens = tokens,
            accent = accent,
            onPick = { onBg(glassBgOrder[it]) }
        )
        Spacer(Modifier.height(14.dp))

        SettingsLabel(if (arabic) "اللون المميز" else "Accent Color", tokens)
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            accentColors.forEachIndexed { index, color ->
                val selected = index == accentIndex
                val name = if (arabic) glassAccentNamesAr.getOrElse(index) { "" }
                else glassAccentNamesEn.getOrElse(index) { "" }
                Box(
                    Modifier
                        .size(44.dp)
                        .semantics { contentDescription = name }
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = { onAccent(index) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // The ring is drawn on a fixed 40dp frame, so picking a colour neither shrinks the
                    // dot nor moves its neighbours.
                    Box(
                        Modifier
                            .size(40.dp)
                            .then(
                                if (selected) Modifier.border(2.dp, color.copy(alpha = 0.45f), CircleShape)
                                else Modifier
                            )
                    )
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background(color),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) YpIcon(YpIcons.Check, null, Color.White, size = 16.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTierCard(arabic: Boolean, tokens: DdTokens, accent: Color) {
    val remaining = UserTierManager.remainingSearchesToday
    val limit = UserTierManager.currentTier.dailyLimit
    val curTier = UserTierManager.currentTier
    val quotaStatus = if (limit == -1) {
        if (arabic) "غير محدود" else "Unlimited"
    } else {
        if (arabic) "متبقي $remaining من $limit" else "$remaining / $limit left"
    }
    val pct = if (limit > 0) ((remaining.toFloat() / limit) * 100f).toInt().coerceIn(0, 100) else 100
    var inviteCode by remember { mutableStateOf("") }
    var redeemMsg by remember { mutableStateOf<String?>(null) }
    var redeemOk by remember { mutableStateOf(false) }
    var redeemBusy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { TierServer.refresh() }
    @Suppress("UNUSED_VARIABLE") val tierVer = TierRemote.version
    val planUntil = TierServer.fmtPlanDate(UserTierManager.planExpiresIso, arabic)

    DdCard(tokens, radius = 24.dp, padding = 16.dp, watermark = {
        SettingsWatermark(YpIcons.Shield, 80.dp, tokens.emerald.copy(alpha = 0.09f), Alignment.BottomEnd)
    }) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (arabic) "مستوى المستخدم وحد الاستخدام" else "User Tier & Usage Limit",
                style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = quotaStatus,
                style = ddSt(10f, FontWeight.ExtraBold, tokens.emerald),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(tokens.emeraldSurface)
                    .border(1.dp, tokens.emeraldBorder, CircleShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        // Arabic carries the Arabic term alone: an English gloss beside an Arabic label is the pattern
        // Moa struck out of this screen today, and "Scraping Guard" never appears in the English copy.
        Text(
            text = if (arabic) "حماية قاعدة البيانات ضد السحب الشامل مع حد استعلام يومي."
            else "Database protection against bulk scraping (Scraping Guard) with a daily query limit.",
            style = ddSt(11f, FontWeight.Normal, tokens.textSecondary)
        )
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.recessed)
                .border(1.dp, tokens.recessedBorder, RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = (if (arabic) curTier.nameAr else curTier.nameEn) +
                        (if (curTier.dailyLimit >= 0) " (${curTier.dailyLimit})" else ""),
                    style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary)
                )
                DdLtr { Text("$pct%", style = ddSt(11f, FontWeight.ExtraBold, accent)) }
            }
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(tokens.textSecondary.copy(alpha = 0.18f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(pct / 100f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(accent)
                )
            }
        }
        if (planUntil.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (arabic) "تنتهي باقتك في $planUntil" else "Your plan expires on $planUntil",
                style = ddSt(11f, FontWeight.Normal, tokens.textSecondary)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (arabic) "تقدر تغيّر الباقة من لوحة الإدارة أو بكود دعوة."
            else "You can change your plan via the Admin Panel or with an invite code.",
            style = ddSt(11f, FontWeight.Normal, tokens.textSecondary)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (arabic) "عندك كود دعوة؟" else "Have an invite code?",
            style = ddSt(11f, FontWeight.ExtraBold, tokens.textPrimary)
        )
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SettingsCodeField(
                value = inviteCode,
                onValueChange = { inviteCode = it.uppercase(); redeemMsg = null },
                enabled = !redeemBusy,
                tokens = tokens,
                accent = accent,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            val canRedeem = !redeemBusy && inviteCode.trim().length >= 4
            Box(
                Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (canRedeem) accent else accent.copy(alpha = 0.45f))
                    .clickable(enabled = canRedeem) {
                        redeemBusy = true; redeemMsg = null
                        TierServer.redeem(inviteCode.trim()) { res ->
                            redeemBusy = false
                            if (res.ok) {
                                redeemOk = true
                                inviteCode = ""
                                val t = res.tier
                                val name = if (t == null) "" else (if (arabic) t.nameAr else t.nameEn)
                                val lim = t?.dailyLimit ?: 0
                                val until = TierServer.fmtPlanDate(res.expiresAtIso, arabic)
                                redeemMsg = if (arabic)
                                    "تم تفعيل الباقة: " + name + (if (lim > 0) " · " + lim + " بحث يوميا" else "") + (if (until.isNotEmpty()) " حتى " + until else "")
                                else
                                    "Plan activated: " + name + (if (lim > 0) " · " + lim + " searches daily" else "") + (if (until.isNotEmpty()) " until " + until else "")
                            } else {
                                redeemOk = false
                                redeemMsg = when (res.error) {
                                    "EXPIRED" -> if (arabic) "الكود منتهي أو وصل لآخر عدد استخدامات." else "This code expired or reached its use limit."
                                    "LOWER_PLAN" -> if (arabic) "باقتك الحالية أعلى من باقة هذا الكود." else "Your current plan is higher than this code's plan."
                                    "RATE_LIMIT" -> if (arabic) "محاولات كثيرة. حاول تاني بعد شوية." else "Too many attempts. Try again later."
                                    "NETWORK" -> if (arabic) "مفيش اتصال بالإنترنت. حاول تاني." else "No connection. Try again."
                                    else -> if (arabic) "الكود غير صحيح. تأكد من الكتابة وحاول تاني." else "Wrong code. Check it and try again."
                                }
                            }
                        }
                    }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (redeemBusy) "..." else (if (arabic) "تفعيل" else "Activate"),
                    style = ddSt(12f, FontWeight.ExtraBold, Color.White)
                )
            }
        }
        redeemMsg?.let { msg ->
            Spacer(Modifier.height(6.dp))
            Text(
                text = msg,
                style = ddSt(11f, FontWeight.SemiBold, if (redeemOk) tokens.emerald else Color(0xFFB3261E))
            )
        }
    }
}

@Composable
private fun SettingsLanguageCard(arabic: Boolean, tokens: DdTokens, accent: Color) {
    DdCard(tokens, radius = 24.dp, padding = 16.dp) {
        SettingsCardHeader(
            text = if (arabic) "اللغة" else "Language",
            tokens = tokens,
            icon = YpIcons.Globe,
            tint = accent
        )
        Spacer(Modifier.height(10.dp))
        RecessedSegments(
            labels = listOf("عربي", "English"),
            selected = if (AppSettings.language == AppLanguage.ARABIC) 0 else 1,
            tokens = tokens,
            accent = accent,
            onPick = { AppSettings.updateLanguage(if (it == 0) AppLanguage.ARABIC else AppLanguage.ENGLISH) }
        )
    }
}

@Composable
private fun SettingsNotificationsCard(
    arabic: Boolean,
    tokens: DdTokens,
    granted: Boolean,
    onOpen: () -> Unit
) {
    DdCard(tokens, radius = 24.dp, padding = 16.dp, watermark = {
        SettingsWatermark(YpIcons.Bell, 64.dp, Color(0xFFF59E0B).copy(alpha = 0.12f), Alignment.BottomEnd)
    }) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (arabic) "إشعارات الجهاز" else "Device Notifications",
                style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            val pillInk = if (granted) tokens.emerald else Color(0xFFDC2626)
            val pillBg = if (granted) tokens.emeraldSurface else Color(0xFFDC2626).copy(alpha = 0.12f)
            val pillBorder = if (granted) tokens.emeraldBorder else Color(0xFFDC2626).copy(alpha = 0.24f)
            Text(
                text = if (granted) (if (arabic) "مفعلة" else "Enabled")
                else (if (arabic) "غير مفعلة" else "Not granted"),
                style = ddSt(10f, FontWeight.ExtraBold, pillInk),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(pillBg)
                    .border(1.dp, pillBorder, CircleShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (arabic) "تنبيهات مواعيد الجرعات والتحديثات والردود في talk."
            else "Dose reminders, app updates, and replies in talk.",
            style = ddSt(11f, FontWeight.Normal, tokens.textSecondary)
        )
        Spacer(Modifier.height(12.dp))
        SettingsWideButton(
            label = if (granted) (if (arabic) "إعدادات الإشعارات" else "Notification Settings")
            else (if (arabic) "السماح بالإشعارات" else "Allow notifications"),
            icon = YpIcons.Gear,
            tokens = tokens,
            onClick = onOpen
        )
    }
}

@Composable
private fun SettingsTalkCard(
    arabic: Boolean,
    tokens: DdTokens,
    accent: Color,
    onlineStatus: Boolean,
    verified: Boolean,
    onOnlineChange: (Boolean) -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenBlocked: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenVerification: () -> Unit
) {
    DdCard(tokens, radius = 24.dp, padding = 0.dp) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (arabic) "إعدادات talk" else "talk Settings",
                style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary)
            )
            YpIcon(YpIcons.Chat, null, accent, size = 16.dp)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (arabic) "حالة التواجد" else "Online status",
                style = ddSt(12f, FontWeight.Bold, tokens.textPrimary)
            )
            Switch(
                checked = onlineStatus,
                onCheckedChange = onOnlineChange,
                colors = ypSwitchColors()
            )
        }
        SettingsDivider(tokens)
        SettingsRow(
            label = if (arabic) "افتح talk" else "Open talk",
            icon = YpIcons.ArrowOut,
            iconTint = accent,
            tokens = tokens,
            arabic = arabic,
            onClick = onOpenCommunity
        )
        SettingsRow(
            label = if (arabic) "المستخدمون المحظورون" else "Blocked users",
            icon = YpIcons.User,
            iconTint = tokens.textSecondary,
            tokens = tokens,
            arabic = arabic,
            onClick = onOpenBlocked
        )
        // Verification is not in the mockup because the mockup is a verified account. It stays here for
        // an unverified one: this row is the only way into the verification screen from Settings.
        if (!verified) {
            SettingsRow(
                label = if (arabic) "توثيق الحساب" else "Verify your account",
                icon = YpIcons.BadgeCheck,
                iconTint = accent,
                tokens = tokens,
                arabic = arabic,
                onClick = onOpenVerification
            )
        }
        SettingsRow(
            label = if (arabic) "الإشعارات" else "Notifications",
            icon = YpIcons.Bell,
            iconTint = tokens.textSecondary,
            tokens = tokens,
            arabic = arabic,
            showDivider = false,
            onClick = onOpenNotifications
        )
    }
}

@Composable
private fun SettingsSupportCard(arabic: Boolean, tokens: DdTokens, accent: Color, onOpen: () -> Unit) {
    DdCard(tokens, radius = 24.dp, padding = 16.dp, watermark = {
        // A deep red at 13% disappears on a dark card, so dark gets a lighter red at a higher alpha.
        val heartInk = if (tokens.isDark) Color(0xFFFF5C7A).copy(alpha = 0.34f)
        else Color(0xFFC81E42).copy(alpha = 0.13f)
        SettingsWatermark(YpIcons.Heart, 64.dp, heartInk, Alignment.BottomEnd)
    }) {
        // Wrapped in a clickable column: the whole card is the target, as it is in the mockup.
        Column(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
            Text(
                text = if (arabic) "دعم التطبيق" else "Support the App",
                style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (arabic) "تعرّف على التطبيق وكيف يساهم دعمك في بناء البنية التحتية."
                else "Learn about YPharma and how your support helps build our infrastructure.",
                style = ddSt(11f, FontWeight.Normal, tokens.textSecondary),
                modifier = Modifier.padding(end = 40.dp)
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (arabic) "فتح صفحة الدعم" else "Open support page",
                    style = ddSt(12f, FontWeight.ExtraBold, accent)
                )
                Spacer(Modifier.width(6.dp))
                YpIcon(
                    if (arabic) YpIcons.ArrowLeft else YpIcons.ArrowRight,
                    null,
                    accent,
                    size = 14.dp
                )
            }
        }
    }
}

@Composable
private fun SettingsStandardsCard(arabic: Boolean, tokens: DdTokens, onOpenPolicy: (String) -> Unit) {
    DdCard(tokens, radius = 24.dp, padding = 0.dp) {
        Text(
            text = if (arabic) "المعايير والخصوصية" else "Standards & Privacy",
            style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
        )
        SettingsRow(
            label = if (arabic) "معايير المجتمع" else "Community guidelines",
            icon = YpIcons.Community,
            iconTint = tokens.textSecondary,
            tokens = tokens,
            arabic = arabic,
            onClick = { onOpenPolicy("community") }
        )
        SettingsRow(
            label = if (arabic) "سياسة الخصوصية" else "Privacy policy",
            icon = YpIcons.Padlock,
            iconTint = tokens.textSecondary,
            tokens = tokens,
            arabic = arabic,
            onClick = { onOpenPolicy("privacy") }
        )
        SettingsRow(
            label = if (arabic) "إخلاء المسؤولية" else "Disclaimer",
            icon = YpIcons.WarningTriangle,
            iconTint = tokens.textSecondary,
            tokens = tokens,
            arabic = arabic,
            showDivider = false,
            onClick = { onOpenPolicy("disclaimer") }
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Small pieces the cards share
// ---------------------------------------------------------------------------------------------

/** A card's watermark: a large glyph rotated -12° and tinted to 8-13% so it never competes with text. */
@Composable
private fun BoxScope.SettingsWatermark(icon: ImageVector, size: Dp, tint: Color, align: Alignment) {
    YpIcon(icon, null, tint, Modifier.align(align).size(size).graphicsLayer(rotationZ = -12f))
}

@Composable
private fun SettingsCardHeader(text: String, tokens: DdTokens, icon: ImageVector, tint: Color) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        YpIcon(icon, null, tint, size = 16.dp)
    }
}

@Composable
private fun SettingsLabel(text: String, tokens: DdTokens) {
    Text(text, style = ddSt(11f, FontWeight.Bold, tokens.textSecondary))
}

@Composable
private fun SettingsDivider(tokens: DdTokens) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.divider))
}

/** The trailing chevron of a row, pointing the way the page reads. */
@Composable
private fun SettingsChevron(arabic: Boolean, tokens: DdTokens) {
    YpIcon(
        if (arabic) YpIcons.ChevronLeft else YpIcons.ChevronRight,
        null,
        tokens.textSecondary,
        size = 16.dp
    )
}

@Composable
private fun SettingsRow(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    tokens: DdTokens,
    arabic: Boolean,
    showDivider: Boolean = true,
    onClick: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            YpIcon(icon, null, iconTint, size = 16.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                text = label,
                style = ddSt(12f, FontWeight.Bold, tokens.textPrimary),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            SettingsChevron(arabic = arabic, tokens = tokens)
        }
        if (showDivider) SettingsDivider(tokens)
    }
}

/** Two or three equal choices inside one recessed trough; the picked one is the accent, as the spec says. */
@Composable
private fun RecessedSegments(
    labels: List<String>,
    selected: Int,
    tokens: DdTokens,
    accent: Color,
    onPick: (Int) -> Unit
) {
    val inner = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.recessed)
            .border(1.dp, tokens.recessedBorder, RoundedCornerShape(16.dp))
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 34.dp)
                    .clip(inner)
                    .background(if (active) accent else Color.Transparent)
                    .selectable(selected = active, role = Role.RadioButton, onClick = { onPick(index) })
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = ddSt(
                        12f,
                        if (active) FontWeight.ExtraBold else FontWeight.Medium,
                        if (active) Color.White else tokens.textPrimary
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Four equal chips with their own outline, for the background patterns: the labels are longer than a
 * trough segment and two of them wrap on a 320dp phone, so the row takes its height from the tallest
 * chip instead of clipping.
 */
@Composable
private fun ChipSegments(
    labels: List<String>,
    selected: Int,
    tokens: DdTokens,
    accent: Color,
    onPick: (Int) -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 40.dp)
                    .clip(shape)
                    .background(if (active) accent else Color.Transparent)
                    .border(
                        1.dp,
                        if (active) accent else tokens.textSecondary.copy(alpha = 0.20f),
                        shape
                    )
                    .selectable(selected = active, role = Role.RadioButton, onClick = { onPick(index) })
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = ddSt(
                        11f,
                        if (active) FontWeight.ExtraBold else FontWeight.Medium,
                        if (active) Color.White else tokens.textPrimary
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** The 40dp full-width action the spec gives the notifications and update cards. */
@Composable
private fun SettingsWideButton(label: String, icon: ImageVector, tokens: DdTokens, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    // The wide button is the light theme's near-black pill with white type. In dark it used to be
    // white at 10%, which lands as a grey pill carrying white text: the label washed out against the
    // card. It keeps the same near-black fill in both themes, with a hairline edge so the pill still
    // reads as a control on a dark card.
    val fill = Color(0xFF141926)
    Row(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(shape)
            .background(fill)
            .border(1.dp, if (tokens.isDark) Color.White.copy(alpha = 0.22f) else Color.Transparent, shape)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        YpIcon(icon, null, Color.White, size = 14.dp)
        Spacer(Modifier.width(8.dp))
        Text(label, style = ddSt(12f, FontWeight.ExtraBold, Color.White))
    }
}

/** The invite-code field: 40dp, recessed, and always left-to-right with a start-aligned placeholder. */
@Composable
private fun SettingsCodeField(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    tokens: DdTokens,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier
                .height(40.dp)
                .clip(shape)
                .background(tokens.recessed)
                .border(1.dp, tokens.recessedBorder, shape)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = "PRO-XXXX-XXXX",
                    style = ddSt(12f, FontWeight.Bold, tokens.textSecondary.copy(alpha = 0.75f))
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                enabled = enabled,
                textStyle = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                    textDirection = TextDirection.Ltr
                ),
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * The signed-in user's avatar at the spec's 56dp rounded square. It reads the same source as
 * [MyAvatar] (the uploaded photo, else the drawn role avatar) but keeps the square frame the mockup
 * asks for; MyAvatar clips to a circle, which is what the profile screen draws.
 */
@Composable
private fun SettingsAvatar(size: Dp, radius: Dp) {
    androidx.compose.runtime.LaunchedEffect(Unit) { MyAvatarState.ensureLoaded() }
    val shape = RoundedCornerShape(radius)
    Box(Modifier.size(size).clip(shape)) {
        val bmp = MyAvatarState.bmp
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size)
            )
        } else {
            Image(
                painter = painterResource(
                    id = RoleAvatars.drawableFor(
                        AuthStore.requestedRole(),
                        AuthStore.signedInId ?: "guest"
                    )
                ),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size)
            )
        }
    }
}

/** The sign-out confirmation: a sheet, so the destructive button is never one tap away. */
@Composable
private fun SignOutSheet(
    arabic: Boolean,
    tokens: DdTokens,
    accountName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (tokens.isDark) Color(0xFF18181B) else Color.White,
        contentColor = tokens.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text(
                text = if (arabic) "تأكيد تسجيل الخروج" else "Confirm Sign Out",
                style = ddSt(16f, FontWeight.ExtraBold, tokens.textPrimary)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (arabic) "هل أنت متأكد من تسجيل الخروج من حساب $accountName؟"
                else "Are you sure you want to sign out of $accountName?",
                style = ddSt(12f, FontWeight.Normal, tokens.textSecondary)
            )
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFC81E42))
                        .clickable(onClick = onConfirm),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (arabic) "نعم، خروج" else "Yes, Sign Out",
                        style = ddSt(12f, FontWeight.ExtraBold, Color.White)
                    )
                }
                Box(
                    Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.recessed)
                        .border(1.dp, tokens.recessedBorder, RoundedCornerShape(12.dp))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (arabic) "إلغاء" else "Cancel",
                        style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary)
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The glass Appearance panel
// ---------------------------------------------------------------------------------------------

/** Which row is open. An enum, not three magic strings, so a typo is a compile error. */
private enum class GlassOpenRow { Style, Mode, Background }

/** The background styles in the order the panel lists them. */
private val glassBgOrder = listOf(BgStyle.MESH, BgStyle.SILK, BgStyle.DOTS, BgStyle.PLAIN)

/** The accent names, in AppThemeState.accents order, used as the spoken label of each dot. */
private val glassAccentNamesAr = listOf("قرمزي", "زمردي", "سماوي", "أزرق", "بنفسجي", "ذهبي")
private val glassAccentNamesEn = listOf("Crimson", "Emerald", "Sky", "Blue", "Purple", "Amber")
