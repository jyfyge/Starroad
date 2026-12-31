package com.kelsuita.starroad.auto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class AutoFallbackParsersTest {
    private fun snapshot(pkg: String, vararg texts: String): A11yNodeSnapshot {
        val nodes = texts.mapIndexed { idx, t ->
            CapturedNode(index = idx, depth = 1, viewId = "", text = t, desc = "", className = "TextView")
        }
        return A11yNodeSnapshot(
            timestamp = 1_700_000_000_000L,
            packageName = pkg,
            appName = pkg,
            activityName = "",
            nodes = nodes,
        )
    }

    @Test
    fun alipayBillDetailExtractsYuanTextAndMerchant() {
        val snap = snapshot(
            "com.eg.android.AlipayGphone",
            "账单详情",
            "星巴克咖啡",
            "支出32.50元",
            "付款方式",
            "招商银行信用卡(1234)",
            "商品说明",
            "拿铁大杯",
            "创建时间",
            "2026-12-22 12:03:53",
        )
        val res = AlipayFallbackParser.parse(snap)
        assertNotNull(res)
        assertEquals(32.50, res!!.amount, 0.001)
        assertEquals(A11yRule.TX_TYPE_EXPENSE, res.txType)
        assertEquals("拿铁大杯", res.remark)
        assertEquals("招商银行信用卡(1234)", res.assetText)
    }

    @Test
    fun weChatBillDetailExtractsSignedAmountAndProduct() {
        val snap = snapshot(
            "com.tencent.mm",
            "瑞幸咖啡",
            "-19.90",
            "当前状态",
            "支付成功",
            "商品",
            "生椰拿铁",
            "支付方式",
            "零钱通",
            "交易单号",
            "4200001234567890",
            "支付时间",
            "2026年12月22日 09:15:00",
        )
        val res = WeChatFallbackParser.parse(snap)
        assertNotNull(res)
        assertEquals(19.90, res!!.amount, 0.001)
        assertEquals(A11yRule.TX_TYPE_EXPENSE, res.txType)
        assertEquals("生椰拿铁", res.remark)
        assertEquals("零钱通", res.assetText)
    }

    @Test
    fun weChatTransferReceivedParsesIncome() {
        val snap = snapshot(
            "com.tencent.mm",
            "你已收款，资金已存入零钱",
            "￥88.00",
            "转账说明",
            "聚餐AA",
            "收款时间",
            "2026年12月22日 20:42:01",
        )
        val res = WeChatFallbackParser.parse(snap)
        assertNotNull(res)
        assertEquals(88.00, res!!.amount, 0.001)
        assertEquals(A11yRule.TX_TYPE_INCOME, res.txType)
        assertEquals("聚餐AA", res.remark)
    }

    @Test
    fun pinduoduoOrderAndMeituanPaySuccessParse() {
        val pdd = snapshot(
            "com.xunmeng.pinduoduo",
            "订单详情",
            "冬季加绒卫衣男款",
            "实付",
            "¥59.90",
            "订单编号",
            "261222-123456",
            "支付方式",
            "微信支付",
        )
        val pddRes = OtherAppsFallbackParser.parse(pdd)
        assertNotNull(pddRes)
        assertEquals(59.90, pddRes!!.amount, 0.001)
        assertEquals("微信支付", pddRes.assetText)

        val mt = snapshot(
            "com.sankuai.meituan",
            "支付成功",
            "¥24.50",
            "美团外卖订单",
            "付款方式",
            "美团月付",
        )
        val mtRes = OtherAppsFallbackParser.parse(mt)
        assertNotNull(mtRes)
        assertEquals(24.50, mtRes!!.amount, 0.001)
        assertEquals("美团月付", mtRes.assetText)
    }

    @Test
    fun weChatConfirmRedPacketMerchantTransferAndFullDescPaySuccess() {
        val payConfirm = A11yNodeSnapshot(
            timestamp = 1_700_000_000_000L,
            packageName = "com.tencent.mm",
            appName = "微信",
            activityName = "",
            nodes = listOf(
                CapturedNode(0, 1, "", "星巴克门店", "", "TextView"),
                CapturedNode(1, 1, "", "￥36.00", "", "TextView"),
                CapturedNode(2, 1, "", "", "付款方式,已选择零钱,更改", "Button"),
                CapturedNode(3, 1, "", "使用密码", "", "Button"),
            ),
        )
        val confirmRes = WeChatFallbackParser.parse(payConfirm)
        assertNotNull(confirmRes)
        assertEquals(36.0, confirmRes!!.amount, 0.001)
        assertEquals(A11yRule.TX_TYPE_EXPENSE, confirmRes.txType)
        assertEquals("星巴克门店", confirmRes.remark)
        assertEquals("零钱", confirmRes.assetText)

        val redPacketConfirm = A11yNodeSnapshot(
            timestamp = 1_700_000_000_000L,
            packageName = "com.tencent.mm",
            appName = "微信",
            activityName = "",
            nodes = listOf(
                CapturedNode(0, 1, "", "微信红包", "", "TextView"),
                CapturedNode(1, 1, "", "￥20.00", "", "TextView"),
                CapturedNode(2, 1, "", "", "付款方式,已选择中国银行储蓄卡,更改", "Button"),
            ),
        )
        val rpRes = WeChatFallbackParser.parse(redPacketConfirm)
        assertNotNull(rpRes)
        assertEquals(20.0, rpRes!!.amount, 0.001)
        assertEquals("微信红包", rpRes.remark)
        assertEquals("中国银行储蓄卡", rpRes.assetText)

        val merchantTransfer = snapshot(
            "com.tencent.mm",
            "商家转账-来自QQ音乐",
            "+0.50",
            "收款方式",
            "零钱",
            "转账时间",
            "2026年12月22日 12:56:00",
            "付款单号",
            "10000123456",
            "付款备注",
            "QQ音乐金币提现",
        )
        val mtTransferRes = WeChatFallbackParser.parse(merchantTransfer)
        assertNotNull(mtTransferRes)
        assertEquals(0.50, mtTransferRes!!.amount, 0.001)
        assertEquals(A11yRule.TX_TYPE_INCOME, mtTransferRes.txType)
        assertEquals("QQ音乐金币提现", mtTransferRes.remark)
        assertEquals("零钱", mtTransferRes.assetText)

        val fullDescPaySuccess = A11yNodeSnapshot(
            timestamp = 1_700_000_000_000L,
            packageName = "com.tencent.mm",
            appName = "微信",
            activityName = "",
            nodes = listOf(
                CapturedNode(0, 1, "", "", "支付成功", "View"),
                CapturedNode(1, 1, "", "", "中国移动", "View"),
                CapturedNode(2, 1, "", "", "原价￥50.00", "View"),
                CapturedNode(3, 1, "", "", "优惠￥2.00", "View"),
                CapturedNode(4, 1, "", "", "￥48.00", "View"),
            ),
        )
        val descRes = WeChatFallbackParser.parse(fullDescPaySuccess)
        assertNotNull(descRes)
        assertEquals(48.0, descRes!!.amount, 0.001)
        assertEquals("中国移动", descRes.remark)
    }
}
