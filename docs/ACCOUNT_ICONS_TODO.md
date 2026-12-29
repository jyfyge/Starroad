# 账户图标清单（Starroad）

本清单列出星程（Starroad）对齐小星记账账户图标体系的全部 **126 个内置图标**（已移除 `360借条`、`挖财`，新增 `渣打银行` 与卡组织 `银联`，`饿了么` 更名为 `淘宝闪购` 并保留别名，`Dou分期` 更名为 `抖音月付` 并保留别名），**已 100% 补齐（0 缺失）**：

- **已补齐独立矢量品牌图标**：`112` 个（存放在 `app/src/main/res/drawable-nodpi/`，一类一文件互不复用；含部分源自 [SVGLOGO](https://github.com/HeyHuazi/SVGLOGO)（MIT）的国内品牌与城商行矢量 LOGO）
- **原生 Miuix 矢量符号**：`14` 个（通用账户类型，含公积金 `RealEstateAgency`、医保 `MedicalIdCard`）
- **待补齐品牌图标**：`0` 个

## 放置说明

- **存放目录**：`app/src/main/res/drawable-nodpi/`
- **支持格式**：Android Vector Drawable（`.xml`，推荐 24dp 尺寸；圆形/开放/字标类按光学权重居中归一化至视口 **59%–73%** 留白区间，实心方块类 App 图标按 **100%–107%** 满版铺满视口并加入 `FULL_BLEED_SQUARE_RES_NAMES`）或位图（`.png` / `.webp`，推荐 `96×96 px` 或 `128×128 px`）。
- **命名规则**：每个内置类型必须对应唯一独立的 `ic_acc_*.xml` 资源文件（不共享文件），与下表「Drawable 资源名」列完全一致。
- **自动生效机制**：
  - 放入对应资源文件并重新编译后，[`AccountIconRegistry`](../app/src/main/java/com/kelsuita/starroad/ui/AccountIcons.kt) 会自动识别加载（若为满版方块标或深黑/深蓝标，可在 `FULL_BLEED_SQUARE_RES_NAMES` / `DARK_MODE_LIGHT_TILE_RES_NAMES` 中登记以获得最佳浅色/深色观感）；
  - [`keep.xml`](../app/src/main/res/raw/keep.xml) 已声明 `tools:keep="@drawable/ic_acc_*,@drawable/ic_member_*"`，Release 构建开启 R8 资源压缩时不会被误删；
  - 未配图项会回退为与分类图标一致的满尺寸 Miuix 柔和浅底 G2 圆角徽章（通用类型用 `0.58f` Miuix 矢量符号，品牌项用 `0.44f/0.34f/0.28f` 首字徽章），且完整兼容 `.lch` 备份中的 `icon`（中文预设名/别名）与 `iconRes`（整数编码）。

---

## 一、通用账户图标（共 17 个：矢量图标 3，Miuix 符号 14）

| # | Drawable 资源名 | 预设名 (`icon`) | 兼容 `iconRes` | 状态 |
|---:|---|---|---:|---|
| 1 | `ic_acc_cash` | 现金 | `0` (type=0) | Miuix 符号 |
| 2 | `ic_acc_debit_card` | 储蓄卡 | type=1 默认 | Miuix 符号 |
| 3 | `ic_acc_credit_card` | 信用卡 | type=2 默认 | Miuix 符号 |
| 4 | `ic_acc_prepaid_card` | 储值卡 | type=5 默认 | Miuix 符号 |
| 5 | `ic_acc_network` | 网络账户 | `1003` / type=3 默认 | Miuix 符号 |
| 6 | `ic_acc_investment` | 投资账户 | type=4 默认 | Miuix 符号 |
| 7 | `ic_acc_virtual` | 虚拟账户 | type=6 默认 | Miuix 符号 |
| 8 | `ic_acc_borrow` | 借贷（别名：债务） | `0` (type=7) | Miuix 符号 |
| 9 | `ic_acc_gjj` | 公积金 | — | Miuix 符号 |
| 10 | `ic_acc_medicare` | 医保 | — | Miuix 符号 |
| 11 | `ic_acc_fuel` | 加油 | — | Miuix 符号 |
| 12 | `ic_acc_charge` | 充电 | — | Miuix 符号 |
| 13 | `ic_acc_nfc` | NFC | — | Miuix 符号 |
| 14 | `ic_acc_tunion` | 交通联合 | — | 已补齐 |
| 15 | `ic_acc_petrochina` | 中国石油 | — | 已补齐 |
| 16 | `ic_acc_sinopec` | 中国石化 | — | 已补齐 |
| 17 | `ic_acc_custom` | 自定义 | `28` / 其他类型默认 | Miuix 符号 |

---

## 二、互联网账户图标（共 40 个：全部已补齐）

| # | Drawable 资源名 | 预设名 (`icon`) | 兼容 `iconRes` | 状态 |
|---:|---|---|---:|---|
| 1 | `ic_acc_alipay` | 支付宝 | `1000` | 已补齐 |
| 2 | `ic_acc_yuebao` | 余额宝 | `1015` | 已补齐 |
| 3 | `ic_acc_huabei` | 花呗 | `500` | 已补齐 |
| 4 | `ic_acc_jiebei` | 借呗 | `1011` | 已补齐 |
| 5 | `ic_acc_xiaohebao` | 小荷包（别名：支付宝小荷包） | `1008` | 已补齐 |
| 6 | `ic_acc_yulibao` | 余利宝 | `1012` | 已补齐 |
| 7 | `ic_acc_ant_fortune` | 蚂蚁财富 | `1036` | 已补齐 |
| 8 | `ic_acc_mybank_loan` | 网商贷 | `1023` | 已补齐 |
| 9 | `ic_acc_wechat` | 微信钱包（别名：微信、微信零钱） | `1001` | 已补齐 |
| 10 | `ic_acc_lingqiantong` | 零钱通 | `1016` | 已补齐 |
| 11 | `ic_acc_licaitong` | 理财通 | — | 已补齐 |
| 12 | `ic_acc_weilidai` | 微粒贷 | — | 已补齐 |
| 13 | `ic_acc_fenfu` | 分付 | `1037` | 已补齐 |
| 14 | `ic_acc_xiaoe` | 小鹅花钱 | `1021` | 已补齐 |
| 15 | `ic_acc_unionpay` | 云闪付 | `1004` | 已补齐 |
| 16 | `ic_acc_jd_finance` | 京东金融 | `1033` | 已补齐 |
| 17 | `ic_acc_jd_jinku` | 京东小金库 | `1034` | 已补齐 |
| 18 | `ic_acc_ecny` | 数字人民币 | `1017` | 已补齐 |
| 19 | `ic_acc_bestpay` | 翼支付 | `1013` | 已补齐 |
| 20 | `ic_acc_pdd` | 拼多多（别名：多多钱包） | `1005` | 已补齐 |
| 21 | `ic_acc_qq_wallet` | QQ钱包 | `1002` | 已补齐 |
| 22 | `ic_acc_meituan_pay` | 美团月付（别名：美团） | `501` | 已补齐 |
| 23 | `ic_acc_jd_baitiao` | 京东白条 | `502` | 已补齐 |
| 24 | `ic_acc_eleme` | 淘宝闪购（别名：饿了么） | `1032` | 已补齐 |
| 25 | `ic_acc_duxiaoman` | 度小满 | `1009` | 已补齐 |
| 26 | `ic_acc_youqianhua` | 百度有钱花 | `1020` | 已补齐 |
| 27 | `ic_acc_dou_fenqi` | 抖音月付（别名：Dou分期） | `503` | 已补齐 |
| 28 | `ic_acc_eastmoney` | 东方财富 | `1035` | 已补齐 |
| 29 | `ic_acc_douyin` | 抖音 | `1006` | 已补齐 |
| 30 | `ic_acc_kuaishou` | 快手 | `1007` | 已补齐 |
| 31 | `ic_acc_bilibili` | 哔哩哔哩 | `1018` | 已补齐 |
| 32 | `ic_acc_weibo` | 微博 | `1019` | 已补齐 |
| 33 | `ic_acc_vipshop` | 唯品会 | `1022` | 已补齐 |
| 34 | `ic_acc_yonghui` | 永辉 | `1024` | 已补齐 |
| 35 | `ic_acc_suning` | 苏宁 | `1025` | 已补齐 |
| 36 | `ic_acc_xiaomi` | 小米 | `1029` | 已补齐 |
| 37 | `ic_acc_huawei` | 华为 | `1031` | 已补齐 |
| 38 | `ic_acc_cmcc` | 中国移动 | `1026` | 已补齐 |
| 39 | `ic_acc_cucc` | 中国联通 | `1027` | 已补齐 |
| 40 | `ic_acc_ctcc` | 中国电信 | `1028` | 已补齐 |

---

## 三、银行与卡组织图标（共 69 个：全部已补齐）

| # | Drawable 资源名 | 预设名 (`icon`) | 兼容 `iconRes` | 状态 |
|---:|---|---|---:|---|
| 1 | `ic_acc_bank_baoshang` | 包商银行 | — | 已补齐 |
| 2 | `ic_acc_bank_bob` | 北京银行 | `1` | 已补齐 |
| 3 | `ic_acc_bank_aibank` | 百信银行 | `121` | 已补齐 |
| 4 | `ic_acc_bank_cqcb` | 重庆银行 | `125` | 已补齐 |
| 5 | `ic_acc_bank_cscb` | 长沙银行 | `2` | 已补齐 |
| 6 | `ic_acc_bank_bocd` | 成都银行 | `3` | 已补齐 |
| 7 | `ic_acc_bank_dazhou` | 达州银行 | `128` | 已补齐 |
| 8 | `ic_acc_bank_icbc` | 工商银行 | `4` | 已补齐 |
| 9 | `ic_acc_bank_gsbank` | 甘肃银行 | `104` | 已补齐 |
| 10 | `ic_acc_bank_ceb` | 光大银行 | `5` | 已补齐 |
| 11 | `ic_acc_bank_cgb` | 广发银行 | `6` | 已补齐 |
| 12 | `ic_acc_bank_gzcb` | 广州银行 | `7` | 已补齐 |
| 13 | `ic_acc_bank_bgz` | 贵州银行 | `116` | 已补齐 |
| 14 | `ic_acc_bank_ganzhou` | 赣州银行 | `123` | 已补齐 |
| 15 | `ic_acc_bank_hebei` | 河北银行 | `122` | 已补齐 |
| 16 | `ic_acc_bank_hubei` | 湖北银行 | `127` | 已补齐 |
| 17 | `ic_acc_bank_hrbb` | 哈尔滨银行 | `105` | 已补齐 |
| 18 | `ic_acc_bank_hsbc` | 汇丰银行 | `126` | 已补齐 |
| 19 | `ic_acc_bank_hrxj` | 湖南银行（别名：华融湘江银行） | `112` | 已补齐 |
| 20 | `ic_acc_bank_hzbank` | 杭州银行 | `8` | 已补齐 |
| 21 | `ic_acc_bank_egbank` | 恒丰银行 | `9` | 已补齐 |
| 22 | `ic_acc_bank_citi` | 花旗银行 | `106` | 已补齐 |
| 23 | `ic_acc_bank_hsbank` | 徽商银行 | `11` | 已补齐 |
| 24 | `ic_acc_bank_hxb` | 华夏银行 | `10` | 已补齐 |
| 25 | `ic_acc_bank_ccb` | 建设银行 | `12` | 已补齐 |
| 26 | `ic_acc_bank_jsb` | 江苏银行 | `13` | 已补齐 |
| 27 | `ic_acc_bank_jjbank` | 九江银行 | `119` | 已补齐 |
| 28 | `ic_acc_bank_bocom` | 交通银行 | `14` | 已补齐 |
| 29 | `ic_acc_bank_jxbank` | 江西银行 | `129` | 已补齐 |
| 30 | `ic_acc_bank_klb` | 昆仑银行 | `133` | 已补齐 |
| 31 | `ic_acc_bank_lzbank` | 兰州银行 | `107` | 已补齐 |
| 32 | `ic_acc_bank_liuzhou` | 柳州银行 | `114` | 已补齐 |
| 33 | `ic_acc_bank_cmbc` | 民生银行 | `15` | 已补齐 |
| 34 | `ic_acc_bank_rcc` | 农村信用社 | `102` | 已补齐 |
| 35 | `ic_acc_bank_njcb` | 南京银行 | `16` | 已补齐 |
| 36 | `ic_acc_bank_nbcb` | 宁波银行 | `17` | 已补齐 |
| 37 | `ic_acc_bank_abc` | 农业银行 | `18` | 已补齐 |
| 38 | `ic_acc_bank_pab` | 平安银行 | `19` | 已补齐 |
| 39 | `ic_acc_bank_spdb` | 浦发银行 | `20` | 已补齐 |
| 40 | `ic_acc_bank_qdccb` | 青岛银行 | `108` | 已补齐 |
| 41 | `ic_acc_bank_qhb` | 青海银行 | `109` | 已补齐 |
| 42 | `ic_acc_bank_qlb` | 齐鲁银行 | `120` | 已补齐 |
| 43 | `ic_acc_bank_bos` | 上海银行 | `21` | 已补齐 |
| 44 | `ic_acc_bank_shengjing` | 盛京银行 | `115` | 已补齐 |
| 45 | `ic_acc_bank_shanxi` | 山西银行 | `113` | 已补齐 |
| 46 | `ic_acc_bank_suzhou` | 苏州银行 | `130` | 已补齐 |
| 47 | `ic_acc_bank_tzbank` | 台州银行 | `117` | 已补齐 |
| 48 | `ic_acc_bank_uccb` | 乌鲁木齐银行 | `131` | 已补齐 |
| 49 | `ic_acc_bank_mybank` | 网商银行 | `1010` | 已补齐 |
| 50 | `ic_acc_bank_webank` | 微众银行 | `103` | 已补齐 |
| 51 | `ic_acc_bank_wzcb` | 温州银行 | `118` | 已补齐 |
| 52 | `ic_acc_bank_xab` | 西安银行 | `101` | 已补齐 |
| 53 | `ic_acc_bank_xmccb` | 厦门银行 | `110` | 已补齐 |
| 54 | `ic_acc_bank_cib` | 兴业银行 | `22` | 已补齐 |
| 55 | `ic_acc_bank_psbc` | 邮政储蓄（别名：邮储银行、中国邮政储蓄银行） | `23` | 已补齐 |
| 56 | `ic_acc_bank_zbank` | 众邦银行 | `124` | 已补齐 |
| 57 | `ic_acc_bank_crbank` | 珠海华润银行 | `132` | 已补齐 |
| 58 | `ic_acc_bank_scb` | 渣打银行 | — | 已补齐 |
| 59 | `ic_acc_bank_cmb` | 招商银行 | `24` | 已补齐 |
| 60 | `ic_acc_bank_czbank` | 浙商银行 | `25` | 已补齐 |
| 61 | `ic_acc_bank_boc` | 中国银行 | `26` | 已补齐 |
| 62 | `ic_acc_bank_citic` | 中信银行 | `27` | 已补齐 |
| 63 | `ic_acc_bank_zybank` | 中原银行 | `100` | 已补齐 |
| 64 | `ic_acc_bank_zzbank` | 郑州银行 | `111` | 已补齐 |
| 65 | `ic_acc_card_unionpay` | 银联 | — | 已补齐 |
| 66 | `ic_acc_card_mastercard` | 万事达卡 | — | 已补齐 |
| 67 | `ic_acc_card_amex` | 美国运通 | — | 已补齐 |
| 68 | `ic_acc_card_visa` | VISA | — | 已补齐 |
| 69 | `ic_acc_card_jcb` | JCB | — | 已补齐 |
