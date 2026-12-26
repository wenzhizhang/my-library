# 设计系统与组件参考

## 1. 主题与令牌

### `theme/Color.kt`

`GlassPalette` 是玻璃材质的唯一颜色来源，通过 `LocalGlassPalette` 提供，使用 `glassPalette()` 读取。

#### 亮色

| 令牌 | 值 |
|---|---|
| `background` | `#EBF7F8` |
| `onBackground` | `#071B1F` |
| 强调色起 | `#0E9B8A` |
| 强调色中 | `#1E86D8` |
| 强调色终 | `#3567DE` |
| `fillTop` | `0x8AFFFFFF` |
| `fillBottom` | `0x47FFFFFF` |
| `fillStrongTop` | `0xA8FFFFFF` |
| `fillStrongBottom` | `0x66FFFFFF` |
| `fillSoft` | `0x47FFFFFF` |
| `fillField` | `0x70FFFFFF` |
| `borderBright` | `0xD9FFFFFF` |
| `borderSoft` | `0x59FFFFFF` |
| `shadow` | `#0C4A52` |

#### 暗色

| 令牌 | 值 |
|---|---|
| `background` | `#061619` |
| `onBackground` | `#E3F7F8` |
| 强调色起 | `#0A5D55` |
| 强调色中 | `#164A85` |
| 强调色终 | `#28438F` |
| `fillTop` | `0x99102B34` |
| `fillBottom` | `0x730B2028` |
| `fillStrongTop` | `0xB312323E` |
| `fillStrongBottom` | `0x8C0E2630` |
| `fillSoft` | `0x1AFFFFFF` |
| `fillField` | `0x24142C35` |
| `borderBright` | `0x4DFFFFFF` |
| `borderSoft` | `0x14FFFFFF` |
| `shadow` | `#010A0D` |

`statusColors()` 提供阅读进度、想读、已归档状态色，亮暗分别使用不同明度。

### `theme/Theme.kt`

- `MyLibraryTheme(darkTheme, dynamicColor = false, content)`。
- 动态色默认关闭；开启时只从壁纸取强调色，玻璃材质结构不变。
- `MaterialTheme` 的 `background` 始终设为 `Color.Transparent`。
- `AppShapes` 与自定义 `Typography` 注入 MaterialTheme。

### `theme/Spacing.kt`

```kotlin
object Spacing {
  val xs = 4.dp
  val sm = 8.dp
  val md = 12.dp
  val lg = 16.dp
  val xl = 20.dp
  val xxl = 24.dp
  val xxxl = 32.dp
}
```

圆角与尺寸：

- `CardCornerRadius = 16.dp`
- `MediumCornerRadius = 12.dp`
- `CardElevation = 10.dp`：悬浮玻璃卡片与控件阴影。
- `RowArtworkSize = 60.dp`：列表行封面/插图缩略图。
- `GridMinCellWidth = 112.dp`：自适应卡片网格最小单元宽度。
- `AppShapes`：extraSmall 8 / small 10 / medium 12 / large 16 / extraLarge 20。

---

## 2. 材质规则

### `glassSurface`

位置：`ui/common/Glass.kt`

用途：卡片、面板、底部栏容器、普通表面。

组成：

1. 按 `GlassTone` 选择顶部/底部渐变色。
2. 45° 线性渐变填充。
3. 1dp 三色线性边框作为高光边缘。
4. 柔和投影（亮色阴影 alpha 约 0.22，暗色约 0.4）。

`GlassTone`：

- `Regular`：默认卡片、面板。
- `Strong`：需要更强遮挡的内容。
- `Soft`：弱强调背景。
- `Field`：输入框、底部栏等可交互容器。

### `liquidGlassSurface`

用途：选中 Tab、胶囊、主操作按钮、需要液态高光的可点击元素。

组成：

1. 半透明渐变本体；`accent = true` 时使用青绿到蓝色强调渐变。
2. `drawLiquidGlassGloss()`：
   - 左上白色径向高光；
   - 右下色调折射；
   - 顶部纵向白色反光。
3. 1dp 镜面渐变描边。
4. 带色调的高光阴影。

### `LiquidGlassBackground`

位置：`ui/common/Glass.kt`

- 兜底纯色：亮 `#EBF7F8` / 暗 `#061619`。
- 用户背景图存在时：放大 1.12 倍、16dp 模糊，再叠纵向雾化渐变。
- 无背景图时绘制线性渐变底。
- 极光 blob 颜色：
  - 蓝 `#2F7DF0`
  - 青 `#1FA8E8`
  - 青绿 `#12C2A4`
  - 绿 `#30D39A`
- 顶部与底部叠加白色半透明光幕。

---

## 3. 组件清单

| 组件 | 文件 | 说明 |
|---|---|---|
| `GlassCard` | `ui/common/Glass.kt` | 玻璃面板，默认 `MaterialTheme.shapes.large` |
| `GlassButton` | `ui/common/Glass.kt` | 主按钮/危险按钮胶囊，支持 `GlassButtonTone` |
| `GlassOutlinedButton` | `ui/common/Glass.kt` | 次级玻璃描边按钮 |
| `GlassIconButton` | `ui/common/Glass.kt` | 圆形玻璃图标按钮 |
| `GlassTextField` | `ui/common/Glass.kt` | 玻璃输入框，保留错误态、占位文案和尾图标 |
| `GlassSegmentedControl` | `ui/common/Glass.kt` | 分段胶囊，支持液态流动、`onReselect`、`trailing` |
| `GlassFilterChip` | `ui/common/Glass.kt` | 玻璃筛选胶囊 |
| `GlassFab` | `ui/common/Glass.kt` | 悬浮玻璃按钮 |
| `GlassProgressBar` | `ui/common/Glass.kt` | 玻璃进度条 |
| `GlassSpinner` | `ui/common/Glass.kt` | 页面内加载指示器 |
| `GlassLoadingOrb` | `ui/common/Glass.kt` | 首屏加载球 |
| `GlassAlertDialog` | `ui/common/Glass.kt` | 玻璃弹窗 |
| `GlassBottomSheet` | `ui/common/Glass.kt` | 玻璃底部面板 |
| `GlassSheetItem` | `ui/common/Glass.kt` | 面板条目 |
| `GlassNotice` | `ui/common/Glass.kt` | 提示条 |
| `GlassTag` | `ui/common/Glass.kt` | 标签 |
| `GlassBrandMark` | `ui/common/Glass.kt` | 登录页品牌字标圆盘 |
| `LiquidGlassBackground` | `ui/common/Glass.kt` | 全屏极光/照片背景 |

### 使用建议

- 普通内容卡片优先 `GlassCard` 或 `Modifier.glassSurface(...)`。
- 需要强调选中态、主操作和液态高光时使用 `Modifier.liquidGlassSurface(...)`。
- 不要给全屏背景使用 `Modifier.blur` 来伪造背景模糊；只在用户背景图上做内容模糊，并叠加雾化层。
- 圆角和阴影使用主题令牌；卡片与 morph 共享 `CardCornerRadius`。

---

## 4. 页面与导航集成

### `MainActivity.kt`

```kotlin
MyLibraryTheme(dynamicColor = dynamicColor) {
  Box(Modifier.fillMaxSize()) {
    LiquidGlassBackground(url = background)
    AppNavigation(container, background)
  }
}
```

### `MainNavigation`

- `Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0))`。
- 状态栏 inset 由 `AppTopBar` 处理，底部手势栏 inset 由悬浮底部胶囊通过 `navigationBarsPadding()` 处理。
- `NavDisplay` 的 `entryDecorators` 必须保留 saveable state 和 per-entry ViewModelStore 装饰器。

### `LibraryBottomBar`

- 仅根 Tab 显示；卡片 morph 动画期间隐藏。
- 点击 Tab 先启动液滴流动，中点提交 `onSelect`，再切页。
- 展开状态随 `current` 变化自动收起。

---

## 5. 字符串与语义

- 新增界面文案同步更新：
  - `res/values/strings.xml`
  - `res/values-en/strings.xml`
  - `res/values-zh-rTW/strings.xml`
- 可交互图标必须提供本地化 `contentDescription` 或 `semantics`。
- Tab 使用 `Role.Tab`，按钮使用 `Role.Button`，选中状态通过 `semantics { selected = ... }` 暴露。
- 排序标记等仅装饰性图标可 `contentDescription = null`，但控制整体需要可读描述。
