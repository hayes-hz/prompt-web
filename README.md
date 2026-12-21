# 提示词学习平台 PromptLab（提示词学习平台-prompt-web）

[![License: MITNC-1.0](https://img.shields.io/badge/License-MITNC--1.0-red.svg)](https://github.com/the-shop/mitnc/blob/main/LICENSE)

**简介**：面向计算机学生的提示词学习平台 —— 四阶段课程体系（基础 / 进阶 / 高级 / 精通）+ 提示词多维度体检（本地规则引擎，离线可用）+ 结构化改写生成专业版提示词 + 可选的 AI 深度优化（接入自己的 OpenAI 兼容接口）+ 场景模板库。

## 访问地址
- 前端：http://localhost:9323
- 后端：http://localhost:9321

## 测试账号
| 账号 | 密码 | 角色 |
| --- | --- | --- |
| demo | 123456 | 学员（已预置基础篇学习进度与 5 条优化记录） |
| admin | 123456 | 管理员 |

## 功能清单
| 模块 | 说明 |
| --- | --- |
| 学习中心 | 24 节课（四阶段 × 6 节），每课含 Markdown 正文、优秀/反面示例、课后练习，支持标记完成 |
| 提示词优化器 | 8 维度评分（角色/任务/背景/输入/格式/约束/示例/思考），逐条改进建议可一键追加，本地生成结构化「专业版」 |
| AI 深度优化 | 使用学员自己在「设置」中配置的 Base URL + API Key + 模型，由后端代理调用（解决浏览器跨域，密钥不回显明文） |
| 模板库 | 12 条内置模板（代码开发 / 写作表达 / 数据分析 / 学习成长 / 前端创意）+ 学员自建模板，支持复制、去优化器使用 |
| 我的学习 | 学习进度、优化历史（含维度得分详情）、我的模板 |
| 首页概览 | 继续学习入口、完成度、近 7 日优化趋势、各阶段进度 |

## 技术栈
- 后端：Spring Boot 3.5.16 + Java 21 + MyBatis-Plus 3.5.12 + MySQL 8
- 前端：Vue 3.5 + Vite 6 + Element Plus 2.9（深色主题）+ Pinia + Vue Router（hash 模式）+ marked
- 本地规则引擎：`frontend/src/utils/promptEngine.js`（纯前端，不依赖大模型）

## 数据库
- 库名：`prompt_learning`，连接：`127.0.0.1:3306`，账号 / 密码：`root / root`
- 脚本位置：`backend/prompt_learning.sql`（建库建表 + 4 阶段 24 节课教程内容 + 12 条模板 + 演示账号与演示数据，可一键重建）

## 启动
1. 数据库：`mysql -uroot -proot < backend/prompt_learning.sql`
2. 后端：`cd backend` → `mvn spring-boot:run`（端口 9321）
3. 前端：`cd frontend` → `npm install` → `npm run dev`（端口 9323）
4. 直接演示：先启动后端，再双击 `frontend/dist/index.html`（构建产物已配置为 iife 单文件，可直接打开）

## 目录结构
```
提示词学习平台-prompt-web/
├─ backend/                          # Spring Boot 后端（9321）
│  ├─ prompt_learning.sql            # 建库建表 + 教程/模板/演示数据
│  └─ src/main/
│     ├─ java/com/rabbiter/prompt/
│     │  ├─ common/                  # Result / 全局异常 / 跨域
│     │  ├─ controller/              # Auth / Learn / Template / Optimize / Ai
│     │  ├─ service/ (+impl)         # 业务层，AiService 负责大模型代理
│     │  ├─ mapper/                  # MyBatis-Plus Mapper
│     │  └─ entity/                  # 与数据库表一一对应
│     └─ resources/application.yml   # 端口 / 数据源
└─ frontend/                         # Vue3 + Vite 前端（9323）
   ├─ dist/                          # 构建产物（可双击演示）
   └─ src/
      ├─ api/index.js                # 所有接口集中定义，按模块导出
      ├─ assets/                     # Storyset 插画（登录/注册）
      ├─ layout/AppLayout.vue        # 侧边导航 + 顶栏
      ├─ router/index.js             # 路由 + 登录守卫（放行 /login、/register）
      ├─ store/user.js               # Pinia：登录态 setLogin / logout
      ├─ styles/theme.css            # 深色科技感主题变量 + Element Plus 深色覆盖
      ├─ utils/                      # request / accounts / promptEngine（规则引擎）
      └─ views/                      # Login / Register / Home / LearnCenter / LessonDetail / Optimizer / Templates / Mine / Settings
```

## 接口约定
- 统一返回 `Result`：`code`（200 成功 / 400 业务失败 / 500 异常）、`msg`、`data`、`total`
- 注册接口角色由服务端写死为 2（学员），不信任前端传值
- AI 配置读取时 API Key 打码返回（`sk-1****abcd`），保存时若回传打码值则保持原值不变

> 说明：本项目为本地演示项目，账号密码明文存储；接入 AI 的 Key 保存在本地数据库，请勿在生产环境照搬该做法。