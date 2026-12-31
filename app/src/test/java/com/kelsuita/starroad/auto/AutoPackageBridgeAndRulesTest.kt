package com.kelsuita.starroad.auto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoPackageBridgeAndRulesTest {
    @Test
    fun extraRulesCoverXiaoxingAppsAndPreserveUniqueIds() {
        val allBuiltIn = A11yRuleRepository.getDefaultBuiltInRules()
        val ids = allBuiltIn.map { it.id }
        assertEquals("Built-in rule IDs must be unique", ids.size, ids.toSet().size)

        val pkgs = allBuiltIn.map { it.packageName }.toSet()
        val required = setOf(
            "com.tencent.mm",
            "com.eg.android.AlipayGphone",
            "com.taobao.taobao",
            "com.tmall.wireless",
            "com.sankuai.meituan",
            "com.sankuai.meituan.takeoutnew",
            "com.sankuai.youxuan",
            "com.dianping.v1",
            "com.jingdong.app.mall",
            "com.jd.jrapp",
            "com.jd.waimai",
            "com.ss.android.ugc.aweme",
            "com.ss.android.ugc.aweme.lite",
            "com.ss.android.ugc.live",
            "com.ss.android.ugc.livelite",
            "cn.gov.pbc.dcep",
            "com.mybank.android.phone",
            "com.unionpay",
        )
        assertTrue("Missing packages: ${required - pkgs}", pkgs.containsAll(required))
        assertTrue(allBuiltIn.all { it.isBuiltIn && it.name.isNotBlank() && it.amountSelector.isConfigured() })
        assertTrue(StarroadExtraRules.getExtraBuiltInRules().size >= 20)
    }

    @Test
    fun packageBridgeParsesClonesAndGuardsNonPaymentScreens() {
        val parsed = AutoPackageBridge.parsePackageList("com.tencent.mm, com.tencent.mm.clone\ncom.lbe.parallel.intl.arm64 invalid")
        assertEquals(setOf("com.tencent.mm.clone", "com.lbe.parallel.intl.arm64"), parsed)

        // WeChat home launcher with only chat messages -> ignored
        assertTrue(
            AutoPackageBridge.isIgnoredNonPaymentScreen(
                normalizedPkg = "com.tencent.mm",
                activityClassName = "com.tencent.mm.ui.LauncherUI",
                screenTexts = listOf("微信", "通讯录", "发现", "我"),
            ),
        )
        // WeChat launcher showing a red packet / payment cue -> NOT ignored
        assertFalse(
            AutoPackageBridge.isIgnoredNonPaymentScreen(
                normalizedPkg = "com.tencent.mm",
                activityClassName = "com.tencent.mm.ui.LauncherUI",
                screenTexts = listOf("微信", "支付成功", "¥12.50"),
            ),
        )
    }

    @Test
    fun channelNameCoversAllExpandedApps() {
        assertEquals("淘宝", AutoTransferEnhancer.channelNameForPackage("com.taobao.taobao"))
        assertEquals("美团外卖", AutoTransferEnhancer.channelNameForPackage("com.sankuai.meituan.takeoutnew"))
        assertEquals("数字人民币", AutoTransferEnhancer.channelNameForPackage("cn.gov.pbc.dcep"))
        assertEquals("网商银行", AutoTransferEnhancer.channelNameForPackage("com.mybank.android.phone"))
        assertEquals("抖音", AutoTransferEnhancer.channelNameForPackage("com.ss.android.ugc.aweme.lite"))
    }
}
