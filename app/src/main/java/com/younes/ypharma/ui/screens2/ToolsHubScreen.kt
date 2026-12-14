package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.ypharma.Recents
import com.younes.ypharma.ui.components.NotifBadge
import com.younes.ypharma.ui.components.YpIcon
import com.younes.ypharma.ui.components.YpIcons
import com.younes.ypharma.ui.components.YpNavItems
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.theme.*
import kotlinx.coroutines.flow.first

/**
 * Tools hub, rebuilt to the mockup Moa sent on 11 Dec 2026.
 *
 * Six destinations in two balanced grids, 2x2 then 2x1, so no row is left with an orphan gap. Each
 * card carries a short two-word badge and the tool's own glyph as a large faint watermark tilted 12
 * degrees behind the text; the counts the app really holds (today's doses, saved medicines, unread
 * alerts) sit beside the badge as a small number, never as the badge itself (Moa, 11 Dec, 10:03).
 *
 * Routes are unchanged: every card opens exactly what the old list opened, and the bottom bar keeps
 * its five tabs with Tools active.
 */
private data class ToolCard(
    val key: String,
    val icon: ImageVector,
    val titleAr: String,
    val titleEn: String,
    val subAr: String,
    val subEn: String,
    val badgeAr: String,
    val badgeEn: String,
    val accent: Color,
    /** The same accent lifted for the two dark themes, where the base tone is unreadable on the card. */
    val accentDark: Color,
    val badgeAlpha: Float = 0.12f,
    /**
     * The live count beside the badge, with the short unit that makes the number mean something.
     * Null means the store never answered: no chip, exactly as for a real zero, but a zero is a
     * claim this card is not entitled to make when the read failed.
     */
    val count: Int? = null,
    val countUnitAr: String = "",
    val countUnitEn: String = "",
    val countDot: Boolean = false,
)

private fun toolCards(arabic: Boolean, dosesToday: Int?, savedCount: Int?, newAlerts: Int?) = listOf(
    ToolCard(
        "interactions", YpIcons.ShieldAlert,
        "التداخلات الدوائية", "Drug interactions",
        "ما تسجله النشرات الرسمية", "What the official labels record",
        "أمان دوائي", "Safety check",
        Color(0xFFC81E42), Color(0xFFFB7185),
    ),
    ToolCard(
        "dose_calc", YpIcons.Calculator,
        "حساب الجرعة", "Dose calculator",
        "احسب الجرعة بدقة", "Work the dose out precisely",
        "بالوزن أو السن", "By weight or age",
        Color(0xFF10B981), Color(0xFF34D399),
    ),
    ToolCard(
        "alternatives", YpIcons.SwapArrows,
        "البدائل", "Alternatives",
        "نفس المادة الفعالة من شركات أخرى", "Same active ingredient, other companies",
        "بدائل متطابقة", "Matching alternatives",
        Color(0xFF0EA5E9), Color(0xFF38BDF8),
    ),
    ToolCard(
        "reminders", YpIcons.Schedule,
        "التذكيرات", "Reminders",
        "جرعاتك اليومية", "Your daily doses",
        "مواعيد يومية", "Daily doses",
        Color(0xFF6366F1), Color(0xFFA5B4FC),
        count = dosesToday, countUnitAr = "اليوم", countUnitEn = "today",
    ),
    ToolCard(
        "saved", YpIcons.Bookmark,
        "المحفوظات", "Saved",
        "الأدوية التي حفظتها", "Medicines you saved",
        "أدويتك المحفوظة", "Saved medicines",
        Color(0xFFE11D48), Color(0xFFFB7185),
        count = savedCount, countUnitAr = "محفوظة", countUnitEn = "saved",
    ),
    ToolCard(
        "notifications", YpIcons.NotificationsActive,
        "الإشعارات", "Notifications",
        "تحديثات وإشعارات", "Alerts and updates",
        "تنبيهات جديدة", "New alerts",
        Color(0xFFF59E0B), Color(0xFFFBBF24), badgeAlpha = 0.15f,
        count = newAlerts, countUnitAr = "جديدة", countUnitEn = "new", countDot = true,
    ),
)

@Composable
fun ToolsHubScreen(
    arabic: Boolean,
    onSelectTab: (String) -> Unit = {},
    onOpen: (String) -> Unit = {}
) {
    val tokens = rememberFourThemeTokens()
    // The counts are the app's own stores, never numbers made up here: the saved list the saved
    // screen draws, today's doses from the reminders database, and the unread count the tab badge
    // already uses. A store that answers nothing leaves its number off.
    // A saved list that failed to load is not "nothing saved": it is unknown, and the card draws no number.
    val savedCount = if (Recents.savedKnown) Recents.saved.size else null
    val dosesToday = rememberDosesToday()
    ToolsHubContent(
        tokens = tokens,
        arabic = arabic,
        dosesToday = dosesToday,
        savedCount = savedCount,
        newAlerts = NotifBadge.count,
        onSelectTab = onSelectTab,
        onOpen = onOpen,
    )
}

/** The screen itself, with every count handed in, so a frame can render it without the databases. */
@Composable
fun ToolsHubContent(
    tokens: FourTokens,
    arabic: Boolean,
    /** Today's scheduled doses, or null when the reminders database could not be read. */
    dosesToday: Int?,
    /** The saved list's size, or null when the stored list could not be read. */
    savedCount: Int?,
    /** Unread alerts, or null when the unread read never answered. */
    newAlerts: Int?,
    modifier: Modifier = Modifier,
    onSelectTab: (String) -> Unit = {},
    onOpen: (String) -> Unit = {},
) {
    val cards = toolCards(arabic, dosesToday, savedCount, newAlerts)
    FourCanvas(tokens, modifier) {
        Column(Modifier.fillMaxSize()) {
            ToolsHeader(tokens, arabic, cards.size)
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(16.dp))
                FourSectionLabel(if (arabic) "الأدوات السريرية" else "Clinical tools", tokens, arabic)
                Spacer(Modifier.height(8.dp))
                ToolGrid(cards.take(4), tokens, arabic, onOpen)
                Spacer(Modifier.height(18.dp))
                FourSectionLabel(if (arabic) "أدواتك والمتابعة" else "Yours and following up", tokens, arabic)
                Spacer(Modifier.height(8.dp))
                ToolGrid(cards.drop(4), tokens, arabic, onOpen)
                Spacer(Modifier.height(16.dp))
            }
            FourBottomNav(tokens, arabic, "tools", onSelectTab, newAlerts)
        }
    }
}

/** The curved header: the page title and its line on one side, the tool count capsule on the other. */
@Composable
private fun ToolsHeader(tokens: FourTokens, arabic: Boolean, toolCount: Int) {
    FourHeader(tokens) {
        Row(
            Modifier
                .fillMaxWidth()
                .then(YpTestStatusBarInset.current?.let { Modifier.padding(top = it) } ?: Modifier.statusBarsPadding())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (arabic) "أدوات" else "Tools",
                    style = fourStyle(arabic, 20f, FontWeight.ExtraBold, tokens.onHeader, lineHeight = 24f),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (arabic) "كل ما تحتاجه في الاستخدام اليومي، في مكان واحد"
                    else "Everything you use day to day, in one place",
                    style = fourStyle(arabic, 12f, FontWeight.Medium, tokens.onHeaderMuted, lineHeight = 17f),
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(Color(0x1AFFFFFF))
                    .border(1.dp, Color(0x26FFFFFF), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    if (arabic) "$toolCount أدوات" else "$toolCount tools",
                    style = fourStyle(arabic, 11f, FontWeight.ExtraBold, Color.White, lineHeight = 14f),
                )
            }
        }
    }
}

/** Two cards per row, 12dp apart, the second grid shorter by 4dp as the spec draws it. */
@Composable
private fun ToolGrid(cards: List<ToolCard>, tokens: FourTokens, arabic: Boolean, onOpen: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        cards.chunked(2).forEach { pair ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { card ->
                    ToolTile(
                        card, tokens, arabic,
                        Modifier.weight(1f).fillMaxHeight()
                    ) { onOpen(card.key) }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ToolTile(
    card: ToolCard,
    tokens: FourTokens,
    arabic: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val accent = tokens.accent(card.accent, card.accentDark)
    SurfaceGlass(
        tokens,
        modifier = modifier
            .clickable(onClick = onClick)
            // One height for all six: Moa asked for equal cards on 11 Dec 10:13, after the
            // spec gave the second grid 112dp. The later instruction wins.
            .heightIn(min = 116.dp),
    ) {
        Box(Modifier.fillMaxSize()) {
            // The card's own glyph, faint and tilted behind the text. The card clips, so the part
            // that hangs past the corner is cut rather than drawn over the next card.
            Watermark(
                icon = card.icon,
                tint = accent.copy(alpha = if (tokens.isDark) 0.17f else 0.15f),
                size = 64.dp,
                alignment = Alignment.BottomEnd,
                offsetX = 10.dp,
                offsetY = 12.dp,
            )
            Column(
                Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(card.accent.copy(alpha = card.badgeAlpha))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            if (arabic) card.badgeAr else card.badgeEn,
                            style = fourStyle(arabic, 10f, FontWeight.ExtraBold, accent, lineHeight = 13f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    val count = card.count
                    if (count != null && count > 0) CountChip(card, count, accent, tokens, arabic)
                }
                Column {
                    Text(
                        if (arabic) card.titleAr else card.titleEn,
                        style = fourStyle(arabic, 14f, FontWeight.ExtraBold, tokens.textPrimary, lineHeight = 19f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (arabic) card.subAr else card.subEn,
                        style = fourStyle(arabic, 11f, FontWeight.Normal, tokens.textSecondary, lineHeight = 15f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * The live count beside a badge: the number and its short unit in the card's own accent, at badge
 * size, so it reads as a quantity and never as the badge itself. The notifications count carries the
 * red dot the spec asks for.
 */
@Composable
private fun CountChip(card: ToolCard, count: Int, accent: Color, tokens: FourTokens, arabic: Boolean) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(card.accent.copy(alpha = 0.14f))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (card.countDot) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFFE11D48)))
        }
        Text(
            "$count ${if (arabic) card.countUnitAr else card.countUnitEn}",
            style = fourStyle(arabic, 10f, FontWeight.ExtraBold, accent, lineHeight = 13f),
            maxLines = 1,
        )
    }
}

/**
 * The five-tab bar, in the same four-theme language as the page above it: the active tab is marked
 * by a 3dp crimson indicator at the top of its cell, as the spec draws it. Same items, same order,
 * same ids as the rest of the app, so selecting a tab still goes through the same callback.
 */
@Composable
private fun FourBottomNav(
    tokens: FourTokens,
    arabic: Boolean,
    activeId: String,
    onSelect: (String) -> Unit,
    unread: Int?,
) {
    // Null means the unread read never answered; it draws nothing, the same as a real zero.
    val badgeCount = unread ?: 0
    val active = Color(0xFFC81E42)
    val liftedActive = if (tokens.isDark) Color(0xFFFB7185) else active
    Column(
        Modifier
            .fillMaxWidth()
            .background(tokens.navBar)
            .navigationBarsPadding()
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.navBorder))
        Row(Modifier.fillMaxWidth().height(68.dp), verticalAlignment = Alignment.Top) {
            YpNavItems.filter { it.id != "offers" }.forEach { item ->
                val on = item.id == activeId
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelect(item.id) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .width(28.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(bottomStart = 1.5.dp, bottomEnd = 1.5.dp))
                            .background(if (on) liftedActive else Color.Transparent)
                    )
                    Spacer(Modifier.height(6.dp))
                    Box {
                        if (item.id == "community") {
                            YpIcon(
                                YpIcons.TalkBubbles, contentDescription = null,
                                tint = if (on) liftedActive else tokens.textSecondary, size = 22.dp
                            )
                        } else {
                            YpIcon(
                                item.icon, contentDescription = null,
                                tint = if (on) liftedActive else tokens.textSecondary, size = 22.dp
                            )
                        }
                        if (item.id == "notifications" && badgeCount > 0) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 8.dp, y = (-4).dp)
                                    .defaultMinSize(minWidth = 16.dp)
                                    .height(16.dp)
                                    .clip(CircleShape)
                                    .background(active)
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (badgeCount > 99) "99+" else badgeCount.toString(),
                                    style = fourStyle(arabic, 9f, FontWeight.Bold, Color.White, lineHeight = 11f),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (arabic) item.labelAr else item.labelEn,
                        style = fourStyle(arabic, 11f, FontWeight.Medium, if (on) liftedActive else tokens.textSecondary, lineHeight = 14f),
                    )
                }
            }
        }
    }
}

/** Today's scheduled doses from the same reminders database the reminders screen reads; null when it cannot be read. */
@Composable
private fun rememberDosesToday(): Int? {
    val context = LocalContext.current
    val count by produceState<Int?>(null) {
        val n = runCatching {
            val repo = com.younes.ypharma.reminders.data.RemindersRepository.getInstance(context)
            val cal = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            val end = start + 24L * 60L * 60L * 1000L
            repo.getEventsBetween(start, end).first().size
        }.getOrNull()
        value = n
    }
    return count
}
