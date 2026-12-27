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

## 2. 液体轮廓绘制

### 几何基础

- 液体由多个椭圆/胶囊 blob 组成。
- 使用 SDF smooth-min 融合成单一轮廓，`BlendRadius = 9.dp`。
- 轮廓采样后绘制半透明玻璃渐变、镜面高光和边缘。
- 只有当 blob 间距超过融合半径时，颈部才会自然断开。

### `LiquidDropBackdrop`

用途：底部加号展开时的主水滴和左右两个水滴。

`LiquidDropGeometry`：

```kotlin
data class LiquidDropGeometry(
  val plusRx: Dp,
  val plusRy: Dp,
  val dropDistance: Dp,
  val dropRx: Dp,
  val dropRy: Dp,
  val blendRadius: Dp = 9.dp,
)
```

三个 lobe：

- 中心加号：`(0, plusRx, plusRy)`
- 左水滴：`(-dropDistance, dropRx, dropRy)`
- 右水滴：`(+dropDistance, dropRx, dropRy)`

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

### `LiquidTravelDrop`

用途：长按菜单选项高亮后，水滴从选项中心向右流出，作为切换到模型页的前奏；水滴不再整体放大，只保留流出、轻微形变与尾部拖拽。

- 选项中心坐标 `centerX / centerY` 由菜单胶囊 `boundsInRoot().center - rootOrigin` 记录。
- 头部半径 `20.dp`，行程 `travel = size.width * 0.30`，头部位置 `travel * liquidSmooth(0.02, 0.9, p)`。
- 拉伸系数 `liquidSmooth(0.02, 0.26, p) * (1 - liquidSmooth(0.62, 0.96, p))`。
- 头部 `rx = radius * (1 + 0.22 * stretch)`，`ry = radius * (1 - 0.14 * stretch)`。
- 尾部缩放 `1 - liquidSmooth(0.36, 0.78, p)`；尾部位移 `travel * 0.56 * liquidSmooth(0.02, 0.3, p) * (1 - liquidSmooth(0.55, 0.92, p))`；尾部半径 `radius * 0.72 * tailScale`，并随拉伸做 `rx * (1 + 0.45 * stretch)`、`ry * (1 - 0.2 * stretch)`。
- 融合、采样与绘制沿用 `BlendRadius`、`coarseStep = 1.dp`、`sampleStep = 0.5.dp`、`maxY = radius + blend + 16.dp`，调用 `drawLiquidGlass`。

---

## 3. 底部导航栏

文件：`Navigation.kt` 的 `LibraryBottomBar`

### 尺寸

| 项 | 值 |
|---|---|
| 外层胶囊高度 | `68.dp` |
| 外层垂直 padding | `10.dp` |
| 外胶囊水平 padding | 紧凑屏 `< 360dp` 时 `6.dp`，否则 `12.dp` |
| 内胶囊水平 padding | 紧凑屏 `4.dp`，否则 `8.dp` |
| 内胶囊垂直 padding | `8.dp` |
| Tab 圆 | `48.dp` |
| 加号圆 | `52.dp` |
| 展开侧水滴 | `30.dp` |
| 底部容器圆角 | `CircleShape` |

### 间距计算

关闭态：

```kotlin
gap = (maxWidth - tabWidth * 3 - plusWidth) / 5
```

四个入口：首页、图书、加号、我的；所有相邻间距和两侧边距一致。

展开态：

```kotlin
openGap = ((maxWidth - tabWidth * 3 - plusWidth - sideSize * 2) / 7)
  .coerceAtLeast(0.dp)
```

六个圆：首页、图书、扫码、加号、搜索、我的；所有间距和两侧边距一致。

每个 Tab 的位置在关闭中心与展开中心之间按 `settle` 插值。

### 展开动画

```kotlin
spring(dampingRatio = 0.55f, stiffness = 90f)  // 展开
spring(dampingRatio = 0.55f, stiffness = 120f) // 收起
```

几何变化：

- `openSpace = plusWidth / 2 + openGap + sideSize / 2`
- `blendRadius = ((openSpace - 37.dp) * 0.8f).coerceIn(2.dp, 9.dp)`
- `plusRadius = 26.dp + (22.dp - 26.dp) * smooth(0.05, 0.7, settle)`
- `dropRadius = 15.dp * (0.45 + 0.55 * smooth(0, 0.45, settle))`
- `dropDistance = openSpace * settle.pow(0.42f)`
- `stretch = smooth(0.05, 0.28, settle) * (1 - smooth(0.68, 0.94, settle))`
- `wobbleZone = smooth(0.9, 1.0, settle)`
- `wobble = ((progress - 1) * wobbleZone).coerceIn(-0.1, 0.14)`
- `dropStretch = 0.30 * stretch + 0.9 * wobble`
- `plusRx = plusRadius * (1 - 0.06 * stretch - 0.25 * wobble)`
- `plusRy = plusRadius * (1 + 0.045 * stretch + 0.25 * wobble)`
- 水滴：`rx = dropRadius * (1 + dropStretch)`，`ry = dropRadius / sqrt(max(1 + dropStretch, 0.4))`
- 侧图标透明度/缩放：`smooth(0.28, 0.6, settle)`，缩放从 0.55 到 1。
- 加号旋转：`progress.coerceIn(0, 1.05) * 45f`。
- 加号图标缩放：`plusRadius.value / 26f`。

交互约束：

- 侧按钮只有 `expanded == true` 时才可点击。
- 点击侧按钮先收起再执行扫码/搜索。
- 切换 Tab 或根页面离开时自动收起。
- 强调高亮：`highlight = liquidSmooth(0.04, 0.6, settle)` 驱动 `LiquidDropBackdrop(accent = highlight)`；收起时 `accent = 0` 使用普通玻璃与 `palette.shadow`，展开后渐入强调渐变与 `accentGlow`，加号图标颜色在 `onSurface` 与 `palette.onAccent` 间插值。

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
private const val MenuFadeMillis = 320
```

- `ScreenMotionMillis`：位移时长，`FastOutSlowInEasing`。
- `FadeMotionMillis`：透明度时长，比位移短，避免两页长时间重影。
- `MenuFadeMillis`：长按菜单触发页面切换时的纯淡入淡出时长，`FastOutSlowInEasing`。

规则：

- 前进：
  - 新页面从右侧滑入整个宽度。
  - 旧页面向左退 1/4。
  - 两者淡入淡出。
- 返回：镜像前进。
- Tab 切换：按目标 Tab 相对当前 Tab 的方向决定左右。
- 扫码页：从底部垂直升起/下降。
- morph 时：两场景保持静止，不执行滑动。
- 长按菜单例外：从图书长按菜单进入模型列表页时，页面不做横向滑动，而用 `MenuFadeMillis` 的 `fadeIn togetherWith fadeOut`，避免横向位移与菜单水滴流出互相竞争；目标页匹配 `menuFadeTarget` 后生效，并在 `MenuFadeMillis + 120ms` 后清理。

### 长按菜单动效

文件：`ui/common/GlassMenu.kt`

```kotlin
private const val MenuEnterMillis = 260
private const val MenuEnterStaggerMillis = 34L
private const val MenuHighlightMillis = 110
private const val MenuFlowMillis = 380
private const val MenuExitMillis = 240
private val MenuWidth = 216.dp
private val MenuSlideDistance = 44.dp
```

- 入场：整体 260ms 淡入；每个选项按索引延迟 34ms，以 `spring(dampingRatio = 0.5f, stiffness = 360f)` 弹出，并自下而上滑入 `MenuSlideDistance`。
- 背景：全屏 scrim 淡入，无底层大面板；每个选项是独立胶囊，宽度 `MenuWidth`。
- 选中：高亮 110ms 后启动 `LiquidTravelDrop`，流动 380ms；完成后提交 `onSelect`，菜单在 240ms 内淡出再关闭。
- 取消：动画期间禁用重复点击与背景关闭，避免水滴和提交被打断。

---

## 7. 其他界面规则

### 动态首页

文件：`ui/home/HomeScreen.kt`

- 离线可用，不请求图书接口。
- 当前时间每 60 秒更新一次。
- 问候语时间段：
  - 5..11 上午
  - 12..17 下午
  - 18..22 晚上
  - 其余 深夜
- 每日一句：`floorMod(dayOfYear, 4)` 选择 4 条文案之一。
- 入场动画：520ms `FastOutSlowInEasing`，alpha 0→1，`translationY` 从 20dp → 0。
- 插画与环绕水滴使用 `rememberInfiniteTransition` 缓慢运动，且遵循视觉低干扰原则。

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
