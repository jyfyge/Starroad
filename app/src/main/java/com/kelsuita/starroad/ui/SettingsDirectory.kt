package com.kelsuita.starroad.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.kelsuita.starroad.StarroadRoute
import com.kelsuita.starroad.data.FeatureSwitches
import com.kelsuita.starroad.data.tr
import com.kelsuita.starroad.domain.SettingsSearchEntry

/** Searchable preference/switch leaf located inside a settings page. */
internal data class SettingsItemSpec(
    val key: String,
    val titleKey: String,
    val keywordsKey: String? = null,
    val flashKey: String,
    val visibleWhen: (developerMode: Boolean, features: FeatureSwitches) -> Boolean = { _, _ -> true },
)

/**
 * Single source of truth for the entire Settings hierarchy.
 * Root card grouping, Starswish icon tiles, parent/root lookup, canonical dual-pane route chains,
 * localized titles, and the dynamic search index are all derived automatically from this tree.
 */
internal data class SettingsNode(
    val key: String,
    val route: StarroadRoute,
    val titleKey: String,
    val keywordsKey: String? = null,
    val flashKey: String? = null,
    val cardGroup: Int = -1,
    val iconAccent: Color? = null,
    val icon: ImageVector? = null,
    /**
     * External business routes (e.g. BudgetList, CycleList) live on the main app backStack
     * rather than inside the dual-pane right Settings NavDisplay.
     */
    val isExternalRoute: Boolean = false,
    val visibleWhen: (developerMode: Boolean, features: FeatureSwitches) -> Boolean = { _, _ -> true },
    val items: List<SettingsItemSpec> = emptyList(),
    val children: List<SettingsNode> = emptyList(),
)

/**
 * Declarative 5-card Settings root directory aligned with the Settings refactor spec:
 * - Card 0: 账本与基础资料
 * - Card 1: 记账 / 报表与统计 / 外观与交互 / 通知
 * - Card 2: 扩展与自动化 / 安全与隐私
 * - Card 3: 数据管理
 * - Card 4: 通用与关于 (+ 开发者选项 when developerMode)
 */
internal val SETTINGS_DIRECTORY_ROOTS: List<SettingsNode> = listOf(
    // Card 0: 账本与基础资料
    SettingsNode(
        key = "dir.book_data",
        route = StarroadRoute.BookData,
        titleKey = "settings.book_data",
        keywordsKey = "settings.search.dir.book_data",
        cardGroup = 0,
        iconAccent = SettingsAccents.Blue,
        icon = iconBook,
        children = listOf(
            SettingsNode(
                key = "book.manage",
                route = StarroadRoute.BookManage,
                titleKey = "book.manage.title",
                keywordsKey = "settings.search.book.manage",
            ),
            SettingsNode(
                key = "book_data.budget",
                route = StarroadRoute.BudgetList,
                titleKey = "more.budget",
                keywordsKey = "settings.search.book_data.budget",
                isExternalRoute = true,
                visibleWhen = { _, f -> f.budget },
            ),
            SettingsNode(
                key = "book_data.category_expense",
                route = StarroadRoute.CategoryManage(0),
                titleKey = "category.manage.title_expense",
                keywordsKey = "settings.search.book_data.category_expense",
            ),
            SettingsNode(
                key = "book_data.category_income",
                route = StarroadRoute.CategoryManage(1),
                titleKey = "category.manage.title_income",
                keywordsKey = "settings.search.book_data.category_income",
            ),
            SettingsNode(
                key = "book_data.category_transfer",
                route = StarroadRoute.CategoryManage(2),
                titleKey = "category.manage.title_transfer",
                keywordsKey = "settings.search.book_data.category_transfer",
            ),
            SettingsNode(
                key = "book_data.category_borrow",
                route = StarroadRoute.CategoryManage(3),
                titleKey = "category.manage.title_borrow",
                keywordsKey = "settings.search.book_data.category_borrow",
            ),
            SettingsNode(
                key = "book_data.category_system",
                route = StarroadRoute.CategoryManage(4),
                titleKey = "category.manage.title_system",
                keywordsKey = "settings.search.book_data.category_system",
            ),
            SettingsNode(
                key = "book_data.tags",
                route = StarroadRoute.TagManage,
                titleKey = "book_data.tags",
                keywordsKey = "settings.search.book_data.tags",
                visibleWhen = { _, f -> f.tag },
            ),
            SettingsNode(
                key = "book_data.members",
                route = StarroadRoute.MemberManage,
                titleKey = "book_data.members",
                keywordsKey = "settings.search.book_data.members",
                visibleWhen = { _, f -> f.member },
            ),
            SettingsNode(
                key = "book_data.shops",
                route = StarroadRoute.ShopManage,
                titleKey = "book_data.shops",
                keywordsKey = "settings.search.book_data.shops",
                visibleWhen = { _, f -> f.shop },
            ),
            SettingsNode(
                key = "book_data.currency_manage",
                route = StarroadRoute.CurrencyManage,
                titleKey = "book_data.currency_manage",
                keywordsKey = "settings.search.book_data.currency_manage",
                visibleWhen = { _, f -> f.multiCurrency },
            ),
        ),
    ),

    // Card 1: 自动记账 (独立大卡片)
    SettingsNode(
        key = "dir.auto_accounting",
        route = StarroadRoute.AutoAccounting,
        titleKey = "more.auto_accounting",
        keywordsKey = "settings.search.dir.auto_accounting",
        cardGroup = 1,
        iconAccent = SettingsAccents.Green,
        icon = iconAutoAccounting,
    ),

    // Card 2: 记账 / 报表与统计 / 外观与交互 / 通知
    SettingsNode(
        key = "dir.accounting",
        route = StarroadRoute.AccountingSettings,
        titleKey = "settings.accounting",
        keywordsKey = "settings.search.dir.accounting",
        cardGroup = 2,
        iconAccent = SettingsAccents.Orange,
        icon = iconAccounting,
        items = listOf(
            SettingsItemSpec(
                key = "acct.fab_long_press",
                titleKey = "acct_set.fab_long_press",
                keywordsKey = "settings.search.acct.fab_long_press",
                flashKey = "acct.fab_long_press",
            ),
            SettingsItemSpec(
                key = "acct.fab_position",
                titleKey = "acct_set.fab_position",
                keywordsKey = "settings.search.acct.fab_position",
                flashKey = "acct.fab_position",
            ),
            SettingsItemSpec(
                key = "acct_pref.initial_type",
                titleKey = "acct_pref.initial_type",
                keywordsKey = "settings.search.acct_pref.initial_type",
                flashKey = "acct_pref.initial_type",
            ),
            SettingsItemSpec(
                key = "acct_pref.image_quality",
                titleKey = "acct_pref.image_quality",
                keywordsKey = "settings.search.acct_pref.image_quality",
                flashKey = "acct_pref.image_quality",
            ),
            SettingsItemSpec(
                key = "acct_pref.save_location",
                titleKey = "acct_pref.save_location",
                keywordsKey = "settings.search.acct_pref.save_location",
                flashKey = "acct_pref.save_location",
            ),
        ),
        children = listOf(
            SettingsNode(
                key = "acct.cycle",
                route = StarroadRoute.CycleList(),
                titleKey = "more.cycle",
                keywordsKey = "settings.search.acct.cycle",
                isExternalRoute = true,
            ),
            SettingsNode(
                key = "acct.reimburse_manage",
                route = StarroadRoute.Reimbursement,
                titleKey = "more.reimburse",
                keywordsKey = "settings.search.acct.reimburse_manage",
                isExternalRoute = true,
            ),
            SettingsNode(
                key = "acct.receivable_payable",
                route = StarroadRoute.ReceivablePayable(),
                titleKey = "more.receivable_payable",
                keywordsKey = "settings.search.acct.receivable_payable",
                isExternalRoute = true,
            ),
            SettingsNode(
                key = "acct.templates",
                route = StarroadRoute.TemplateList,
                titleKey = "home.quick.template",
                keywordsKey = "settings.search.acct.templates",
                isExternalRoute = true,
            ),
            SettingsNode(
                key = "acct.remarks",
                route = StarroadRoute.RemarkSettings,
                titleKey = "acct_remark.title",
                keywordsKey = "settings.search.acct.remarks",
                children = listOf(
                    SettingsNode(
                        key = "acct.common_remarks",
                        route = StarroadRoute.CommonRemarkManage,
                        titleKey = "acct_remark.manage_common",
                        keywordsKey = "settings.search.acct.common_remarks",
                    ),
                ),
            ),
            SettingsNode(
                key = "acct.action_options",
                route = StarroadRoute.ActionOptions,
                titleKey = "acct_action.title",
                keywordsKey = "settings.search.acct.action_options",
            ),
            SettingsNode(
                key = "acct.reimbursement",
                route = StarroadRoute.ReimbursementSettings,
                titleKey = "acct_reimburse.title",
                keywordsKey = "settings.search.acct.reimbursement",
                flashKey = "reimburse.show_on_account",
            ),
            SettingsNode(
                key = "acct.link",
                route = StarroadRoute.LinkSettings,
                titleKey = "acct_link.title",
                keywordsKey = "settings.search.acct.link",
            ),
            SettingsNode(
                key = "features.entry",
                route = StarroadRoute.FeatureSwitches,
                titleKey = "features.title",
                keywordsKey = "settings.search.features.entry",
            ),
        ),
    ),

    SettingsNode(
        key = "dir.chart",
        route = StarroadRoute.ChartSettings,
        titleKey = "settings.chart",
        keywordsKey = "settings.search.dir.chart",
        cardGroup = 2,
        iconAccent = SettingsAccents.Blue,
        icon = iconChart,
        items = listOf(
            SettingsItemSpec(
                key = "chart.month_start",
                titleKey = "chart.settings.month_start",
                keywordsKey = "settings.search.chart.month_start",
                flashKey = "chart.month_start",
            ),
            SettingsItemSpec(
                key = "chart.week_start",
                titleKey = "chart.settings.week_start",
                keywordsKey = "settings.search.chart.week_start",
                flashKey = "chart.week_start",
            ),
        ),
        children = listOf(
            SettingsNode(
                key = "chart.home",
                route = StarroadRoute.CustomChartHome,
                titleKey = "chart.settings.home",
                keywordsKey = "settings.search.chart.home",
                flashKey = "chart.show_summary",
            ),
        ),
    ),

    SettingsNode(
        key = "dir.theme",
        route = StarroadRoute.ThemeSettings,
        titleKey = "settings.theme",
        keywordsKey = "settings.search.dir.theme",
        cardGroup = 2,
        iconAccent = SettingsAccents.Purple,
        icon = iconTheme,
        items = listOf(
            SettingsItemSpec(
                key = "settings.follow_system",
                titleKey = "settings.follow_system",
                keywordsKey = "settings.search.settings.follow_system",
                flashKey = "settings.follow_system",
            ),
            SettingsItemSpec(
                key = "theme.monet",
                titleKey = "theme.monet",
                keywordsKey = "settings.search.theme.monet",
                flashKey = "theme.monet",
            ),
            SettingsItemSpec(
                key = "theme.key_color",
                titleKey = "theme.key_color",
                keywordsKey = "settings.search.theme.key_color",
                flashKey = "theme.key_color",
            ),
            SettingsItemSpec(
                key = "theme.pure_black",
                titleKey = "theme.pure_black",
                keywordsKey = "settings.search.theme.pure_black",
                flashKey = "theme.pure_black",
            ),
            SettingsItemSpec(
                key = "theme.palette_style",
                titleKey = "theme.palette_style",
                keywordsKey = "settings.search.theme.palette_style",
                flashKey = "theme.palette_style",
            ),
            SettingsItemSpec(
                key = "theme.color_spec",
                titleKey = "theme.color_spec",
                keywordsKey = "settings.search.theme.color_spec",
                flashKey = "theme.color_spec",
            ),
            SettingsItemSpec(
                key = "theme.blur",
                titleKey = "theme.blur",
                keywordsKey = "settings.search.theme.blur",
                flashKey = "theme.blur",
            ),
            SettingsItemSpec(
                key = "theme.expense_income_color",
                titleKey = "theme.expense_income_color",
                keywordsKey = "settings.search.theme.expense_income_color",
                flashKey = "theme.expense_income_color",
            ),
            SettingsItemSpec(
                key = "theme.hide_system_details",
                titleKey = "theme.hide_system_details",
                keywordsKey = "settings.search.theme.hide_system_details",
                flashKey = "theme.hide_system_details",
            ),
            SettingsItemSpec(
                key = "theme.settings_icons",
                titleKey = "theme.settings_icons",
                keywordsKey = "settings.search.theme.settings_icons",
                flashKey = "theme.settings_icons",
            ),
            SettingsItemSpec(
                key = "theme.use_system_toast",
                titleKey = "theme.use_system_toast",
                keywordsKey = "settings.search.theme.use_system_toast",
                flashKey = "theme.use_system_toast",
            ),
            SettingsItemSpec(
                key = "theme.nav_order",
                titleKey = "theme.nav_order",
                keywordsKey = "settings.search.theme.nav_order",
                flashKey = "theme.nav_order",
            ),
            SettingsItemSpec(
                key = "settings.predictive_back",
                titleKey = "settings.predictive_back",
                keywordsKey = "settings.search.settings.predictive_back",
                flashKey = "settings.predictive_back",
            ),
            SettingsItemSpec(
                key = "settings.swipe_back",
                titleKey = "settings.swipe_back",
                keywordsKey = "settings.search.settings.swipe_back",
                flashKey = "settings.swipe_back",
            ),
            SettingsItemSpec(
                key = "settings.pager_gesture",
                titleKey = "settings.pager_gesture",
                keywordsKey = "settings.search.settings.pager_gesture",
                flashKey = "settings.pager_gesture",
            ),
            SettingsItemSpec(
                key = "settings.page_scale",
                titleKey = "settings.page_scale",
                keywordsKey = "settings.search.settings.page_scale",
                flashKey = "settings.page_scale",
            ),
        ),
        children = listOf(
            SettingsNode(
                key = "theme.font",
                route = StarroadRoute.CustomFont,
                titleKey = "theme.font",
                keywordsKey = "settings.search.theme.font",
                flashKey = "theme.font_select",
                items = listOf(
                    SettingsItemSpec(
                        key = "theme.font_weight",
                        titleKey = "theme.font_weight",
                        keywordsKey = "settings.search.theme.font_weight",
                        flashKey = "theme.font_weight",
                    ),
                ),
            ),
            SettingsNode(
                key = "detail_style.entry",
                route = StarroadRoute.DetailListStyle,
                titleKey = "detail_style.title",
                keywordsKey = "settings.search.detail_style.entry",
                flashKey = "detail_style.big_category",
                items = listOf(
                    SettingsItemSpec(
                        key = "theme.show_record_time",
                        titleKey = "theme.show_record_time",
                        keywordsKey = "settings.search.theme.show_record_time",
                        flashKey = "theme.show_record_time",
                    ),
                    SettingsItemSpec(
                        key = "detail_style.icon_center_vertical",
                        titleKey = "detail_style.icon_center_vertical",
                        keywordsKey = "settings.search.detail_style.icon_center_vertical",
                        flashKey = "detail_style.icon_center_vertical",
                    ),
                    SettingsItemSpec(
                        key = "detail_style.tag_beside_category",
                        titleKey = "detail_style.tag_beside_category",
                        keywordsKey = "settings.search.detail_style.tag_beside_category",
                        flashKey = "detail_style.tag_beside_category",
                        visibleWhen = { _, f -> f.tag },
                    ),
                    SettingsItemSpec(
                        key = "detail_style.batch_bar",
                        titleKey = "detail_style.section_batch_bar",
                        keywordsKey = "settings.search.detail_style.batch_bar",
                        flashKey = "detail_style.batch_bar_edit",
                    ),
                    SettingsItemSpec(
                        key = "theme.short_date",
                        titleKey = "theme.short_date",
                        keywordsKey = "settings.search.theme.short_date",
                        flashKey = "theme.short_date",
                    ),
                ),
            ),
            SettingsNode(
                key = "divider_settings.entry",
                route = StarroadRoute.DividerSettings,
                titleKey = "divider_settings.title",
                keywordsKey = "settings.search.divider_settings.entry",
                flashKey = "divider_settings.show",
                items = listOf(
                    SettingsItemSpec(
                        key = "divider_settings.show",
                        titleKey = "divider_settings.show",
                        keywordsKey = "settings.search.divider_settings.show",
                        flashKey = "divider_settings.show",
                    ),
                    SettingsItemSpec(
                        key = "divider_settings.detail",
                        titleKey = "divider_settings.detail",
                        keywordsKey = "settings.search.divider_settings.detail",
                        flashKey = "divider_settings.detail",
                    ),
                    SettingsItemSpec(
                        key = "divider_settings.budget",
                        titleKey = "divider_settings.budget",
                        keywordsKey = "settings.search.divider_settings.budget",
                        flashKey = "divider_settings.budget",
                    ),
                    SettingsItemSpec(
                        key = "divider_settings.account",
                        titleKey = "divider_settings.account",
                        keywordsKey = "settings.search.divider_settings.account",
                        flashKey = "divider_settings.account",
                    ),
                    SettingsItemSpec(
                        key = "divider_settings.report",
                        titleKey = "divider_settings.report",
                        keywordsKey = "settings.search.divider_settings.report",
                        flashKey = "divider_settings.report",
                    ),
                    SettingsItemSpec(
                        key = "divider_settings.other_options",
                        titleKey = "divider_settings.other_options",
                        keywordsKey = "settings.search.divider_settings.other_options",
                        flashKey = "divider_settings.other_options",
                    ),
                    SettingsItemSpec(
                        key = "divider_settings.full_width",
                        titleKey = "divider_settings.full_width",
                        keywordsKey = "settings.search.divider_settings.full_width",
                        flashKey = "divider_settings.full_width",
                    ),
                ),
            ),
            SettingsNode(
                key = "settings.navigation",
                route = StarroadRoute.NavBarSettings,
                titleKey = "settings.navigation",
                keywordsKey = "settings.search.settings.navigation",
                items = listOf(
                    SettingsItemSpec(
                        key = "nav.floating_style",
                        titleKey = "settings.floating_bar_style",
                        keywordsKey = "settings.search.nav.floating_style",
                        flashKey = "nav.floating_style",
                    ),
                    SettingsItemSpec(
                        key = "theme.mochi_tabbar_layout",
                        titleKey = "theme.mochi_tabbar_layout",
                        keywordsKey = "settings.search.theme.mochi_tabbar_layout",
                        flashKey = "theme.mochi_tabbar_layout",
                    ),
                    SettingsItemSpec(
                        key = "theme.mochi_tabbar_selected_label_only",
                        titleKey = "theme.mochi_tabbar_selected_label_only",
                        keywordsKey = "settings.search.theme.mochi_tabbar_selected_label_only",
                        flashKey = "theme.mochi_tabbar_selected_label_only",
                    ),
                ),
                children = listOf(
                    SettingsNode(
                        key = "theme.mochi_rail",
                        route = StarroadRoute.MochiRailSettings,
                        titleKey = "theme.mochi_rail_title",
                        keywordsKey = "settings.search.theme.mochi_rail",
                    ),
                ),
            ),
            SettingsNode(
                key = "custom_home.entry",
                route = StarroadRoute.CustomHome,
                titleKey = "custom_home.title",
                keywordsKey = "settings.search.custom_home.entry",
                flashKey = "custom_home.cover",
                items = listOf(
                    SettingsItemSpec(
                        key = "custom_home.budget_card",
                        titleKey = "custom_home.show_budget_card",
                        keywordsKey = "settings.search.custom_home.budget_card",
                        flashKey = "custom_home.budget_card",
                        visibleWhen = { _, f -> f.budget },
                    ),
                ),
            ),
        ),
    ),

    SettingsNode(
        key = "dir.notifications",
        route = StarroadRoute.Notifications,
        titleKey = "settings.notifications",
        keywordsKey = "settings.search.dir.notifications",
        cardGroup = 2,
        iconAccent = SettingsAccents.Red,
        icon = iconNotifications,
        items = listOf(
            SettingsItemSpec(
                key = "notify.system",
                titleKey = "notify.system_entry",
                keywordsKey = "settings.search.notify.system",
                flashKey = "notify.system",
            ),
            SettingsItemSpec(
                key = "notify.daily",
                titleKey = "notify.daily_title",
                keywordsKey = "settings.search.notify.daily",
                flashKey = "notify.daily",
            ),
            SettingsItemSpec(
                key = "notify.credit",
                titleKey = "notify.credit_setting_title",
                keywordsKey = "settings.search.notify.credit",
                flashKey = "notify.credit",
            ),
            SettingsItemSpec(
                key = "notify.borrow",
                titleKey = "notify.borrow_setting_title",
                keywordsKey = "settings.search.notify.borrow",
                flashKey = "notify.borrow",
            ),
            SettingsItemSpec(
                key = "notify.update",
                titleKey = "notify.update_setting_title",
                keywordsKey = "settings.search.notify.update",
                flashKey = "notify.update",
            ),
        ),
    ),

    // Card 3: 扩展与工具 / 安全与隐私
    SettingsNode(
        key = "dir.extension",
        route = StarroadRoute.Extension,
        titleKey = "settings.extension",
        keywordsKey = "settings.search.dir.extension",
        flashKey = "ext.url_scheme",
        cardGroup = 3,
        iconAccent = SettingsAccents.Teal,
        icon = iconExtension,
        items = listOf(
            SettingsItemSpec(
                key = "ext.exclude_from_recents",
                titleKey = "ext.exclude_from_recents",
                keywordsKey = "settings.search.ext.exclude_from_recents",
                flashKey = "ext.exclude_from_recents",
            ),
        ),
        children = listOf(
            SettingsNode(
                key = "ext.url_scheme_docs",
                route = StarroadRoute.UrlSchemeDocs,
                titleKey = "ext.url_scheme_docs",
                keywordsKey = "settings.search.ext.url_scheme_docs",
            ),
        ),
    ),

    SettingsNode(
        key = "dir.security",
        route = StarroadRoute.AppLock,
        titleKey = "settings.security",
        keywordsKey = "settings.search.dir.security",
        flashKey = "app_lock.toggle",
        cardGroup = 3,
        iconAccent = SettingsAccents.Green,
        icon = iconSecurity,
        items = listOf(
            SettingsItemSpec(
                key = "app_lock.biometric",
                titleKey = "app_lock.biometric",
                keywordsKey = "settings.search.app_lock.biometric",
                flashKey = "app_lock.biometric",
            ),
            SettingsItemSpec(
                key = "app_lock.auto_lock",
                titleKey = "app_lock.section_auto",
                keywordsKey = "settings.search.app_lock.auto_lock",
                flashKey = "app_lock.auto_lock",
            ),
            SettingsItemSpec(
                key = "app_lock.screenshot",
                titleKey = "app_lock.allow_screenshots",
                keywordsKey = "settings.search.app_lock.screenshot",
                flashKey = "app_lock.screenshot",
            ),
        ),
    ),

    // Card 4: 数据管理 (备份与恢复 + 回收站)
    SettingsNode(
        key = "dir.backup",
        route = StarroadRoute.Backup,
        titleKey = "settings.backup",
        keywordsKey = "settings.search.dir.backup",
        cardGroup = 4,
        iconAccent = SettingsAccents.Blue,
        icon = iconBackupData,
        items = listOf(
            SettingsItemSpec(
                key = "backup.lch_import",
                titleKey = "backup.import_lch_title",
                keywordsKey = "settings.search.backup.lch_import",
                flashKey = "backup.lch_import",
            ),
        ),
        children = listOf(
            SettingsNode(
                key = "backup.local",
                route = StarroadRoute.LocalBackup,
                titleKey = "backup.local_title",
                keywordsKey = "settings.search.backup.local",
            ),
            SettingsNode(
                key = "backup.webdav",
                route = StarroadRoute.WebDavBackup,
                titleKey = "backup.cloud_title",
                keywordsKey = "settings.search.backup.webdav",
            ),
            SettingsNode(
                key = "dir.recycle",
                route = StarroadRoute.RecycleBin,
                titleKey = "settings.recycle",
                keywordsKey = "settings.search.dir.recycle",
            ),
        ),
    ),

    // Card 5: 通用与关于 (+ 开发者选项)
    SettingsNode(
        key = "dir.about",
        route = StarroadRoute.About,
        titleKey = "settings.about",
        keywordsKey = "settings.search.dir.about",
        cardGroup = 5,
        iconAccent = SettingsAccents.Gray,
        icon = iconAbout,
        items = listOf(
            SettingsItemSpec(
                key = "about.check_update",
                titleKey = "about.check_update",
                keywordsKey = "settings.search.about.check_update",
                flashKey = "about.check_update",
            ),
            SettingsItemSpec(
                key = "settings.language",
                titleKey = "settings.language",
                keywordsKey = "settings.search.settings.language",
                flashKey = "settings.language",
            ),
        ),
        children = listOf(
            SettingsNode(
                key = "about.contributors",
                route = StarroadRoute.Contributors,
                titleKey = "about.contributors",
                keywordsKey = "settings.search.about.contributors",
            ),
            SettingsNode(
                key = "about.credits",
                route = StarroadRoute.Credits,
                titleKey = "about.credits",
                keywordsKey = "settings.search.about.credits",
            ),
        ),
    ),

    SettingsNode(
        key = "dir.developer",
        route = StarroadRoute.DeveloperOptions,
        titleKey = "settings.developer_options",
        keywordsKey = "settings.search.dir.developer",
        cardGroup = 5,
        iconAccent = SettingsAccents.Teal,
        icon = iconSettings,
        visibleWhen = { dev, _ -> dev },
        items = listOf(
            SettingsItemSpec(
                key = "settings.liquid_bar_blur",
                titleKey = "settings.liquid_bar_blur",
                keywordsKey = "settings.search.settings.liquid_bar_blur",
                flashKey = "settings.liquid_bar_blur",
            ),
        ),
    ),
)

/** Secondary root routes rendered inside the right pane of [TabletSettingsScreen] and compact NavDisplay. */
internal val SETTINGS_SECONDARY_ROOTS: Set<StarroadRoute> =
    SETTINGS_DIRECTORY_ROOTS.mapTo(LinkedHashSet()) { it.route }

/** Groups visible root nodes into the 5 root directory cards in declared order. */
internal fun settingsDirectoryCardGroups(
    developerMode: Boolean,
    features: FeatureSwitches,
): List<List<SettingsNode>> = SETTINGS_DIRECTORY_ROOTS
    .filter { it.visibleWhen(developerMode, features) }
    .groupBy { it.cardGroup }
    .entries
    .sortedBy { it.key }
    .map { it.value }

/** Finds the node path from a top-level root down to [target], matching either internal or external routes. */
private fun findNodePath(
    nodes: List<SettingsNode>,
    target: StarroadRoute,
    includeExternal: Boolean,
): List<SettingsNode>? {
    for (node in nodes) {
        if (!includeExternal && node.isExternalRoute) continue
        if (node.route == target) return listOf(node)
        val sub = findNodePath(node.children, target, includeExternal)
        if (sub != null) return listOf(node) + sub
    }
    return null
}

/** Returns the secondary root module that owns [route], or null if [route] is itself a secondary root or external. */
internal fun settingsParentRoot(route: StarroadRoute): StarroadRoute? {
    if (route == StarroadRoute.CreatePreferences) return StarroadRoute.AccountingSettings
    if (route in SETTINGS_SECONDARY_ROOTS) return null
    val path = findNodePath(SETTINGS_DIRECTORY_ROOTS, route, includeExternal = false) ?: return null
    return path.firstOrNull()?.route
}

/** Resolves the top-level directory entry to highlight for any settings detail route. */
internal fun settingsEffectiveRoot(route: StarroadRoute): StarroadRoute? =
    if (route in SETTINGS_SECONDARY_ROOTS) route else settingsParentRoot(route)

/** Resolves the visual group root (for search result grouping & icons), including external routes linked from settings. */
internal fun settingsDisplayRoot(route: StarroadRoute): StarroadRoute =
    findNodePath(SETTINGS_DIRECTORY_ROOTS, route, includeExternal = true)?.firstOrNull()?.route
        ?: StarroadRoute.BookData

/** Returns the root [SettingsNode] carrying the Starswish icon & accent for [root]. */
internal fun settingsRootNodeFor(root: StarroadRoute): SettingsNode? =
    SETTINGS_DIRECTORY_ROOTS.firstOrNull { it.route == root }

/** True iff [route] belongs to the settings detail hierarchy rendered inside the settings pane/stack. */
internal fun isSettingsDetailRoute(route: StarroadRoute): Boolean =
    settingsEffectiveRoot(route) != null

/**
 * Canonical navigation stack from a secondary root down to [target], auto-derived from [SETTINGS_DIRECTORY_ROOTS].
 */
internal fun settingsRouteChain(target: StarroadRoute): List<StarroadRoute> {
    if (target == StarroadRoute.CreatePreferences) return listOf(StarroadRoute.AccountingSettings)
    val path = findNodePath(SETTINGS_DIRECTORY_ROOTS, target, includeExternal = false)
    return path?.map { it.route } ?: listOf(target)
}

/** Localized page title for every route in the settings hierarchy, auto-derived from [SETTINGS_DIRECTORY_ROOTS]. */
internal fun settingsPageTitle(route: StarroadRoute): String {
    if (route == StarroadRoute.SettingsRoot) return tr("settings.title")
    if (route == StarroadRoute.CreatePreferences) return tr("settings.accounting")
    val node = findNodePath(SETTINGS_DIRECTORY_ROOTS, route, includeExternal = true)?.lastOrNull()
    return node?.let { tr(it.titleKey) } ?: tr("settings.title")
}

/**
 * Dynamic settings search index auto-derived from [SETTINGS_DIRECTORY_ROOTS], gated by [developerMode] and [features].
 */
private fun resolveSearchKeywords(keywordsKey: String?): List<String> {
    if (keywordsKey.isNullOrBlank()) return emptyList()
    val raw = tr(keywordsKey)
    if (raw == keywordsKey) return emptyList()
    return raw.split(',', '，', '|').mapNotNull { token ->
        token.trim().takeIf { it.isNotEmpty() }
    }
}

internal fun buildSettingsSearchIndex(
    developerMode: Boolean,
    features: FeatureSwitches,
): List<SettingsSearchEntry<StarroadRoute>> = buildList {
    val rootTitle = tr("settings.title")

    fun visit(node: SettingsNode, parentTitle: String) {
        if (!node.visibleWhen(developerMode, features)) return
        val title = tr(node.titleKey)
        add(
            SettingsSearchEntry(
                key = node.key,
                title = title,
                subtitle = parentTitle,
                keywords = resolveSearchKeywords(node.keywordsKey),
                route = node.route,
                flashKey = node.flashKey,
            ),
        )
        for (item in node.items) {
            if (!item.visibleWhen(developerMode, features)) continue
            add(
                SettingsSearchEntry(
                    key = item.key,
                    title = tr(item.titleKey),
                    subtitle = title,
                    keywords = resolveSearchKeywords(item.keywordsKey),
                    route = node.route,
                    flashKey = item.flashKey,
                ),
            )
        }
        for (child in node.children) {
            visit(child, title)
        }
    }

    for (root in SETTINGS_DIRECTORY_ROOTS) {
        visit(root, rootTitle)
    }
}

/** Concise quick-jump entries shown when the settings search field is empty. */
internal fun buildSettingsQuickJumpEntries(
    developerMode: Boolean,
): List<SettingsSearchEntry<StarroadRoute>> = buildList {
    val rootTitle = tr("settings.title")
    add(SettingsSearchEntry("quick.auto_accounting", tr("more.auto_accounting"), rootTitle, emptyList(), StarroadRoute.AutoAccounting))
    add(SettingsSearchEntry("quick.theme", tr("settings.theme"), rootTitle, emptyList(), StarroadRoute.ThemeSettings))
    add(SettingsSearchEntry("quick.accounting", tr("settings.accounting"), rootTitle, emptyList(), StarroadRoute.AccountingSettings))
    add(SettingsSearchEntry("quick.chart", tr("settings.chart"), rootTitle, emptyList(), StarroadRoute.ChartSettings))
    add(SettingsSearchEntry("quick.backup", tr("settings.backup"), rootTitle, emptyList(), StarroadRoute.Backup))
    add(SettingsSearchEntry("quick.security", tr("settings.security"), rootTitle, emptyList(), StarroadRoute.AppLock))
    if (developerMode) {
        add(SettingsSearchEntry("quick.developer", tr("settings.developer_options"), rootTitle, emptyList(), StarroadRoute.DeveloperOptions))
    }
}
