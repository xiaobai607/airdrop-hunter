# DropPilot

DropPilot（Airdrop Hunter）是 Android 空投发现与管理 App：空投库直接上架 Binance、OKX、KuCoin、Bybit 等平台公开的项目/活动和 DefiLlama 无代币协议线索，每条标注来源平台与「未核实」，链接回平台原文，不承诺奖励。同时管理项目、任务、公开钱包活动、Gas 成本与已实现收益。

**当前状态、线上地址、数据源与工作流说明见 [docs/STATUS.md](docs/STATUS.md)**，那是项目状态的唯一口径。历史需求与进度台账在 `docs/archive/`，仅作参考。

## 产品边界

- 平台项目直接上架，不做空投验证；只保留最低安全线：官方域名白名单 + HTTPS、丢弃明显钓鱼信号、交易所活动超过 90 天不上架、按链接去重。
- 零成本数据源，不使用付费 API、付费抓取或付费代理。CoinGecko、GitHub Raw、DexScreener 为可选线索源，不直接上架。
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

健康检查：`GET /health/ready`。改数据库迁移前先看 [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md)；数据管线细节见 [backend/AIRDROP_HUB.md](backend/AIRDROP_HUB.md)。

## 配置与密钥

后端环境变量：`DATABASE_URL`（PostgreSQL）、`JWT_SECRET_KEY`（服务端签名），可选发现源配置见 `backend/.env.example`。密钥只放部署环境或 GitHub Actions secrets，永不提交到仓库，APK 内不含服务商密钥。
