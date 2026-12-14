package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodes
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.VerificationActions
import com.younes.ypharma.ui.screens2.VerificationContent
import com.younes.ypharma.ui.screens2.VerificationFile
import com.younes.ypharma.ui.screens2.VerificationUi
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.FourTheme
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.fourThemeTokens
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The verification screen in its four states, all four themes, Arabic and English.
 *
 * The fixture is the mockup's own: a pharmacist, syndicate number 124, practicing, one document
 * chosen, and a rejection reason. Nothing is read from the network.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h1100dp-port-mdpi-keyshidden-nonav")
class VerificationFourStateShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
    }

    private fun state(arabic: Boolean, status: String, reason: String? = null) = VerificationUi(
        arabic = arabic,
        status = status,
        reason = reason ?: if (status == "rejected") (if (arabic) "الصورة غير واضحة" else "The uploaded photo is unclear") else "",
        role = "pharmacist",
        syndicate = "124",
        practice = "practicing",
        files = if (status == "pending" || status == "verified") emptyList()
                else listOf(VerificationFile("Syndicate_ID.jpg", "820 KB")),
        note = "",
    )

    private fun shot(
        stateName: String,
        theme: FourTheme,
        arabic: Boolean,
        reason: String? = null,
        tag: String = stateName,
        scrollToButton: Boolean = false,
    ) {
        AppThemeState.style = if (theme == FourTheme.GLASS_DARK || theme == FourTheme.GLASS_LIGHT) ThemeStyle.GLASS else ThemeStyle.STANDARD
        AppThemeState.mode = if (theme == FourTheme.DARK || theme == FourTheme.GLASS_DARK) ThemeMode.DARK else ThemeMode.LIGHT
        rule.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
                YpTestStatusBarInset provides 12.dp,
            ) {
                VerificationContent(
                    ui = state(arabic, stateName, reason),
                    actions = VerificationActions(),
                    tokens = fourThemeTokens(theme),
                )
            }
        }
        // The wait that gates the capture: settleForShot, not waitForIdle. This class came in with
        // the four-theme patch and was the only one still using the unbounded wait, which is the
        // 60-second AppNotIdleException family (11 Dec 2026).
        rule.settleForShot()
        if (scrollToButton) {
            // The rejected state is taller than the 1100dp capture, so its submit button sits below
            // the fold. Scroll the list to it inside the same viewport before capturing.
            val label = if (arabic) "إعادة إرسال الطلب" else "Resubmit request"
            // onFirst: the note field is scrollable too, so take the list itself (first in the tree).
            rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText(label))
            rule.settleForShot()
        }
        rule.onRoot().captureRoboImage(
            "frames-verify-$tag-${themeName(theme)}-${if (arabic) "ar" else "en"}.png"
        )
    }

    private fun themeName(theme: FourTheme) = when (theme) {
        FourTheme.LIGHT -> "light"
        FourTheme.DARK -> "dark"
        FourTheme.GLASS_DARK -> "glassdark"
        FourTheme.GLASS_LIGHT -> "glasslight"
    }

    // State 1: no request.
    @Test fun noneLightAr() = shot("none", FourTheme.LIGHT, arabic = true)
    @Test fun noneDarkAr() = shot("none", FourTheme.DARK, arabic = true)
    @Test fun noneGlassDarkAr() = shot("none", FourTheme.GLASS_DARK, arabic = true)
    @Test fun noneGlassLightAr() = shot("none", FourTheme.GLASS_LIGHT, arabic = true)
    @Test fun noneLightEn() = shot("none", FourTheme.LIGHT, arabic = false)
    @Test fun noneDarkEn() = shot("none", FourTheme.DARK, arabic = false)
    @Test fun noneGlassDarkEn() = shot("none", FourTheme.GLASS_DARK, arabic = false)
    @Test fun noneGlassLightEn() = shot("none", FourTheme.GLASS_LIGHT, arabic = false)

    // State 2: under review.
    @Test fun pendingLightAr() = shot("pending", FourTheme.LIGHT, arabic = true)
    @Test fun pendingDarkAr() = shot("pending", FourTheme.DARK, arabic = true)
    @Test fun pendingGlassDarkAr() = shot("pending", FourTheme.GLASS_DARK, arabic = true)
    @Test fun pendingGlassLightAr() = shot("pending", FourTheme.GLASS_LIGHT, arabic = true)
    @Test fun pendingLightEn() = shot("pending", FourTheme.LIGHT, arabic = false)
    @Test fun pendingDarkEn() = shot("pending", FourTheme.DARK, arabic = false)
    @Test fun pendingGlassDarkEn() = shot("pending", FourTheme.GLASS_DARK, arabic = false)
    @Test fun pendingGlassLightEn() = shot("pending", FourTheme.GLASS_LIGHT, arabic = false)

    // State 3: rejected.
    @Test fun rejectedLightAr() = shot("rejected", FourTheme.LIGHT, arabic = true)
    @Test fun rejectedDarkAr() = shot("rejected", FourTheme.DARK, arabic = true)
    @Test fun rejectedGlassDarkAr() = shot("rejected", FourTheme.GLASS_DARK, arabic = true)
    @Test fun rejectedGlassLightAr() = shot("rejected", FourTheme.GLASS_LIGHT, arabic = true)
    @Test fun rejectedLightEn() = shot("rejected", FourTheme.LIGHT, arabic = false)
    @Test fun rejectedDarkEn() = shot("rejected", FourTheme.DARK, arabic = false)
    @Test fun rejectedGlassDarkEn() = shot("rejected", FourTheme.GLASS_DARK, arabic = false)
    @Test fun rejectedGlassLightEn() = shot("rejected", FourTheme.GLASS_LIGHT, arabic = false)

    // State 4: verified.
    @Test fun verifiedLightAr() = shot("verified", FourTheme.LIGHT, arabic = true)
    @Test fun verifiedDarkAr() = shot("verified", FourTheme.DARK, arabic = true)
    @Test fun verifiedGlassDarkAr() = shot("verified", FourTheme.GLASS_DARK, arabic = true)
    @Test fun verifiedGlassLightAr() = shot("verified", FourTheme.GLASS_LIGHT, arabic = true)
    @Test fun verifiedLightEn() = shot("verified", FourTheme.LIGHT, arabic = false)
    @Test fun verifiedDarkEn() = shot("verified", FourTheme.DARK, arabic = false)
    @Test fun verifiedGlassDarkEn() = shot("verified", FourTheme.GLASS_DARK, arabic = false)
    @Test fun verifiedGlassLightEn() = shot("verified", FourTheme.GLASS_LIGHT, arabic = false)

    // The rejected state is the tallest of the four, and its submit button falls below the 1100dp
    // capture. These two frames scroll the same 1100dp viewport to the button, which settles whether
    // the cut is the capture's height or a screen that cannot be scrolled (14 Dec 2026).
    @Test fun rejectedScrolledLightAr() =
        shot("rejected", FourTheme.LIGHT, arabic = true, tag = "rejected-scrolled", scrollToButton = true)

    @Test fun rejectedScrolledLightEn() =
        shot("rejected", FourTheme.LIGHT, arabic = false, tag = "rejected-scrolled", scrollToButton = true)

    // Long rejection reasons, the case the banner has never been shown with: a two-line sentence and
    // one unbroken word, in both languages. Captured at 1500dp so the whole card is in the frame.
    private val longLineEn =
        "The uploaded photo is unclear. Please upload a new photo of your syndicate ID card in good " +
            "light, with all four corners visible and no glare on the plastic."
    private val longLineAr =
        "الصورة المرفوعة غير واضحة. يرجى رفع صورة جديدة لبطاقة التعريف النقابي في إضاءة جيدة، مع ظهور " +
            "الأركان الأربعة كاملة ودون انعكاس ضوء على البلاستيك."
    private val longWordEn = "IllegiblePhotographOfSyndicateIdentityDocument"
    private val longWordAr = "غيرواضحةالصورةالمرفقةللبطاقةالنقابية"

    @Test
    @Config(qualifiers = "w390dp-h1500dp-port-mdpi-keyshidden-nonav")
    fun rejectedLongLineLightAr() =
        shot("rejected", FourTheme.LIGHT, arabic = true, reason = longLineAr, tag = "rejected-longline")

    @Test
    @Config(qualifiers = "w390dp-h1500dp-port-mdpi-keyshidden-nonav")
    fun rejectedLongLineLightEn() =
        shot("rejected", FourTheme.LIGHT, arabic = false, reason = longLineEn, tag = "rejected-longline")

    @Test
    @Config(qualifiers = "w390dp-h1500dp-port-mdpi-keyshidden-nonav")
    fun rejectedLongWordLightAr() =
        shot("rejected", FourTheme.LIGHT, arabic = true, reason = longWordAr, tag = "rejected-longword")

    @Test
    @Config(qualifiers = "w390dp-h1500dp-port-mdpi-keyshidden-nonav")
    fun rejectedLongWordLightEn() =
        shot("rejected", FourTheme.LIGHT, arabic = false, reason = longWordEn, tag = "rejected-longword")
}
