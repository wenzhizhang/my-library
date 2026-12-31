# 动效配方与参数

## 1. 通用液态流动 `rememberLiquidFlow`

文件：`ui/common/LiquidDrops.kt`

```kotlin
val flow = rememberLiquidFlow(
  durationMillis = 384,
  current = current,
  onCommit = { target -> ... },
)
```

时序：

- 前 50%：`anim.animateTo(0.5f, tween(durationMillis / 2, LinearEasing))`，水滴从 `from` 向 `to` 移动。
- 中点：调用 `onCommit(flow.to)` 提交选中状态。
- 后 50%：`anim.animateTo(1f, tween(durationMillis / 2, LinearEasing))`，水滴稳定到目标。
- 外部 `current` 变化，且既不等于 `flow.from` 也不等于 `flow.to` 时，立即清空 flow 取消动画。

对外句柄：

- `flow`：当前 `LiquidFlow(from, to)`。
- `progress`：0..1 进度；没有流动时为 0。
- `flowing`：是否有流动进行中。
- `start(from, to)`：发起流动。

`liquidFlowAccent(option, selected, flow, progress)` 用于控制选项强调度：

- 没有 flow：选中项为 1，其他 0。
- 有 flow：`from` 随进度衰减，`to` 在终点阶段渐入。

当前时长常量：

- Tab 流动：`TabFlowMillis = 384`（`Navigation.kt`）
- 分段控件流动：`SegmentFlowMillis = 300`（`Glass.kt`）

用户要求“持续时间缩减到现在的 60%”后，保持当前较快节奏，避免闪烁或拖沓。

---

## 2. 液态轮廓绘制

### 几何基础

- 流动水滴（`LiquidFlowBackdrop`、`LiquidPillFlowBackdrop`）由多个椭圆/胶囊 blob 组成。
- 使用 SDF smooth-min 融合成单一轮廓，`BlendRadius = 9.dp`；采样后绘制半透明玻璃渐变、镜面高光和边缘。
- 圆环与圆盘（`LiquidRingBackdrop`、`LiquidDiscBackdrop`）不走 SDF 采样，直接以圆/圆环路径调用同一套玻璃绘制；圆环使用 `EvenOdd` 填充保持中空且 `accent = 0`，不携带主题色。

### `LiquidFlowBackdrop`

用途：底部导航跨 Tab 流动的选中液滴。

- 头部：`fromX → toX`，使用 `easeInOutQuad(p)`。
- 拉伸系数：`smooth(0.03, 0.3, p) * (1 - smooth(0.72, 0.96, p))`。
- 尾部：在 `p` 的 0.42~0.72 区间快速缩小，前半段被头部拖拽。
- 头部半径横向放大、纵向略缩，形成流动形变。
- 尾部位于 `fromX` 与头部之间，按方向取 `maxOf` / `minOf`。

### `LiquidPillFlowBackdrop`

用途：`GlassSegmentedControl` 选中胶囊从旧段流到新段。

- 胶囊 blob 使用 `capsule = true`。
- 头部使用 `easeInOutQuad`，并带轻微横向拉伸和纵向压缩。
- 旧段位置保留一个逐渐缩小、消失的尾部 blob。
- 融合半径同样使用 `BlendRadius`。

### `LiquidRingBackdrop` / `LiquidDiscBackdrop`

用途：底部导航加号展开时的完整毛玻璃圆环与中心圆盘。

- `LiquidRingBackdrop(innerRadius, outerRadius, ...)`：以画布中心绘制 `EvenOdd` 圆环路径，`innerRadius <= 0` 或 `outerRadius <= inner + 0.5px` 时不绘制；固定 `accent = 0`，保持清澈毛玻璃，不加主题色。
- `LiquidDiscBackdrop(radius, accent, ...)`：以画布中心绘制圆形玻璃盘；加号圆盘和环上操作按钮都复用，`accent` 在 0..1 间插值，驱动普通玻璃到强调渐变与 `accentGlow` 阴影的过渡。
- 两者都使用 `LiquidDrops.kt` 内的 `drawLiquidGlass`，与流动水滴共享填充、镜面高光、1dp 描边和模糊阴影。

---

## 3. 底部导航栏

文件：`Navigation.kt` 的 `LibraryBottomBar`

### 尺寸与常量

| 项 | 值 |
|---|---|
| 外层胶囊高度 | `68.dp` |
| 外层垂直 padding | `10.dp`（另有顶部 `QuickActionOverhang + 10.dp` 与展开时的 `QuickActionLift * settle`） |
| 外胶囊水平 padding | 紧凑屏 `< 360dp` 时 `6.dp`，否则 `12.dp` |
| 内胶囊水平 padding | 紧凑屏 `4.dp`，否则 `8.dp` |
| 内胶囊垂直 padding | `8.dp` |
| Tab 圆 | `48.dp` |
| 加号圆 | `52.dp` |
| 展开侧按钮 | `min(30.dp, ringThickness - 4.dp).coerceAtLeast(22.dp)` |
| `QuickActionOverhang` | `64.dp`：给顶部操作按钮弹出预留的上方空间 |
| `QuickActionLift` | `22.dp`：完整圆环展开时额外抬升底栏，避开系统导航栏 |
| 底部容器圆角 | `CircleShape` |

### 关闭态布局

```kotlin
gap = (contentWidth - tabWidth * 3 - plusWidth) / 5
homeCenter = gap + tabWidth / 2
booksCenter = homeCenter + tabWidth / 2 + gap + tabWidth / 2
plusCenter = booksCenter + tabWidth / 2 + gap + plusWidth / 2
mineCenter = plusCenter + plusWidth / 2 + gap + tabWidth / 2
```

四个入口：首页、图书、加号、我的；所有相邻间距和两侧边距一致。

### 展开态布局

```kotlin
outerMargin = 4.dp
tabGap = 6.dp
innerGap = 3.dp
outerGap = 3.dp
ringToTabGap = 3.dp
ringClearance = outerGap + ringToTabGap
homeOpenCenter = outerMargin + tabWidth / 2
booksOpenCenter = homeOpenCenter + tabWidth + tabGap
mineOpenCenter = contentWidth - outerMargin - tabWidth / 2
ringCenterOpen = (booksOpenCenter + mineOpenCenter) / 2
```

- 首页、图书被推到左侧边缘，我的被推到右侧边缘；加号移动到图书与我的正中间。
- 每个 Tab 的位置在关闭中心与展开中心之间按 `settle` 线性插值；加号 `x` 也从关闭中心插值到 `ringCenterOpen`。
- 圆环几何：
  - `ringInnerFinal = 22.dp + innerGap`
  - `ringDesiredOuter = ringInnerFinal + 38.dp`（留出 30dp 操作按钮及边距）
  - `ringRoomLeft = ringCenterOpen - (booksOpenCenter + tabWidth / 2) - ringClearance`
  - `ringRoomRight = (mineOpenCenter - tabWidth / 2) - ringCenterOpen - ringClearance`
  - `ringOuterTarget = min(ringDesiredOuter, ringRoomLeft, ringRoomRight).coerceAtLeast(ringInnerFinal + 24.dp)`
- 破口：底栏玻璃用 `drawWithContent` + `clipPath(hole, ClipOp.Difference)` 在加号中心挖去圆形孔洞，半径 `cutoutRadius = (ringOuterTarget + outerGap) * holeReveal`，`holeReveal = liquidSmooth(0f, 0.35f, settle)`，使圆环外侧与底栏玻璃之间保留 `outerGap` 弧形缝隙，而不是叠在底栏之上。

### 展开动画

```kotlin
spring(dampingRatio = 0.55f, stiffness = 90f)  // 展开
spring(dampingRatio = 0.55f, stiffness = 120f) // 收起
settle = progress.coerceIn(0f, 1f)
```

几何与高亮：

- `highlight = liquidSmooth(0.04f, 0.6f, settle)`：加号圆盘 `LiquidDiscBackdrop(accent = highlight)` 从普通玻璃渐入强调态。
- 加号图标颜色在 `onSurface` 与 `palette.onAccent` 间按 `highlight` 插值。
- `plusRadius = 26.dp + (22.dp - 26.dp) * liquidSmooth(0.05f, 0.7f, settle)`。
- `plusIconScale = plusRadius.value / 26f`。
- `plusRotation = progress.coerceIn(0f, 1.05f) * 45f`。
- `ringInner = plusRadius + innerGap`（圆环内侧与加号边缘保留 `innerGap` 缝隙）。
- `ringReveal = liquidSmooth(0.1f, 0.72f, settle)`；`ringOuter = ringInner + (ringOuterTarget - ringInner).coerceAtLeast(0.dp) * ringReveal`。
- `ringMid = (ringInner + ringOuter) / 2`。
- `sideSize = min(30.dp, (ringOuterTarget - ringInnerFinal - 4.dp).coerceAtLeast(22.dp))`。
- `actionTravel = progress.coerceIn(0f, 1.08f)`，`actionOffset = ringMid * actionTravel`。
- `sideIconProgress = liquidSmooth(0.02f, 0.24f, settle)`；`sideIconScale = 0.35f + 0.65f * actionTravel`。
- 展开时底栏额外上移 `QuickActionLift * settle`。

侧按钮（扫码/搜索/助手）：

- 位置：扫码在加号左侧 `-actionOffset`，搜索在右侧 `+actionOffset`，助手在上方 `-actionOffset` 的 y 轴。
- 每个按钮由 `CenterSideAction` 绘制：`LiquidDiscBackdrop(radius = diameter / 2, accent = pressedHighlight)`，默认完全清澈。
- 按下时 `highlight` 用 `tween(120)` 渐入强调色、图标颜色渐入 `onAccent`；`indication = null`，不出现灰色涟漪。
- 仅 `expanded == true` 时可点击；点击后先 `expanded = false` 收起，再触发扫码/搜索/助手。
- 切换 Tab、长按图书或离开根页面时自动收起；展开状态与 `selectedRoot` 绑定，切换回来重新从收起状态开始。

选中 Tab 流动：

- 每个 Tab 后方的选中圆盘 `TabDisc` 在非流动时按 `selectedRoot` 高亮，流动时由 `LiquidFlowBackdrop` 在 `fromX` 与 `toX` 之间移动。
- 流动仍由 `TabFlowMillis = 384` 驱动，中点在 `onCommit` 切换根页面。

---

## 4. 分段控件

文件：`ui/common/Glass.kt` 的 `GlassSegmentedControl`

- 选项之间 `gap = 8.dp`。
- 每段宽度：`(rowWidth - gap * (count - 1)) / count`。
- 最小高度 `44.dp`，文字区域 padding 水平 `4.dp`、垂直 `10.dp`。
- 选中态使用 `liquidGlassSurface(accent = true)`；非选中段是独立浅玻璃胶囊。
- 流动中使用 `LiquidPillFlowBackdrop`。
- 文本和 `trailing` 在同一 `Row` 中整体居中；`Text` 使用 `Modifier.weight(1f, fill = false)`，确保窄屏完整显示再由 `ellipsis` 兜底。
- 点击已选段调用 `onReselect`；点击其他段先按 300ms 液滴流动到中点，再调用 `onSelect`。
- 流动中 `clickable(enabled = enabled && !flowing)`，防止连续点击产生并发提交。

排序控件用法：

- `options = BookSort.entries`
- `trailing` 只对当前选中项显示 18dp `KeyboardArrowUp` / `KeyboardArrowDown`。
- 升序使用 `^`，降序使用向下折线，不再使用实心三角。

---

## 5. 卡片到详情页 morph

文件：`ui/books/CardMorph.kt`

### 常量与状态

```kotlin
const val CardMorphMillis = 380

enum class CardMorphPhase { None, Entering, Open, Leaving }
```

`CardMorphOrigin`：

- `bookId`
- `bounds: Rect`（root 坐标）
- `cornerRadiusPx`
- `card: BookCard`
- `layout: CardMorphLayout`（Grid / Row / Simple / Similar）
- `readState: String?`
- `sharedCount: Int?`

`CardMorphState`：

- `begin(origin)`：记录起点并进入 `Entering`。
- `markOpen()`：动画完成后进入 `Open`。
- `requestLeave()`：返回时进入 `Leaving`。
- `finishLeave(origin)`：场景销毁时清理 origin 并回到 `None`。
- `originFor(bookId)`：只匹配当前 morph 的卡片，避免别的详情页误用起点。
- `isAnimating`：`Entering || Leaving`。

### `CardMorphContainer`

- `progress` 在 `Entering` 时从 0 动画到 1；`Leaving` 时从 1 动画到 0；使用 `FastOutSlowInEasing` 和 `CardMorphMillis`。
- 位置/尺寸：
  - `left = startLeft * (1 - p)`
  - `top = startTop * (1 - p)`
  - `rectWidth = startWidth + (fullWidth - startWidth) * p`
  - `rectHeight = startHeight + (fullHeight - startHeight) * p`
  - `scaleX = rectWidth / fullWidth`，`scaleY = rectHeight / fullHeight`
  - `cornerPx = origin.cornerRadiusPx * (1 - p)`
- 透明度：
  - 详情内容：`((p - 0.06) / 0.46).coerceIn(0, 1)`
  - 原卡片复刻：`(1 - p / 0.34).coerceIn(0, 1)`
- 背景副本：
  - 使用 `MorphRectShape` 裁剪到当前成长矩形；
  - 内部 `LiquidGlassBackground` 不随内容缩放，确保始终与外部真实背景对齐。
- 详情内容：
  - 全尺寸布局后，通过 `graphicsLayer` 进行平移、缩放、裁剪，避免重新布局造成内容跳动。
  - 圆角在缩放空间中换算，避免被 scaleX/scaleY 扭曲。
- 原卡片复刻：
  - 按 origin bounds 绘制对应布局的卡片内容；
  - 开始阶段覆盖在顶部，随后淡出，制造“卡片本身长成页面”的错觉。

### 导航集成

- `openFromCard`：检查 `!morph.isAnimating`，调用 `morph.begin(origin)`，再压入 `BookDetail(bookId)`。
- `leaveDetail`：若当前详情页与 origin 匹配且未处于 Leaving，调用 `morph.requestLeave()`，随后 pop。
- `transitionSpec / popTransitionSpec`：
  - morph 对应场景使用 `cardMorphMotion()`：场景本身保持静止（alpha 0.999），只由容器运动。
  - 其他页面走 `forwardMotion()` / `backMotion()` / `tabMotion()`。
- `showBottomBar`：仅在根目的地且 `!morph.isAnimating` 时显示。
- `CardMorphContainer.onDispose`：离开阶段销毁时调用 `onCollapsed`，结束 morph，不使用定时器。

---

## 6. 页面切换

文件：`Navigation.kt`

常量：

```kotlin
private const val ScreenMotionMillis = 520
private const val FadeMotionMillis = 340
private const val MenuPageMillis = 880
private const val MenuFadeMillis = 320
private const val AssistantCloseFadeMillis = 750
```

- `ScreenMotionMillis`：位移时长，`FastOutSlowInEasing`。
- `FadeMotionMillis`：透明度时长，比位移短，避免两页长时间重影。
- `MenuPageMillis`：长按菜单打开模型页时的扇形滑入时长（880ms，为最初 440ms 的 2 倍）。
- `MenuFadeMillis`：菜单换页时旧页淡出/缩退与新页淡入的时长。
- `AssistantCloseFadeMillis`：助手面板关闭时整层淡出时长。

规则：

- 前进：新页面从右侧滑入整个宽度；旧页面向左退 1/4；两者淡入淡出。
- 返回：镜像前进。
- Tab 切换：按目标 Tab 相对当前 Tab 的方向决定左右。
- 扫码页与批量扫码页：从底部垂直升起/下降。
- morph 时：两场景保持静止，不执行滑动。
- 从图书长按菜单进入模型列表页时使用 `menuFanMotion()`：
  - 旧页：`fadeOut(MenuFadeMillis)` + `scaleOut(MenuFadeMillis, targetScale = 0.94f, transformOrigin = bottom-end)`。
  - 新页：`AnimatedContent` 上做 `fadeIn(MenuFadeMillis)`，页面内容外层包裹 `FanSlideIn`，在 `MenuPageMillis` 内从 `rotationZ = 12°`、`translationX = 18% 宽度`、`translationY = 5% 高度`、`scale = 0.94` 沿底右角为轴滑入到原位；`clipToBounds` 防止旋转越界。
  - 目标页匹配 `menuFadeTarget` 后生效；`LaunchedEffect(current, menuFadeTarget)` 在 `MenuPageMillis + 120ms` 后清理 `menuFadeTarget`。
- 关闭助手：`assistantClosing = true` 后整层 `assistantFade` 在 `AssistantCloseFadeMillis` 内从 1 淡出到 0，结束后隐藏面板、清空 `assistantStore` 并复位。
- 语言切换：`LanguageDissolveMillis` 粒子消散 → 切换 Locale → `LanguageRebuildMillis` 以 1.28 倍速粒子重建；中间不渲染清晰的新页面。

### 长按菜单动效

文件：`ui/common/GlassMenu.kt`

```kotlin
private const val MenuEnterMillis = 260
private const val MenuEnterStaggerMillis = 34L
private const val MenuHighlightMillis = 110
private const val MenuExitMillis = 240
private val MenuWidth = 216.dp
private val MenuSlideDistance = 44.dp
```

- 入场：整体 260ms 淡入；每个选项按索引延迟 34ms，以 `spring(dampingRatio = 0.5f, stiffness = 360f)` 弹出，缩放 `0.58 → 1`，并自下而上滑入 `MenuSlideDistance`。
- 背景：全屏 scrim 淡入，无底层大面板；每个选项是独立胶囊，宽度 `MenuWidth`。
- 选中：高亮 110ms 渐入强调色并略微放大 4%；高亮完成后立即调用 `onSelect(index)`，随后菜单在 240ms 内整体淡出再关闭；不再有水滴流出。
- 取消：动画期间禁用重复点击与背景关闭。

---

## 7. 其他界面规则

### 动态首页

文件：`ui/home/HomeScreen.kt`、`ui/home/FeatheredVideoView.kt`

- 离线可用，不请求图书接口。
- 当前时间每 60 秒更新一次；问候语时间段 5..11 上午 / 12..17 下午 / 18..22 晚上 / 其余 深夜，按登录/游客分别使用 `home_greeting_*` 与 `home_greeting_guest_*`。
- 每日一句：`floorMod(dayOfYear, 4)` 选择 4 条文案之一。
- 入场动画：520ms `FastOutSlowInEasing`，alpha 0→1，`translationY` 从 20dp → 0。
- 欢迎视频：`FeatheredWelcomeVideo` 在 16:9 区域循环静音播放 `R.raw.welcome`，`FeatheredVideoView` 以 320×180 圆角矩形 alpha 遮罩（圆角 `MaskHeight * 0.18`、羽化 `MaskHeight * 0.17`、smoothstep）羽化边缘融入页面；跟随生命周期 `ON_PAUSE` 暂停、`ON_RESUME` 恢复。旧的书本插画与环绕水滴已移除。
- 背景光晕：`HomeAmbientGlow` 绘制三个 14s 周期的柔和色块缓慢漂移。
- 首页日期胶囊与视频之间保留 `Spacing.xxxl + Spacing.lg`（48dp）间距，使视频及其下方文字区整体下移，平衡登录后页面下部的留白。
- 游客首页：在问候与文案下方居中显示 200dp 宽的 `GlassOutlinedButton` 登录按钮；按钮底部额外预留 `BottomBarHeight + BottomBarBottomGap`（与悬浮底部导航胶囊高度和底部间距一致），避免有底部导航时被遮挡。点击后自下而上弹出 `AuthSheetOverlay` 登录/注册底部面板。登录后首页不再显示登录按钮，也不显示多余的“打开书库”按钮。
- 登录底部面板：全屏 scrim 淡入（220ms 进 / 200ms 出）+ 表单自下而下滑入（340ms 进 / 260ms 出，`FastOutSlowInEasing`）；面板使用 `GlassTone.Strong`、顶部圆角 `SheetCornerRadius`、高度阴影 `OverlayElevation`、`solidity = 0.95f`；登录/注册分段切换用 `GlassSegmentedControl` 且无灰色按压涟漪。
- 背景图由 `BackgroundState` 解析：登录用户取个人选择或配置默认值；游客取配置默认值（背景 8 / `bg8`）；登出立即丢弃上一账号图片并回退到默认值。

### 扫码与批量扫码

文件：`ui/books/IsbnScanScreen.kt`、`ui/books/IsbnBatchScanScreen.kt`、`ui/books/IsbnBatchScanViewModel.kt`

- 相机权限、首次请求和从系统设置返回后的重新检查由 `rememberCameraPermission()` 共享；扫描框与提示胶囊 `ScanHintPill` 复用 `CardElevation`。
- 单本扫码：相机识别 978/979 EAN-13 或手动输入 10/13 位 ISBN，交给 `onScanned`。
- 批量扫码：每个 ISBN 调用助手 `actions("录入 <isbn>")`；新书直接保存，已有书弹出跳过/更新/新增对话框；处理完成继续扫下一本，无切换页面。重复扫码锁定通过 `ScanGate` 与 `ReScanAfterAbsentMillis = 1200ms` 防抖。
- 批量扫码的 ViewModel/状态单独放在 `IsbnBatchScanViewModel.kt`；`duplicateChoice` 通过 `DuplicateChoice` 枚举映射为 `update` / `add`；`"录入 <isbn>"` 是后端解析的动作协议常量，不放入界面字符串资源。

### 统计折叠

文件：`ui/stats/StatsScreen.kt`

```kotlin
private const val CollapsedRows = 6
```

- `rows.size > 6` 才可折叠。
- 折叠时先按 `count` 降序排序，再取前 6。
- 展开后显示完整排序列表。
- 展开状态用 `rememberSaveable(titleRes)` 保存。
- 按钮文案：`stats_show_all`（带总数） / `stats_show_less`。
- 非折叠状态保持后端传入顺序，不额外重排。
