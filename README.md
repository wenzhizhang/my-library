# My Library

个人图书管理系统，支持 ISBN 扫码入库、豆瓣数据自动填充、多维度统计与可视化。

---

## 功能

- **图书管理**: 全字段录入（35+ 字段），支持搜索、筛选、排序、分页、数据导出
- **ISBN 入库**: 输入 ISBN 自动查找（用户库 → 共享库 → 豆瓣/OpenLibrary），支持表单自动填充
- **共享数据库 (root.db)**: 作者/出版社/品牌/分类/系列/图书的公共参考数据跨用户共享，创建时自动同步
- **导出功能**: 支持 SQL / CSV / Excel / Markdown / JSON 五种格式，可按表选择导出范围
- **个性化背景图**: 用户可在「设置」中从背景图列表选择个人背景，仅对当前账号生效；背景图列表可在站点管理页修改
- **My Library 首页**: 访问 `/my-library` 进入欢迎首页，未登录可通过底部登录/注册面板登录或以游客身份浏览；支持 Liquid Glass / Classic 主题切换与顶部导航召唤助手
- **站点管理与监测**: 站长与管理员可在 `/my-library/admin` 查看访问统计、存储与系统状态，在线修改购买渠道、背景图、国籍、朝代、图书字段选项与站内项目等配置，并管理用户角色

---

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Python 3.12, FastAPI 0.104, SQLAlchemy 2.0, SQLite (shared root.db + per-user DBs) |
| 前端 | React 19, react-router-dom v7, recharts, axios |
| 反向代理 | Nginx (TLS 终端 + 静态文件 + API 代理) |
| 容器化 | Docker Compose |

---

## 快速开始

### 1. 环境要求

- Docker 24+ 及 Docker Compose v2
- 豆瓣 API Key（可选，用于 ISBN 自动填充）

### 2. 克隆仓库

```bash
git clone <repo-url>
cd my-library
```

### 3. 配置环境变量

```bash
# 豆瓣 API Key（可选，不设置则跳过豆瓣数据获取）
echo "DOUBAN_KEY=你的豆瓣API密钥" >> .env

# DeepSeek API Key（可选，用于 reindex 时生成图书摘要；不设置则用离线摘要）
echo "DEEPSEEK_API_KEY=你的DeepSeek API密钥" >> .env

# 站长账号用户名（可选，不设置时最早注册的账号自动成为站长）
echo "SITE_OWNER_USERNAME=admin" >> .env
```

### 4. 构建并启动

```bash
./build.sh up
```

访问 `http://localhost/my-library`。首次启动会下载 BGE embedding 模型到
`model-cache` volume；之后重建容器不会重复下载。

### 5. 创建用户

首次使用需注册账户：

```bash
curl -X POST http://localhost:8000/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username": "admin", "password": "your-password"}'
```

访问 `http://localhost/my-library` 进入欢迎首页，点击「登录」打开登录/注册面板（也可直接访问 `/my-library/login`），使用该账号登录。最早注册的账号（或 `SITE_OWNER_USERNAME` 指定的账号）会自动成为站长，可在导航菜单进入「管理」页面并设置其他管理员。

### 其他命令

```bash
./build.sh up --no-cache   # 强制全量重建
./build.sh push             # 构建并推送镜像到腾讯云 CCR（自动递增版本号）
./build.sh help             # 查看帮助
```

---

## 项目结构

```
my-library/
├── backend/                   # FastAPI 后端
│   ├── config/                # 热加载配置文件
│   │   ├── projects.json      # 项目列表
│   │   └── purchase_stores.json  # 购买渠道
│   ├── models/                # SQLAlchemy 模型
│   ├── routers/               # API 路由
│   │   ├── author.py          # 作者 CRUD
│   │   ├── book.py            # 图书 CRUD + 搜索/筛选
│   │   ├── publisher.py       # 出版社/品牌 CRUD
│   │   ├── category.py        # 分类 CRUD
│   │   ├── bookshelf.py       # 书架 CRUD
│   │   ├── series.py          # 系列 CRUD
│   │   ├── book_collection.py # 书单 CRUD
│   │   ├── reading_plan.py     # 阅读计划 CRUD
│   │   ├── isbn.py            # ISBN 查询 (用户库 → root.db → 豆瓣/OpenLibrary)
│   │   ├── export.py          # 数据导出 + 批量同步到 root.db
│   ├── services/              # 业务逻辑
│   │   └── sync_to_root.py    # root.db 同步服务（增量/全量）
│   ├── tests/                 # 后端测试 (pytest, 105 用例)
│   ├── main.py                # 应用入口
│   └── Dockerfile
├── frontend/                  # React 前端
│   ├── src/
│   │   ├── components/        # 页面组件
│   │   │   ├── Books.js       # 图书列表
│   │   │   ├── BookFormPage.js   # 图书创建/编辑
│   │   │   ├── BookDetails.js    # 图书详情
│   │   │   ├── Authors.js        # 作者列表+CRUD
│   │   │   ├── Publisher*.js     # 出版社
│   │   │   ├── Brand*.js         # 品牌
│   │   │   ├── Category*.js      # 分类
│   │   │   ├── Bookshelf*.js     # 书架
│   │   │   ├── Series*.js        # 系列
│   │   │   ├── BookCollection*.js # 书单
│   │   │   ├── ReadingPlan*.js     # 阅读计划
│   │   │   ├── StatsPage.js      # 统计看板
│   │   │   └── SearchableSelect.js # 可搜索下拉
│   │   ├── __tests__/            # 前端测试 (Jest, 40 用例)
│   │   └── AuthContext.js        # 认证上下文
│   └── Dockerfile
├── nginx/                     # Nginx 反向代理
│   ├── nginx.conf             # 主配置 (TLS + 站点)
│   ├── start.sh               # 启动脚本 (动态生成站点配置)
│   └── Dockerfile
├── docker-compose.yml         # 本地开发编排
├── docker-compose.prod.yml    # 生产环境编排
├── build.sh                   # 构建/部署脚本
└── .env                       # 环境变量 (豆瓣 Key 等)
```

---

## 配置

### 豆瓣 API

```bash
# .env 文件
DOUBAN_KEY=0ac44ae01...
```

设置后，在创建图书时输入 ISBN 并点击 **Lookup**，系统自动从豆瓣获取：
- 书名、作者、出版社、出版日期
- 页数、价格、装帧类型
- 豆瓣评分、封面图片、目录
- 内容简介、作者介绍
- 标签

### DeepSeek AI 摘要

`.env` 位于项目根目录（与 `docker-compose.yml` 同级）：
`/home/wenzhi/projects/my-library/.env`。

`DEEPSEEK_API_KEY` 设置后，执行 RAG reindex 时会调用 DeepSeek 官方 API
（`https://api.deepseek.com/chat/completions`）的 `deepseek-flash`
（DeepSeek V4.1 Flash），把 `introduction` 压缩成约 300-450 字的摘要，
再用摘要做 embedding。未设置 Key 时自动回退到离线抽取式摘要；设置 Key
但调用失败时保留空摘要，下次 reindex 只重试这些书。`introduction` 本身
不足 400 字符（`MIN_SUMMARY_INTRODUCTION_CHARS`）时不做摘要：这段文字
连同书名/作者/出版社等字段仍在 512 token 的 embedding 窗口内（400 就是留
给这些字段的余量），压缩只会丢信息，所以直接用完整文档做 embedding。
已有摘要不会被覆盖；单本创建/更新不会调用 LLM，避免请求被网络阻塞。

先用 20 本书试跑，只打印摘要和 token 用量，不写数据库：

```bash
docker compose exec backend python scripts/summarize_sample.py --limit 20
```

注意：如果先用未设置 Key 的方式 reindex，会写入离线摘要；之后设置 Key
时，批量 reindex 仍会保留旧摘要，需要先清空 `books.summary`。单本书可以
用下面的 API 加 `?force=true` 直接重新生成。

单独生成一本书的摘要（不需要跑完整 reindex）：

```http
POST /api/rag/summarize/{book_id}
Authorization: Bearer <token>
```

默认已有摘要会原样返回；需要重新生成时加 `?force=true`：

```bash
curl -X POST "http://localhost:8000/api/rag/summarize/123?force=true" \
  -H "Authorization: Bearer <token>"
```

返回：

```json
{
  "book_id": 123,
  "summary": "...",
  "source": "deepseek",
  "updated": true
}
```

`source` 可能是 `existing`（已有摘要）、`local`（未配置 Key，离线摘要）或
`deepseek`。简介为空、或简介短于 400 字符（默认不摘要）返回 400，此时可加
`?force=true` 强制生成；书不存在返回 404；配置了 Key 但调用失败返回 502，
并保留原摘要。这个接口只写 `books.summary`，不会自动更新向量/FTS；
需要再跑一次 reindex 才会让 RAG 索引使用新摘要。

### 内容生成（RAG 问答）

```http
POST /api/rag/answer
Content-Type: application/json

{"query": "沙陀往事讲了什么", "top_k": 5}

# 多轮：追问会用对话历史改写成独立查询再检索
{"query": "作者是谁", "top_k": 5,
 "history": [{"role": "user", "content": "沙陀往事讲了什么"},
             {"role": "assistant", "content": "它讲沙陀人的历史。"}]}
```

只根据**你自己的书库**回答，不做通用问答：

- **书名直通**：查询里点名某本书（如「沙陀往事」）时，只用那一本，向量层完全不参与；
- **意图解析**：每次提问先用 Flash 判断意图与实体（作者 / 系列 / 书名 / 主题），作者题按 `book_authors` 取全部著作、系列题按 `book_series` 取全部书目，不再依赖书名是否恰好含关键词；解析失败自动回退到关键词启发式；
- **信号门控**：先取 FTS 命中里 BM25 ≥ 最优 50% 的书，再用余弦 ≥ 0.58 的向量命中补足（书讲某个主题时未必出现原词），最多 5 本；
- **多轮**：带 `history` 时先用一次 Flash 调用把追问改写成独立查询（改写失败自动回退原问题），回答 prompt 里也带上最近几轮；
- **强制引用**：模型必须在回答末尾用 `[book_id=编号]` 标注来源，且**每个**编号都必须属于候选集，否则整条回答作废；比较多本书时必须分别引用；
- **不硬答**：候选为空、模型回 `NONE`、或引用不合法时返回 `no_answer: true` 和空 `sources`。

```json
{"query": "...", "answer": "...", "sources": [{"book_id": 2300, "title_cn": "沙陀往事", "authors": ["..."]}], "no_answer": false}
```

需要 `DEEPSEEK_API_KEY`（`deepseek-flash`），未配置或调用失败返回 503。
相比 `/api/rag/search`（面向列表、优先召回），这个接口面向回答、优先精确，
一次调用约 1-2 秒。

量化评估（70 条 golden，当前基线：候选召回 1.000、无答案判定 1.000、非法引用 0、引用覆盖 1.000、逐条 claim 支持率 0.884、平均 2.04s，其中约 0.7s 是意图解析的额外调用）：

```bash
# 只跑确定性的门控评估，不花 API 调用
docker compose exec backend python scripts/eval_answer.py --db /app/data/<uuid>.db
# 加上真实回答质量（20 次 Flash 调用，约 30 秒）
docker compose exec backend python scripts/eval_answer.py --db /app/data/<uuid>.db --live

# 把本次结果落盘（默认 /app/data/reports/answer-<时间>.json，数据卷内持久化）
docker compose exec backend python scripts/eval_answer.py --db /app/data/<uuid>.db --live --judge --json
# 与上次报告对比，打印每个指标的 delta
docker compose exec backend python scripts/eval_answer.py --db /app/data/<uuid>.db --live --judge   --compare /app/data/reports/answer-<上次时间>.json
# 检索侧同样支持
docker compose exec backend python scripts/eval_rag.py --db /app/data/<uuid>.db --json
```

报告包含 `kind / created_at / stats / rows / 参数`（db、golden、live、judge 等）；
在宿主机直接跑时默认写到 `backend/scripts/reports/`（已 gitignore），可用 `EVAL_REPORT_DIR` 覆盖。

### 前端助手

助手默认隐藏。点击顶部导航栏的狐狸图标召唤，召唤后小狐狸形象常驻页面且可拖动；未登录时使用演示库（只读），登录后使用自己的书库，录入/修改需要登录；一次可以输入多条 ISBN，助手会逐本生成草稿确认：

- 回答下方以列表列出相关图书（封面缩略图 + 书名 + 作者），每本一行，点击跳到图书详情页；
- 版本很多的书（如红楼梦）可以继续追问「还有么 / 还有更多么 / 再来几种」，助手会按候选池追加下一批，不重复已展示的书；
- 每本书右侧的引用按钮可以把该书带进下一个问题（如「这本书是哪年出版的」），回答基于这一本、并带上完整出版信息（出版日期、出版社、ISBN、页数、装帧等），不再重复展示图书列表；问「这本书的作者还有哪些作品」时会自动扩展为该作者的全部著作并列出图书条目，已展示过的书不会重复出现（问书本身或「这本书是谁写的」时则不重复列表）；引用以标签形式显示在输入框上方，可随时取消；
- 支持追问：前端把对话历史随请求传给 `/api/rag/answer`，由后端取最近 8 轮改写成独立检索查询，响应里的 `rewritten_query` 会以小字提示；
- 未找到时显示本地化提示；失败/未找到的轮次不会进入下一轮上下文；
- 点击示例问题只填入输入框，不会直接发请求；
- 闲置 1 分钟（对话框打开时指没有输入，关闭时指没有点击助手形象）会切换成睡觉的小狐狸，睡 1 分钟再醒来，如此循环；任何输入或点击都会立刻唤醒；
- 支持统计问答：藏书总量、阅读状态、作者/出版社排行、分类/装帧/语言/评分分布、每月/每年入库、购书花费、均价等，回答附小表格；
- 助手会感知当前详情页（图书 / 作者 / 出版社 / 系列 / 品牌），可直接问「介绍一下这本书」「介绍一下这个作者」；在图书详情页说「修改这本书」也会以当前书为目标；
- 支持按 ISBN 录入新书：助手会查豆瓣/当当元数据（缺失时按书名+作者回退），在对话里生成可编辑草稿，确认后写入；ISBN 已存在时可选择更新 / 新增 / 放弃，封面会下载转存；也支持用“修改《书名》的出版社”这类指令编辑已有图书，修改只写变更字段并展示 diff，还可用“用元数据补全”补齐缺失字段；
- 主形象与对话面板均可拖动（面板可拖动标题栏等非消息空白区域，消息区保持滚动）；打开面板时隐藏主形象、面板内显示头像，关闭面板后主形象恢复显示；
- 「休息」会反激活助手并隐藏形象，需再次点击顶部导航栏的狐狸图标才能重新召唤（当前页面会话中的对话与草稿保留）；「新对话」清空上下文；「×」只收起面板；登录/注册页不显示助手；
- 未配置模型的账户会看到明确的错误提示；
- 移动端自动变成底部抽屉，`prefers-reduced-motion` 下关闭动画。

组件：`frontend/src/components/Assistant.js`（样式 `Assistant.css`，拖动逻辑 `hooks/useDraggable.js`），在 `MyLibrary.js` 挂载，由顶部导航栏召唤按钮（`Header.js`）控制激活；
文案在 `i18n/{zh-CN,zh-TW,en}.json` 的 `assistant.*` 下。

### 增量 Reindex


新书加入后只需要跑增量，不必重建整个书库：

```http
POST /api/rag/reindex?incremental=true
Authorization: Bearer <token>
```

增量模式只处理：

- 没有向量或 FTS 记录的书
- 新书（`sync_book` 会把它标记为待生成摘要）
- 通过摘要 API 更新过摘要的书
- 上次摘要生成失败、仍待重试的书

已索引且摘要未变的旧书会跳过。旧书库里本来就没有摘要的书不会在增量时
被重新处理；需要补旧摘要时仍跑一次全量 `POST /api/rag/reindex`。首次部署
这套状态表时，已同时存在向量和 FTS 的旧书会自动标记为已完成，所以第一次
增量也不会全量重建。

进度仍通过 `GET /api/rag/status` 查看，`reindex_total` 是本次待处理的书数。

完整的数据结构、设计决策与意图见 [`RAG_DESIGN.md`](RAG_DESIGN.md)。

### RAG 召回评测

仓库自带一个可扩充的 golden set：`backend/scripts/rag_golden.jsonl`（当前 61 条：标题/主题/作者/系列/版本/英文/对比等），当前基线 Recall@10 0.969、Hit@10 1.000、MRR 0.822、nDCG@10 0.822。
每行一条 query，`relevant` 写期望命中的书名（可选 `author`）：

```json
{"query": "甘道夫出自哪本书？", "relevant": [{"title": "霍比特人"}, {"title": "魔戒"}]}
```

运行评测：

```bash
docker compose exec backend python scripts/eval_rag.py \
  --db /app/data/<用户 uuid>.db \
  --top-k 10 \
  --alpha 0.5
```

脚本输出每条 query 的 Recall@K、Hit@K、MRR、nDCG，以及整体均值。
加 `--show-results` 可查看实际返回的书名；`--json` 落盘、`--compare` 对比历史报告。
`/search` 现在也会解析作者/系列实体（`book_authors` / `book_series`）并置顶，
此前 4 条作者/系列未命中已全部回收；剩余 partial recall 来自多期望书目里个别排到 10 名外。

### 服务端配置

`backend/config/*.json` 是随镜像发布的默认配置。站长与管理员可在管理页（`/my-library/admin` →「服务配置」）直接修改并保存，修改会原子写入 `$DATA_DIR/config/<文件名>` 并立即生效，无需重启或重建容器；点击「恢复默认」会删除对应覆盖文件。可用 `SITE_OWNER_USERNAME` 指定站长账号，未设置时最早注册的账号为站长；仅站长可调整用户角色。

### ISBN 查询源

系统按以下顺序查询 ISBN 信息：

1. **豆瓣 API** (`DOUBAN_KEY` 必需)
2. **Open Library** (免费，无需 Key)
3. **Google Books** (`GOOGLE_BOOKS_API_KEY` 可选)

---

## API 概览

| 前缀 | 说明 |
|---|---|
| `/api/auth` | 注册、登录、Token 刷新 |
| `/api/books` | 图书 CRUD、搜索 (`?q=`)、购买日期筛选 |
| `/api/authors` | 作者 CRUD、搜索、国籍/朝代列表 |
| `/api/publishers` | 出版社 CRUD、搜索 |
| `/api/brands` | 品牌 CRUD、搜索 |
| `/api/categories` | 分类 CRUD（支持父子层级）、搜索 |
| `/api/bookshelves` | 书架 CRUD、搜索 |
| `/api/series` | 系列 CRUD、搜索 |
| `/api/reading-plans` | 阅读计划 CRUD、搜索、图书关联、进度计算 |
| `/api/book-collections` | 书单 CRUD、搜索 |
| `/api/export/` | 数据导出 (SQL/CSV/Excel/Markdown/JSON) |
| `/api/export/sync-to-root` | 批量同步到共享 root.db (支持增量/全量) |
| `/api/isbn/{isbn}` | ISBN 查询 (用户库 → root.db → 豆瓣 → OpenLibrary) |
| `/api/rag` | 混合搜索、reindex、单本摘要生成 |
| `/api/config` | 购买渠道、图书字段选项等公开配置 |
| `/api/admin` | 站长/管理员配置管理、数据监测与用户角色管理 |
完整 API 文档见 `backend/spec/openapi.yaml`。

---

## 测试

```bash
# 后端测试 (207 用例)
cd backend && python3 -m pytest tests/ -v

# 前端测试 (40 用例)
cd frontend && npx react-scripts test --watchAll=false
```

---

## 生产部署

### 1. 确保 `.env` 配置正确

```bash
# .env
DOUBAN_KEY=你的密钥
SERVER_IP=你的服务器IP
```

### 2. 构建并推送镜像

```bash
./build.sh push
```

### 3. 在服务器上拉取并启动

```bash
docker compose -f docker-compose.prod.yml up -d
```

### 4. TLS 证书
- **用户数据库**: 每个用户独立的 SQLite 文件 (`{uuid}.db`)，存放在 `backend/data/`
- **共享数据库**: `root.db` 存储公共参考数据（作者、出版社等），跨用户共享，创建/更新时自动同步
- **认证数据库**: `auth.db` 存储用户账号和 JWT 凭证
- 所有数据库通过 Docker Volume `my-library-data` 持久化
## 数据存储

- 每个用户使用独立的 SQLite 数据库文件，存放在 `backend/data/` 目录
- 数据库通过 Docker Volume `my-library-data` 持久化
- 配置文件通过 Volume 挂载，支持热更新
