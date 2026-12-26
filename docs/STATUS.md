# DropPilot 当前状态

最后更新：2026-12-26。本文是项目当前状态的唯一口径；历史需求与进度台账已归档到 `docs/archive/`，与本文冲突时以本文为准。

## 产品一句话

DropPilot（Airdrop Hunter）是 Android 空投发现与管理 App：空投库直接上架各平台公开的项目/活动，标注来源平台与「未核实」，链接回平台原文；同时管理项目、任务、公开钱包活动、Gas 成本与已实现收益。

## 当前决策（2026-12-26）

- **不做空投验证，官方平台活动直接上架并标注未核实。** 只保留最低安全线：官方域名白名单 + HTTPS、丢弃明显钓鱼信号（助记词/私钥/连接钱包领取等）、交易所活动超过 90 天不上架、按链接去重。
- **剔除非活动型“潜在空投”假线索。** DefiLlama 无代币协议仅代表尚未发币，不代表存在空投活动；这类记录保留内部来源痕迹，但归档且不再出现在公开空投库。
- 每条标注来源平台和「未核实，以平台原文为准」，不承诺奖励、不伪造未知字段。
- 活动明确结束或结束时间已过时立即下架；某数据源成功完成有效同步后，其活动连续超过 7 天未再出现在该来源当前结果中则自动归档。来源同步失败、过期或空结果不会触发清理。
- 有发布日期时按 90 天规则过滤；来源未提供发布日期时保持未知，不因日期缺失单独拒绝安全活动。
- 个人钱包、账本、盈亏默认只留在本地；非托管，不收集助记词/私钥，不替用户签名。
- 零成本数据源：不使用付费 API、付费抓取或付费代理。

## 数据源（零 key，默认启用）

| 来源 | 内容 | 上架方式 |
| --- | --- | --- |
| Binance 公告 | 活动/Alpha/奖励类公告 | 直接上架 |
| OKX 公告 | 平台活动 | 直接上架 |
| KuCoin 活动 | 平台活动 | 直接上架 |
| Bybit 公告 | 平台活动 | 直接上架 |
| DefiLlama | 无代币协议（TVL > 100 万美元） | 潜在空投线索 |

CoinGecko（需 Demo key）、GitHub Raw（需人工审核记录）、DexScreener 为可选线索源，不直接上架。实现细节见 `backend/AIRDROP_HUB.md`。

## 线上状态（2026-12-26 验证）

- 后端：Render 免费服务 `airdrop-hunter`，地址 `https://airdrop-hunter-z6qn.onrender.com`，无活动会休眠，唤醒可能延迟 50 秒以上。
- 健康检查 `GET /health/ready` 正常，数据库 schema 版本 `0026_discovery_observations`。
- 上次统计空投库共 **83 条**，其中 DefiLlama 无代币协议线索 30 条；本次代码调整会在后端部署并完成下一轮同步后将这 30 条全部归档，公开目录不再展示。其余官方平台公告仍按「未核实」展示，不能视为已确认可领取空投。
- 每日同步：每天早上约 8 点（Asia/Shanghai）调用 `POST /api/airdrops/hub/refresh` 同步一轮；GitHub 定时工作流与 Muse 定时任务二选一执行，避免重复。刷新接口 5 分钟内重复调用返回 429。
- Android 默认 API 地址即线上域名，版本 0.10.0（versionCode 10）。

## 仓库结构

- `android/`：Kotlin + Jetpack Compose，单模块，Room、Retrofit、WorkManager、Reown 钱包连接。
- `backend/`：Python FastAPI，`app/api/` 与 `app/routers/` 接口，`app/services/` 发现/评分/快照/备份，Alembic 迁移到 `0026`。
- `database/`：PostgreSQL 说明。本地用 Docker Compose 起库，部署在 Render。
- `docs/`：本文（当前状态）、`DEVELOPMENT.md`（开发与迁移规则）、`archive/`（历史台账）。
- `.github/workflows/`：见下。

## GitHub 工作流

| 工作流 | 触发 | 状态 |
| --- | --- | --- |
| Android debug build and backend tests | 所有分支 push（含 main）、main 目标 PR、手动 | 已修复 main push 触发；工作流文件改动会触发 Android 与后端两套验证 |
| Sync configured airdrop source observations | 每天 08:00（北京时间） | 调用线上刷新接口同步 |
| Publish community static snapshots | 手动 | 已禁用定时（曾每 5 分钟空跑产生 3000+ 垃圾记录，2026-12-26 清理并禁用） |
| Live discovery source smoke test | 手动 | 按需 |
| PostgreSQL backup and restore drill | 手动 | 按需 |
| Production deployment readiness | 手动 | 社区 CDN 未配置前不定时 |

## 已知限制与待办

- Render 免费实例休眠冷启动慢；同步接口一轮约 3-5 分钟。
- Android 本机构建需 JDK 17 + Android SDK；CI 工作流在所有分支 push（含 main）和 main 目标 PR 上按路径运行后端/Android 测试，工作流文件本身改动会触发两套验证；debug APK 仍由 `android/BUILD_APK_NOW` 标记或手动工作流触发。
- 社区快照 CDN 未配置，相关功能代码在但未启用生产发布。
- 注册/登录、云端恢复、聊天社交不在当前版本范围。
- 后续优先级：真机验收空投库展示与链接跳转、验证来源失联下架与离线缓存刷新效果、发布包签名与分发方式确定。
