package com.kelsuita.starroad.auto

import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

/**
 * Dedicated WeChat fallback parser aligned with Tally's `SelectToSpeakService` 10 WeChat handlers:
 * - Red packet send confirmation (`付款方式` + `微信红包` + `¥` amount + `付款方式,已选择xxx,更改`)
 * - Transfer received (`你已收款` / `已收款` + `已存入零钱`, income)
 * - Transfer pending (`待...确认收款` + `¥` amount)
 * - Merchant transfer / withdraw / refund bill detail (`付款单号` / `商家单号`)
 * - Bill detail & QR transfer detail (`交易单号` / `商户单号` / `转账单号`)
 * - Red packet received (`已存入零钱` + `的红包`, income)
 * - Pay success & mini-program/merchant full-desc pay success (`支付成功`, skipping `原价`/`优惠`)
 * - Payment confirm popup (`付款方式` + `更改`/`使用密码`/`使用指纹`/`立即支付`/`向商家付款`/`转账金额`)
 */
internal object WeChatFallbackParser {
    private val SIGNED_2DEC_REGEX = Regex("^([-+]?)\\s*[¥￥]?\\s*([0-9][0-9,]*\\.\\d{2})$")
    private val YEN_AMOUNT_REGEX = Regex("[¥￥]\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)")
    private val RED_PACKET_AMOUNT_REGEX = Regex("^([0-9][0-9,]*\\.[0-9]{2})\\s*元?$")

    fun parse(snapshot: A11yNodeSnapshot): A11yRuleEngine.MatchResult? {
        if (snapshot.packageName != "com.tencent.mm" || snapshot.nodes.isEmpty()) return null
        val nodes = snapshot.nodes
        val texts = nodes.map { it.displayText.trim() }.filter { it.isNotEmpty() }
        if (texts.isEmpty()) return null

        return parseRedPacketConfirm(snapshot.packageName, nodes)
            ?: parseTransferReceived(snapshot.packageName, texts)
            ?: parseTransferPending(snapshot.packageName, texts)
            ?: parseMerchantTransfer(snapshot.packageName, texts)
            ?: parseBillDetail(snapshot.packageName, texts)
            ?: parseRedPacketReceived(snapshot.packageName, texts)
            ?: parsePaySuccess(snapshot.packageName, nodes)
            ?: parsePayConfirm(snapshot.packageName, nodes)
    }

    /** Tally `handleWeChatRedPacketSpecialPage`: send red packet confirmation sheet. */
    private fun parseRedPacketConfirm(pkg: String, nodes: List<CapturedNode>): A11yRuleEngine.MatchResult? {
        var hasWeChatRedPacket = false
        var hasPaymentMethod = false
        var amount = -1.0
        var assetName = ""

        for (i in nodes.indices) {
            val text = nodes[i].text.trim()
            val desc = nodes[i].desc.trim()
            if (text == "付款方式" || desc == "付款方式" || desc.contains("付款方式,已选择") || desc.contains("付款方式，已选择")) {
                hasPaymentMethod = true
            }
            if (text == "微信红包" || desc == "微信红包") {
                hasWeChatRedPacket = true
            }
            if (amount < 0) {
                val cand = when {
                    text.contains("¥") || text.contains("￥") -> text
                    desc.contains("¥") || desc.contains("￥") -> desc
                    else -> ""
                }
                if (cand.isNotEmpty() && !cand.contains("原价") && !cand.contains("优惠")) {
                    extractYenAmount(cand)?.let { amount = it }
                }
            }
            if (assetName.isEmpty()) {
                extractSelectedPaymentMethodFromDesc(desc)?.let { assetName = it }
            }
            if ((text == "更改" || desc == "更改") && assetName.isEmpty()) {
                nodes.getOrNull(i + 1)?.displayText?.trim()?.takeIf { it.isNotEmpty() }?.let { assetName = it }
            }
        }

        if (!hasPaymentMethod || !hasWeChatRedPacket || amount <= 0.0) return null
        return A11yRuleEngine.MatchResult(
            rule = A11yRule(id = "fallback_wechat_red_packet_confirm", name = "微信 · 发红包确认（智能适配）", packageName = pkg, cooldownSeconds = 4),
            amount = amount,
            txType = A11yRule.TX_TYPE_EXPENSE,
            remark = "微信红包",
            assetText = assetName.ifBlank { "微信支付" },
            timeMillis = System.currentTimeMillis(),
            timeRaw = "",
            fixedCategory = "",
        )
    }

    /** Tally `handleWeChatMerchantTransferPage`: merchant transfer / withdraw / refund bill detail. */
    private fun parseMerchantTransfer(pkg: String, texts: List<String>): A11yRuleEngine.MatchResult? {
        var isTarget = false
        var note = ""
        var fallbackTitle = ""
        var timeString = ""
        var paymentMethod = ""
        var amount = -1.0
        var txType = A11yRule.TX_TYPE_INCOME

        for (i in texts.indices) {
            val content = texts[i]
            if (content == "付款单号" || content == "商家单号") {
                isTarget = true
            }
            if (amount < 0) {
                parseSignedAmount(content)?.let { (amt, sign) ->
                    amount = amt
                    txType = if (sign == "-") A11yRule.TX_TYPE_EXPENSE else A11yRule.TX_TYPE_INCOME
                    if (i > 0) {
                        val prev = texts[i - 1]
                        if (prev.isNotEmpty() && parseSignedAmount(prev) == null && prev != "账单详情" && prev != "返回") {
                            fallbackTitle = prev
                        }
                    }
                }
            }
            if ((content == "收款方式" || content == "退款方式" || content == "支付方式") && paymentMethod.isEmpty()) {
                texts.getOrNull(i + 1)?.let { paymentMethod = it }
            }
            if ((content == "转账时间" || content == "到账时间" || content == "支付时间") && timeString.isEmpty()) {
                texts.getOrNull(i + 1)?.let { timeString = it }
            }
            if ((content == "付款备注" || content == "退款原因" || content == "收款理由") && note.isEmpty()) {
                texts.getOrNull(i + 1)?.let { note = it }
            }
        }

        if (!isTarget || amount <= 0.0) return null
        return A11yRuleEngine.MatchResult(
            rule = A11yRule(id = "fallback_wechat_merchant_transfer", name = "微信 · 商家转账/提现（智能适配）", packageName = pkg, cooldownSeconds = 4),
            amount = amount,
            txType = txType,
            remark = note.ifBlank { fallbackTitle }.ifBlank { "微信商家转账" },
            assetText = paymentMethod.ifBlank { "微信" },
            timeMillis = parseWeChatTime(timeString),
            timeRaw = timeString,
            fixedCategory = "",
        )
    }

    /** Tally `handleWeChatBillDetailPage` + `handleWeChatQRCodeTransferPage`. */
    private fun parseBillDetail(pkg: String, texts: List<String>): A11yRuleEngine.MatchResult? {
        var isBillDetail = false
        var fallbackNote = ""
        var directBelowNote = ""
        var productNote = ""
        var merchantNote = ""
        var timeString = ""
        var paymentMethod = ""
        var amount = -1.0
        var txType = A11yRule.TX_TYPE_EXPENSE

        for (i in texts.indices) {
            val content = texts[i]
            if (content == "交易单号" || content == "商户单号" || content == "转账单号") {
                isBillDetail = true
            }
            if (amount < 0) {
                parseSignedAmount(content)?.let { (amt, sign) ->
                    amount = amt
                    txType = when (sign) {
                        "-" -> A11yRule.TX_TYPE_EXPENSE
                        "+" -> A11yRule.TX_TYPE_INCOME
                        else -> if (texts.any { it.contains("已收钱") || it.contains("已收款") || it.contains("已存入") || it.contains("已退款") }) {
                            A11yRule.TX_TYPE_INCOME
                        } else {
                            A11yRule.TX_TYPE_EXPENSE
                        }
                    }

                    for (j in (i - 1) downTo 0) {
                        val prev = texts[j]
                        if (!prev.contains("支出") && !prev.contains("收入") && prev != "账单详情" && prev != "返回") {
                            fallbackNote = prev
                            break
                        }
                    }
                    texts.getOrNull(i + 1)?.let { next ->
                        if (!next.contains("原价") && !next.contains("优惠") && !next.contains("￥") && !next.contains("¥")) {
                            directBelowNote = next
                        }
                    }
                }
            }
            if ((content == "商品" || content == "商品名称" || content == "转账说明") && productNote.isEmpty()) {
                texts.getOrNull(i + 1)?.let { productNote = it }
            }
            if ((content == "商户全称" || content == "收款方") && merchantNote.isEmpty()) {
                texts.getOrNull(i + 1)?.let { merchantNote = it }
            }
            if ((content == "支付方式" || content == "付款方式" || content == "收款方式" || content == "退款方式") && paymentMethod.isEmpty()) {
                texts.getOrNull(i + 1)?.let { paymentMethod = it }
            }
            if ((content == "支付时间" || content == "交易时间" || content == "转账时间" || content == "收款时间" || content == "退款时间") && timeString.isEmpty()) {
                texts.getOrNull(i + 1)?.let { timeString = it }
            }
        }

        if (!isBillDetail || amount <= 0.0) return null

        val remark = listOf(productNote, merchantNote, fallbackNote, directBelowNote)
            .firstOrNull { it.isNotBlank() && it != "已支付" && it != "支付成功" && it != "已收钱" && it != "当前状态" }
            ?: "微信账单"
        return A11yRuleEngine.MatchResult(
            rule = A11yRule(id = "fallback_wechat_bill_detail", name = "微信 · 账单详情（智能适配）", packageName = pkg, cooldownSeconds = 4),
            amount = amount,
            txType = txType,
            remark = remark,
            assetText = paymentMethod.ifBlank { "微信" },
            timeMillis = parseWeChatTime(timeString),
            timeRaw = timeString,
            fixedCategory = "",
        )
    }

    private fun parseTransferReceived(pkg: String, texts: List<String>): A11yRuleEngine.MatchResult? {
        var isReceived = false
        var amount = -1.0
        var timeString = ""
        var note = ""

        for (i in texts.indices) {
            val content = texts[i]
            if (content.contains("你已收款") || (content.contains("已收款") && texts.any { it.contains("已存入零钱") })) {
                isReceived = true
            }
            if (amount < 0) {
                extractYenAmount(content)?.let { amount = it }
            }
            if ((content == "转账说明" || content == "收款备注") && note.isEmpty()) {
                texts.getOrNull(i + 1)?.let { note = it }
            }
            if ((content == "收款时间" || content == "转账时间") && timeString.isEmpty()) {
                texts.getOrNull(i + 1)?.takeIf { it.contains("年") || it.contains("-") }?.let { timeString = it }
            }
        }

        if (!isReceived || amount <= 0.0) return null
        return A11yRuleEngine.MatchResult(
            rule = A11yRule(id = "fallback_wechat_transfer_received", name = "微信 · 转账收款（智能适配）", packageName = pkg, cooldownSeconds = 4),
            amount = amount,
            txType = A11yRule.TX_TYPE_INCOME,
            remark = note.ifBlank { "微信转账收款" },
            assetText = "零钱",
            timeMillis = parseWeChatTime(timeString),
            timeRaw = timeString,
            fixedCategory = "",
        )
    }

    private fun parseTransferPending(pkg: String, texts: List<String>): A11yRuleEngine.MatchResult? {
        var pendingInfo = ""
        var amount = -1.0
        for (content in texts) {
            if (content.contains("待") && content.contains("确认收款") && pendingInfo.isEmpty()) {
                pendingInfo = content
            }
            if (amount < 0) {
                extractYenAmount(content)?.let { amount = it }
            }
        }
        if (pendingInfo.isEmpty() || amount <= 0.0) return null
        return A11yRuleEngine.MatchResult(
            rule = A11yRule(id = "fallback_wechat_transfer_pending", name = "微信 · 转账待收款（智能适配）", packageName = pkg, cooldownSeconds = 4),
            amount = amount,
            txType = A11yRule.TX_TYPE_EXPENSE,
            remark = pendingInfo,
            assetText = "微信",
            timeMillis = System.currentTimeMillis(),
            timeRaw = "",
            fixedCategory = "",
        )
    }

    private fun parseRedPacketReceived(pkg: String, texts: List<String>): A11yRuleEngine.MatchResult? {
        var hasStored = false
        var sender = ""
        var amount = -1.0
        for (content in texts) {
            if (content.contains("已存入零钱")) hasStored = true
            if (content.contains("的红包") && sender.isEmpty()) sender = content
            if (amount < 0) {
                RED_PACKET_AMOUNT_REGEX.matchEntire(content)?.groupValues?.getOrNull(1)
                    ?.replace(",", "")?.toDoubleOrNull()?.takeIf { it > 0 }?.let { amount = it }
            }
        }
        if (!hasStored || sender.isEmpty() || amount <= 0.0) return null
        return A11yRuleEngine.MatchResult(
            rule = A11yRule(id = "fallback_wechat_red_packet", name = "微信 · 红包收款（智能适配）", packageName = pkg, cooldownSeconds = 4),
            amount = amount,
            txType = A11yRule.TX_TYPE_INCOME,
            remark = sender,
            assetText = "零钱",
            timeMillis = System.currentTimeMillis(),
            timeRaw = "",
            fixedCategory = "",
        )
    }

    /** Tally `handleWeChatPaySuccessPage` + `handleWeChatMerchantAppPaySuccessPage` (supports full-desc layouts). */
    private fun parsePaySuccess(pkg: String, nodes: List<CapturedNode>): A11yRuleEngine.MatchResult? {
        var isPaySuccess = false
        var merchant = ""
        var merchantBeforeAmount = ""
        var paymentMethod = ""
        var amount = -1.0

        for (i in nodes.indices) {
            val text = nodes[i].text.trim()
            val desc = nodes[i].desc.trim()
            val content = text.ifEmpty { desc }
            if (content.isEmpty()) continue

            if (text == "支付成功" || desc == "支付成功") {
                isPaySuccess = true
                if (merchant.isEmpty()) {
                    for (j in (i + 1) until nodes.size) {
                        val next = nodes[j].displayText.trim()
                        if (next.isNotEmpty() &&
                            next != "支付成功" &&
                            next != "完成" &&
                            next != "返回商家" &&
                            !next.contains("¥") &&
                            !next.contains("￥")
                        ) {
                            merchant = next
                            break
                        }
                    }
                }
            }
            if ((content == "付款方式" || content == "支付方式") && paymentMethod.isEmpty()) {
                nodes.getOrNull(i + 1)?.displayText?.trim()?.takeIf { it.isNotEmpty() }?.let { paymentMethod = it }
            }
            if (amount < 0) {
                val cand = when {
                    (text.contains("¥") || text.contains("￥")) && !text.contains("原价") && !text.contains("优惠") -> text
                    (desc.contains("¥") || desc.contains("￥")) && !desc.contains("原价") && !desc.contains("优惠") -> desc
                    else -> ""
                }
                if (cand.isNotEmpty()) {
                    extractYenAmount(cand)?.let { parsed ->
                        amount = parsed
                        if (merchantBeforeAmount.isEmpty()) {
                            for (j in (i - 1) downTo 0) {
                                val prev = nodes[j].displayText.trim()
                                if (prev.isNotEmpty() &&
                                    prev != "支付成功" &&
                                    prev != "返回" &&
                                    prev != "完成" &&
                                    !prev.contains("原价") &&
                                    !prev.contains("优惠") &&
                                    !prev.contains("¥") &&
                                    !prev.contains("￥")
                                ) {
                                    merchantBeforeAmount = prev
                                    break
                                }
                            }
                        }
                    }
                }
            }
        }
        if (!isPaySuccess || amount <= 0.0) return null
        val finalMerchant = merchant.ifBlank { merchantBeforeAmount }.ifBlank { "微信支付" }
        return A11yRuleEngine.MatchResult(
            rule = A11yRule(id = "fallback_wechat_pay_success", name = "微信 · 支付成功（智能适配）", packageName = pkg, cooldownSeconds = 4),
            amount = amount,
            txType = A11yRule.TX_TYPE_EXPENSE,
            remark = finalMerchant,
            assetText = paymentMethod.ifBlank { "微信" },
            timeMillis = System.currentTimeMillis(),
            timeRaw = "",
            fixedCategory = "",
        )
    }

    /** Tally `handleWeChatPaymentConfirmPage` + QR / merchant pay confirm. */
    private fun parsePayConfirm(pkg: String, nodes: List<CapturedNode>): A11yRuleEngine.MatchResult? {
        var isConfirmPage = false
        var hasPaymentMethodLabel = false
        var hasConfirmCue = false
        var merchant = ""
        var merchantBeforeAmount = ""
        var paymentMethod = ""
        var amount = -1.0

        for (i in nodes.indices) {
            val text = nodes[i].text.trim()
            val desc = nodes[i].desc.trim()
            val content = text.ifEmpty { desc }
            if (content.isEmpty()) continue

            if (content == "立即支付" || content == "向商家付款" || content == "转账金额") {
                isConfirmPage = true
            }
            if (text == "付款方式" || desc == "付款方式" || desc.contains("付款方式,已选择") || desc.contains("付款方式，已选择")) {
                hasPaymentMethodLabel = true
            }
            if (content == "更改" || content == "确认支付" || content.contains("使用密码") ||
                content.contains("使用指纹") || content.contains("请输入支付密码") ||
                desc.contains("付款方式,已选择") || desc.contains("付款方式，已选择")
            ) {
                hasConfirmCue = true
            }
            if ((content == "付款给" || content == "转账给" || content == "向商家付款") && merchant.isEmpty()) {
                nodes.getOrNull(i + 1)?.displayText?.trim()
                    ?.takeIf { it.isNotEmpty() && !it.contains("¥") && !it.contains("￥") }
                    ?.let { merchant = it }
            }
            if (paymentMethod.isEmpty()) {
                extractSelectedPaymentMethodFromDesc(desc)?.let { paymentMethod = it }
            }
            if ((content == "更改" || content == "付款方式" || content == "支付方式") && paymentMethod.isEmpty()) {
                nodes.getOrNull(i + 1)?.displayText?.trim()
                    ?.takeIf { it.isNotEmpty() && it != "更改" }
                    ?.let { paymentMethod = it }
            }
            if (amount < 0) {
                val cand = when {
                    (text.contains("¥") || text.contains("￥")) && !text.contains("原价") && !text.contains("优惠") -> text
                    (desc.contains("¥") || desc.contains("￥")) && !desc.contains("原价") && !desc.contains("优惠") -> desc
                    else -> ""
                }
                if (cand.isNotEmpty()) {
                    extractYenAmount(cand)?.let { parsed ->
                        amount = parsed
                        if (merchantBeforeAmount.isEmpty() && i > 0) {
                            val prev = nodes[i - 1].displayText.trim()
                            if (prev.isNotEmpty() && prev != "返回" && prev != "关闭" && prev != "付款方式") {
                                merchantBeforeAmount = prev
                            }
                        }
                    }
                }
            }
        }
        val matchedConfirm = isConfirmPage || (hasPaymentMethodLabel && hasConfirmCue)
        if (!matchedConfirm || amount <= 0.0) return null
        return A11yRuleEngine.MatchResult(
            rule = A11yRule(id = "fallback_wechat_pay_confirm", name = "微信 · 付款确认（智能适配）", packageName = pkg, cooldownSeconds = 4),
            amount = amount,
            txType = A11yRule.TX_TYPE_EXPENSE,
            remark = merchant.ifBlank { merchantBeforeAmount }.ifBlank { "微信付款" },
            assetText = paymentMethod.ifBlank { "微信" },
            timeMillis = System.currentTimeMillis(),
            timeRaw = "",
            fixedCategory = "",
        )
    }

    private fun extractSelectedPaymentMethodFromDesc(desc: String): String? {
        if (!desc.contains("付款方式") || !desc.contains("已选择")) return null
        val parts = desc.split(',', '，')
        for (part in parts) {
            val t = part.trim()
            if (t.startsWith("已选择")) {
                val extracted = t.removePrefix("已选择").trim()
                if (extracted.isNotEmpty()) return extracted
            }
        }
        return null
    }

    private fun parseSignedAmount(text: String): Pair<Double, String>? {
        val m = SIGNED_2DEC_REGEX.matchEntire(text.trim()) ?: return null
        val sign = m.groupValues.getOrNull(1).orEmpty()
        val amt = m.groupValues.getOrNull(2)?.replace(",", "")?.toDoubleOrNull()?.let { abs(it) }
            ?.takeIf { it > 0.0 } ?: return null
        return amt to sign
    }

    private fun extractYenAmount(text: String): Double? {
        val m = YEN_AMOUNT_REGEX.find(text) ?: return null
        return m.groupValues.getOrNull(1)?.replace(",", "")?.toDoubleOrNull()?.takeIf { it > 0 }
    }

    private fun parseWeChatTime(raw: String): Long {
        if (raw.isBlank()) return 0L
        val patterns = listOf("yyyy年M月d日 HH:mm:ss", "yyyy年MM月dd日 HH:mm:ss", "yyyy-MM-dd HH:mm:ss", "yyyy/MM/dd HH:mm:ss")
        for (p in patterns) {
            val parsed = runCatching { SimpleDateFormat(p, Locale.CHINA).parse(raw)?.time }.getOrNull()
            if (parsed != null && parsed > 0L) return parsed
        }
        return 0L
    }
}
