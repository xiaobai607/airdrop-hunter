# DropPilot

DropPilot 是 Android 钱包与记账工具：管理项目、任务、公开钱包活动、Gas 成本与已实现收益，并提供行情看板与微社区广场。平台空投发现列表已于 2026-12-27 按用户决定删除、每日同步已停；保留空投导航（官方网站目录+内置浏览器），连接钱包后定期链上查询交易费用并自动生成待确认账单。

**当前状态、线上地址、数据源与工作流说明见 [docs/STATUS.md](docs/STATUS.md)**，那是项目状态的唯一口径。历史需求与进度台账在 `docs/archive/`，仅作参考。

## 产品边界

- 不提供空投发现/平台活动列表；存量空投数据表保留但接口已下线。
- 个人钱包、账本、盈亏默认只留在本地；非托管，永不收集助记词/私钥，不替用户签名。
- 注册/登录、云端恢复、聊天社交不在当前版本范围。

## 仓库结构

- `android/`：Kotlin + Jetpack Compose Android App。
- `backend/`：FastAPI 服务、SQLAlchemy 模型、Alembic 迁移。
- `database/`：PostgreSQL 说明。
- `docs/`：当前状态、开发规则、历史归档。
- `.github/workflows/`：CI 与定时同步。

## 快速开始

### Android

需要 JDK 17 和 Android SDK，在 `android/` 下：

```bash
gradle :app:testDebugUnitTest :app:assembleDebug
```

默认 API 地址为线上服务 `https://airdrop-hunter-z6qn.onrender.com`。

### Backend

需要 Python 3.11+ 和 PostgreSQL：

```bash
cd backend
python -m venv .venv
source .venv/bin/activate
pip install -e ".[dev]"
alembic upgrade head
pytest
uvicorn app.main:app --reload
```

健康检查：`GET /health/ready`。改数据库迁移前先看 [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md)。

## 配置与密钥

后端环境变量：`DATABASE_URL`（PostgreSQL）、`JWT_SECRET_KEY`（服务端签名），其余见 `backend/.env.example`。密钥只放部署环境或 GitHub Actions secrets，永不提交到仓库，APK 内不含服务商密钥。
