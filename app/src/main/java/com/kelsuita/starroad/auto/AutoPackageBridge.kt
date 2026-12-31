package com.kelsuita.starroad.auto

import android.content.Context

/**
 * Isolated package-normalization and non-payment screen guard layered BEFORE Tally-ported
 * [A11yRuleEngine] and fallback parsers so upstream Tally files remain completely untouched.
 *
 * Responsibilities:
 * 1. Normalize user-configured WeChat clone package names to `com.tencent.mm` for matching,
 *    fallback parsing, channel tagging, and dedup while keeping real package names in logs.
 * 2. Expand monitored `serviceInfo.packageNames` with active WeChat clone packages.
 * 3. Filter obvious non-payment home/feed/list screens to reduce false triggers & scan overhead.
 * 4. Provide human-readable App display names for grouped rule management UI.
 */
object AutoPackageBridge {
    const val WECHAT_PACKAGE = "com.tencent.mm"

    private val APP_LABELS: Map<String, String> = linkedMapOf(
        "com.tencent.mm" to "微信",
        "com.eg.android.AlipayGphone" to "支付宝",
        "com.unionpay" to "云闪付",
        "com.xunmeng.pinduoduo" to "拼多多",
        "com.taobao.taobao" to "淘宝",
        "com.tmall.wireless" to "天猫",
        "com.jingdong.app.mall" to "京东",
        "com.jd.jrapp" to "京东金融",
        "com.jd.waimai" to "京东外卖",
        "com.sankuai.meituan" to "美团",
        "com.sankuai.meituan.takeoutnew" to "美团外卖",
        "com.sankuai.youxuan" to "美团优选",
        "com.dianping.v1" to "大众点评",
        "com.ss.android.ugc.aweme" to "抖音",
        "com.ss.android.ugc.aweme.lite" to "抖音极速版",
        "com.ss.android.ugc.live" to "抖音火山版",
        "com.ss.android.ugc.livelite" to "抖音火山极速版",
        "com.ss.android.ugc.lifeservices" to "抖省省",
        "cn.gov.pbc.dcep" to "数字人民币",
        "com.mybank.android.phone" to "网商银行",
        "com.aliyun.tongyi" to "通义千问",
    )

    private val PAYMENT_CUE_KEYWORDS = listOf(
        "支付成功", "付款成功", "购买成功", "交易成功", "立即支付", "确认付款", "确认支付",
        "账单详情", "转钱成功", "存银行成功", "充钱包成功", "收款", "已收款", "已存入",
        "红包", "微信红包", "转账", "付款方式", "支付方式", "扣费方式", "实付", "向商家付款",
        "交易单号", "商户单号", "转账单号", "付款单号", "商家单号", "当前状态", "支付时间",
        "使用密码", "使用指纹", "微信支付", "付款备注",
    )

    private val IGNORED_ACTIVITY_SUFFIXES: Map<String, Set<String>> = mapOf(
        // Align with Tally: never block WeChat LauncherUI because payment sheets, mini-program
        // pay overlays, and Dialog/Kinda windows may keep LauncherUI as the last recorded Activity.
        "com.tencent.mm" to setOf(
            "com.tencent.mm.plugin.sns.ui.SnsTimeLineUI",
            "com.tencent.mm.plugin.sns.ui.improve.ImproveSnsTimelineUI",
            "com.tencent.mm.plugin.sns.ui.SnsBrowseUI",
            "com.tencent.mm.plugin.sns.ui.SnsUploadUI",
            "com.tencent.mm.plugin.finder.ui.FinderHomeAffinityUI",
            "com.tencent.mm.plugin.finder.ui.FinderHomeUI",
            "com.tencent.mm.plugin.finder.ui.FinderFeedUI",
            "com.tencent.mm.ui.chatting.gallery.ImageGalleryUI",
            "com.tencent.mm.plugin.voip.ui.VideoActivity",
            "com.tencent.mm.plugin.setting.ui.setting.SettingsUI",
        ),
        "com.eg.android.AlipayGphone" to setOf(
            "com.eg.android.AlipayGphone.AlipayLogin",
            "com.alipay.mobile.quinox.LauncherActivity",
            "com.alipay.android.phone.discovery.o2ohome.O2oWidgetGroup",
        ),
        "com.taobao.taobao" to setOf(
            "com.taobao.tao.TBMainActivity",
            "com.taobao.tao.welcome.Welcome",
        ),
        "com.jingdong.app.mall" to setOf(
            "com.jingdong.app.mall.MainFrameActivity",
        ),
        "com.sankuai.meituan" to setOf(
            "com.meituan.android.pt.homepage.activity.MainActivity",
        ),
        "com.ss.android.ugc.aweme" to setOf(
            "com.ss.android.ugc.aweme.main.MainActivity",
            "com.ss.android.ugc.aweme.splash.SplashActivity",
        ),
        "com.ss.android.ugc.aweme.lite" to setOf(
            "com.ss.android.ugc.aweme.main.MainActivity",
            "com.ss.android.ugc.aweme.splash.SplashActivity",
        ),
        "com.xunmeng.pinduoduo" to setOf(
            "com.xunmeng.pinduoduo.ui.activity.HomeActivity",
        ),
    )

    fun parsePackageList(raw: String): Set<String> =
        raw.split(',', ';', '\n', ' ')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.contains('.') && it != WECHAT_PACKAGE }
            .toCollection(LinkedHashSet())

    fun normalizePackage(context: Context, rawPkg: String): String {
        if (rawPkg.isEmpty() || rawPkg == WECHAT_PACKAGE) return rawPkg
        val clones = AutoTrackConfig.wechatClonePackages(context)
        return if (rawPkg in clones) WECHAT_PACKAGE else rawPkg
    }

    fun isWeChatClone(context: Context, rawPkg: String): Boolean {
        if (rawPkg.isEmpty() || rawPkg == WECHAT_PACKAGE) return false
        return rawPkg in AutoTrackConfig.wechatClonePackages(context)
    }

    fun expandMonitoredPackages(context: Context, basePackages: MutableSet<String>) {
        if (WECHAT_PACKAGE in basePackages) {
            basePackages.addAll(AutoTrackConfig.wechatClonePackages(context))
        }
    }

    /**
     * Skips obvious non-payment home/feed screens when the screen also has no payment cues.
     * Note: WeChat chat/mini-program overlays occasionally share `LauncherUI`, so we only skip
     * when none of the visible screen texts contain payment cue keywords.
     */
    fun isIgnoredNonPaymentScreen(
        normalizedPkg: String,
        activityClassName: String,
        screenTexts: List<String>,
    ): Boolean {
        val blockedActivities = IGNORED_ACTIVITY_SUFFIXES[normalizedPkg] ?: return false
        if (activityClassName !in blockedActivities) return false
        return screenTexts.none { text ->
            PAYMENT_CUE_KEYWORDS.any { kw -> text.contains(kw) }
        }
    }

    fun appDisplayName(pkg: String): String = APP_LABELS[pkg] ?: pkg

    fun knownAppPackages(): List<Pair<String, String>> = APP_LABELS.entries.map { it.key to it.value }
}
