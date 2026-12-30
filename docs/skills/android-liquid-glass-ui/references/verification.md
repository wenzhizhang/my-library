# 验证与避坑清单

## 1. 构建与单测

### Android

```bash
JAVA_HOME=/home/wenzhi/toolchain/jdk-21.0.12.1+1 ./android/gradlew \
  -p android assembleDebug testDebugUnitTest --console=plain
```

要求：

- 最终产物必须是不带 `-PbaseUrl` 的默认 debug 构建。
- 检查生成文件确认默认地址已恢复：

```bash
grep BASE_URL android/app/build/generated/source/buildConfig/debug/top/dingfengbo/mylibrary/BuildConfig.java
```

期望值为生产地址 `https://dingfengbo.top/my-library`。

### 后端

```bash
cd backend && pytest tests/test_book_sort.py -q
```

涉及接口契约、排序、分页、筛选等改动时运行相应测试。

---

## 2. MockWebServer 单测关注点

文件：

- `android/app/src/test/java/top/dingfengbo/mylibrary/data/BookRepositoryQueryTest.kt`
- `android/app/src/test/java/top/dingfengbo/mylibrary/ui/books/BookListViewModelTest.kt`

至少覆盖：

- 实际请求路径（普通列表 / wishlist / archived）。
- `page`、`limit`、`sort_by`、`sort_order` 的精确值。
- 空白筛选项不发送空参数。
- 同字段重复点击切换升降序。
- 切换字段恢复到该字段默认方向。
- 作用域切换时丢弃旧搜索和无效筛选；在防抖窗口内切换作用域不会发出过期搜索请求。
- 首屏失败展示错误且无残留 loading。
- 响应缺少 books 数组时按空页处理。

---

## 3. 模拟器验证流程

### 3.1 启动模拟器

```bash
/home/wenzhi/Android/Sdk/emulator/emulator -avd mylib36 \
  -no-window -no-audio -gpu swiftshader_indirect -no-boot-anim -no-snapshot-save
```

等待启动：

```bash
ADB=/home/wenzhi/Android/Sdk/platform-tools/adb
$ADB wait-for-device
until [ "$($ADB shell getprop sys.boot_completed | tr -d '\r')" = "1" ]; do sleep 2; done
```

### 3.2 窄屏密度

```bash
$ADB shell wm density 540
```

用于模拟约 320dp 宽的紧凑视口，检查：

- 顶部三个排序按钮文字完整，不换行、不截断。
- 选中项尾部箭头不挤压文字。
- 底部栏展开时完整圆环与首页/图书/我的、扫码/搜索/助手按钮不重叠、不粘连。
- 表单、统计、弹窗在窄屏下不溢出。

### 3.3 本地后端构建

仅用于调试：

```bash
JAVA_HOME=/home/wenzhi/toolchain/jdk-21.0.12.1+1 ./android/gradlew \
  -p android assembleDebug -PbaseUrl=http://10.0.2.2/my-library --console=plain
```

安装并启动：

```bash
$ADB install -r android/app/build/outputs/apk/debug/app-debug.apk
$ADB shell am start -n top.dingfengbo.mylibrary/.MainActivity
```

### 3.4 正确获取点击坐标

AVD 物理画面可能是 1080×1920，但截图在展示时可能被缩放。不要按被拉伸的截图估算点击坐标，应先 dump UI：

```bash
$ADB shell uiautomator dump /sdcard/window.xml >/dev/null
$ADB shell cat /sdcard/window.xml
```

根据 `bounds` 计算中心点，例如 `[336,1528][498,1690]` 的中心为 `(417, 1609)`。

### 3.5 截图验收

- 等待动画完全结束再截图。
- 不要用 liquid flow 中间帧判断文字截断或布局重叠。
- 排序标记需检查：
  - 选中项才有箭头；
  - 升序是 `^`，降序是向下折线；
  - 换字段后恢复该字段默认方向。
- 排序真正改变顺序需要配合支持 `sort_order` 的后端；只验证箭头变化不够。

---

## 4. 本地后端注意点

### 4.1 `root_path` 与 307 重定向

临时直接启动 uvicorn 且带 `root_path=/my-library` 时，带斜杠重定向的 `Location` 可能携带前缀，导致模拟器访问 404。可选处理方式：

- 通过本机 nginx 的 `/my-library` 路径访问；或
- 在 `10.0.2.2:8002` 启动一层临时代理：
  - 剥离请求路径前缀；
  - 转发到实际 uvicorn 端口；
  - 设置 `Host: 10.0.2.2:8002`；
  - 设置 `X-Forwarded-Proto: http`。

验证完成后停止临时代理并删除脚本。

### 4.2 验证服务端契约

排序等新增参数必须检查：

```bash
curl -s https://dingfengbo.top/my-library/openapi.json
```

确认目标接口参数包含 `sort_order`。同时检查本机 Docker 容器是否是旧镜像：

```bash
docker ps --format '{{.Names}} {{.Status}}'
```

如果线上或本地 Docker 仍是旧版本，客户端发送 `sort_order` 会被忽略，需要重新构建/部署后端。不要在未授权时操作线上或共享 Docker 服务。

---

## 5. 临时环境清理

结束前必须：

1. 停止模拟器后台任务，确认没有残留 `emulator` / `qemu-system` 进程。
2. 停止临时后端和代理进程。
3. 删除临时截图和临时脚本，不删除已有的 `/tmp/mylib-shots` 等用户文件。
4. 重新运行不带 `-PbaseUrl` 的 `assembleDebug testDebugUnitTest`。
5. 检查 `BuildConfig.BASE_URL` 已恢复生产地址。
6. 确认没有未预期的提交；是否 commit/push 以用户明确指令为准。

---

## 6. 回归检查清单

每次修改 Liquid Glass 界面后逐条确认：

- [ ] 亮色主题文字可读，玻璃卡片有足够对比度。
- [ ] 暗色主题玻璃填充、文字和状态色正常。
- [ ] 320dp 宽度无截断、无图标粘连、无按钮重叠。
- [ ] 底部栏关闭态四入口间距一致；展开态首页/图书靠左、我的靠右、加号位于图书与我的中点，圆环外侧与底栏玻璃切口保留缝隙。
- [ ] 加号展开/收起时完整圆环生长、加号圆盘高亮、图标旋转缩放正常；扫码/搜索/助手从加号沿圆环中半径弹出；仅展开后可点击，按下才高亮且无灰色涟漪。
- [ ] 切换 Tab 时 `LiquidFlowBackdrop` 先到中点，再提交页面切换；未完成的流动可取消。
- [ ] 卡片进入详情页从原格长成整页；返回缩回原卡片；底部栏在 morph 期间隐藏。
- [ ] 返回后原列表位置和状态未丢失。
- [ ] 顶部排序按钮：同字段切换方向、换字段恢复默认方向、尾部箭头同步、无障碍描述正确。
- [ ] 统计图表超过 6 项折叠前 6、可展开完整列表、可收起、状态保存。
- [ ] 游客首页显示 200dp 居中登录按钮，背景默认为配置默认（背景 8 / 绿图），点击弹出底部登录面板；登录失败/过期提示正常；登出后不残留上一账号背景图。
- [ ] 首页欢迎视频静音循环播放、边缘羽化融入页面，切后台暂停、回前台恢复；登录后不显示登录按钮与多余的打开书库按钮。
- [ ] 长按图书菜单选项级联入场；选中高亮 110ms 后立即切页，模型页扇形滑入；助手关闭整层 750ms 淡出。
- [ ] 登录/注册分段、图书排序按钮点击无灰色矩形涟漪，仅保留高亮。
- [ ] 批量扫码：新书直接保存，重复书弹出跳过/更新/新增，处理后可继续扫；`"录入 <isbn>"` 仅作为协议常量，不进入 UI 字符串。
- [ ] 之前已完成的交互需求没有被本次修复回退。
- [ ] 单元测试和相关后端测试全部通过。
- [ ] 默认构建已恢复，临时进程和文件已清理。
