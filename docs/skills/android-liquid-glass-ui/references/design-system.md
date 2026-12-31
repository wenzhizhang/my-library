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
- `OverlayCornerRadius = 24.dp`：助手展开面板等悬浮容器。
- `SheetCornerRadius = 28.dp`：登录/注册底部面板顶部圆角。
- `CardElevation = 10.dp`：悬浮玻璃卡片与控件阴影。
- `RaisedElevation = 18.dp`：手动 ISBN 输入等强调抬升卡片。
- `OverlayElevation = 24.dp`：助手面板与登录底部面板。
- `RowArtworkSize = 60.dp`：列表行封面/插图缩略图。
- `GridMinCellWidth = 112.dp`：自适应卡片网格最小单元宽度。
- `BottomBarHeight = 68.dp` / `BottomBarBottomGap = 10.dp`：悬浮底部导航胶囊高度与底部间距，供首页登录按钮等预留底部导航空间复用。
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

位置：`ui/common/Glass.kt`；URL 由 `data/BackgroundState.kt` 解析后从 `MainActivity` 传入。

- 兜底纯色：亮 `#EBF7F8` / 暗 `#061619`。
- 有背景图（登录用户选择的图片，或后端 `backgrounds.json` 配置的默认图）时：放大 1.12 倍、16dp 模糊，再叠纵向雾化渐变（亮色约 `#99F2FBFC → #CCEBF7F8`，暗色 `#CC061619`）。
- 无背景图时绘制线性渐变底。
- 极光 blob 颜色：
  - 蓝 `#2F7DF0`
  - 青 `#1FA8E8`
  - 青绿 `#12C2A4`
  - 绿 `#30D39A`
- 顶部与底部叠加白色半透明光幕。
- 游客默认使用后端配置的默认背景（背景 8 / `bg8` / `bg_ruihetu.webp`），不再显示裸极光；登出时 `BackgroundState` 立即清空上一账号图片并回退到配置默认。`AuthInterceptor` 允许无 token 读取 `/api/backgrounds`，`/api/backgrounds/me` 仍需登录。

---

## 3. 组件清单

| 组件 | 文件 | 说明 |
|---|---|---|
| `GlassCard` | `ui/common/Glass.kt` | 玻璃面板，默认 `MaterialTheme.shapes.large` |
| `GlassButton` | `ui/common/Glass.kt` | 主按钮/危险按钮胶囊，支持 `GlassButtonTone` |
| `GlassOutlinedButton` | `ui/common/Glass.kt` | 次级玻璃描边按钮 |
| `GlassIconButton` | `ui/common/Glass.kt` | 圆形玻璃图标按钮 |
| `GlassTextField` | `ui/common/Glass.kt` | 玻璃输入框，保留错误态、占位文案和尾图标 |
| `GlassSegmentedControl` | `ui/common/Glass.kt` | 分段胶囊，支持液态流动、`onReselect`、`trailing`；无灰色按压涟漪 |
| `GlassSlidingTabs` | `ui/common/Glass.kt` | 滑动高亮标签条（如图书列表排序），无涟漪 |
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
| `GlassMenuDialog` | `ui/common/GlassMenu.kt` | 长按菜单：独立胶囊选项、级联入场与高亮 |
| `LiquidGlassBackground` | `ui/common/Glass.kt` | 全屏极光/照片背景 |
| `FeatheredWelcomeVideo` | `ui/home/FeatheredVideoView.kt` | 首页 16:9 羽化静音循环欢迎视频（生命周期暂停/恢复） |

### 使用建议

- 普通内容卡片优先 `GlassCard` 或 `Modifier.glassSurface(...)`。
- 需要强调选中态、主操作和液态高光时使用 `Modifier.liquidGlassSurface(...)`。
- 不要给全屏背景使用 `Modifier.blur` 来伪造背景模糊；只在用户背景图上做内容模糊，并叠加雾化层。
- 圆角和阴影使用主题令牌；卡片与 morph 共享 `CardCornerRadius`，悬浮面板/底部面板分别使用 `OverlayCornerRadius`/`SheetCornerRadius` 与 `OverlayElevation`，强调卡片使用 `RaisedElevation`。
- 玻璃按钮的光照保持柔和：`GlassOutlinedButton` 使用 `GlassTone.Soft`、零阴影和 `contentColor.copy(alpha = 0.32f)` 描边；曾尝试的高反差 `GlassFrostedButton` 已因光照突兀被移除。
- 不再定义品牌字标圆盘（`GlassBrandMark` 已移除）；登录面板只保留标题与副标题。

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

### `MainActivity`

- 收集 `container.backgroundState.url`，交给 `LiquidGlassBackground(url = background)`；同时负责语言切换的粒子消散/重建叠层。
- `MyLibraryTheme` 内保持透明背景，`Surface` 显式提供 `onBackground` 内容色，避免透明背景下文字回退到黑色。

### `MainNavigation`

- `Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0))`。
- 状态栏 inset 由 `AppTopBar` 处理，底部手势栏 inset 由悬浮底部胶囊通过 `navigationBarsPadding()` 处理。
- `NavDisplay` 的 `entryDecorators` 必须保留 saveable state 和 per-entry ViewModelStore 装饰器；会话结束时清空 `entryStores` 与 `assistantStore`。
- 页面切换按类型分派：`forwardMotion` / `backMotion` / `tabMotion` / `cardMorphMotion` / `menuFanMotion`，扫码页垂直升降。

### 底部导航栏 `LibraryBottomBar`

- 仅根 Tab 显示；卡片 morph 动画期间隐藏。
- 关闭态为悬浮玻璃胶囊：首页、图书、加号、我的四入口等间距；Tab 圆 48dp，加号圆 52dp。
- 点击 Tab 先启动 `LiquidFlowBackdrop` 液滴流动，中点 `rememberLiquidFlow` 提交 `onSelect`，再切页。
- 点击加号展开：首页/图书推向左侧边缘、我的推向右侧边缘，加号移动到图书与我的正中间；周围升起 `LiquidRingBackdrop` 完整毛玻璃圆环（不带主题色），加号本身为 `LiquidDiscBackdrop` 并在展开时渐入强调色；底栏玻璃在圆环外以 `ClipOp.Difference` 挖孔并保留弧形缝隙。
- 扫码/搜索/助手三个 `CenterSideAction` 从加号沿圆环中半径弹出，默认清澈玻璃，按下 120ms 渐入强调、无涟漪，仅展开时可点击；点击后自动收起再执行。
- 加号图标旋转 45° 并按 `plusRadius / 26f` 缩放；展开时底栏额外上移 `QuickActionLift * settle`。
- 展开状态与 `selectedRoot` 绑定，切换 Tab 或离开根页面自动收起。

### 登录与首页

- 游客进入 `LoggedOutHome`：`HomeScreen(session = null, onLogin = { showAuth = true })` 叠在 `LiquidGlassBackground` 上，登录按钮为 200dp 居中 `GlassOutlinedButton`。
- `AuthSheetOverlay` 是自下而上滑入的底部面板（`GlassTone.Strong`、顶部 `SheetCornerRadius`、`OverlayElevation`、`solidity = 0.95f`），scrim 点击关闭；登录/注册切换使用无涟漪的 `GlassSegmentedControl`。
- 登录后首页移除登录按钮和旧的“打开书库”按钮，只保留日期、欢迎视频、问候、主标题、每日一句；底部导航栏已有入口。
- 首页欢迎视频由 `FeatheredWelcomeVideo` 渲染，循环、静音，边缘通过 320×180 alpha 遮罩羽化；`HomeAmbientGlow` 提供三团缓慢漂移的背景光晕。

---

## 5. 字符串与语义

- 新增界面文案同步更新：
  - `res/values/strings.xml`
  - `res/values-en/strings.xml`
  - `res/values-zh-rTW/strings.xml`
- 可交互图标必须提供本地化 `contentDescription` 或 `semantics`。
- Tab 使用 `Role.Tab`，按钮使用 `Role.Button`，选中状态通过 `semantics { selected = ... }` 暴露。
- 排序标记等仅装饰性图标可 `contentDescription = null`，但控制整体需要可读描述。
