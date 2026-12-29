package com.kelsuita.starroad.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelsuita.starroad.data.db.AccountEntity
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.symbol.BankCard
import top.yukonga.miuix.kmp.icon.symbol.Battery
import top.yukonga.miuix.kmp.icon.symbol.Card12
import top.yukonga.miuix.kmp.icon.symbol.Card22
import top.yukonga.miuix.kmp.icon.symbol.Car
import top.yukonga.miuix.kmp.icon.symbol.CreditSelection
import top.yukonga.miuix.kmp.icon.symbol.DigitalStatistics
import top.yukonga.miuix.kmp.icon.symbol.ECard
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.IdCard
import top.yukonga.miuix.kmp.icon.symbol.InsuranceFinance
import top.yukonga.miuix.kmp.icon.symbol.Notes
import top.yukonga.miuix.kmp.icon.symbol.Scan
import top.yukonga.miuix.kmp.icon.symbol.Wallet
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal enum class AccountIconGroup(val labelKey: String) {
    GENERAL("account.icon.group_general"),
    INTERNET("account.icon.group_internet"),
    BANK("account.icon.group_bank"),
}

internal data class AccountIconSpec(
    val name: String,
    val resName: String,
    val group: AccountIconGroup,
    val color: Color,
    val monogram: String,
    val iconResCode: Int? = null,
    val aliases: List<String> = emptyList(),
)

/**
 * Full Xiaoxing-compatible account icon registry:
 * - Maps both `AccountEntity.icon` (Xiaoxing Chinese preset name or custom image filename)
 *   and legacy `AccountEntity.iconRes` integer codes (for LCH import compatibility).
 * - Resolves native `res/drawable/<resName>.xml|.png|.webp` when supplied; renders a crisp
 *   Miuix squircle colored monogram placeholder until the real drawable is added.
 */
internal object AccountIconRegistry {
    private val resIdCache = ConcurrentHashMap<String, Int>()

    private val Red = Color(0xFFD94A38)
    private val Crimson = Color(0xFFC62828)
    private val Blue = Color(0xFF2B7CE9)
    private val DeepBlue = Color(0xFF1D4ED8)
    private val Sky = Color(0xFF0EA5E9)
    private val Green = Color(0xFF16A34A)
    private val Emerald = Color(0xFF0F9D58)
    private val Teal = Color(0xFF0D9488)
    private val Orange = Color(0xFFEA7C17)
    private val Amber = Color(0xFFD97706)
    private val Purple = Color(0xFF7C3AED)
    private val Indigo = Color(0xFF4F46E5)
    private val Pink = Color(0xFFDB2777)
    private val Slate = Color(0xFF64748B)

    val all: List<AccountIconSpec> = listOf(
        // ── 通用 (17) ──
        AccountIconSpec("现金", "ic_acc_cash", AccountIconGroup.GENERAL, Green, "现"),
        AccountIconSpec("储蓄卡", "ic_acc_debit_card", AccountIconGroup.GENERAL, Blue, "储"),
        AccountIconSpec("信用卡", "ic_acc_credit_card", AccountIconGroup.GENERAL, Orange, "信"),
        AccountIconSpec("储值卡", "ic_acc_prepaid_card", AccountIconGroup.GENERAL, Purple, "值"),
        AccountIconSpec("网络账户", "ic_acc_network", AccountIconGroup.GENERAL, Teal, "网", iconResCode = 1003),
        AccountIconSpec("投资账户", "ic_acc_investment", AccountIconGroup.GENERAL, Red, "投"),
        AccountIconSpec("虚拟账户", "ic_acc_virtual", AccountIconGroup.GENERAL, Indigo, "虚"),
        AccountIconSpec("借贷", "ic_acc_borrow", AccountIconGroup.GENERAL, Crimson, "借", aliases = listOf("债务")),
        AccountIconSpec("公积金", "ic_acc_gjj", AccountIconGroup.GENERAL, Blue, "公"),
        AccountIconSpec("医保", "ic_acc_medicare", AccountIconGroup.GENERAL, Emerald, "医"),
        AccountIconSpec("加油", "ic_acc_fuel", AccountIconGroup.GENERAL, Orange, "油"),
        AccountIconSpec("充电", "ic_acc_charge", AccountIconGroup.GENERAL, Green, "电"),
        AccountIconSpec("NFC", "ic_acc_nfc", AccountIconGroup.GENERAL, Sky, "NFC"),
        AccountIconSpec("交通联合", "ic_acc_tunion", AccountIconGroup.GENERAL, DeepBlue, "交"),
        AccountIconSpec("中国石油", "ic_acc_petrochina", AccountIconGroup.GENERAL, Red, "油"),
        AccountIconSpec("中国石化", "ic_acc_sinopec", AccountIconGroup.GENERAL, Crimson, "化"),
        AccountIconSpec("自定义", "ic_acc_custom", AccountIconGroup.GENERAL, Slate, "账", iconResCode = 28),

        // ── 互联网 (42) ──
        AccountIconSpec("支付宝", "ic_acc_alipay", AccountIconGroup.INTERNET, Color(0xFF1677FF), "支", iconResCode = 1000),
        AccountIconSpec("余额宝", "ic_acc_yuebao", AccountIconGroup.INTERNET, Color(0xFFFF6A00), "余", iconResCode = 1015),
        AccountIconSpec("花呗", "ic_acc_huabei", AccountIconGroup.INTERNET, Color(0xFF1677FF), "花", iconResCode = 500),
        AccountIconSpec("借呗", "ic_acc_jiebei", AccountIconGroup.INTERNET, Color(0xFF0EA5E9), "借", iconResCode = 1011),
        AccountIconSpec("小荷包", "ic_acc_xiaohebao", AccountIconGroup.INTERNET, Color(0xFF38BDF8), "荷", iconResCode = 1008, aliases = listOf("支付宝小荷包")),
        AccountIconSpec("余利宝", "ic_acc_yulibao", AccountIconGroup.INTERNET, Color(0xFF2563EB), "利", iconResCode = 1012),
        AccountIconSpec("蚂蚁财富", "ic_acc_ant_fortune", AccountIconGroup.INTERNET, Color(0xFF1D4ED8), "蚁", iconResCode = 1036),
        AccountIconSpec("网商贷", "ic_acc_mybank_loan", AccountIconGroup.INTERNET, Color(0xFF0284C7), "贷", iconResCode = 1023),
        AccountIconSpec("微信钱包", "ic_acc_wechat", AccountIconGroup.INTERNET, Color(0xFF07C160), "微", iconResCode = 1001, aliases = listOf("微信", "微信零钱")),
        AccountIconSpec("零钱通", "ic_acc_lingqiantong", AccountIconGroup.INTERNET, Color(0xFF10B981), "零", iconResCode = 1016),
        AccountIconSpec("理财通", "ic_acc_licaitong", AccountIconGroup.INTERNET, Color(0xFF2563EB), "理"),
        AccountIconSpec("微粒贷", "ic_acc_weilidai", AccountIconGroup.INTERNET, Color(0xFF16A34A), "粒"),
        AccountIconSpec("分付", "ic_acc_fenfu", AccountIconGroup.INTERNET, Color(0xFF059669), "分", iconResCode = 1037),
        AccountIconSpec("小鹅花钱", "ic_acc_xiaoe", AccountIconGroup.INTERNET, Color(0xFF0EA5E9), "鹅", iconResCode = 1021),
        AccountIconSpec("云闪付", "ic_acc_unionpay", AccountIconGroup.INTERNET, Color(0xFFE11D48), "闪", iconResCode = 1004),
        AccountIconSpec("京东金融", "ic_acc_jd_finance", AccountIconGroup.INTERNET, Color(0xFFE1251B), "京", iconResCode = 1033),
        AccountIconSpec("京东小金库", "ic_acc_jd_jinku", AccountIconGroup.INTERNET, Color(0xFFDC2626), "金", iconResCode = 1034),
        AccountIconSpec("数字人民币", "ic_acc_ecny", AccountIconGroup.INTERNET, Color(0xFFD92D20), "数", iconResCode = 1017),
        AccountIconSpec("翼支付", "ic_acc_bestpay", AccountIconGroup.INTERNET, Color(0xFFEF4444), "翼", iconResCode = 1013),
        AccountIconSpec("拼多多", "ic_acc_pdd", AccountIconGroup.INTERNET, Color(0xFFE02E24), "拼", iconResCode = 1005, aliases = listOf("多多钱包")),
        AccountIconSpec("QQ钱包", "ic_acc_qq_wallet", AccountIconGroup.INTERNET, Color(0xFF12B7F5), "QQ", iconResCode = 1002),
        AccountIconSpec("美团月付", "ic_acc_meituan_pay", AccountIconGroup.INTERNET, Color(0xFFF59E0B), "美", iconResCode = 501, aliases = listOf("美团")),
        AccountIconSpec("京东白条", "ic_acc_jd_baitiao", AccountIconGroup.INTERNET, Color(0xFFE11D48), "白", iconResCode = 502),
        AccountIconSpec("饿了么", "ic_acc_eleme", AccountIconGroup.INTERNET, Color(0xFF0097FF), "饿", iconResCode = 1032),
        AccountIconSpec("度小满", "ic_acc_duxiaoman", AccountIconGroup.INTERNET, Color(0xFF2563EB), "度", iconResCode = 1009),
        AccountIconSpec("百度有钱花", "ic_acc_youqianhua", AccountIconGroup.INTERNET, Color(0xFF1D4ED8), "钱", iconResCode = 1020),
        AccountIconSpec("Dou分期", "ic_acc_dou_fenqi", AccountIconGroup.INTERNET, Color(0xFF1F2937), "抖", iconResCode = 503, aliases = listOf("抖音月付")),
        AccountIconSpec("360借条", "ic_acc_360_jietiao", AccountIconGroup.INTERNET, Color(0xFF16A34A), "360", iconResCode = 1014),
        AccountIconSpec("挖财", "ic_acc_wacai", AccountIconGroup.INTERNET, Color(0xFFEA580C), "挖", iconResCode = 1030),
        AccountIconSpec("东方财富", "ic_acc_eastmoney", AccountIconGroup.INTERNET, Color(0xFFDC2626), "东", iconResCode = 1035),
        AccountIconSpec("抖音", "ic_acc_douyin", AccountIconGroup.INTERNET, Color(0xFF111827), "抖", iconResCode = 1006),
        AccountIconSpec("快手", "ic_acc_kuaishou", AccountIconGroup.INTERNET, Color(0xFFFF5000), "快", iconResCode = 1007),
        AccountIconSpec("哔哩哔哩", "ic_acc_bilibili", AccountIconGroup.INTERNET, Pink, "B", iconResCode = 1018),
        AccountIconSpec("微博", "ic_acc_weibo", AccountIconGroup.INTERNET, Color(0xFFE6162D), "博", iconResCode = 1019),
        AccountIconSpec("唯品会", "ic_acc_vipshop", AccountIconGroup.INTERNET, Pink, "唯", iconResCode = 1022),
        AccountIconSpec("永辉", "ic_acc_yonghui", AccountIconGroup.INTERNET, Red, "永", iconResCode = 1024),
        AccountIconSpec("苏宁", "ic_acc_suning", AccountIconGroup.INTERNET, Amber, "苏", iconResCode = 1025),
        AccountIconSpec("小米", "ic_acc_xiaomi", AccountIconGroup.INTERNET, Orange, "米", iconResCode = 1029),
        AccountIconSpec("华为", "ic_acc_huawei", AccountIconGroup.INTERNET, Crimson, "华", iconResCode = 1031),
        AccountIconSpec("中国移动", "ic_acc_cmcc", AccountIconGroup.INTERNET, Sky, "移", iconResCode = 1026),
        AccountIconSpec("中国联通", "ic_acc_cucc", AccountIconGroup.INTERNET, Red, "联", iconResCode = 1027),
        AccountIconSpec("中国电信", "ic_acc_ctcc", AccountIconGroup.INTERNET, DeepBlue, "电", iconResCode = 1028),

        // ── 银行与卡组织 (67) ──
        AccountIconSpec("包商银行", "ic_acc_bank_baoshang", AccountIconGroup.BANK, Red, "包"),
        AccountIconSpec("北京银行", "ic_acc_bank_bob", AccountIconGroup.BANK, Red, "京", iconResCode = 1),
        AccountIconSpec("百信银行", "ic_acc_bank_aibank", AccountIconGroup.BANK, DeepBlue, "百", iconResCode = 121),
        AccountIconSpec("重庆银行", "ic_acc_bank_cqcb", AccountIconGroup.BANK, Teal, "渝", iconResCode = 125),
        AccountIconSpec("长沙银行", "ic_acc_bank_cscb", AccountIconGroup.BANK, Red, "长", iconResCode = 2),
        AccountIconSpec("成都银行", "ic_acc_bank_bocd", AccountIconGroup.BANK, Amber, "蓉", iconResCode = 3),
        AccountIconSpec("达州银行", "ic_acc_bank_dazhou", AccountIconGroup.BANK, Red, "达", iconResCode = 128),
        AccountIconSpec("工商银行", "ic_acc_bank_icbc", AccountIconGroup.BANK, Crimson, "工", iconResCode = 4),
        AccountIconSpec("甘肃银行", "ic_acc_bank_gsbank", AccountIconGroup.BANK, Red, "甘", iconResCode = 104),
        AccountIconSpec("光大银行", "ic_acc_bank_ceb", AccountIconGroup.BANK, Purple, "光", iconResCode = 5),
        AccountIconSpec("广发银行", "ic_acc_bank_cgb", AccountIconGroup.BANK, Crimson, "广", iconResCode = 6),
        AccountIconSpec("广州银行", "ic_acc_bank_gzcb", AccountIconGroup.BANK, Red, "穗", iconResCode = 7),
        AccountIconSpec("贵州银行", "ic_acc_bank_bgz", AccountIconGroup.BANK, Red, "黔", iconResCode = 116),
        AccountIconSpec("赣州银行", "ic_acc_bank_ganzhou", AccountIconGroup.BANK, Red, "赣", iconResCode = 123),
        AccountIconSpec("河北银行", "ic_acc_bank_hebei", AccountIconGroup.BANK, Orange, "冀", iconResCode = 122),
        AccountIconSpec("湖北银行", "ic_acc_bank_hubei", AccountIconGroup.BANK, Red, "鄂", iconResCode = 127),
        AccountIconSpec("哈尔滨银行", "ic_acc_bank_hrbb", AccountIconGroup.BANK, Orange, "哈", iconResCode = 105),
        AccountIconSpec("汇丰银行", "ic_acc_bank_hsbc", AccountIconGroup.BANK, Crimson, "汇", iconResCode = 126),
        AccountIconSpec("湖南银行", "ic_acc_bank_hrxj", AccountIconGroup.BANK, Red, "湘", iconResCode = 112, aliases = listOf("华融湘江银行")),
        AccountIconSpec("杭州银行", "ic_acc_bank_hzbank", AccountIconGroup.BANK, Sky, "杭", iconResCode = 8),
        AccountIconSpec("恒丰银行", "ic_acc_bank_egbank", AccountIconGroup.BANK, Amber, "恒", iconResCode = 9),
        AccountIconSpec("花旗银行", "ic_acc_bank_citi", AccountIconGroup.BANK, DeepBlue, "花", iconResCode = 106),
        AccountIconSpec("徽商银行", "ic_acc_bank_hsbank", AccountIconGroup.BANK, Red, "徽", iconResCode = 11),
        AccountIconSpec("华夏银行", "ic_acc_bank_hxb", AccountIconGroup.BANK, Red, "华", iconResCode = 10),
        AccountIconSpec("建设银行", "ic_acc_bank_ccb", AccountIconGroup.BANK, DeepBlue, "建", iconResCode = 12),
        AccountIconSpec("江苏银行", "ic_acc_bank_jsb", AccountIconGroup.BANK, Blue, "苏", iconResCode = 13),
        AccountIconSpec("九江银行", "ic_acc_bank_jjbank", AccountIconGroup.BANK, Red, "九", iconResCode = 119),
        AccountIconSpec("交通银行", "ic_acc_bank_bocom", AccountIconGroup.BANK, DeepBlue, "交", iconResCode = 14),
        AccountIconSpec("江西银行", "ic_acc_bank_jxbank", AccountIconGroup.BANK, Teal, "赣", iconResCode = 129),
        AccountIconSpec("昆仑银行", "ic_acc_bank_klb", AccountIconGroup.BANK, Crimson, "昆", iconResCode = 133),
        AccountIconSpec("兰州银行", "ic_acc_bank_lzbank", AccountIconGroup.BANK, Blue, "兰", iconResCode = 107),
        AccountIconSpec("柳州银行", "ic_acc_bank_liuzhou", AccountIconGroup.BANK, Red, "柳", iconResCode = 114),
        AccountIconSpec("民生银行", "ic_acc_bank_cmbc", AccountIconGroup.BANK, Teal, "民", iconResCode = 15),
        AccountIconSpec("农村信用社", "ic_acc_bank_rcc", AccountIconGroup.BANK, Green, "农", iconResCode = 102),
        AccountIconSpec("南京银行", "ic_acc_bank_njcb", AccountIconGroup.BANK, Red, "宁", iconResCode = 16),
        AccountIconSpec("宁波银行", "ic_acc_bank_nbcb", AccountIconGroup.BANK, Orange, "甬", iconResCode = 17),
        AccountIconSpec("农业银行", "ic_acc_bank_abc", AccountIconGroup.BANK, Emerald, "农", iconResCode = 18),
        AccountIconSpec("平安银行", "ic_acc_bank_pab", AccountIconGroup.BANK, Orange, "平", iconResCode = 19),
        AccountIconSpec("浦发银行", "ic_acc_bank_spdb", AccountIconGroup.BANK, DeepBlue, "浦", iconResCode = 20),
        AccountIconSpec("青岛银行", "ic_acc_bank_qdccb", AccountIconGroup.BANK, Red, "青", iconResCode = 108),
        AccountIconSpec("青海银行", "ic_acc_bank_qhb", AccountIconGroup.BANK, Orange, "青", iconResCode = 109),
        AccountIconSpec("齐鲁银行", "ic_acc_bank_qlb", AccountIconGroup.BANK, Blue, "齐", iconResCode = 120),
        AccountIconSpec("上海银行", "ic_acc_bank_bos", AccountIconGroup.BANK, DeepBlue, "沪", iconResCode = 21),
        AccountIconSpec("盛京银行", "ic_acc_bank_shengjing", AccountIconGroup.BANK, Red, "盛", iconResCode = 115),
        AccountIconSpec("山西银行", "ic_acc_bank_shanxi", AccountIconGroup.BANK, Red, "晋", iconResCode = 113),
        AccountIconSpec("苏州银行", "ic_acc_bank_suzhou", AccountIconGroup.BANK, Emerald, "苏", iconResCode = 130),
        AccountIconSpec("台州银行", "ic_acc_bank_tzbank", AccountIconGroup.BANK, Red, "台", iconResCode = 117),
        AccountIconSpec("乌鲁木齐银行", "ic_acc_bank_uccb", AccountIconGroup.BANK, Red, "乌", iconResCode = 131),
        AccountIconSpec("网商银行", "ic_acc_bank_mybank", AccountIconGroup.BANK, Teal, "网", iconResCode = 1010),
        AccountIconSpec("微众银行", "ic_acc_bank_webank", AccountIconGroup.BANK, Blue, "微", iconResCode = 103),
        AccountIconSpec("温州银行", "ic_acc_bank_wzcb", AccountIconGroup.BANK, Orange, "温", iconResCode = 118),
        AccountIconSpec("西安银行", "ic_acc_bank_xab", AccountIconGroup.BANK, Red, "西", iconResCode = 101),
        AccountIconSpec("厦门银行", "ic_acc_bank_xmccb", AccountIconGroup.BANK, Blue, "厦", iconResCode = 110),
        AccountIconSpec("兴业银行", "ic_acc_bank_cib", AccountIconGroup.BANK, DeepBlue, "兴", iconResCode = 22),
        AccountIconSpec("邮政储蓄", "ic_acc_bank_psbc", AccountIconGroup.BANK, Emerald, "邮", iconResCode = 23, aliases = listOf("邮储银行", "中国邮政储蓄银行")),
        AccountIconSpec("众邦银行", "ic_acc_bank_zbank", AccountIconGroup.BANK, Blue, "众", iconResCode = 124),
        AccountIconSpec("珠海华润银行", "ic_acc_bank_crbank", AccountIconGroup.BANK, Orange, "润", iconResCode = 132),
        AccountIconSpec("招商银行", "ic_acc_bank_cmb", AccountIconGroup.BANK, Crimson, "招", iconResCode = 24),
        AccountIconSpec("浙商银行", "ic_acc_bank_czbank", AccountIconGroup.BANK, Red, "浙", iconResCode = 25),
        AccountIconSpec("中国银行", "ic_acc_bank_boc", AccountIconGroup.BANK, Crimson, "中", iconResCode = 26),
        AccountIconSpec("中信银行", "ic_acc_bank_citic", AccountIconGroup.BANK, Crimson, "信", iconResCode = 27),
        AccountIconSpec("中原银行", "ic_acc_bank_zybank", AccountIconGroup.BANK, DeepBlue, "原", iconResCode = 100),
        AccountIconSpec("郑州银行", "ic_acc_bank_zzbank", AccountIconGroup.BANK, Amber, "郑", iconResCode = 111),
        AccountIconSpec("万事达卡", "ic_acc_card_mastercard", AccountIconGroup.BANK, Orange, "MC"),
        AccountIconSpec("美国运通", "ic_acc_card_amex", AccountIconGroup.BANK, Blue, "AE"),
        AccountIconSpec("VISA", "ic_acc_card_visa", AccountIconGroup.BANK, DeepBlue, "VISA"),
        AccountIconSpec("JCB", "ic_acc_card_jcb", AccountIconGroup.BANK, Emerald, "JCB"),
    )

    val byGroup: Map<AccountIconGroup, List<AccountIconSpec>> = all.groupBy { it.group }

    private val byName: Map<String, AccountIconSpec> = buildMap {
        all.forEach { spec ->
            put(spec.name, spec)
            spec.aliases.forEach { alias -> put(alias, spec) }
        }
    }

    private val byIconRes: Map<Int, AccountIconSpec> = buildMap {
        all.forEach { spec ->
            spec.iconResCode?.let { put(it, spec) }
        }
    }

    fun defaultForType(type: Int): AccountIconSpec = when (type) {
        0 -> byName["现金"]!!
        1 -> byName["储蓄卡"]!!
        2 -> byName["信用卡"]!!
        3 -> byName["网络账户"]!!
        4 -> byName["投资账户"]!!
        5 -> byName["储值卡"]!!
        6 -> byName["虚拟账户"]!!
        7 -> byName["借贷"]!!
        else -> byName["自定义"]!!
    }

    fun resolveSpec(
        iconName: String?,
        iconRes: Int,
        accountType: Int,
    ): AccountIconSpec {
        val trimmed = iconName?.trim().orEmpty()
        if (trimmed.isNotEmpty() && !isCustomImagePath(trimmed)) {
            byName[trimmed]?.let { return it }
        }
        if (iconRes != 0) {
            byIconRes[iconRes]?.let { return it }
        }
        return defaultForType(accountType)
    }

    fun resolveForAccount(account: AccountEntity): AccountIconSpec =
        resolveSpec(account.icon, account.iconRes, account.type)

    fun isCustomImagePath(icon: String?): Boolean {
        val lower = icon?.trim()?.lowercase().orEmpty()
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp")
    }

    fun resolveCustomIconFile(context: Context, icon: String?): File? {
        if (!isCustomImagePath(icon)) return null
        val path = icon!!.trim()
        val direct = File(path)
        if (direct.isAbsolute && direct.isFile) return direct
        val inDir = File(File(context.filesDir, "account_icons"), path)
        if (inDir.isFile) return inDir
        val inFiles = File(context.filesDir, path)
        if (inFiles.isFile) return inFiles
        return null
    }

    fun drawableIdOrZero(context: Context, resName: String): Int =
        resIdCache.getOrPut(resName) {
            context.resources.getIdentifier(resName, "drawable", context.packageName)
        }

    /** Bank presets for AccountBankSelectPage matching Xiaoxing `AccountBankSelectActivity.getBankList`. */
    val bankPresets: List<Pair<String, Int>> = listOf(
        "北京银行" to 1,
        "百信银行" to 121,
        "重庆银行" to 125,
        "长沙银行" to 2,
        "成都银行" to 3,
        "达州银行" to 128,
        "工商银行" to 4,
        "甘肃银行" to 104,
        "光大银行" to 5,
        "广发银行" to 6,
        "广州银行" to 7,
        "贵州银行" to 116,
        "赣州银行" to 123,
        "河北银行" to 122,
        "湖北银行" to 127,
        "哈尔滨银行" to 105,
        "汇丰银行" to 126,
        "湖南银行" to 112,
        "杭州银行" to 8,
        "恒丰银行" to 9,
        "花旗银行" to 106,
        "徽商银行" to 11,
        "华夏银行" to 10,
        "建设银行" to 12,
        "江苏银行" to 13,
        "九江银行" to 119,
        "交通银行" to 14,
        "江西银行" to 129,
        "昆仑银行" to 133,
        "兰州银行" to 107,
        "柳州银行" to 114,
        "民生银行" to 15,
        "农村信用社" to 102,
        "南京银行" to 16,
        "宁波银行" to 17,
        "农业银行" to 18,
        "平安银行" to 19,
        "浦发银行" to 20,
        "青岛银行" to 108,
        "青海银行" to 109,
        "齐鲁银行" to 120,
        "上海银行" to 21,
        "盛京银行" to 115,
        "山西银行" to 113,
        "苏州银行" to 130,
        "台州银行" to 117,
        "乌鲁木齐银行" to 131,
        "网商银行" to 1010,
        "微众银行" to 103,
        "温州银行" to 118,
        "西安银行" to 101,
        "厦门银行" to 110,
        "兴业银行" to 22,
        "邮政储蓄" to 23,
        "众邦银行" to 124,
        "珠海华润银行" to 132,
        "招商银行" to 24,
        "浙商银行" to 25,
        "中国银行" to 26,
        "中信银行" to 27,
        "中原银行" to 100,
        "郑州银行" to 111,
    )

    /** Frequently used banks shown first under default categorized bank sorting. */
    val popularBankOrder: List<String> = listOf(
        "工商银行",
        "建设银行",
        "农业银行",
        "中国银行",
        "交通银行",
        "邮政储蓄",
        "招商银行",
        "中信银行",
        "浦发银行",
        "兴业银行",
        "光大银行",
        "广发银行",
        "平安银行",
        "民生银行",
        "华夏银行",
        "北京银行",
        "上海银行",
        "江苏银行",
        "宁波银行",
        "杭州银行",
        "网商银行",
        "微众银行",
    )

    private val bankPinyinMap: Map<String, String> = mapOf(
        "百信银行" to "baixin",
        "北京银行" to "beijing",
        "长沙银行" to "changsha",
        "成都银行" to "chengdu",
        "重庆银行" to "chongqing",
        "达州银行" to "dazhou",
        "甘肃银行" to "gansu",
        "赣州银行" to "ganzhou",
        "工商银行" to "gongshang",
        "光大银行" to "guangda",
        "广发银行" to "guangfa",
        "广州银行" to "guangzhou",
        "贵州银行" to "guizhou",
        "哈尔滨银行" to "haerbin",
        "杭州银行" to "hangzhou",
        "河北银行" to "hebei",
        "恒丰银行" to "hengfeng",
        "花旗银行" to "huaqi",
        "华夏银行" to "huaxia",
        "湖北银行" to "hubei",
        "汇丰银行" to "huifeng",
        "徽商银行" to "huishang",
        "湖南银行" to "hunan",
        "建设银行" to "jianshe",
        "江苏银行" to "jiangsu",
        "江西银行" to "jiangxi",
        "交通银行" to "jiaotong",
        "九江银行" to "jiujiang",
        "昆仑银行" to "kunlun",
        "兰州银行" to "lanzhou",
        "柳州银行" to "liuzhou",
        "民生银行" to "minsheng",
        "南京银行" to "nanjing",
        "宁波银行" to "ningbo",
        "农村信用社" to "nongcunxinyongshe",
        "农业银行" to "nongye",
        "平安银行" to "pingan",
        "浦发银行" to "pufa",
        "齐鲁银行" to "qilu",
        "青岛银行" to "qingdao",
        "青海银行" to "qinghai",
        "山西银行" to "shanxi",
        "上海银行" to "shanghai",
        "盛京银行" to "shengjing",
        "苏州银行" to "suzhou",
        "台州银行" to "taizhou",
        "网商银行" to "wangshang",
        "微众银行" to "weizhong",
        "温州银行" to "wenzhou",
        "乌鲁木齐银行" to "wulumuqi",
        "西安银行" to "xian",
        "厦门银行" to "xiamen",
        "兴业银行" to "xingye",
        "邮政储蓄" to "youchu",
        "招商银行" to "zhaoshang",
        "浙商银行" to "zheshang",
        "郑州银行" to "zhengzhou",
        "中国银行" to "zhongguo",
        "中信银行" to "zhongxin",
        "中原银行" to "zhongyuan",
        "众邦银行" to "zhongbang",
        "珠海华润银行" to "zhuhaihuarun",
    )

    fun bankPinyinKey(bank: String): String = bankPinyinMap[bank] ?: bank.lowercase()

    val creditTopPresets: List<Pair<String, Int>> = listOf(
        "花呗" to 500,
        "京东白条" to 502,
        "美团月付" to 501,
        "抖音月付" to 503,
        "分付" to 1037,
        "借呗" to 1011,
        "微粒贷" to 0,
        "网商贷" to 1023,
        "百度有钱花" to 1020,
        "360借条" to 1014,
        "小鹅花钱" to 1021,
    )

    val internetPresets: List<Pair<String, Int>> = listOf(
        "支付宝" to 1000,
        "余额宝" to 1015,
        "微信钱包" to 1001,
        "零钱通" to 1016,
        "QQ钱包" to 1002,
        "云闪付" to 1004,
        "数字人民币" to 1017,
        "翼支付" to 1013,
        "多多钱包" to 1005,
        "余利宝" to 1012,
        "支付宝小荷包" to 1008,
        "蚂蚁财富" to 1036,
        "东方财富" to 1035,
        "京东金融" to 1033,
        "京东小金库" to 1034,
        "度小满" to 1009,
        "挖财" to 1030,
    )
}

@Composable
internal fun AccountIconBadge(
    account: AccountEntity,
    sizeDp: Int = 34,
    cornerDp: Int = 10,
    modifier: Modifier = Modifier,
) {
    AccountIconBadge(
        iconName = account.icon,
        iconRes = account.iconRes,
        accountType = account.type,
        sizeDp = sizeDp,
        cornerDp = cornerDp,
        modifier = modifier,
    )
}

@Composable
internal fun AccountIconBadge(
    iconName: String?,
    iconRes: Int,
    accountType: Int,
    sizeDp: Int = 34,
    cornerDp: Int = 10,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val customBitmap by produceState<ImageBitmap?>(initialValue = null, iconName) {
        value = if (AccountIconRegistry.isCustomImagePath(iconName)) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = AccountIconRegistry.resolveCustomIconFile(context, iconName)
                        ?: return@runCatching null
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, opts)
                    val maxDim = maxOf(opts.outWidth, opts.outHeight).coerceAtLeast(1)
                    var sample = 1
                    while (maxDim / sample > 192) sample *= 2
                    BitmapFactory.decodeFile(
                        file.absolutePath,
                        BitmapFactory.Options().apply { inSampleSize = sample },
                    )?.asImageBitmap()
                }.getOrNull()
            }
        } else {
            null
        }
    }

    val bmp = customBitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(sizeDp.dp)
                .squircleClip(cornerDp.dp),
        )
        return
    }

    val spec = remember(iconName, iconRes, accountType) {
        AccountIconRegistry.resolveSpec(iconName, iconRes, accountType)
    }
    AccountIconSpecBadge(
        spec = spec,
        sizeDp = sizeDp,
        cornerDp = cornerDp,
        modifier = modifier,
    )
}

/**
 * Vector drawables whose brand mark itself is a full-bleed solid square/squircle app icon.
 * Rendered edge-to-edge inside `squircleClip` to eliminate double-box ("box in a box") framing.
 */
private val FULL_BLEED_SQUARE_RES_NAMES = setOf(
    "ic_acc_bank_bos",
    "ic_acc_bank_crbank",
    "ic_acc_bank_hrbb",
    "ic_acc_bank_hubei",
    "ic_acc_bank_shengjing",
    "ic_acc_card_amex",
    "ic_acc_douyin",
    "ic_acc_medicare",
    "ic_acc_xiaomi",
)

/**
 * Vector logos containing pure black or deep-navy strokes/letterforms that would lose contrast
 * against a dark card surface; given a muted light backing tile in dark mode while colorful
 * logos rest directly on a calm dark slate tile.
 */
private val DARK_MODE_LIGHT_TILE_RES_NAMES = setOf(
    "ic_acc_bank_bocom",
    "ic_acc_bank_ceb",
    "ic_acc_bank_cib",
    "ic_acc_bank_citi",
    "ic_acc_bank_cscb",
    "ic_acc_bank_dazhou",
    "ic_acc_bank_egbank",
    "ic_acc_bank_hzbank",
    "ic_acc_bank_lzbank",
    "ic_acc_bank_qhb",
    "ic_acc_bank_spdb",
    "ic_acc_bank_webank",
    "ic_acc_bank_xab",
    "ic_acc_bank_zybank",
    "ic_acc_card_mastercard",
    "ic_acc_card_visa",
    "ic_acc_huawei",
    "ic_acc_qq_wallet",
    "ic_acc_sinopec",
)

@Composable
internal fun AccountIconSpecBadge(
    spec: AccountIconSpec,
    sizeDp: Int = 34,
    cornerDp: Int = 10,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val drawableId = remember(spec.resName) {
        AccountIconRegistry.drawableIdOrZero(context, spec.resName)
    }
    val isDarkSurface = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    if (drawableId != 0) {
        if (spec.resName in FULL_BLEED_SQUARE_RES_NAMES) {
            // Full-bleed square brand mark: clip directly to squircle with white backing for
            // cutout paths (e.g. Hubei/CRBank/Shengjing/Medicare) and subtle hairline for black
            // marks (Douyin) on dark surfaces.
            val backingColor = if (spec.resName == "ic_acc_douyin") Color.Black else Color.White
            val tileModifier = modifier
                .size(sizeDp.dp)
                .squircleSurface(color = backingColor, cornerRadius = cornerDp.dp)
                .then(
                    if (isDarkSurface && spec.resName == "ic_acc_douyin") {
                        Modifier.squircleBorder(
                            width = 0.75.dp,
                            color = Color.White.copy(alpha = 0.16f),
                            cornerRadius = cornerDp.dp,
                        )
                    } else {
                        Modifier
                    },
                )
            Box(
                modifier = tileModifier,
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = drawableId),
                    contentDescription = spec.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            // Standard brand emblem inside a soft brand-tinted light tile, or an adaptive dark
            // tile (calm dark slate for colorful marks; muted light tile only for black/navy marks).
            val tileBg = when {
                !isDarkSurface -> spec.color.copy(alpha = 0.085f)
                spec.resName in DARK_MODE_LIGHT_TILE_RES_NAMES -> Color(0xFFE2E4EA)
                else -> Color(0xFF2B2D33)
            }
            Box(
                modifier = modifier
                    .size(sizeDp.dp)
                    .squircleSurface(color = tileBg, cornerRadius = cornerDp.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = drawableId),
                    contentDescription = spec.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    } else {
        // Soft-tinted Miuix squircle badge aligned with CategoryIconBadge in both light and dark modes.
        val badgeBg = spec.color.copy(alpha = if (isDarkSurface) 0.22f else 0.13f)
        val badgeFg = if (isDarkSurface) lerp(spec.color, Color.White, 0.34f) else spec.color
        val symbol = accountTypeSymbol(spec.resName)
        Box(
            modifier = modifier
                .size(sizeDp.dp)
                .squircleSurface(color = badgeBg, cornerRadius = cornerDp.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (symbol != null) {
                Icon(
                    imageVector = symbol,
                    contentDescription = spec.name,
                    modifier = Modifier.size((sizeDp * 0.50f).dp),
                    tint = badgeFg,
                )
            } else {
                val textSize = when {
                    spec.monogram.length >= 3 -> (sizeDp * 0.26f).sp
                    spec.monogram.length == 2 -> (sizeDp * 0.32f).sp
                    else -> (sizeDp * 0.40f).sp
                }
                Text(
                    text = spec.monogram,
                    style = MiuixTheme.textStyles.body2.copy(
                        fontSize = textSize,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = badgeFg,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Miuix symbol mapping for the built-in general account types. */
private fun accountTypeSymbol(resName: String): ImageVector? = when (resName) {
    "ic_acc_cash" -> symbolCache.getOrPut("wallet") { MiuixIcons.Symbol.Wallet.toImageVector() }
    "ic_acc_debit_card" -> symbolCache.getOrPut("bank_card") { MiuixIcons.Symbol.BankCard.toImageVector() }
    "ic_acc_credit_card" -> symbolCache.getOrPut("credit") { MiuixIcons.Symbol.CreditSelection.toImageVector() }
    "ic_acc_prepaid_card" -> symbolCache.getOrPut("ecard") { MiuixIcons.Symbol.ECard.toImageVector() }
    "ic_acc_network" -> symbolCache.getOrPut("card12") { MiuixIcons.Symbol.Card12.toImageVector() }
    "ic_acc_investment" -> symbolCache.getOrPut("stats") { MiuixIcons.Symbol.DigitalStatistics.toImageVector() }
    "ic_acc_virtual" -> symbolCache.getOrPut("idcard") { MiuixIcons.Symbol.IdCard.toImageVector() }
    "ic_acc_borrow" -> symbolCache.getOrPut("notes") { MiuixIcons.Symbol.Notes.toImageVector() }
    "ic_acc_gjj" -> symbolCache.getOrPut("home") { MiuixIcons.Symbol.HomeScreen.toImageVector() }
    "ic_acc_medicare" -> symbolCache.getOrPut("insurance") { MiuixIcons.Symbol.InsuranceFinance.toImageVector() }
    "ic_acc_fuel" -> symbolCache.getOrPut("car") { MiuixIcons.Symbol.Car.toImageVector() }
    "ic_acc_charge" -> symbolCache.getOrPut("battery") { MiuixIcons.Symbol.Battery.toImageVector() }
    "ic_acc_nfc" -> symbolCache.getOrPut("scan") { MiuixIcons.Symbol.Scan.toImageVector() }
    "ic_acc_tunion" -> symbolCache.getOrPut("card22") { MiuixIcons.Symbol.Card22.toImageVector() }
    "ic_acc_custom" -> symbolCache.getOrPut("edit") { MiuixIcons.Symbol.Edit.toImageVector() }
    else -> null
}

private val symbolCache = ConcurrentHashMap<String, ImageVector>()
