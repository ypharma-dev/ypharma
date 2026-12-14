package com.younes.ypharma

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.AlternativesScreen
import com.younes.ypharma.ui.screens2.BlockedUsersScreen
import com.younes.ypharma.ui.screens2.CommunityScreen
import com.younes.ypharma.ui.screens2.DmInboxScreen
import com.younes.ypharma.ui.screens2.DmThreadScreen
import com.younes.ypharma.ui.screens2.DoseScreen
import com.younes.ypharma.ui.screens2.EditAccountScreen
import com.younes.ypharma.ui.screens2.ForgotEmailScreen
import com.younes.ypharma.ui.screens2.HomeScreen
import com.younes.ypharma.ui.screens2.InteractionsScreen
import com.younes.ypharma.ui.screens2.LasaPageScreen
import com.younes.ypharma.ui.screens2.LoginScreen
import com.younes.ypharma.ui.screens2.NotificationsScreen
import com.younes.ypharma.ui.screens2.OtpCodeScreen
import com.younes.ypharma.ui.screens2.PasswordChangeScreen
import com.younes.ypharma.ui.screens2.PolicyScreen
import com.younes.ypharma.ui.screens2.PostCreateScreen
import com.younes.ypharma.ui.screens2.ProfileScreen
import com.younes.ypharma.ui.screens2.ResetPasswordScreen
import com.younes.ypharma.ui.screens2.SearchScreen
import com.younes.ypharma.ui.screens2.SettingsScreen
import com.younes.ypharma.ui.screens2.SplashScreen
import com.younes.ypharma.ui.screens2.StorageScreen
import com.younes.ypharma.ui.screens2.SupportScreen
import com.younes.ypharma.ui.screens2.UpdatesScreen
import com.younes.ypharma.ui.screens2.UserProfileScreen
import com.younes.ypharma.ui.screens2.VerificationScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders every screen from its real composable, so a broken layout, a missing state or a crash at
 * composition shows up as a picture instead of waiting for someone to walk the app by hand.
 *
 * The screens read their data from AuthStore / CommunityApi inside LaunchedEffect. In this harness
 * there is no network, so what is captured is the empty / not-signed-in / error state, which is
 * exactly the state that goes unseen in a manual pass.
 *
 * A screen that throws at composition does not fail the run: the failure is printed as
 * "SCREENFAIL <name> <throwable>" and the remaining screens still render.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class ScreensScreenShotTest {
    @get:Rule val rule = createComposeRule()

    // No try/catch: a screen that throws used to print SCREENFAIL and leave the previous PNG in
    // place, so the picture on the branch looked like a reviewed screen while the test that made it
    // had failed. A screen that fails now fails its test, and a screen that never loads fails too
    // (see waitForRenderedContent) instead of publishing a progress dot under a screen's name.
    private fun shot(name: String, content: @Composable () -> Unit) {
        rule.setContent {
            CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { content() }
        }
        rule.settleForShot()
        rule.waitForRenderedContent("vr-screen-$name")
        rule.onRoot().captureRoboImage("vr-screen-$name.png")
    }

    @Test fun alternativesAr() = shot("alternatives-rtl") { AlternativesScreen(arabic = true) }
    @Test fun blockedUsersAr() = shot("blocked-rtl") { BlockedUsersScreen(arabic = true) }
    @Test fun communityAr() = shot("community-rtl") { CommunityScreen(arabic = true) }
    @Test fun communityEn() = shot("community-ltr") { CommunityScreen(arabic = false) }
    @Test fun dmInboxAr() = shot("dm-inbox-rtl") { DmInboxScreen(arabic = true) }
    @Test fun dmThreadAr() = shot("dm-thread-rtl") { DmThreadScreen(arabic = true, otherId = "qa-peer", otherName = "QA peer") }
    @Test fun doseAr() = shot("dose-rtl") { DoseScreen(arabic = true) }
    @Test fun editAccountAr() = shot("edit-account-rtl") { EditAccountScreen(arabic = true) }
    @Test fun editAccountEn() = shot("edit-account-ltr") { EditAccountScreen(arabic = false) }
    @Test fun forgotEmailAr() = shot("forgot-email-rtl") { ForgotEmailScreen(arabic = true, onSubmit = { null }) }
    @Test fun homeAr() = shot("home-rtl") { HomeScreen(arabic = true) }
    @Test fun homeEn() = shot("home-ltr") { HomeScreen(arabic = false) }
    @Test fun interactionsAr() = shot("interactions-rtl") { InteractionsScreen(arabic = true) }
    @Test fun lasaAr() = shot("lasa-rtl") { LasaPageScreen(arabic = true, onBack = {}, onSelectTab = {}) }
    @Test fun loginAr() = shot("login-rtl") { LoginScreen(arabic = true, initialMode = 0) }
    @Test fun loginEn() = shot("login-ltr") { LoginScreen(arabic = false, initialMode = 0) }
    @Test fun registerAr() = shot("register-rtl") { LoginScreen(arabic = true, initialMode = 1) }
    @Test fun notificationsAr() = shot("notifications-rtl") { NotificationsScreen(arabic = true) }
    @Test fun otpAr() = shot("otp-rtl") { OtpCodeScreen(arabic = true, email = "qa@example.com", onVerified = {}, onBack = {}) }
    @Test fun passwordChangeAr() = shot("password-change-rtl") { PasswordChangeScreen(arabic = true, email = "qa@example.com") }
    @Test fun policyAr() = shot("policy-rtl") { PolicyScreen(which = "terms", arabic = true) }
    @Test fun postCreateAr() = shot("post-create-rtl") { PostCreateScreen(arabic = true, onClose = {}, onPublished = {}) }
    @Test fun profileAr() = shot("profile-rtl") { ProfileScreen(arabic = true) }
    @Test fun profileEn() = shot("profile-ltr") { ProfileScreen(arabic = false) }
    @Test fun resetPasswordAr() = shot("reset-password-rtl") { ResetPasswordScreen(arabic = true) }
    @Test fun searchAr() = shot("search-rtl") { SearchScreen(arabic = true) }
    @Test fun searchEn() = shot("search-ltr") { SearchScreen(arabic = false) }
    @Test fun settingsAr() = shot("settings-rtl") { SettingsScreen(arabic = true) }
    @Test fun settingsEn() = shot("settings-ltr") { SettingsScreen(arabic = false) }
    @Test fun splashAr() = shot("splash-rtl") { SplashScreen(arabic = true, durationMs = 0, progressOverride = 0.5f) }
    @Test fun storageAr() = shot("storage-rtl") { StorageScreen(arabic = true, onBack = {}, onSelectTab = {}) }
    @Test fun supportAr() = shot("support-rtl") { SupportScreen(arabic = true) }
    @Test fun updatesAr() = shot("updates-rtl") { UpdatesScreen(arabic = true) }
    @Test fun userProfileAr() = shot("user-profile-rtl") { UserProfileScreen(arabic = true, authorId = "qa-peer") }
    @Test fun verificationAr() = shot("verification-rtl") { VerificationScreen(arabic = true) }
}
