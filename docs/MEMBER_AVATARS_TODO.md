# 角色内置头像说明（Starroad）

本清单列出星程（Starroad）对齐小星记账角色管理所需的全部 **9 个内置头像编码**（`m1`~`m9`）。当前 9 项已全部接入原生 **Miuix `Symbol` 矢量图标** 柔和圆形徽章，头像选择弹窗直接展示图标网格（不显示 `Mx` 编码文字）；若后续放入对应 `ic_member_1..9` 图片资源，系统会自动优先覆盖显示。

## 放置说明

- **存放目录**：`app/src/main/res/drawable/`（或 `drawable-xxhdpi/`）
- **支持格式**：位图（`.png` / `.webp`，推荐 `200×200 px`）或 Android Vector Drawable（`.xml`）；UI 会自动按正圆 `CircleShape` 裁剪。
- **命名规则**：必须与下表「Drawable 资源名」列完全一致（不含扩展名），全部以 `ic_member_` 开头。
- **自动生效机制**：
  - 放入对应资源文件并重新编译后，[`MemberAvatarRegistry`](../app/src/main/java/com/kelsuita/starroad/ui/MasterAvatars.kt) 会自动识别加载，**无需修改任何 Kotlin 代码**；
  - [`keep.xml`](../app/src/main/res/raw/keep.xml) 已声明 `tools:keep="@drawable/ic_acc_*,@drawable/ic_member_*"`，Release 构建开启 R8 资源压缩时不会被误删；
  - 默认使用 Miuix `Symbol` 柔和圆形徽章渲染，完整兼容 `.lch` 备份中的 `m1`~`m9` 编码与相册自定义图片裁剪上传。

---

## 内置角色头像（9 个，按选择器网格顺序）

| # | Drawable 资源名 | 小星 `icon` 编码 | 默认对应角色 | 当前 Miuix Symbol 图标 |
|---:|---|---|---|---|
| 1 | `ic_member_3` | `m3` | 自己（空值默认回退） | `MiuixIcons.Symbol.Profile` |
| 2 | `ic_member_2` | `m2` | 孩子 | `MiuixIcons.Symbol.Child` |
| 3 | `ic_member_8` | `m8` | 父母 | `MiuixIcons.Symbol.FamilyGuardian` |
| 4 | `ic_member_7` | `m7` | 亲戚 | `MiuixIcons.Symbol.SharedMembers` |
| 5 | `ic_member_1` | `m1` | 朋友 | `MiuixIcons.Symbol.Smile` |
| 6 | `ic_member_6` | `m6` | 家庭公共 | `MiuixIcons.Symbol.HomeScreen` |
| 7 | `ic_member_5` | `m5` | 可选内置头像 | `MiuixIcons.Symbol.Woman` |
| 8 | `ic_member_4` | `m4` | 可选内置头像 | `MiuixIcons.Symbol.Pet` |
| 9 | `ic_member_9` | `m9` | 可选内置头像 | `MiuixIcons.Symbol.Man` |
