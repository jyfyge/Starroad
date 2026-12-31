package com.kelsuita.starroad.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.vector.ImageVector
import com.kelsuita.starroad.BuildConfig
import com.kelsuita.starroad.StarroadRoute
import com.kelsuita.starroad.data.AccountingSettings
import com.kelsuita.starroad.data.AppLanguage
import com.kelsuita.starroad.data.AppLockSettings
import com.kelsuita.starroad.data.AppUpdates
import com.kelsuita.starroad.data.Appearance
import com.kelsuita.starroad.data.DisplaySettings
import com.kelsuita.starroad.data.ExtensionSettings
import com.kelsuita.starroad.data.PreferencesStore
import com.kelsuita.starroad.data.ReminderSettings
import com.kelsuita.starroad.data.db.AccountEntity
import com.kelsuita.starroad.data.db.BookEntity
import com.kelsuita.starroad.data.db.CategoryBigEntity
import com.kelsuita.starroad.data.db.CategorySmallEntity
import com.kelsuita.starroad.data.db.CurrencyEntity
import com.kelsuita.starroad.data.db.DetailEntity
import com.kelsuita.starroad.data.db.ImportLogEntity
import com.kelsuita.starroad.data.db.MemberEntity
import com.kelsuita.starroad.data.db.ShopEntity
import com.kelsuita.starroad.data.db.StarroadDatabase
import com.kelsuita.starroad.data.db.TagEntity
import com.kelsuita.starroad.data.repo.MasterDataRepository
import com.kelsuita.starroad.data.tr
import com.kelsuita.starroad.sync.lch.LchImportRepository
import top.yukonga.miuix.kmp.nav.core.NavEntryBuilder
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection

/** Shared state and callbacks consumed by [SettingsDetailContent] in both single- and dual-pane modes. */
@androidx.compose.runtime.Stable
internal data class SettingsDetailDependencies(
    val database: StarroadDatabase,
    val prefs: PreferencesStore,
    val importRepository: LchImportRepository,
    val masterDataRepository: MasterDataRepository,
    val currentBook: BookEntity?,
    val effectiveBookId: Long,
    val books: List<BookEntity>,
    val currenciesList: List<CurrencyEntity>,
    val currencies: Map<Int, CurrencyEntity>,
    val bigCategories: List<CategoryBigEntity>,
    val smallCategories: List<CategorySmallEntity>,
    val tags: List<TagEntity>,
    val shops: List<ShopEntity>,
    val members: List<MemberEntity>,
    val deletedDetails: List<DetailEntity>,
    val deletedAccounts: List<AccountEntity>,
    val deletedBooks: List<BookEntity>,
    val importLogs: List<ImportLogEntity>,
    val configMap: Map<String, String>,
    val monthStart: Int,
    val weekStart: Int,
    val navItems: List<Pair<String, ImageVector>>,
    val appearance: Appearance,
    val accountingSettings: AccountingSettings,
    val displaySettings: DisplaySettings,
    val reminderSettings: ReminderSettings,
    val extensionSettings: ExtensionSettings,
    val lockSettings: AppLockSettings,
    val biometricAvailable: Boolean,
    val developerMode: Boolean,
    val monetAvailable: Boolean,
    val dark: Boolean,
    val wideLayout: Boolean,
    val updateState: AppUpdates.State,
    val updateDownload: AppUpdates.Download,
    val onSwitchBook: (Long) -> Unit,
    val onUpdateMonthStart: (Int) -> Unit,
    val onUpdateWeekStart: (Int) -> Unit,
    val onUpdateAppearance: (Appearance) -> Unit,
    val onUpdateAccountingSettings: (AccountingSettings) -> Unit,
    val onUpdateDisplaySettings: (DisplaySettings) -> Unit,
    val onUpdateReminderSettings: (ReminderSettings) -> Unit,
    val onUpdateExtensionSettings: (ExtensionSettings) -> Unit,
    val onUpdateLockSettings: (AppLockSettings) -> Unit,
    val onSaveLockPassword: suspend (String, Boolean) -> Boolean,
    val onVerifyLockPassword: (String) -> Boolean,
    val onDisableAndClearLock: () -> Unit,
    val onLockNow: () -> Unit,
    val onReloadAllSettings: () -> Unit,
    val onSetDeveloperMode: (Boolean) -> Unit,
    val onAboutIconClick: () -> Unit,
    val onLanguageChange: (AppLanguage) -> Unit,
    val onShowNotice: (String) -> Unit,
)

/**
 * Single source of truth rendering every secondary and deeper settings page.
 * Reused verbatim by single-pane [NavDisplay] entries and dual-pane [TabletSettingsScreen].
 */
@Composable
internal fun SettingsDetailContent(
    route: StarroadRoute,
    deps: SettingsDetailDependencies,
    onNavigate: (StarroadRoute) -> Unit,
    onBack: () -> Unit,
) {
    CompositionLocalProvider(LocalOptionCardDividers provides LocalDividerConfig.current.showOtherOption) {
    when (route) {
        StarroadRoute.BookData -> BookDataSettingsPage(
            currentBook = deps.currentBook,
            features = deps.displaySettings.features,
            smallCategories = deps.smallCategories,
            tags = deps.tags,
            members = deps.members,
            shops = deps.shops,
            currencies = deps.currenciesList,
            onBack = onBack,
            onOpenBookManage = { onNavigate(StarroadRoute.BookManage) },
            onOpenBudget = { onNavigate(StarroadRoute.BudgetList) },
            onOpenCategories = { type -> onNavigate(StarroadRoute.CategoryManage(type)) },
            onOpenTags = { onNavigate(StarroadRoute.TagManage) },
            onOpenMembers = { onNavigate(StarroadRoute.MemberManage) },
            onOpenShops = { onNavigate(StarroadRoute.ShopManage) },
            onOpenCurrencies = { onNavigate(StarroadRoute.CurrencyManage) },
        )

        StarroadRoute.BookManage -> {
            val allActiveDetails by remember(deps.database) {
                deps.database.detailDao().observeAllActive()
            }.collectAsState(initial = emptyList())
            val detailCountsByBook = remember(allActiveDetails) {
                allActiveDetails.filter { it.detailType != 4 }.groupingBy { it.bookId }.eachCount()
            }
            BookManagePage(
                books = deps.books,
                currentBookId = deps.effectiveBookId,
                detailCountsByBook = detailCountsByBook,
                currencies = deps.currenciesList,
                configMap = deps.configMap,
                masterRepo = deps.masterDataRepository,
                onSwitchBook = deps.onSwitchBook,
                onBack = onBack,
                onShowNotice = deps.onShowNotice,
            )
        }

        is StarroadRoute.CategoryManage -> {
            val activeAccounts by remember(deps.database) {
                deps.database.accountDao().observeActiveAccounts()
            }.collectAsState(initial = emptyList())
            CategoryManagePage(
                detailType = route.detailType,
                bookId = deps.effectiveBookId,
                books = deps.books,
                incomeBigCategoryEnabled = deps.displaySettings.features.incomeBigCategory,
                bigCategories = deps.bigCategories,
                smallCategories = deps.smallCategories,
                accounts = activeAccounts,
                categoryDefaultsJson = deps.configMap[com.kelsuita.starroad.data.db.DatabaseSeeder.KEY_CATEGORY_DEFAULTS],
                masterRepo = deps.masterDataRepository,
                onViewDetails = { title, bigId, smallId ->
                    onNavigate(
                        StarroadRoute.DetailList(
                            drillTitle = title,
                            detailType = route.detailType.takeIf { it in 0..3 },
                            bigTypeId = bigId,
                            smallTypeId = smallId,
                        ),
                    )
                },
                onBack = onBack,
                onShowNotice = deps.onShowNotice,
            )
        }

        StarroadRoute.TagManage -> {
            val tagGroups by remember(deps.database, deps.effectiveBookId) {
                deps.database.tagDao().observeActiveGroups(deps.effectiveBookId)
            }.collectAsState(initial = emptyList())
            TagManagePage(
                bookId = deps.effectiveBookId,
                books = deps.books,
                tagGroups = tagGroups,
                tags = deps.tags,
                masterRepo = deps.masterDataRepository,
                onViewDetails = { title, tagIds ->
                    onNavigate(
                        StarroadRoute.DetailList(
                            drillTitle = title,
                            tagIds = tagIds,
                        ),
                    )
                },
                onBack = onBack,
                onShowNotice = deps.onShowNotice,
            )
        }

        StarroadRoute.ShopManage -> {
            val shopGroups by remember(deps.database, deps.effectiveBookId) {
                deps.database.shopDao().observeActiveGroups(deps.effectiveBookId)
            }.collectAsState(initial = emptyList())
            ShopManagePage(
                bookId = deps.effectiveBookId,
                books = deps.books,
                shopGroups = shopGroups,
                shops = deps.shops,
                masterRepo = deps.masterDataRepository,
                onViewDetails = { title, shopIds ->
                    onNavigate(
                        StarroadRoute.DetailList(
                            drillTitle = title,
                            shopIds = shopIds,
                        ),
                    )
                },
                onBack = onBack,
                onShowNotice = deps.onShowNotice,
            )
        }

        StarroadRoute.MemberManage -> MemberManagePage(
            bookId = deps.effectiveBookId,
            books = deps.books,
            members = deps.members,
            masterRepo = deps.masterDataRepository,
            onViewDetails = { member ->
                onNavigate(
                    StarroadRoute.DetailList(
                        drillTitle = member.name,
                        memberId = member.id,
                    ),
                )
            },
            onBack = onBack,
            onShowNotice = deps.onShowNotice,
        )

        StarroadRoute.CurrencyManage -> CurrencyManagePage(
            currencies = deps.currenciesList,
            masterRepo = deps.masterDataRepository,
            onBack = onBack,
            onShowNotice = deps.onShowNotice,
        )

        StarroadRoute.AccountingSettings,
        StarroadRoute.CreatePreferences,
        -> AccountingSettingsPage(
            settings = deps.accountingSettings,
            onUpdate = deps.onUpdateAccountingSettings,
            onBack = onBack,
            onOpenCycle = { onNavigate(StarroadRoute.CycleList()) },
            onOpenReimbursement = { onNavigate(StarroadRoute.Reimbursement) },
            onOpenReceivablePayable = { onNavigate(StarroadRoute.ReceivablePayable()) },
            onOpenTemplates = { onNavigate(StarroadRoute.TemplateList) },
            onOpenRemarks = { onNavigate(StarroadRoute.RemarkSettings) },
            onOpenActionOptions = { onNavigate(StarroadRoute.ActionOptions) },
            onOpenReimbursementSettings = { onNavigate(StarroadRoute.ReimbursementSettings) },
            onOpenLink = { onNavigate(StarroadRoute.LinkSettings) },
            onOpenFeatureSwitches = { onNavigate(StarroadRoute.FeatureSwitches) },
            onShowNotice = deps.onShowNotice,
        )

        StarroadRoute.RemarkSettings -> RemarkSettingsPage(
            settings = deps.accountingSettings,
            onUpdate = deps.onUpdateAccountingSettings,
            onBack = onBack,
            onOpenCommonRemarks = { onNavigate(StarroadRoute.CommonRemarkManage) },
        )

        StarroadRoute.CommonRemarkManage -> CommonRemarkManagePage(
            settings = deps.accountingSettings,
            onUpdate = deps.onUpdateAccountingSettings,
            onBack = onBack,
        )

        StarroadRoute.ActionOptions -> ActionOptionsPage(
            settings = deps.accountingSettings,
            onUpdate = deps.onUpdateAccountingSettings,
            onBack = onBack,
        )

        StarroadRoute.ReimbursementSettings -> ReimbursementSettingsPage(
            settings = deps.accountingSettings,
            onUpdate = deps.onUpdateAccountingSettings,
            onBack = onBack,
        )

        StarroadRoute.LinkSettings -> LinkSettingsPage(
            settings = deps.accountingSettings,
            onUpdate = deps.onUpdateAccountingSettings,
            onBack = onBack,
        )

        StarroadRoute.ChartSettings -> ChartSettingsPage(
            monthStart = deps.monthStart,
            weekStart = deps.weekStart,
            compactLargeAmounts = deps.displaySettings.chart.compactLargeAmounts,
            onUpdateMonthStart = deps.onUpdateMonthStart,
            onUpdateWeekStart = deps.onUpdateWeekStart,
            onUpdateCompactLargeAmounts = { checked ->
                deps.onUpdateDisplaySettings(
                    deps.displaySettings.copy(
                        chart = deps.displaySettings.chart.copy(compactLargeAmounts = checked),
                    ),
                )
            },
            onOpenCustomChartHome = { onNavigate(StarroadRoute.CustomChartHome) },
            onBack = onBack,
        )

        StarroadRoute.CustomChartHome -> CustomChartHomePage(
            config = deps.displaySettings.chart,
            onUpdate = { next ->
                deps.onUpdateDisplaySettings(deps.displaySettings.copy(chart = next))
            },
            onBack = onBack,
        )

        StarroadRoute.ThemeSettings -> {
            val themeScope = rememberCoroutineScope()
            ThemeSettingsPage(
                appearance = deps.appearance,
                displaySettings = deps.displaySettings,
                dark = deps.dark,
                monetAvailable = deps.monetAvailable,
                wideLayout = deps.wideLayout,
                bookThemeIndex = deps.currentBook?.theme ?: 0,
                onClearBookTheme = {
                    val book = deps.currentBook
                    if (book != null && book.theme != 0) {
                        themeScope.launch {
                            deps.masterDataRepository.updateBook(
                                book = book.copy(theme = 0),
                                convertDetailsIfCurrencyChanged = false,
                            )
                        }
                    }
                },
                onUpdateAppearance = deps.onUpdateAppearance,
                onUpdateDisplay = deps.onUpdateDisplaySettings,
                onBack = onBack,
                onOpenCustomFont = { onNavigate(StarroadRoute.CustomFont) },
                onOpenNavBar = { onNavigate(StarroadRoute.NavBarSettings) },
                onOpenCustomHome = { onNavigate(StarroadRoute.CustomHome) },
                onOpenDetailStyle = { onNavigate(StarroadRoute.DetailListStyle) },
                onOpenDividerSettings = { onNavigate(StarroadRoute.DividerSettings) },
            )
        }

        StarroadRoute.CustomFont -> CustomFontSettingsPage(
            appearance = deps.appearance,
            onUpdateAppearance = deps.onUpdateAppearance,
            onBack = onBack,
            onShowNotice = deps.onShowNotice,
        )

        StarroadRoute.NavBarSettings -> NavigationBarSettingsPage(
            appearance = deps.appearance,
            navItems = deps.navItems,
            dark = deps.dark,
            onUpdateAppearance = deps.onUpdateAppearance,
            onOpenMochiRail = { onNavigate(StarroadRoute.MochiRailSettings) },
            onBack = onBack,
        )

        StarroadRoute.MochiRailSettings -> MochiNavigationRailSettingsPage(
            appearance = deps.appearance,
            navItems = deps.navItems,
            dark = deps.dark,
            onUpdateAppearance = deps.onUpdateAppearance,
            onBack = onBack,
        )

        StarroadRoute.CustomHome -> CustomHomeSettingsPage(
            currentBook = deps.currentBook,
            configMap = deps.configMap,
            displaySettings = deps.displaySettings,
            masterRepo = deps.masterDataRepository,
            onUpdateDisplay = deps.onUpdateDisplaySettings,
            onBack = onBack,
            onShowNotice = deps.onShowNotice,
        )

        StarroadRoute.DetailListStyle -> DetailListStylePage(
            displaySettings = deps.displaySettings,
            onUpdateDisplay = deps.onUpdateDisplaySettings,
            onBack = onBack,
        )

        StarroadRoute.DividerSettings -> DividerSettingsPage(
            displaySettings = deps.displaySettings,
            onUpdateDisplay = deps.onUpdateDisplaySettings,
            onBack = onBack,
        )

        StarroadRoute.FeatureSwitches -> FeatureSwitchesPage(
            displaySettings = deps.displaySettings,
            onUpdateDisplay = deps.onUpdateDisplaySettings,
            onBack = onBack,
        )

        StarroadRoute.DeveloperOptions -> DeveloperOptionsPage(
            developerMode = deps.developerMode,
            appearance = deps.appearance,
            onUpdateAppearance = deps.onUpdateAppearance,
            onDeveloperModeChange = { enabled ->
                if (!enabled) {
                    deps.onUpdateAppearance(deps.appearance.copy(liquidBarBlurRadius = Appearance().liquidBarBlurRadius))
                }
                deps.onSetDeveloperMode(enabled)
            },
            onBack = onBack,
        )

        StarroadRoute.Notifications -> NotificationSettingsPage(
            settings = deps.reminderSettings,
            onUpdate = deps.onUpdateReminderSettings,
            onBack = onBack,
            onShowNotice = deps.onShowNotice,
        )

        StarroadRoute.Extension -> ExtensionPage(
            settings = deps.extensionSettings,
            onUpdate = deps.onUpdateExtensionSettings,
            onOpenUrlSchemeDocs = { onNavigate(StarroadRoute.UrlSchemeDocs) },
            onBack = onBack,
        )

        StarroadRoute.UrlSchemeDocs -> UrlSchemeDocsPage(
            onBack = onBack,
            onShowNotice = deps.onShowNotice,
        )

        StarroadRoute.AutoAccounting -> AutoAccountingPage(
            database = deps.database,
            books = deps.books,
            accounts = remember(deps.database) { deps.database.accountDao().observeActiveAccounts() },
            smallCategories = deps.smallCategories,
            shops = deps.shops,
            onOpenDraftBox = { onNavigate(StarroadRoute.DraftBox) },
            onOpenKeepAliveGuide = { onNavigate(StarroadRoute.AutoKeepAliveGuide) },
            onEditDetail = { id -> onNavigate(StarroadRoute.DetailCreate(editDetailId = id)) },
            onBack = onBack,
            onShowNotice = deps.onShowNotice,
        )

        StarroadRoute.RecycleBin -> {
            val allAccounts by remember(deps.database) {
                deps.database.accountDao().observeAllAccounts()
            }.collectAsState(initial = emptyList())
            RecycleBinPage(
                deletedDetails = deps.deletedDetails,
                deletedAccounts = deps.deletedAccounts,
                deletedBooks = deps.deletedBooks,
                accounts = allAccounts,
                books = deps.books,
                members = deps.members,
                currencies = deps.currencies,
                dataDisplay = deps.displaySettings.dataDisplay,
                masterRepo = deps.masterDataRepository,
                onBack = onBack,
                onShowNotice = deps.onShowNotice,
            )
        }

        StarroadRoute.About -> AboutPage(
            versionName = BuildConfig.VERSION_NAME,
            updateState = deps.updateState,
            updateDownload = deps.updateDownload,
            onCheckUpdate = {
                if (deps.updateState is AppUpdates.State.Available || deps.updateDownload !is AppUpdates.Download.Idle) {
                    AppUpdates.reopenDialog()
                } else {
                    AppUpdates.checkManually(
                        currentVersionName = BuildConfig.VERSION_NAME,
                        onUpToDate = { deps.onShowNotice(tr("about.update_latest")) },
                        onFailed = { deps.onShowNotice(tr("about.update_failed_summary")) },
                    )
                }
            },
            onIconClick = deps.onAboutIconClick,
            onLanguageChange = deps.onLanguageChange,
            onOpenContributors = { onNavigate(StarroadRoute.Contributors) },
            onOpenCredits = { onNavigate(StarroadRoute.Credits) },
            onBack = onBack,
        )

        StarroadRoute.Contributors -> ContributorsPage(onBack = onBack)

        StarroadRoute.Credits -> CreditsPage(onBack = onBack)

        StarroadRoute.AppLock -> AppLockSettingsPage(
            settings = deps.lockSettings,
            biometricAvailable = deps.biometricAvailable,
            onUpdateSettings = deps.onUpdateLockSettings,
            onSavePassword = deps.onSaveLockPassword,
            onVerifyPassword = deps.onVerifyLockPassword,
            onDisableAndClearPassword = deps.onDisableAndClearLock,
            onLockNow = deps.onLockNow,
            onOpenBackup = { onNavigate(StarroadRoute.Backup) },
            onBack = onBack,
            onShowNotice = deps.onShowNotice,
        )

        StarroadRoute.Backup -> {
            val activeAccounts by remember(deps.database) {
                deps.database.accountDao().observeActiveAccounts()
            }.collectAsState(initial = emptyList())
            BackupPage(
                importRepository = deps.importRepository,
                importLogs = deps.importLogs,
                database = deps.database,
                currentBookId = deps.effectiveBookId,
                accounts = activeAccounts,
                currencies = deps.currencies,
                smallCategories = deps.smallCategories,
                onImported = deps.onReloadAllSettings,
                onBack = onBack,
                onOpenLocalBackup = { onNavigate(StarroadRoute.LocalBackup) },
                onOpenWebDavBackup = { onNavigate(StarroadRoute.WebDavBackup) },
                onOpenRecycleBin = { onNavigate(StarroadRoute.RecycleBin) },
                onShowNotice = deps.onShowNotice,
            )
        }

        StarroadRoute.LocalBackup -> LocalBackupPage(
            database = deps.database,
            prefs = deps.prefs,
            onRestored = deps.onReloadAllSettings,
            onBack = onBack,
            onShowNotice = deps.onShowNotice,
        )

        StarroadRoute.WebDavBackup -> WebDavBackupPage(
            database = deps.database,
            prefs = deps.prefs,
            onRestored = deps.onReloadAllSettings,
            onBack = onBack,
            onShowNotice = deps.onShowNotice,
        )

        else -> Unit
    }
    }
}

/**
 * Registers all secondary and deeper settings [NavEntryBuilder] routes in one place so both the
 * main full-screen [NavDisplay] and the wide-screen right-pane [NavDisplay] stay 100% in sync.
 */
internal fun NavEntryBuilder.registerSettingsDetailEntries(
    deps: SettingsDetailDependencies,
    swipeDismiss: NavSwipeDirection,
    onNavigate: (StarroadRoute) -> Unit,
    onBack: () -> Unit,
) {
    entry<StarroadRoute.BookData>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.BookManage>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.CategoryManage>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.TagManage>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.ShopManage>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.MemberManage>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.CurrencyManage>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.AccountingSettings>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.CreatePreferences>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.RemarkSettings>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.CommonRemarkManage>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.ActionOptions>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.ReimbursementSettings>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.LinkSettings>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.ChartSettings>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.CustomChartHome>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.ThemeSettings>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.CustomFont>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.NavBarSettings>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.MochiRailSettings>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.CustomHome>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.DetailListStyle>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.DividerSettings>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.FeatureSwitches>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.DeveloperOptions>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.Notifications>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.Extension>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.UrlSchemeDocs>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.AutoAccounting>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.RecycleBin>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.About>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.Contributors>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.Credits>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.AppLock>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.Backup>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.LocalBackup>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
    entry<StarroadRoute.WebDavBackup>(swipeDismiss = swipeDismiss) { route ->
        SettingsDetailContent(route, deps, onNavigate, onBack)
    }
}
