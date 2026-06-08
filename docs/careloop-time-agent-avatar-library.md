# CareLoop 时光 Agent 形象库功能设计

## 1. 功能定位

CareLoop 的「时光 Agent 形象库」用于把子女、亲人或家庭重要对象在不同时期的照片与时光档案，转化为可陪伴、可对话、可被召唤到手机桌面的 AI 陪伴形象。

该功能不是单纯的「照片变宠物」，而是：

```text
照片 + 时期 + 名字 + 性格 + 时光档案
  -> 一个可选择的陪伴形象
  -> 一个有身份、记忆、语气和边界的 Agent
  -> 一个能进入手机桌面陪伴家人的 CareLoop 角色
```

核心体验是让用户感觉：

```text
不是在管理一张照片，而是在整理一个可以陪伴家人的时光分身。
```

## 2. 目标用户与场景

主要用户：

- 子女或家属：上传照片、编辑名字、补充性格和时光档案。
- 使用者或被陪伴者：在手机中选择或被动接收这些陪伴形象，获得日常陪伴、提醒、回忆唤起。

典型场景：

- 女儿童年照片生成「小囡囡」形象，语气活泼、撒娇，适合陪家人聊天。
- 儿子大学时期照片生成「小宇 18 岁」形象，绑定求学时期回忆，适合触发怀旧聊天。
- 孙女近期照片生成「小糖」形象，语气温柔、主动提醒喝水吃饭。
- 老照片中的家庭宠物生成「阿黄」形象，承担轻松陪伴和情绪缓冲角色。

## 3. 页面入口

该功能建议出现在两个位置：

### 3.1 首页：宠物形象库

现有首页已有「宠物形象库」和「拍照 / 相册选图」入口。新增能力应在该区域扩展：

- 新建时光形象
- 编辑当前形象
- 查看形象档案
- 设为当前陪伴

### 3.2 CareLoop：时光陪伴形象

CareLoop 页面已有「时光陪伴形象」模块。该模块应展示当前绑定到照护闭环的 Agent：

- 当前陪伴形象
- 所属时期
- 最近被唤起的时光档案
- 该形象今日承担的提醒/陪伴任务

## 4. 用户流程

### 4.1 新建时光 Agent

```text
点击「新建形象」
  -> 选择拍照或相册
  -> 生成草稿形象
  -> 填写名字
  -> 选择人物关系
  -> 选择时期标签
  -> 编辑性格
  -> 添加时光档案
  -> 生成/确认 Agent
  -> 加入宠物形象库
  -> 可设为当前陪伴
```

### 4.2 编辑已生成形象

```text
点击形象卡片
  -> 打开形象详情
  -> 修改名字/称呼
  -> 修改时期标签
  -> 调整性格
  -> 增删时光档案
  -> 重新生成语气摘要
  -> 保存
```

### 4.3 设为手机陪伴

```text
在形象库选择某个 Agent
  -> 点击「设为当前陪伴」
  -> selected_skin = generated:{skinId}
  -> selected_agent = {agentId}
  -> 刷新桌面悬浮宠物
  -> 对话、提醒、CareLoop 文案开始使用该 Agent 身份
```

## 5. 形象库卡片设计

每个形象卡片至少展示：

- 预览图
- 名字
- 关系标签
- 时期标签
- 性格摘要
- 是否为当前陪伴
- 生成状态

示例：

```text
┌──────────────────────┐
│ [头像预览]            │
│ 小宇                  │
│ 儿子 · 大学时期        │
│ 温和、可靠、有点害羞   │
│ [当前陪伴] [编辑]      │
└──────────────────────┘
```

## 6. 新增编辑能力

### 6.1 命名编辑

字段：

- `displayName`：形象在列表中的显示名，例如「小宇」「囡囡」「阿黄」。
- `callName`：Agent 使用的自称或角色名，例如「我是小宇」「我是小时候的囡囡」。
- `familyRelation`：与被照护者关系，例如女儿、儿子、孙女、老伴、家庭宠物、其他。
- `ownerAddressing`：Agent 对使用者的称呼，对应界面字段「称呼您」，例如「妈妈」「爸」「奶奶」「外公」。

命名规则：

- 列表优先展示 `displayName`。
- 对话 prompt 优先使用 `callName` 和 `ownerAddressing`。
- 名字可随时修改，不应导致形象资源重新生成。

### 6.2 性格编辑

性格编辑用于决定 Agent 的语气、主动性和陪伴策略。建议保留项目已有五维性格，并新增照护相关维度。

基础五维：

| 字段 | 含义 | 低值表现 | 高值表现 |
| --- | --- | --- | --- |
| `boldness` | 胆量/主动性 | 少打扰、谨慎 | 主动出现、敢表达 |
| `sociability` | 社交性 | 安静陪伴 | 爱聊天、爱互动 |
| `playfulness` | 玩心 | 稳重 | 爱逗趣、撒娇 |
| `stubbornness` | 固执度 | 顺从 | 有小脾气、有坚持 |
| `curiosity` | 好奇心 | 少追问 | 主动问近况 |

CareLoop 扩展维度：

| 字段 | 含义 | 用途 |
| --- | --- | --- |
| `careStrictness` | 照护严格度 | 决定提醒吃药、喝水、睡觉时的坚持程度 |
| `nostalgiaLevel` | 怀旧倾向 | 决定是否主动提起旧照片、旧故事 |
| `comfortStyle` | 安慰方式 | 可选：温柔陪伴、轻松逗笑、理性提醒、撒娇转移 |

编辑控件建议：

- 滑杆：五维性格和照护严格度。
- 下拉选择：时期标签，例如「童年时期」「小学时期」「青春时期」「大学时期」「工作初期」「近期」。
- 下拉选择：性格摘要模板，例如「温柔陪伴」「活泼撒娇」「可靠稳重」「安静守候」「轻松逗笑」「认真提醒」。
- 下拉选择：安慰方式，例如「温柔陪伴」「轻松逗笑」「理性提醒」「撒娇转移」。
- 文本补充：时光档案一句话，例如「小时候一样爱黏妈妈」。

### 6.3 时光档案编辑

时光档案是该形象成为 Agent 的核心。每条档案不是普通备注，而是可以进入记忆检索和对话上下文的材料。

字段：

- `title`：档案标题，例如「第一次上学」「大学毕业」「小时候爱吃糖」。
- `period`：时期，例如童年、小学、大学、工作初期、近期。
- `dateText`：模糊或精确时间，例如「2008 年夏天」「大概小学三年级」。
- `description`：自然语言描述。
- `emotionTags`：温暖、想念、骄傲、遗憾、开心、安心等。
- `sourcePhotoIds`：关联照片。
- `agentMemoryWeight`：进入 Agent 记忆检索的权重。

示例：

```json
{
  "title": "小时候总爱趴在妈妈肩上睡",
  "period": "童年",
  "dateText": "大概 3 岁",
  "description": "这张照片里，小宇刚睡醒，抱着妈妈不肯放手。家里人都说他小时候特别黏妈妈。",
  "emotionTags": ["温暖", "依恋", "想念"],
  "agentMemoryWeight": 0.9
}
```

## 7. Agent 身份模型

每个生成形象都应同时拥有一份 Agent 身份档案。

建议结构：

```json
{
  "agentId": "time_agent_001",
  "skinId": "photo_pet_1780000000000",
  "displayName": "小宇",
  "callName": "小时候的小宇",
  "familyRelation": "儿子",
  "ownerAddressing": "妈妈",
  "periodLabel": "童年时期",
  "identitySummary": "我是小时候的小宇，一个有点害羞但很黏妈妈的小男孩。",
  "personality": {
    "boldness": 0.45,
    "sociability": 0.70,
    "playfulness": 0.65,
    "stubbornness": 0.30,
    "curiosity": 0.55,
    "careStrictness": 0.75,
    "nostalgiaLevel": 0.85,
    "comfortStyle": "温柔陪伴"
  },
  "memoryArchiveIds": ["archive_001", "archive_002"],
  "createdAt": 1780000000000,
  "updatedAt": 1780000000000
}
```

## 8. 与生成形象资源的关系

现有 `generated_sprite` 资源契约可以继续使用：

```text
filesDir/custom_skins/{skinId}/
  skin.json
  master.png
  preview.png
  animations/
```

建议在 `skin.json` 中新增弱耦合字段：

```json
{
  "id": "photo_pet_1780000000000",
  "type": "generated_sprite",
  "name": "小宇",
  "category": "时光陪伴",
  "agentId": "time_agent_001",
  "periodLabel": "童年时期",
  "familyRelation": "儿子",
  "generationStatus": "completed"
}
```

资源与 Agent 的职责分离：

- `skin.json` 负责视觉资源、动画、预览和形象库展示。
- `TimeAgentProfile` 负责名字、关系、性格、时光档案和对话身份。
- 更换图片不一定改变 Agent。
- 修改性格不需要重新生成图片。

## 9. Agent Prompt 注入规则

当用户选择某个时光 Agent 后，对话、提醒和 CareLoop 摘要应注入该 Agent 的身份。

Prompt 片段示例：

```text
你是 CareLoop 中的时光陪伴 Agent。

你的身份：
你叫「小宇」，是使用者熟悉的儿子童年时期陪伴形象。
你称呼使用者为「妈妈」。

你的性格：
温柔、亲近、略带撒娇。你会主动关心妈妈，但不要制造真人在线的错觉。

你的边界：
你是由家庭照片和时光档案生成的 AI 陪伴形象，不是真人本人。
不要声称自己正在真实地看见、联系或代表子女本人。

可引用的时光档案：
- 小时候总爱趴在妈妈肩上睡：这张照片里，小宇刚睡醒，抱着妈妈不肯放手。
- 第一次上学：妈妈牵着小宇在校门口拍照，小宇有点紧张。

当前照护目标：
提醒妈妈喝水，并用温柔、熟悉的语气陪她聊两句。
```

## 10. 安全与伦理边界

必须清楚区分：

```text
时光 Agent 是 AI 陪伴形象，不是真人在线、不是亲人替身、不是冒充真人。
```

页面文案建议：

- 「这是根据家庭照片和时光档案生成的 AI 陪伴形象。」
- 「它可以陪伴和提醒，但不代表真人本人正在说话。」
- 「敏感照片、隐私信息和家庭档案可随时删除。」

行为限制：

- 不主动伪造子女承诺，例如「我今晚一定来看你」。
- 不制造实时在线错觉，例如「我正在公司看着你」。
- 不替家属做医疗、财务、法律决定。
- 遇到高风险健康事件，应提示联系真实家属或医生。

## 11. 数据表建议

### 11.1 `time_agent_profiles`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | String | Agent ID |
| `skinId` | String | 关联 generated sprite skin |
| `displayName` | String | 展示名 |
| `callName` | String | 自称/角色名 |
| `familyRelation` | String | 关系 |
| `ownerAddressing` | String | 对使用者的称呼，界面文案为「称呼您」 |
| `periodLabel` | String | 时期标签 |
| `identitySummary` | String | 身份摘要 |
| `personalityJson` | String | 性格配置 |
| `createdAt` | Long | 创建时间 |
| `updatedAt` | Long | 更新时间 |

### 11.2 `time_archives`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | String | 档案 ID |
| `agentId` | String | 关联 Agent |
| `title` | String | 档案标题 |
| `period` | String | 时期 |
| `dateText` | String | 时间描述 |
| `description` | String | 记忆内容 |
| `emotionTags` | String | 情绪标签，逗号分隔或 JSON |
| `sourcePhotoIds` | String | 关联照片 |
| `agentMemoryWeight` | Float | 记忆权重 |
| `createdAt` | Long | 创建时间 |
| `updatedAt` | Long | 更新时间 |

### 11.3 `time_agent_photos`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | String | 照片 ID |
| `agentId` | String | 可为空，允许先建照片再建 Agent |
| `localFile` | String | 本地文件路径 |
| `purpose` | String | source/master/archive |
| `periodLabel` | String | 时期标签 |
| `createdAt` | Long | 创建时间 |

## 12. 最小可用版本

### V1：形象库编辑闭环

范围：

- 上传照片生成草稿形象。
- 形象卡片可展示名字、关系、时期。
- 支持修改名字。
- 支持基础性格模板选择。
- 支持设为当前陪伴。
- 支持删除本地生成的时光形象。

验收：

- 用户能从照片创建一个可选择形象。
- 用户能把默认「电子朋友草稿」改名为「小宇」。
- 修改名字后形象库和桌面宠物都显示新名字。
- 删除当前时光形象后，应用自动回到默认形象。

### V2：性格编辑

范围：

- 性格摘要模板选择。
- CareLoop 扩展维度。
- 性格摘要自动生成。
- 对话 prompt 使用该性格。

验收：

- 同一形象改为「活泼」后说话更主动。
- 改为「安静」后提醒频率和语气更克制。

### V3：时光档案

范围：

- 每个 Agent 至少可维护一条结构化时光档案。
- 档案字段包括标题、大概时间、情绪标签、故事正文和记忆权重。
- 档案可关联照片。
- Agent 对话可引用档案。
- CareLoop 页面显示当前形象相关档案。

验收：

- 用户添加「第一次上学」档案后，Agent 可在合适时机温柔提起。
- 清空档案后，Agent 不再引用该内容。

当前实现说明：

- 首页形象库中的生成形象已支持编辑名字、自称、关系、称呼您、时期、性格摘要、安慰方式、照护严格度、怀旧倾向。
- 时期、性格摘要、安慰方式使用预设选择，避免自由输入造成风格不一致。
- 时光档案已从一句话升级为标题、时间、情绪标签、故事正文和记忆权重。
- CareLoop 页面会读取当前选中的时光 Agent，并展示身份摘要、称呼关系、性格、照护倾向和结构化时光档案。

### V4：多时期 Agent

范围：

- 同一个人物可拥有多个时期形象。
- 支持「童年 / 青春 / 近期」分组。
- 支持一键切换当前陪伴时期。

验收：

- 「女儿童年形象」和「女儿近期形象」可以共存。
- 切换后视觉、称呼、语气和可引用档案同步变化。

## 13. 关键交互文案

新建按钮：

```text
新建时光形象
```

照片上传提示：

```text
选择一张能代表这个时期的照片。它会被生成成手机里的陪伴形象。
```

命名提示：

```text
给这个陪伴形象取个家里人熟悉的名字。
```

性格提示：

```text
调一调它说话和陪伴的方式。它不会代表真人本人，只会根据你设置的性格陪伴家人。
```

时光档案提示：

```text
写下一段这张照片背后的故事。以后它可以在聊天里温柔地想起这件事。
```

设为当前陪伴：

```text
让 TA 住进手机
```

删除确认：

```text
删除后，这个形象、关联档案和本地生成资源会从手机中移除。此操作不会影响真实照片原件。
```

## 14. 风险与处理

| 风险 | 处理方式 |
| --- | --- |
| 用户误以为是真人在线 | 明确 AI 陪伴边界，prompt 禁止冒充真人 |
| 使用者被过度怀旧触发悲伤 | 性格中加入 `comfortStyle`，档案可设置情绪强度 |
| 多时期形象混淆 | 卡片强显示时期标签，Agent prompt 注入时期 |
| 照片隐私风险 | 默认本地存储，可删除，不请求宽泛相册权限 |
| 生成形象不像本人 | 提供重生成和手动编辑名字/性格兜底 |
| 修改性格后未生效 | 选择 Agent 时同时刷新 prompt profile |

## 15. 与现有项目的衔接点

现有基础：

- 首页已有「宠物形象库」。
- 已支持 `generated_sprite` 本地形象目录。
- 已支持 `generated:{skinId}` 选择当前皮肤。
- CareLoop 页面已有「时光陪伴形象」展示位。
- 记忆系统已有 episodic/semantic memory，可承接时光档案进入 Agent 检索。

新增模块建议：

```text
ui/timeagent/
  TimeAgentEditorFragment.kt
  TimeAgentLibraryFragment.kt
  TimeArchiveEditorFragment.kt

data/local/entity/
  TimeAgentProfileEntity.kt
  TimeArchiveEntity.kt
  TimeAgentPhotoEntity.kt

data/local/dao/
  TimeAgentProfileDao.kt
  TimeArchiveDao.kt
  TimeAgentPhotoDao.kt

domain/model/
  TimeAgentProfile.kt
  TimeArchive.kt
  CarePersonality.kt
```

优先落地路径：

```text
先把「照片生成形象」从纯 skin 升级为「skin + agent profile」
再做名字编辑
再做性格编辑
最后把时光档案接入 CareLoop 和 Agent prompt
```
