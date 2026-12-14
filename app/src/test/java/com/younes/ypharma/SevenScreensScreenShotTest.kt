package com.younes.ypharma

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.data.DoseLookup
import com.younes.ypharma.data.DoseRule
import com.younes.ypharma.data.InteractionIngredient
import com.younes.ypharma.data.InteractionPair
import com.younes.ypharma.data.ProductInteractions
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.data.SelectionInteractions
import com.younes.ypharma.data.SelectionLookup
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.AlternativesHitsOverride
import com.younes.ypharma.ui.screens2.AlternativesPeersOverride
import com.younes.ypharma.ui.screens2.AlternativesPickedOverride
import com.younes.ypharma.ui.screens2.AlternativesScreen
import com.younes.ypharma.ui.screens2.DoseFrameOverride
import com.younes.ypharma.ui.screens2.DosePreviewOverride
import com.younes.ypharma.ui.screens2.DoseScreen
import com.younes.ypharma.ui.screens2.InboxItem
import com.younes.ypharma.ui.screens2.InteractionsFrameOverride
import com.younes.ypharma.ui.screens2.InteractionsFrameSelected
import com.younes.ypharma.ui.screens2.InteractionsScreen
import com.younes.ypharma.ui.screens2.LasaFrameOverride
import com.younes.ypharma.data.PackageDetail
import com.younes.ypharma.ui.screens2.LasaInitialQuery
import com.younes.ypharma.ui.screens2.SavedPackOverride
import com.younes.ypharma.ui.screens2.LasaPageScreen
import com.younes.ypharma.ui.screens2.NotificationsFrameOverride
import com.younes.ypharma.ui.screens2.NotificationsScreen
import com.younes.ypharma.ui.screens2.SavedScreen
import com.younes.ypharma.ui.screens2.UpdatesScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The seven redesigned screens, one PNG per frame, rendered from the real composables.
 *
 * Arabic light and Arabic dark for every one of the seven, plus glass dark for the dose calculator and
 * the notifications inbox, which is the set that was asked for. The themes are the app's own two axes,
 * so the spec's names map like this: LIGHT = STANDARD+LIGHT, DARK = STANDARD+DARK,
 * GLASS_DARK = GLASS+DARK.
 *
 * The data each screen would fetch is supplied through the same preview hooks the details and home
 * frames use, so a frame shows a reviewed dose, a recorded interaction, real alternatives rows with
 * their savings, a confusable pair with its similarity, a filled inbox and two saved medicines instead
 * of the empty state a harness with no network always lands in. Nothing here writes to the app's data.
 *
 * One test per frame on purpose: a Compose rule takes one setContent, so a second theme in the same
 * test would render the first one again under a new name.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class SevenScreensScreenShotTest {
    @get:Rule val rule = createComposeRule()

    private val amox = SearchIdxRow(
        category = "drugs",
        rowNo = 6467L,
        productId = "30259",
        tradeNameEn = "Augmentin 1 g Film-Coated Tablets",
        tradeNameAr = "أوجمنتين ١ جم أقراص مغلفة",
        sEn = "875 mg / 125 mg",
        subtitle = "Film-coated tablets",
        price = "139.00",
        shortFormEn = "F.C. Tab.",
        shortFormAr = "أقراص مغلفة",
        ingredientEn = "Amoxicillin + Clavulanic acid",
        ingredientAr = "أموكسيسيلين + حمض الكلافولانيك",
    )

    private val amoxRule = DoseRule(
        id = 350L,
        ingredientKey = "amoxicillin",
        ingredientLabel = "Amoxicillin",
        route = "oral",
        formFilter = "suspension",
        doseUnit = "mg",
        strengthRatio = "457 mg / 5 ml",
        unitStrengthMg = 91.4,
        indicationKey = "standard",
        indicationEn = "Standard paediatric dose",
        indicationAr = "الجرعة القياسية للأطفال",
        conditionEn = "Community-acquired infection",
        conditionAr = "عدوى مكتسبة من المجتمع",
        population = "child",
        doseBasis = "per_dose",
        dosesPerDayMin = 2,
        dosesPerDayMax = 2,
        ageMinMonths = 3.0,
        ageMaxMonths = 144.0,
        ageFloorAssumed = false,
        weightMinKg = 5.0,
        weightMaxKg = 45.0,
        weightFloorKg = null,
        weightFloorNote = null,
        mgPerKgLow = 25.0,
        mgPerKgHigh = 25.0,
        fixedMgLow = null,
        fixedMgHigh = null,
        intervalHours = 12.0,
        maxDosesPerDay = 2.0,
        // No ceiling: see the note in SweepMatrixShotTest. Rule 193 has max_single_mg NULL, so a
        // fixture that prints 1000 mg/dose is printing a number the database does not carry.
        maxSingleMg = null,
        maxDailyMg = 2000.0,
        maxMgPerKgPerDay = null,
        freqEn = "Every 12 hours",
        freqAr = "كل ١٢ ساعة",
        noteEn = "Take with food.",
        noteAr = "يُؤخذ مع الطعام.",
        sourceTitle = "Augmentin SmPC",
        sourcePublisher = "Egyptian leaflet - Augmentin",
        sourceUrl = null,
        sourceSection = "4.2 Posology",
        sourceQuote = "The usual dose is 25 mg/kg/day in two divided doses.",
        sourceQuoteAr = "الجرعة المعتادة ٢٥ مجم/كجم/يوم مقسمة على جرعتين.",
        reviewStatus = "approved",
    )

    private val pair = InteractionPair(
        a = "Warfarin",
        b = "Aspirin",
        severity = "major",
        mechanism = "Additive bleeding risk through platelet inhibition and vitamin K antagonism.",
        management = "Avoid the combination unless a specialist prescribes it, and monitor INR closely.",
        citation = "DailyMed warfarin label [Section: 7 Drug Interactions]",
        sourceName = "DailyMed",
        sourceVersion = "v4",
        sourceSetId = null,
        evidenceLevel = "label",
    )

    @Before
    fun installFixtures() {
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = DoseLookup.Rules(
                ingredientKey = "amoxicillin",
                ingredientLabel = "Amoxicillin",
                rules = listOf(amoxRule),
                approval = null,
                concentrationMgPerMl = 91.4,
            ),
            weightText = "18",
            // The rule set is dosed per weight and per age band, so a frame with only a weight stops at
            // "enter the age" and never draws the dose. 36 months is inside this rule's 3 to 144 band.
            ageMonthsText = "36",
            // The fixture rule below is a suspension rule (457 mg / 5 ml = 91.4 mg/mL), so the frame's
            // product and form say suspension too: the app reads this form off the catalog leaflet.
            form = "معلق",
            recent = listOf(
                30259L to "أوجمنتين ١ جم أقراص مغلفة",
                30260L to "بنادول",
                30261L to "أسبرين",
            ),
        )
        InteractionsFrameSelected = listOf(1L to "Warfarin 5 mg tablets", 2L to "Aspirin 81 mg tablets")
        InteractionsFrameOverride = SelectionLookup.Loaded(
            SelectionInteractions(
                products = listOf(
                    ProductInteractions(
                        productId = 1L,
                        inDataset = true,
                        ingredientCount = 1,
                        coveredCount = 1,
                        ingredients = listOf(InteractionIngredient("Warfarin", "وارفارين", true, "DailyMed")),
                        pairs = listOf(pair),
                        dataset = "DailyMed",
                        license = "CC BY 4.0",
                        attribution = "DailyMed label text, NLM",
                    ),
                    ProductInteractions(
                        productId = 2L,
                        inDataset = true,
                        ingredientCount = 1,
                        coveredCount = 1,
                        ingredients = listOf(InteractionIngredient("Aspirin", "أسبرين", true, "DailyMed")),
                        pairs = listOf(pair),
                        dataset = "DailyMed",
                        license = "CC BY 4.0",
                        attribution = "DailyMed label text, NLM",
                    ),
                ),
                pairs = emptyList(),
                unresolved = emptyList(),
                dataset = "DailyMed",
                license = "CC BY 4.0",
                attribution = "DailyMed label text, NLM",
            )
        )
        AlternativesPickedOverride = amox
        AlternativesHitsOverride = listOf(amox)
        AlternativesPeersOverride = listOf(
            CloudCatalogRepository.AltRow(
                rowNo = 7001L,
                nameEn = "Amoxil 1 g Tablets",
                nameAr = "أموكسيل ١ جم أقراص",
                formEn = "Tablets",
                formAr = "أقراص",
                price = 108.0,
                availability = null,
                sameForm = true,
                strengthEn = "875 mg / 125 mg",
                strengthAr = "٨٧٥ مجم / ١٢٥ مجم",
            ),
            CloudCatalogRepository.AltRow(
                rowNo = 7002L,
                nameEn = "Hiconcil 1 g Tablets",
                nameAr = "هايكونسيل ١ جم أقراص",
                formEn = "Tablets",
                formAr = "أقراص",
                price = 96.5,
                availability = null,
                sameForm = true,
                strengthEn = "875 mg / 125 mg",
                strengthAr = "٨٧٥ مجم / ١٢٥ مجم",
            ),
        )
        LasaFrameOverride = CloudCatalogRepository.LasaCand(
            name = "Losec",
            nameAr = "لوزيك",
            ingredient = "Omeprazole",
            key = "losec",
        ) to listOf(
            CloudCatalogRepository.LasaCand("Lasix", "لازيكس", "Furosemide", "lasix"),
            CloudCatalogRepository.LasaCand("Lopraz", "لوبراز", "Lorazepam", "lopraz"),
        )
        NotificationsFrameOverride = listOf(
            InboxItem(
                id = "n1",
                title = "تحديث جديد",
                body = "الإصدار 1.0.252 متاح الآن.",
                createdAt = "2026-12-10T15:40:00+02:00",
                unread = true,
                kind = "updates",
                target = "",
            ),
            InboxItem(
                id = "n2",
                title = "تذكير جرعة",
                body = "أوجمنتين ١ جم، الجرعة الثانية بعد ١٢ ساعة.",
                createdAt = "2026-12-10T13:05:00+02:00",
                unread = true,
                kind = "reminder",
                target = "",
            ),
            InboxItem(
                id = "n3",
                title = "رد في توك",
                body = "د. سارة ردّت على منشورك عن أموكسيسيلين.",
                createdAt = "2026-12-09T21:10:00+02:00",
                unread = false,
                kind = "talk",
                target = "",
            ),
        )
        // Saved items live on a singleton, so reset rather than toggle: setUp runs before every frame.
        // The two seeded medicines are real catalogue rows, read from the base on 10 Dec 2026, so the
        // frame shows the row exactly as it draws with its own price, generic and manufacturer.
        val panadol = savedHit(4269L, "Panadol Extra", "بانادول إكسترا")
        val augmentin = savedHit(1719L, "Augmentin", "اوجمينتين")
        listOf(augmentin, panadol).forEach { if (Recents.isSaved(it)) Recents.toggleSaved(it) }
        Recents.toggleSaved(panadol)
        Recents.toggleSaved(augmentin)
    }

    @After
    fun clearFixtures() {
        DosePreviewOverride = null
        InteractionsFrameOverride = null
        InteractionsFrameSelected = null
        AlternativesPickedOverride = null
        AlternativesHitsOverride = null
        AlternativesPeersOverride = null
        LasaFrameOverride = null
        NotificationsFrameOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }

    private fun savedHit(id: Long, en: String, ar: String) = SearchHit(
        entityType = EntityType.MARKET_ITEM,
        entityId = id,
        name = en,
        subtitle = "drugs",
        status = "",
        nameAr = ar,
        productId = "p$id",
    )

    private fun setTheme(style: ThemeStyle, dark: Boolean) {
        AppThemeState.style = style
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        AppThemeState.systemDark = dark
    }

    /** Renders one screen in one theme and writes exactly one PNG for it. */
    private fun shot(name: String, style: ThemeStyle, dark: Boolean, screen: @Composable () -> Unit) {
        setTheme(style, dark)
        rule.setContent {
            CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { screen() }
            }
        }
        rule.settleForShot()
        rule.waitForRenderedContent("seven-$name")
        rule.onRoot().captureRoboImage("seven-$name.png")
    }

    /**
     * The dose screen only asks for a rule set once a product is selected, so the frame has to open it
     * the way the details screen does: with the product it was opened for. Without an id the screen is
     * the empty search state and the fixture rule is never drawn.
     */
    @Composable
    private fun doseScreen() = DoseScreen(
        arabic = true,
        productId = 30259L,
        productName = "أوجمنتين ٤٥٧ مجم/٥ مل معلق",
    )

    // ---- the dose calculator, three themes ---------------------------------------------------
    @Test fun doseLightAr() = shot("dose-light-ar", ThemeStyle.STANDARD, false) { doseScreen() }
    @Test fun doseDarkAr() = shot("dose-dark-ar", ThemeStyle.STANDARD, true) { doseScreen() }
    @Test fun doseGlassDarkAr() = shot("dose-glass-dark-ar", ThemeStyle.GLASS, true) { doseScreen() }

    // ---- interactions, two themes ------------------------------------------------------------
    @Test fun interactionsLightAr() =
        shot("interactions-light-ar", ThemeStyle.STANDARD, false) { InteractionsScreen(arabic = true) }
    @Test fun interactionsDarkAr() =
        shot("interactions-dark-ar", ThemeStyle.STANDARD, true) { InteractionsScreen(arabic = true) }
    @Test fun interactionsGlassDarkAr() =
        shot("interactions-glass-dark-ar", ThemeStyle.GLASS, true) { InteractionsScreen(arabic = true) }

    // ---- alternatives, two themes ------------------------------------------------------------
    @Test fun alternativesLightAr() =
        shot("alternatives-light-ar", ThemeStyle.STANDARD, false) { AlternativesScreen(arabic = true) }
    @Test fun alternativesDarkAr() =
        shot("alternatives-dark-ar", ThemeStyle.STANDARD, true) { AlternativesScreen(arabic = true) }

    // ---- look-alike / sound-alike, two themes ------------------------------------------------
    @Test fun lasaLightAr() = shot("lasa-light-ar", ThemeStyle.STANDARD, false) {
        LasaPageScreen(arabic = true, onBack = {}, onSelectTab = {})
    }
    @Test fun lasaEmptyDarkAr() = shot("lasa-empty-dark-ar", ThemeStyle.STANDARD, true) {
        LasaInitialQuery = ""
        LasaFrameOverride = null
        LasaPageScreen(arabic = true, onBack = {}, onSelectTab = {})
        LasaInitialQuery = null
    }

    @Test fun lasaDarkAr() = shot("lasa-dark-ar", ThemeStyle.STANDARD, true) {
        LasaPageScreen(arabic = true, onBack = {}, onSelectTab = {})
    }

    // ---- notifications, three themes ---------------------------------------------------------
    @Test fun notificationsLightAr() =
        shot("notifications-light-ar", ThemeStyle.STANDARD, false) { NotificationsScreen(arabic = true) }
    @Test fun notificationsDarkAr() =
        shot("notifications-dark-ar", ThemeStyle.STANDARD, true) { NotificationsScreen(arabic = true) }
    @Test fun notificationsGlassDarkAr() =
        shot("notifications-glass-dark-ar", ThemeStyle.GLASS, true) { NotificationsScreen(arabic = true) }

    // ---- updates, two themes -----------------------------------------------------------------
    @Test fun updatesLightAr() =
        shot("updates-light-ar", ThemeStyle.STANDARD, false) { UpdatesScreen(arabic = true, onBack = {}) }
    @Test fun updatesDarkAr() =
        shot("updates-dark-ar", ThemeStyle.STANDARD, true) { UpdatesScreen(arabic = true, onBack = {}) }

    // ---- saved medicines, two themes ---------------------------------------------------------
    private fun savedPacks() = mapOf(
        "drugs:4269" to PackageDetail(
            category = "drugs",
            rowNo = 4269,
            tradeNameEn = "Panadol Extra",
            tradeNameAr = "بانادول إكسترا",
            nameStrengthEn = "500 mg + 65 mg",
            activeIngredientEn = "Paracetamol + Caffeine",
            formManufacturerEn = "Film-coated tablets, orally / Alexandria",
            formManufacturerAr = "أقراص مغلفة / الإسكندرية للأدوية",
            priceEgp = 108.0,
        ),
        "drugs:1719" to PackageDetail(
            category = "drugs",
            rowNo = 1719,
            tradeNameEn = "Augmentin",
            tradeNameAr = "اوجمينتين",
            nameStrengthEn = "875 mg + 1004.43 mg + 125 mg + 148.91 mg",
            formManufacturerEn = "Film-coated tablets, oral / Glaxo SmithKline",
            formManufacturerAr = "أقراص مغلفة / جلاكسو سميث كلاين",
            priceEgp = 210.0,
        ),
    )

    @Test fun savedLightAr() = shot("saved-light-ar", ThemeStyle.STANDARD, false) {
        SavedPackOverride = savedPacks()
        SavedScreen(arabic = true, onBack = {}, onOpen = {}, onSelectTab = {})
    }
    @Test fun savedDarkAr() = shot("saved-dark-ar", ThemeStyle.STANDARD, true) {
        SavedPackOverride = savedPacks()
        SavedScreen(arabic = true, onBack = {}, onOpen = {}, onSelectTab = {})
    }
}
