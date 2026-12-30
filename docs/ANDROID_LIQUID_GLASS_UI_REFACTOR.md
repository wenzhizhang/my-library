# 安卓 App Liquid Glass 界面重构说明

> 对应提交：`d2a559f UI: Refactor android app to glass feet UI`（49 个文件，约 +4951 / -1257 行）
> 相关文档：[提示词与模板](./ANDROID_LIQUID_GLASS_UI_PROMPTS.md) · [Skill 草案](./skills/android-liquid-glass-ui/SKILL.md)

---

## 1. 背景与目标

在保留现有业务逻辑、导航、数据交互、文案、语义标签和字符串资源的前提下，把现有 Jetpack Compose 安卓应用整体改造成与 Web 端一致的 Liquid Glass 视觉体系，并继续迭代动态首页、液滴过渡、卡片整页 morph、统计折叠和顶部排序等交互。

核心约束：

- 不改变 ViewModel、Repository、导航栈和接口语义。
- 不修改 Web 前端和 logo 资产。
- 视觉改动必须兼顾亮/暗主题、窄屏和无障碍语义。
- 临时本地验证完成后恢复默认生产构建，不留下临时 `-PbaseUrl`。
- 未授权不提交、不推送、不操作线上或共享 Docker 服务。

---

## 2. 重构推进过程

### 阶段一：建立设计底座

- 在 `theme/Color.kt` 定义 `GlassPalette`，包含亮/暗两套玻璃填充色、描边高光、阴影、青绿到蓝色强调色渐变和危险色。
- 在 `theme/Theme.kt` 把 `MaterialTheme.colorScheme.background` 设为透明，让所有 `Scaffold` 透出全屏背景。
- 在 `ui/common/Glass.kt` 实现 `LiquidGlassBackground`：极光色块叠在冷色底上，支持用户背景图叠加缩放、模糊和雾化。
- 在 `theme/Spacing.kt` 统一间距刻度和圆角，收敛原先零散的 2~24dp 数值。

### 阶段二：构建玻璃组件并逐屏迁移

- 新增 `glassSurface` 与 `liquidGlassSurface` 两种材质修饰符。
- 新增 `GlassCard`、`GlassButton`、`GlassOutlinedButton`、`GlassIconButton`、`GlassTextField`、`GlassSegmentedControl`、`GlassFilterChip`、`GlassFab`、`GlassProgressBar`、`GlassAlertDialog`、`GlassBottomSheet`、`GlassNotice`、`GlassTag`、`GlassSpinner`、`GlassLoadingOrb` 等组件。
- 逐屏替换登录、图书列表/详情/表单/筛选、扫码、分类、收藏、计划、统计、导出、设置等页面的默认 Material 表面和控件。

### 阶段三：构建液态动效系统

- 在 `ui/common/LiquidDrops.kt` 抽象三类能力：
  - `rememberLiquidFlow`：选中项切换的“两阶段提交”控制器。
  - 流动水滴轮廓绘制：`LiquidFlowBackdrop`（跨 Tab）和 `LiquidPillFlowBackdrop`（分段胶囊）；基于 SDF smooth-min 的采样与融合仅服务这两类流动水滴。
  - 固定圆环/圆盘绘制：`LiquidRingBackdrop`（完整毛玻璃圆环，`EvenOdd` 中空、无强调色）和 `LiquidDiscBackdrop`（带 accent 插值的圆形玻璃盘）。
- 跨 Tab 切换使用“液滴可见、内容中点提交”的节奏；加号展开改用完整圆环 + 中心圆盘 + 环上操作按钮，不再使用旧的三水滴 smooth-min 融合。

### 阶段四：底部栏、顶部控件和交互规格

- 底部栏改成悬浮液态玻璃胶囊：首页、图书、加号、我的四个入口等间距；加号可长按图书打开模型长按菜单。
- 加号展开：首页/图书推向左侧边缘、我的推向右侧边缘，加号移动到图书与我的正中间；升起完整毛玻璃圆环与中心圆盘，扫码/搜索/助手三个按钮从加号沿圆环中半径弹出；圆环外侧切割底栏玻璃并保留弧形缝隙，圆环内侧与加号之间保留少量缝隙；圆环本身不染色，仅加号圆盘与按钮按下时渐入主题色。
- 顶部“书名 / 入库时间 / 书系”改成分段液滴胶囊；底部图书/我的隐藏文字标签，只保留图标和 `contentDescription`。
- 按用户反馈反复调整：卡片圆角收敛、底部二维码改加号、加号展开间距、完整圆环宽度、按钮弹出动画、无灰色按压涟漪、动效时长和配色。

### 阶段五：动态首页

- `ui/home/HomeScreen.kt` 做成不依赖接口加载的落地页：
  - 每 60 秒更新一次的本地时间。
  - 按 5~11 / 12~17 / 18~22 / 其余 计算问候语，区分登录用户与游客。
  - 按一年中的第几天 mod 4 选择每日一句。
  - 入场渐显和位移动画、`HomeAmbientGlow` 三团缓慢漂移的背景光晕。
  - 欢迎视频 `FeatheredWelcomeVideo` 循环播放 `R.raw.welcome`（有声音），按 16:9 铺满宽度，以 320×180 圆角矩形 alpha 遮罩羽化边缘融入页面。
- 未登录状态先进入首页欢迎页，显示居中 200dp 的 `GlassOutlinedButton` 登录按钮；点击后自下而上弹出 `AuthSheetOverlay` 登录/注册面板。登录后首页隐藏登录按钮与旧的“打开书库”按钮。
- 首页只读本地 `Session.username`，进入时不等待图书记录加载；背景图由 `BackgroundState` 解析，游客也使用后端配置的默认背景（背景 8 / `bg8`），登出立即丢弃上一账号图片。

### 阶段六：卡片到整页 morph

- `ui/books/CardMorph.kt` 管理 `CardMorphState` 与 `CardMorphContainer`：
  - 点击卡片时记录其 root 坐标、宽高、圆角、布局类型和卡片内容。
  - 详情页在 `NavDisplay` 中保持场景静止，由 morph 容器自行执行缩放、裁剪、位移和内容切换。
  - 过渡期间隐藏底部栏；返回时先缩回原卡片位置，再结束 pop。
  - 状态清理在场景销毁时完成，不依赖可能竞态的定时器。

### 阶段七：细节修复与跨层功能

- 窄屏：分段控件减少水平 padding，文本 `weight(1f, fill = false)`，末尾图标紧凑排布；在 density 540 的模拟器上确认“入库时间”不截断。
- 统计页：`CollapsedRows = 6`，超过 6 项时按数量降序展示前 6 项，可展开/收起完整列表。
- 排序：从后端 `sort_order` 参数到 OpenAPI、客户端 API、Repository、ViewModel 和分段按钮端到端实现；最终把标记图标从实心三角换成 `KeyboardArrowUp / KeyboardArrowDown` 折线箭头。
- 排序排查：确认客户端实际发送了 `sort_order`，但线上和本机 Docker 后端仍是旧镜像、OpenAPI 中没有该参数，因此方向切换不会改变返回顺序；明确后端需要重新构建/部署。

### 阶段八：模型页统一、长按菜单与详情页精简

- 模型列表页（作者/出版社/品牌/书系/分类/书架）统一为图书页的网格/列表切换与逐行滑入动画；顶部搜索改为搜索当前激活模型；“新增”按钮放在视图切换按钮右侧。
- 顶部名称栏移除玻璃底框，仅保留文字；返回按钮改为无背景的 `<` 图标与完整触控区。
- 图书按钮长按弹出纵向独立胶囊菜单；选中项高亮后立即提交切页，模型页以底右角为轴扇形滑入（旧页淡出缩退）；模型详情页关联图书同样启用逐行滑入。
- 作者/出版社/品牌详情页精简为名称区、简介区与关联图书（作者含照片与国籍/朝代）；书系/分类/书架详情页移除名称区，简介仅在非空时渲染；所有模型详情页不再渲染旧属性表，编辑/新增表单保持不变。这是按明确需求进行的展示层精简，不改变 Repository 数据与查询语义。

---

## 3. 关键实现要点

### 3.1 玻璃材质

Compose 无法对背后已经绘制的内容做真正的 backdrop blur，因此玻璃感由以下层次组合：

1. 全屏极光 Canvas 背景（青色、蓝色、绿色 soft blob）。
2. 半透明线性渐变填充（`GlassTone`: Regular / Strong / Soft / Field）。
3. 1dp 线性渐变高光边框。
4. 左上径向高光、右下色调折射、顶部纵向反光。
5. 带色调的柔和阴影。

普通面板用 `glassSurface`；可点击的胶囊、选中 Tab 和主按钮用 `liquidGlassSurface`。

### 3.2 设计令牌

- 圆角：卡片 `CardCornerRadius = 16.dp`，按钮/输入框 `MediumCornerRadius = 12.dp`，`AppShapes` 从 8/10/12/16/20dp 逐级递增。
- 间距：4 / 8 / 12 / 16 / 20 / 24 / 32dp。
- 尺寸与阴影：`CardElevation = 10.dp`、`RowArtworkSize = 60.dp`、`GridMinCellWidth = 112.dp`，供悬浮卡片、列表缩略图和自适应网格复用。
- 强调色：青绿 `#0E9B8A` → 蓝 `#1E86D8` → 深蓝 `#3567DE`（亮色）；暗色使用对应提亮变体。
- 语义色：阅读进度、想读、已归档等状态色通过 `statusColors()` 按亮暗模式切换。

### 3.3 液态动效

- `rememberLiquidFlow(durationMillis, current, onCommit)`：
  - 前 50%：水滴从旧位置移动到中点。
  - 中点：调用 `onCommit(to)` 切换选中状态。
  - 后 50%：水滴到达并稳定到新目标。
  - 外部 `current` 变为既非 `from` 也非 `to` 时取消进行中的流动。
- 当前时长：底部 Tab 流动 384ms，分段控件流动 300ms。
- 加号展开：
  - 圆环 `LiquidRingBackdrop(innerRadius = plusRadius + innerGap, outerRadius = ringOuter)` 使用 `EvenOdd` 中空路径，固定 `accent = 0`，不含主题色。
  - 中心加号圆盘 `LiquidDiscBackdrop(radius = plusRadius, accent = highlight)`，`highlight = liquidSmooth(0.04, 0.6, settle)` 控制从普通玻璃渐入强调色；加号图标同时从 `onSurface` 插值到 `onAccent`。
  - 弹簧参数 `dampingRatio = 0.55`；展开 stiffness 90，收起 stiffness 120。
  - 加号半径由 26dp 收缩到 22dp；图标旋转 `clamp(progress, 0, 1.05) * 45°`，缩放 `plusRadius / 26f`。
  - 圆环外沿在底栏玻璃上以 `clipPath(hole, ClipOp.Difference)` 挖孔，孔半径 `(ringOuterTarget + outerGap) * holeReveal`，与圆环外沿保留 3dp 弧形缝隙。
  - 扫码/搜索/助手按钮位于圆环中半径，位移 `ringMid * clamp(progress, 0, 1.08)`，透明度由 `liquidSmooth(0.02, 0.24, settle)` 渐入，缩放 `0.35 + 0.65 * actionTravel`；按钮默认清澈玻璃，仅按下时 120ms 渐入强调色，且不显示涟漪；仅展开时可点击，点击后先收起再执行。
- 底部栏布局：
  - 关闭时首页、图书、加号、我的四入口等间距。
  - 展开时首页/图书靠左边缘、我的靠右边缘，加号移动到图书与我的正中间；圆环外半径 `ringInner + 38dp` 并受图书/我的之间可用空间限制（保留 `outerGap + ringToTabGap` 间隙）。
  - `screenWidthDp < 360` 时减小外部水平 padding。
  - 圆环展开时底栏额外上移 `QuickActionLift = 22dp`。

### 3.4 卡片到整页 morph

- `CardMorphOrigin` 包含 `bookId`、root 坐标 `bounds`、圆角、布局类型、卡片数据及可选状态。
- `CardMorphPhase`：`None → Entering → Open → Leaving → None`。
- `CardMorphContainer` 以单一进度值控制：
  - 矩形位置、宽高、圆角；
  - 详情内容缩放、位移和裁剪；
  - 背景副本裁剪尺寸（背景不随内容缩放，保证动画过程中与外部真实背景对齐）；
  - 原卡片复刻层在开始阶段淡出。
- `NavDisplay` 在 morph 期间让两个场景保持不动（0.999 alpha 占位）；返回栈仍是导航唯一真相。
- `showBottomBar` 在 `morph.isAnimating` 时返回 false，避免底栏遮挡或改变 morph 可用高度。

### 3.5 页面切换

- 前进：新页面从右侧滑入整个宽度，旧页面向左退 1/4；动画 520ms，淡入淡出 340ms。
- 返回：前进动作镜像。
- Tab 切换：按 Tab 顺序决定滑入方向。
- 扫码页与批量扫码页：从底部垂直升起/下降，因为它是任务而不是横向页面。
- 长按菜单入口：菜单 260ms 级联入场（每个选项延迟 34ms，spring 缩放 0.58→1 并上滑 44dp）→ 高亮 110ms 并放大 4% → 立即提交 `onSelect` → 菜单 240ms 淡出；不再有水滴流出。
- 菜单打开的模型页采用扇形滑入：旧页 320ms 淡出并缩退到 0.94（底右角为轴），新页 320ms 淡入并在 880ms（最初 440ms 的 2 倍）内从底右角为轴、`rotationZ = 12°`、`translationX = 18% 宽度`、`translationY = 5% 高度`、`scale = 0.94 → 1` 滑入。
- 关闭助手：整层 750ms 淡出后再隐藏并清空会话 store。
- 语言切换：粒子从右向左消散、切换 Locale 后以 1.28 倍速沿原路径聚回，中间不渲染清晰的新页面帧。

### 3.6 列表与统计

- 顶部排序控件使用 `GlassSegmentedControl`，选中项尾部显示 18dp `KeyboardArrowUp/Down`，无障碍文案来自三语言字符串资源。
- 点击当前已选项触发 `onReselect`；点击其他字段先按液滴流动到中点再提交，切换字段使用该字段默认方向。
- 统计图表 `ChartSection`：
  - `rows.size > 6` 才折叠。
  - 折叠时按 `count` 降序取前 6，展开显示完整列表。
  - 展开状态用 `rememberSaveable(titleRes)` 保存。
  - 操作按钮显示“展开全部（N）”和“收起”。

### 3.7 排序的端到端链路

1. 后端 `backend/models/book.py` 的 `apply_book_sort(query, sort_by, sort_order=None)`：
   - `title`：默认升序，使用 `coalesce(nullif(title_cn, ""), title)`，并附加 `title` 作为稳定次级排序。
   - `created_at`：默认降序。
   - `book_series`：默认升序，关联书名并 `nulls_last`，次级按 `title`。
   - 其他：按 `id` 升降序兜底。
2. `backend/routers/book.py` 的普通列表、想读、已归档三个接口都传递 `sort_order`。
3. `backend/spec/openapi.yaml` 为三个接口增加 `sort_order` 枚举 `[asc, desc]`。
4. Android `BooksApi.kt` 为三个接口增加对应排序方向枚举和 `sortOrder` 查询参数。
5. `BookQuery.kt` 定义 `BookSortOrder` 和 `BookSort.defaultOrder`；`withSort` 处理“同字段切换方向 / 换字段回到默认方向”，`cleared()` 保留当前排序。
6. `BookRepository.kt` 把 `query.order` 映射为各接口枚举；`BookListViewModel.onSortChange` 更新状态并 `reload()`。
7. 测试：
   - `BookRepositoryQueryTest` 断言三个接口和 `sort_order` 传输值。
   - `BookListViewModelTest` 断言同字段切换、换字段恢复默认方向及实际请求参数。

---

## 4. 验证方式

- Android 构建与单测：

```bash
JAVA_HOME=/home/wenzhi/toolchain/jdk-21.0.12.1+1 ./android/gradlew \
  -p android assembleDebug testDebugUnitTest --console=plain
```

- 后端排序单测：

```bash
cd backend && pytest tests/test_book_sort.py -q
```

- 模拟器验证：
  - AVD `mylib36`，无窗口 + SwiftShader。
  - `wm density 540` 模拟约 320dp 宽视口。
  - 本地后端测试使用 `-PbaseUrl=http://10.0.2.2/my-library`。
  - 点击坐标用 `uiautomator dump` 获取真实 bounds，不直接按缩放后的截图估算。
  - 动画结束后的稳定帧截图验收；最后关闭模拟器、清理临时文件和恢复无 `-PbaseUrl` 的默认构建。

---

## 5. 经验与避坑

1. **先做系统，再做页面**：先冻结颜色、圆角、间距、材质和组件，逐屏替换才不会出现每页一套玻璃。
2. **动效要写成参数**：只有“像水滴”很难验收；应明确触发点、阶段划分、提交时机、融合半径、位移、旋转、时长、弹簧和取消条件。
3. **修复时防止回归**：后续 code review 修复曾覆盖之前已完成的固定栏和 3D 球隐藏交互；每次修复后要按历史需求逐条回归。
4. **窄屏必须实测**：`GlassSegmentedControl` 的文字与尾部图标要一起分配宽度，`weight(1f, fill = false)` + 较小水平 padding 可以避免截断。
5. **截图分辨率和点击坐标要分开看**：AVD 实际画面为 1080×1920，展示工具可能拉伸；点击前用 UI dump 获取 bounds。
6. **跨层功能要检查部署版本**：客户端正确发出参数不代表线上服务支持；排序问题最终定位在生产 OpenAPI 缺少 `sort_order`，需要部署新版后端。
7. **临时构建要还原**：本地验证后的 `-PbaseUrl` 构建不能作为最终产物，结束前必须重新默认构建并确认 `BuildConfig.BASE_URL` 恢复生产地址。
