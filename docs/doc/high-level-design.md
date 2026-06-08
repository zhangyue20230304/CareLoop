# 伴岁 AI 老人端概要设计文档

## 1. 设计目标与范围

### 1.1 文档目标

本文档基于 `D:\hackson\doc\proposal.md` 生成，用于指导伴岁 AI 老人端移动 App MVP 的概要设计。文档重点说明系统模块划分、模块之间的关系、核心数据流、核心数据对象映射、AI 能力设计和异常兜底策略。

### 1.2 设计范围

本文档仅覆盖老人端 MVP：

- AI 陪伴形象展示。
- 拍照记录。
- 语音描述。
- 图片 + 语音合并理解。
- 一日日记生成与保存。
- 健康和生活提醒。
- 数据回看。
- 亲友卡通陪伴形象生成。
- 记忆卡片生成与保存。
- 老人隐私与删除管理。

### 1.3 不包含范围

本文档不包含：

- 亲友端完整功能。
- 社区端功能。
- 后台管理系统。
- 医疗诊断、治疗建议、处方建议、药量建议。
- 医疗设备或可穿戴设备接入。
- 半成品 App 导航重构。
- 详细 API 请求响应设计。

### 1.4 入口约束

系统继续复用半成品 App 已有入口，不新增底部五入口设定。概要设计使用通用入口描述：

- 现有拍照入口。
- 现有语音入口。
- 现有数据/记录入口。
- 现有形象/宠物入口。
- 现有时光/记忆入口。

## 2. 总体架构

### 2.1 架构分层

系统采用“移动端 App + 后端业务服务 + AI 服务”的三层架构。

| 层级 | 主要职责 |
| --- | --- |
| 移动端 App | 老人交互、拍照、录音、页面展示、提醒操作、删除和隐私操作 |
| 后端业务服务 | 记录管理、日记管理、提醒管理、数据统计、形象管理、记忆卡片管理、隐私控制 |
| AI 服务 | 图片识别、语音转写、多模态抽取、日记生成、提醒生成、亲友卡通形象生成、记忆卡片生成 |
| 数据存储 | 保存图片、音频、结构化记录、日记、提醒、统计、陪伴形象、记忆卡片和隐私设置 |

### 2.2 总体架构图

```mermaid
flowchart TB
  User["老人用户"]

  subgraph App["移动端 App"]
    UI["老人端交互模块"]
    Capture["媒体采集模块"]
    LocalReminder["提醒展示与操作"]
    ReviewUI["数据回看页面"]
    PrivacyUI["隐私与删除操作"]
  end

  subgraph Backend["后端业务服务"]
    RecordSvc["日常记录模块"]
    DiarySvc["一日日记模块"]
    ReminderSvc["提醒模块"]
    StatsSvc["数据回看模块"]
    AvatarSvc["陪伴形象模块"]
    MemorySvc["记忆卡片模块"]
    PrivacySvc["隐私与删除模块"]
    Orchestrator["AI 编排模块"]
  end

  subgraph AI["AI 服务"]
    Vision["图片识别"]
    ASR["语音转写"]
    Extract["多模态记录抽取"]
    DiaryAI["日记生成"]
    ReminderAI["生活提醒生成"]
    AvatarAI["亲友卡通形象生成"]
    MemoryAI["记忆卡片生成"]
    Safety["安全边界过滤"]
  end

  subgraph Storage["数据存储"]
    ObjectStore["图片/音频存储"]
    DataStore["业务数据存储"]
  end

  User --> UI
  UI --> Capture
  UI --> ReviewUI
  UI --> PrivacyUI
  Capture --> RecordSvc
  UI --> AvatarSvc
  UI --> MemorySvc
  LocalReminder --> ReminderSvc
  ReviewUI --> StatsSvc
  PrivacyUI --> PrivacySvc

  RecordSvc --> Orchestrator
  DiarySvc --> Orchestrator
  ReminderSvc --> Orchestrator
  AvatarSvc --> Orchestrator
  MemorySvc --> Orchestrator

  Orchestrator --> Vision
  Orchestrator --> ASR
  Orchestrator --> Extract
  Orchestrator --> DiaryAI
  Orchestrator --> ReminderAI
  Orchestrator --> AvatarAI
  Orchestrator --> MemoryAI
  Orchestrator --> Safety

  RecordSvc --> ObjectStore
  RecordSvc --> DataStore
  DiarySvc --> DataStore
  ReminderSvc --> DataStore
  StatsSvc --> DataStore
  AvatarSvc --> ObjectStore
  AvatarSvc --> DataStore
  MemorySvc --> ObjectStore
  MemorySvc --> DataStore
  PrivacySvc --> DataStore
```

## 3. 模块划分

### 3.1 模块职责表

| 模块 | 所属层级 | 职责 | 输入 | 输出 | 依赖 |
| --- | --- | --- | --- | --- | --- |
| 老人端交互模块 | 移动端 App | 承接半成品 App 现有入口，展示首页、陪伴形象、日记、统计、卡片详情 | 用户点击、页面状态 | 页面跳转、用户操作事件 | 媒体采集、提醒展示、后端服务 |
| 媒体采集模块 | 移动端 App | 调用相机、相册、录音，采集图片和语音 | 图片、音频 | 媒体文件、预览信息 | 日常记录、陪伴形象、记忆卡片模块 |
| AI 编排模块 | 后端业务服务 | 根据业务场景调用对应 AI 能力，并将结果返回业务模块 | 媒体、文本、场景类型 | AI 结构化结果 | AI 服务、安全边界过滤 |
| 日常记录模块 | 后端业务服务 | 管理 `DailyRecord`，保存图片语音与结构化记录 | 图片、音频、转写、抽取结果 | `DailyRecord` | AI 编排、数据存储 |
| 一日日记模块 | 后端业务服务 | 根据当天 `DailyRecord` 生成并维护 `DailyDiary` | `DailyRecord` 列表 | `DailyDiary` | AI 编排、数据存储 |
| 提醒模块 | 后端业务服务 | 根据记录生成生活提醒，处理完成、稍后、关闭状态 | `DailyRecord`、用户操作 | `Reminder` | AI 编排、安全边界、数据存储 |
| 数据回看模块 | 后端业务服务 | 聚合一日日记和阶段统计 | `DailyRecord`、`DailyDiary` | `LifeStats`、回看数据 | 数据存储 |
| 陪伴形象模块 | 后端业务服务 | 管理亲友卡通形象生成、保存、设置为当前陪伴形象 | 老照片、人物描述 | `CompanionAvatar` | AI 编排、数据存储 |
| 记忆卡片模块 | 后端业务服务 | 管理老照片记忆卡片生成、保存、查看、删除 | 老照片、回忆描述 | `MemoryCard` | AI 编排、数据存储 |
| 隐私与删除模块 | 后端业务服务 | 统一处理默认私密、关闭分享、删除记录、删除形象和记忆卡片 | 用户隐私操作 | 隐私状态、删除结果 | 数据存储 |
| 数据存储模块 | 数据存储 | 保存媒体文件和业务数据 | 图片、音频、业务对象 | 持久化数据 | 各业务模块 |

### 3.2 关键模块关系

- `DailyRecord` 是 MVP 的核心事实记录，承接日常图片、语音、转写和 AI 抽取结果。
- `DailyDiary` 由同一天的 `DailyRecord` 生成。
- `Reminder` 由 `DailyRecord` 中的生活事项、健康生活线索和待办事项生成。
- `LifeStats` 由一段时间内的 `DailyRecord` 和 `DailyDiary` 聚合生成。
- `CompanionAvatar` 和 `MemoryCard` 都使用“老照片 + 描述”输入，但由入口场景区分：
  - 现有形象/宠物入口进入 `CompanionAvatar` 生成流程。
  - 现有时光/记忆入口进入 `MemoryCard` 生成流程。
- AI 服务只负责识别、抽取、生成和安全过滤，不直接决定最终持久化。
- 后端业务服务负责保存、状态更新、隐私规则执行和对象关系维护。

## 4. 核心数据流

### 4.1 日常记录到一日日记

```mermaid
sequenceDiagram
  actor Elder as 老人
  participant App as 移动端 App
  participant Record as 日常记录模块
  participant AI as AI 编排模块
  participant Diary as 一日日记模块
  participant Store as 数据存储

  Elder->>App: 通过现有拍照入口拍照
  Elder->>App: 通过现有语音入口描述
  App->>Record: 提交图片和音频
  Record->>AI: 请求图片识别、语音转写、多模态抽取
  AI-->>Record: 返回结构化记录结果
  Record->>Store: 保存媒体和 DailyRecord
  Record->>Diary: 通知更新当天一日日记
  Diary->>AI: 请求生成 diaryText / healthSummary
  AI-->>Diary: 返回一日日记文本
  Diary->>Store: 保存 DailyDiary
  Diary-->>App: 返回今日一日日记
  App-->>Elder: 展示照片、语音文本和日记正文
```

### 4.2 生活提醒生成

```mermaid
sequenceDiagram
  participant Record as 日常记录模块
  participant Reminder as 提醒模块
  participant AI as AI 编排模块
  participant Safety as 安全边界过滤
  participant Store as 数据存储
  participant App as 移动端 App
  actor Elder as 老人

  Record->>Reminder: 提供 DailyRecord
  Reminder->>AI: 请求生成生活提醒候选
  AI->>Safety: 过滤医疗诊断、处方、药量建议
  Safety-->>AI: 返回合规生活建议
  AI-->>Reminder: 返回提醒内容
  Reminder->>Store: 保存 Reminder
  Reminder-->>App: 推送或返回提醒
  App-->>Elder: 展示提醒
  Elder->>App: 已完成 / 稍后提醒 / 关闭
  App->>Reminder: 更新提醒状态
  Reminder->>Store: 保存状态
```

### 4.3 数据回看统计

```mermaid
flowchart LR
  A["现有数据/记录入口"] --> B["数据回看模块"]
  B --> C["读取 DailyRecord"]
  B --> D["读取 DailyDiary"]
  C --> E["按周期聚合"]
  D --> E
  E --> F["生成 LifeStats"]
  F --> G["饮食统计"]
  F --> H["睡眠统计"]
  F --> I["消费统计"]
  F --> J["心情统计"]
  F --> K["健康生活统计"]
  G --> L["移动端展示"]
  H --> L
  I --> L
  J --> L
  K --> L
```

### 4.4 亲友卡通陪伴形象生成

```mermaid
sequenceDiagram
  actor Elder as 老人
  participant App as 移动端 App
  participant Avatar as 陪伴形象模块
  participant AI as AI 编排模块
  participant Store as 数据存储

  Elder->>App: 从现有形象/宠物入口上传人物老照片
  Elder->>App: 语音描述人物关系、年龄阶段、性格特点
  App->>Avatar: 提交老照片和描述音频
  Avatar->>AI: 请求语音转写、人物资料抽取、卡通形象生成
  AI-->>Avatar: 返回人物资料和 generatedImageUrl
  Avatar->>Store: 保存 CompanionAvatar
  Avatar-->>App: 返回生成形象
  Elder->>App: 设置为当前陪伴形象
  App->>Avatar: 更新 isActiveCompanion
  Avatar->>Store: 保存当前陪伴形象状态
```

### 4.5 记忆卡片生成

```mermaid
sequenceDiagram
  actor Elder as 老人
  participant App as 移动端 App
  participant Memory as 记忆卡片模块
  participant AI as AI 编排模块
  participant Store as 数据存储

  Elder->>App: 从现有时光/记忆入口上传纪念老照片
  Elder->>App: 语音描述时间、地点、人物和事件
  App->>Memory: 提交老照片和描述音频
  Memory->>AI: 请求语音转写和记忆卡片生成
  AI-->>Memory: 返回标题、时间、地点、人物、关键词、情绪标签、故事正文
  Memory->>Store: 保存 MemoryCard、原图、原始语音
  Memory-->>App: 返回记忆卡片详情
  App-->>Elder: 展示照片、故事文本和原始语音
```

### 4.6 删除与隐私控制

```mermaid
flowchart TB
  A["老人发起删除/关闭分享"] --> B["移动端隐私操作"]
  B --> C["隐私与删除模块"]
  C --> D{"对象类型"}
  D --> E["DailyRecord / DailyDiary"]
  D --> F["CompanionAvatar"]
  D --> G["MemoryCard"]
  E --> H["更新 visibility 或删除记录"]
  F --> I["删除形象或取消当前陪伴状态"]
  G --> J["删除记忆卡片或关闭分享"]
  H --> K["数据存储"]
  I --> K
  J --> K
  K --> L["返回操作结果"]
```

## 5. 核心数据对象映射

### 5.1 对象关系图

```mermaid
erDiagram
  UserPrivacySetting ||--|| ElderUser : configures
  ElderUser ||--o{ DailyRecord : creates
  ElderUser ||--o{ DailyDiary : owns
  ElderUser ||--o{ Reminder : receives
  ElderUser ||--o{ LifeStats : reviews
  ElderUser ||--o{ CompanionAvatar : owns
  ElderUser ||--o{ MemoryCard : owns

  DailyRecord }o--o{ DailyDiary : grouped_into
  DailyRecord ||--o{ Reminder : derives
  DailyRecord }o--o{ LifeStats : aggregated_into
  DailyRecord }o--o{ MemoryCard : may_reference

  CompanionAvatar }o--|| ElderUser : active_for
```

### 5.2 对象说明

| 数据对象 | 设计用途 | 上游来源 | 下游使用 |
| --- | --- | --- | --- |
| `DailyRecord` | 日常事实记录，保存图片、语音、转写和 AI 抽取结果 | 拍照记录、语音描述、多模态抽取 | 一日日记、提醒、数据统计 |
| `DailyDiary` | 某一天的自然语言日记和摘要 | 当天 `DailyRecord` 列表 | 数据回看、首页今日小结 |
| `Reminder` | 生活建议和待办提醒 | `DailyRecord`、AI 提醒生成 | 移动端提醒展示与状态更新 |
| `LifeStats` | 近一周/月统计结果 | `DailyRecord`、`DailyDiary` | 数据回看页面 |
| `CompanionAvatar` | 亲友卡通陪伴形象 | 老照片、人物描述、AI 形象生成 | 当前陪伴形象展示 |
| `MemoryCard` | 老照片故事卡片 | 老照片、回忆描述、AI 记忆生成 | 时光库或记忆列表 |
| `UserPrivacySetting` | 老人隐私偏好 | 老人设置或默认策略 | 记录保存、分享关闭、删除处理 |

## 6. AI 能力设计

### 6.1 AI 编排原则

AI 编排模块根据业务场景调用不同 AI 能力：

- 日常记录场景：图片识别 + 语音转写 + 多模态记录抽取。
- 一日日记场景：基于 `DailyRecord` 列表生成 `DailyDiary`。
- 提醒场景：基于记录生成生活提醒，并通过安全边界过滤。
- 亲友形象场景：基于人物老照片和描述生成 `CompanionAvatar`。
- 记忆卡片场景：基于纪念老照片和描述生成 `MemoryCard`。

### 6.2 能力职责

| AI 能力 | 输入 | 输出 | 使用模块 |
| --- | --- | --- | --- |
| 图片识别 | 图片文件或图片 URL、场景类型 | 物品、食物、场景、人物线索、不确定项 | 日常记录、陪伴形象、记忆卡片 |
| 语音转写 | 音频文件 | 转写文本、置信度、无法识别片段 | 日常记录、陪伴形象、记忆卡片 |
| 多模态记录抽取 | 图片识别结果、语音文本、当前时间 | 时间段、事件类型、食物、状态、心情、待办、消费、摘要 | 日常记录 |
| 日记生成 | 当天 `DailyRecord` 列表 | `diaryText`、`healthSummary`、`reminderSummary` | 一日日记 |
| 生活提醒生成 | `DailyRecord`、待办、健康生活线索 | 合规生活提醒 | 提醒 |
| 亲友卡通形象生成 | 人物老照片、人物资料 | 卡通形象图片、形象资料摘要 | 陪伴形象 |
| 记忆卡片生成 | 纪念老照片、回忆描述 | 标题、时间、地点、人物、关键词、情绪标签、故事正文 | 记忆卡片 |

### 6.3 AI 安全边界

所有 AI 输出必须经过安全边界约束：

- 允许输出饮水、用药确认、作息、睡眠、饭后轻活动、出门事项和待办提醒。
- 禁止输出疾病诊断、治疗建议、处方建议、药物剂量建议和替代医生判断的结论。
- 亲友卡通形象必须明确标注为 AI 陪伴形象，不能暗示真人在线。
- 对不确定的记忆信息使用“约”“大概”“可能”等表达，不编造明确事实。

## 7. 异常与兜底

| 异常场景 | 兜底策略 | 影响模块 |
| --- | --- | --- |
| 图片识别失败 | 允许重新上传或保留图片并进入语音描述；记录中标记图片识别不确定 | 日常记录、陪伴形象、记忆卡片 |
| 语音转写失败 | 允许重新录音；若仍失败，可保存图片和基础记录 | 日常记录、陪伴形象、记忆卡片 |
| 多模态抽取不完整 | 保存已识别字段，缺失字段为空；日记生成时不强行补全事实 | 日常记录、一日日记 |
| 日记生成失败 | 保留结构化记录和原始文本；展示基础记录列表 | 一日日记 |
| 生活提醒生成失败 | 不生成提醒；不影响记录和日记保存 | 提醒 |
| 形象生成失败 | 保留人物资料卡，允许重新生成 | 陪伴形象 |
| 记忆卡片生成失败 | 保留原照片、原始语音和转写文本，允许重新生成故事正文 | 记忆卡片 |
| 数据不足无法统计 | 展示空状态和引导文案，不生成虚假趋势 | 数据回看 |
| 删除和隐私状态不一致 | 以隐私与删除模块最终状态为准，移动端刷新后同步 | 隐私与删除 |

## 8. 验收场景映射

| PRD 验收场景 | 模块链路 |
| --- | --- |
| 打开半成品 App 首页，展示 AI 陪伴形象 | 老人端交互模块 -> 陪伴形象模块 -> `CompanionAvatar` |
| 上传早餐照片并语音描述 | 媒体采集模块 -> 日常记录模块 -> AI 编排模块 |
| 生成结构化记录 | AI 编排模块 -> 图片识别/语音转写/多模态记录抽取 -> 日常记录模块 -> `DailyRecord` |
| 保存到今日一日日记 | 日常记录模块 -> 一日日记模块 -> 日记生成 -> `DailyDiary` |
| 生成饮水或出门事项提醒 | 日常记录模块 -> 提醒模块 -> 生活提醒生成 -> 安全边界过滤 -> `Reminder` |
| 查看今日记录和近一周/月统计 | 数据回看模块 -> `DailyRecord` / `DailyDiary` -> `LifeStats` |
| 上传女儿小时候老照片生成陪伴形象 | 媒体采集模块 -> 陪伴形象模块 -> AI 编排模块 -> 亲友卡通形象生成 -> `CompanionAvatar` |
| 设置生成形象为当前陪伴形象 | 老人端交互模块 -> 陪伴形象模块 -> 更新 `isActiveCompanion` |
| 上传工厂老照片生成记忆卡片 | 媒体采集模块 -> 记忆卡片模块 -> AI 编排模块 -> 记忆卡片生成 -> `MemoryCard` |
| 查看记忆卡片照片、故事文本和原始语音 | 老人端交互模块 -> 记忆卡片模块 -> `MemoryCard` / 媒体存储 |
| 删除记录或关闭分享 | 老人端交互模块 -> 隐私与删除模块 -> 数据存储 |

## 9. 设计约束与后续扩展

### 9.1 设计约束

- 本设计只覆盖老人端 MVP。
- 本设计不指定具体移动端框架、数据库类型、对象存储产品或 AI 供应商。
- 本设计不生成详细 API 文档。
- 半成品 App 的真实入口名称继续不绑定。
- AI 生成结果不直接持久化，必须由后端业务服务执行保存和隐私规则。
- 所有用户内容默认私密。
- 健康能力严格限定为生活建议。

### 9.2 后续扩展

后续可在本概要设计基础上继续拆分：

- 详细接口设计文档。
- 数据库表结构设计。
- AI Prompt 与模型调用设计。
- 移动端页面与组件设计。
- 亲友端授权摘要设计。
- 社区端公益关怀线索设计。
