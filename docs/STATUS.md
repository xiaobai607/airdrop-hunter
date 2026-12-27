# DropPilot 当前状态

最后更新：2026-12-27。本文是项目当前状态的唯一口径；历史需求与进度台账已归档到 `docs/archive/`，与本文冲突时以本文为准。

## 产品一句话

DropPilot 是 Android 钱包与记账工具：首页行情看板与快捷入口、微社区广场、公开钱包活动跟踪、Gas 成本与已实现收益记账、项目与任务管理。个人钱包、账本、盈亏默认只留在本地；非托管，不收集助记词/私钥，不替用户签名。

## 当前决策（2026-12-27）

- **平台空投发现列表已删除，空投导航保留。** APP 去掉空投库/空投活动入口与页面，底部 tab 改为「社区」直接打开微社区广场；首页保留「空投导航」官方网站目录，点击用内置浏览器打开（可连接钱包、签名经钱包确认）；后端下线空投发现接口（`/api/airdrop-campaigns`、`/api/airdrops/hub/*`、`/api/airdrops`、`/api/airdrops/discovery/*`、`/api/sources`）；每日平台同步 workflow 已删除并停用。
- **链上费用自动入账。** 已保存/已连接钱包每 8 小时同步一次链上交易，近 30 天内由钱包支付的已确认交易费用自动生成待确认账单（按链+地址+txHash 去重），用户在记账中心确认归属项目。EVM 历史查询优先 Etherscan（需后端配置免费 `ETHERSCAN_API_KEY` 覆盖 ETH/BNB/Polygon/Arbitrum/Optimism/Base/Avalanche）；未配置时用 Routescan 免 key 覆盖 Ethereum/Avalanche，其余 EVM 链标注不可用。TRON/Solana/Bitcoin 走各自公开接口。
- 存量空投数据表未删（无破坏性迁移），相关 service 代码保留但接口不再注册。
- 注册/登录、私有云恢复、聊天、群组、私信不在当前版本范围。
- 零成本数据源：不使用付费 API、付费抓取或付费代理。

## 线上状态

- 后端：Render 免费服务 `airdrop-hunter`，地址 `https://airdrop-hunter-z6qn.onrender.com`，无活动会休眠，唤醒可能延迟 50 秒以上。
- 健康检查 `GET /health/ready`；数据库 schema 版本 `0026_discovery_observations`。
- Android 默认 API 地址即线上域名，版本 0.12.0（versionCode 13），UI 为墨色+深墨绿改版。

## 仓库结构

- `android/`：Kotlin + Jetpack Compose，单模块，Room、Retrofit、WorkManager、Reown 钱包连接。
- `backend/`：Python FastAPI，`app/api/` 与 `app/routers/` 接口，`app/services/` 社区快照/备份等，`app/models/` SQLAlchemy 模型，Alembic 迁移到 `0026`。
- `database/`：PostgreSQL 说明。本地用 Docker Compose 起库，部署在 Render。
- `docs/`：本文（当前状态）、`DEVELOPMENT.md`（开发与迁移规则）、`archive/`（历史台账）。
- `.github/workflows/`：见下。

## GitHub 工作流

| 工作流 | 触发 | 状态 |
| --- | --- | --- |
| Android debug build and backend tests | push/PR 按路径、手动 | 编译与测试 |
| Android layout screenshots | 手动 | 模拟器截图验收布局 |
| Publish community static snapshots | 手动 | 已禁用（曾每 5 分钟空跑） |
| PostgreSQL backup and restore drill | 手动 | 按需 |
| Production deployment readiness | 手动 | 社区 CDN 未配置前不定时 |

## 已知限制与待办

- Render 免费实例休眠冷启动慢；Render 自动部署未生效，后端改动需手动部署并核对提交。
- Android 本机构建需 JDK 17 + Android SDK；CI 在 push/PR 按路径运行后端/Android 测试，debug APK 由手动工作流触发。
- 社区快照 CDN 未配置，相关功能代码在但未启用生产发布；微社区项目数据仍以「暂无数据」为主。
- 后续优先级：真机验收新版、发布包签名与分发方式确定。
