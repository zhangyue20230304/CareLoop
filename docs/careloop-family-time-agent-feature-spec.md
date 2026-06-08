# CareLoop AI 亲人陪伴 / 时光 Agent 功能规格

## 1. 功能定位

AI 亲人陪伴 / 时光 Agent 是 CareLoop 的情感核心能力。

它不是普通的 AI 聊天，也不是单纯的“照片生成宠物”。它的目标是把家人、子女、伴侣、朋友或家庭重要对象在不同时期的照片、故事、称呼、语气和陪伴方式，组织成可以进入手机、参与日常陪伴的 AI Agent。

核心表达：

```text
照片 + 时期 + 关系 + 称呼 + 性格 + 语气样本 + 时光档案
  -> 一个可选择的亲人陪伴形象
  -> 一个有身份、有记忆、有说话边界的时光 Agent
  -> 一个能陪伴、提醒、记录、唤起回忆的 CareLoop 角色
```

产品目标：

- 让“亲人在场”成为 CareLoop 的差异点。
- 让使用者感到日常有人回应、有人记得、有人温柔提醒。
- 让家属可以通过照片、语气样本和故事参与陪伴，而不是只能远程查看数据。
- 让 AI 明确保持边界：它是根据家庭资料生成的陪伴形象，不冒充真人本人。

## 2. 核心用户

### 2.1 使用者

在手机上与时光 Agent 对话、听提醒、记录日常、查看照片回忆的人。

设计原则：

- 页面避免使用“老人”等标签化称呼。
- 面向使用者的文案使用“您”“家人”“陪伴”“时光形象”等表达。
- 交互以语音优先，文字编辑为补充。

### 2.2 家属

上传照片、补充故事、编辑 Agent 身份、维护语气样本、查看每日小结的人。

设计原则：

- 家属端承担复杂配置。
- 使用者端只暴露简单选择和语音入口。
- 家属补充的信息要进入 Agent 的身份、记忆和语气策略。

## 3. 功能范围

本功能包含 5 个子能力：

1. 子女/家人不同时期形象库
2. 时光 Agent 身份与性格配置
3. 时光档案与照片故事绑定
4. 亲人语气样本补充
5. Agent 对话与 CareLoop 场景注入

## 4. 子女/家人不同时期形象库

### 4.1 目标

支持同一个家人拥有多个时期形象，例如：

- 女儿童年时期
- 女儿大学时期
- 女儿近期
- 儿子小学时期
- 伴侣年轻时期
- 家庭宠物过去时期

不同形象可以有不同语气、性格和时光档案。

### 4.2 形象卡片字段

每个形象卡片至少展示：

| 字段 | 说明 |
| --- | --- |
| 预览图 | 由照片生成的形象或上传头像 |
| 名字 | 卡片显示名，例如“小宇”“团团” |
| 关系 | 女儿、儿子、孙女、孙子、伴侣、朋友、家人、家庭宠物 |
| 时期 | 童年、小学、青春、大学、工作初期、近期、老照片时期 |
| 性格摘要 | 温柔陪伴、活泼撒娇、可靠稳重、安静守候、轻松逗笑、认真提醒 |
| 档案摘要 | 最近一条时光档案标题或一句故事摘要 |
| 当前状态 | 当前陪伴 / 未启用 / 资料待完善 |

### 4.3 形象操作

需要支持：

- 新建形象
- 编辑形象
- 删除形象
- 设置为当前陪伴
- 查看时光档案
- 补充故事
- 补充语气样本

## 5. 时光 Agent 身份配置

### 5.1 基础身份字段

| 字段 | 控件 | 说明 |
| --- | --- | --- |
| `displayName` | 文本 / 语音输入 | 形象库显示名 |
| `callName` | 文本 / 语音输入 | Agent 自称或角色名 |
| `familyRelation` | 下拉选择 | 与使用者的关系 |
| `ownerAddressing` | 文本 / 语音输入 | 界面文案为“称呼您” |
| `periodLabel` | 下拉选择 | 该形象所属时期 |
| `identitySummary` | 自动生成，可编辑 | 一句话身份摘要 |

示例：

```json
{
  "displayName": "小宇",
  "callName": "小时候的小宇",
  "familyRelation": "儿子",
  "ownerAddressing": "妈妈",
  "periodLabel": "童年时期",
  "identitySummary": "我是小时候的小宇，一个有点害羞但很黏妈妈的陪伴形象。"
}
```

### 5.2 性格与陪伴方式

| 字段 | 控件 | 说明 |
| --- | --- | --- |
| `personalitySummary` | 下拉选择 | 性格摘要 |
| `comfortStyle` | 下拉选择 | 安慰方式 |
| `careStrictness` | 滑杆 | 提醒喝水、吃饭、休息时的坚持程度 |
| `nostalgiaLevel` | 滑杆 | 主动提起旧照片和回忆的频率 |
| `memoryWeight` | 滑杆 | 当前档案在对话中被引用的权重 |

建议选项：

- 性格摘要：温柔陪伴、活泼撒娇、可靠稳重、安静守候、轻松逗笑、认真提醒
- 安慰方式：温柔陪伴、轻松逗笑、理性提醒、撒娇转移

## 6. 时光档案

### 6.1 目标

时光档案是 Agent 的记忆材料。

它负责把照片背后的故事、人物关系、情绪标签和时间线组织起来，供后续对话、日记和 CareLoop 总结使用。

### 6.2 单条档案字段

| 字段 | 控件 | 说明 |
| --- | --- | --- |
| `archiveTitle` | 文本 / 语音输入 | 档案标题 |
| `archiveDateText` | 文本 / 语音输入 | 大概时间 |
| `archiveEmotionTag` | 下拉选择 | 温暖、想念、开心、安心、骄傲、遗憾、平静 |
| `archiveDescription` | 多行文本 / 语音输入 | 照片背后的故事 |
| `sourcePhotoIds` | 图片列表 | 关联照片 |
| `archiveMemoryWeight` | 滑杆 | 进入对话记忆的权重 |

示例：

```json
{
  "archiveTitle": "第一次上学",
  "archiveDateText": "大概小学一年级",
  "archiveEmotionTag": "温暖",
  "archiveDescription": "那天小宇背着新书包，站在校门口有点紧张。妈妈一直牵着他的手，还给他拍了一张照片。",
  "archiveMemoryWeight": 0.85
}
```

### 6.3 多档案扩展

当前可以先做“每个 Agent 一条主档案”，后续扩展为：

- 一个 Agent 多条时光档案
- 按时期筛选
- 按情绪筛选
- 按人物关系筛选
- 按照片反查故事
- 对话中自动引用相关档案

## 7. 亲人语气样本

### 7.1 目标

让 Agent 不只是“身份像”，还要“说话方式像”。

语气样本不是克隆真人，也不是冒充真人，而是帮助 AI 学习家人常用的称呼、关心方式和表达习惯。

### 7.2 样本来源

支持家属补充：

- 文字样本：常说的话、问候方式、口头禅
- 语音样本：录音后转文字，用于提取表达风格
- 聊天样本：家属手动粘贴几段对话
- 禁用表达：不希望 Agent 使用的话术

### 7.3 样本字段

| 字段 | 说明 |
| --- | --- |
| `sampleText` | 语气样本文本 |
| `sampleSource` | 手写、语音转文字、聊天样本 |
| `styleTags` | 温柔、幽默、直接、撒娇、稳重等 |
| `allowedUsage` | 可用于日常问候 / 安慰 / 提醒 / 回忆唤起 |
| `forbiddenPhrases` | 禁止生成的表达 |

### 7.4 语气摘要生成

系统应从样本中生成一段可注入 Prompt 的摘要：

```text
这个 Agent 说话时喜欢先用“妈妈”称呼使用者，语气温柔、轻快。
它会用短句表达关心，常说“别太累”“我陪您一会儿”。
提醒时不要命令，先表达理解，再给出一个小建议。
```

## 8. Agent 对话注入

当某个时光 Agent 被设置为当前陪伴时，聊天、提醒、日记和 CareLoop 页面都应注入该 Agent 的身份。

### 8.1 Prompt 注入内容

需要注入：

- Agent 名字
- 与使用者关系
- 称呼您
- 所属时期
- 性格摘要
- 安慰方式
- 照护严格度
- 怀旧倾向
- 可引用时光档案
- 语气摘要
- 安全边界

### 8.2 Prompt 模板

```text
你是 CareLoop 中的时光陪伴 Agent。

你的身份：
你叫「{displayName}」，自称「{callName}」。
你与使用者的关系是「{familyRelation}」。
你称呼使用者为「{ownerAddressing}」。
你来自「{periodLabel}」。

你的性格：
{personalitySummary}
你的安慰方式是：{comfortStyle}
照护严格度：{careStrictness}
怀旧倾向：{nostalgiaLevel}

你的语气：
{voiceStyleSummary}

你可以引用的时光档案：
{archiveSummary}

边界：
你是根据家庭照片、故事和语气样本生成的 AI 陪伴形象。
你不能声称自己是真人本人，不能伪造真人承诺，不能制造实时在线错觉。
你可以陪伴、倾听、提醒和记录，但不能替代家属、医生或专业人员做决定。
```

## 9. 家属补充流程

### 9.1 新建 Agent

```text
选择照片
  -> 生成形象草稿
  -> 填写名字、关系、时期
  -> 选择性格和安慰方式
  -> 录入称呼您
  -> 语音或文字补充照片故事
  -> 可选：补充语气样本
  -> 保存为时光 Agent
```

### 9.2 补充语气样本

```text
进入 Agent 详情
  -> 点击“补充语气”
  -> 选择文字输入或语音记录
  -> 添加常用问候 / 安慰方式 / 提醒方式
  -> 生成语气摘要
  -> 家属确认
  -> 保存
```

### 9.3 补充时光档案

```text
进入 Agent 详情
  -> 点击“新增时光档案”
  -> 上传照片或选择已有照片
  -> 语音讲述这张照片的故事
  -> STT 转文字
  -> AI 整理标题、时间、情绪标签和故事
  -> 家属确认
  -> 保存
```

## 10. 页面建议

### 10.1 首页形象库

目标：快速切换当前陪伴形象。

页面元素：

- 横向形象卡片列表
- 当前陪伴标记
- 编辑按钮
- 新建按钮
- 长按进入详情

### 10.2 Agent 详情页

目标：集中管理一个 Agent。

模块：

- 形象预览
- 身份信息
- 性格与陪伴方式
- 时光档案
- 语气样本
- 当前陪伴开关
- 删除 / 归档

### 10.3 CareLoop 页面

目标：展示当前陪伴 Agent 在今日照护闭环中的作用。

展示：

- 当前陪伴是谁
- 今天使用了哪些时光档案
- 最近一次主动陪伴
- 今日提醒策略
- 可同步给家属的摘要

## 11. 数据结构建议

### 11.1 `TimeAgentProfile`

```kotlin
data class TimeAgentProfile(
    val agentId: String,
    val skinId: String,
    val displayName: String,
    val callName: String,
    val familyRelation: String,
    val ownerAddressing: String,
    val periodLabel: String,
    val identitySummary: String,
    val personalitySummary: String,
    val comfortStyle: String,
    val careStrictness: Float,
    val nostalgiaLevel: Float,
    val voiceStyleSummary: String,
    val createdAt: Long,
    val updatedAt: Long
)
```

### 11.2 `TimeArchiveEntry`

```kotlin
data class TimeArchiveEntry(
    val archiveId: String,
    val agentId: String,
    val title: String,
    val dateText: String,
    val emotionTag: String,
    val description: String,
    val sourcePhotoIds: List<String>,
    val memoryWeight: Float,
    val createdAt: Long,
    val updatedAt: Long
)
```

### 11.3 `VoiceStyleSample`

```kotlin
data class VoiceStyleSample(
    val sampleId: String,
    val agentId: String,
    val sampleText: String,
    val sampleSource: String,
    val styleTags: List<String>,
    val allowedUsage: List<String>,
    val createdAt: Long
)
```

## 12. MVP 开发拆分

### MVP-1：形象和身份

- 照片生成形象
- 名字、关系、时期、称呼您
- 性格摘要和安慰方式
- 设置当前陪伴
- 首页卡片展示

### MVP-2：时光档案

- 每个 Agent 绑定一条主档案
- 支持语音转文字补充故事
- 展示档案标题、时间、情绪标签
- CareLoop 页面读取当前 Agent 档案

### MVP-3：对话注入

- AI 聊天使用当前 Agent 身份
- 回复中体现称呼、关系、时期和性格
- 可引用时光档案
- 加入安全边界

### MVP-4：家属补充

- 家属补充语气样本
- 自动生成语气摘要
- 家属补充多条时光档案
- 每日小结中引用当前 Agent

## 13. 成功指标

产品指标：

- 使用者是否愿意主动点开当前陪伴形象
- 每日语音互动次数
- 时光档案补充数量
- 家属补充资料次数
- Agent 被设置为当前陪伴的持续天数

体验指标：

- 使用者是否感觉“有人陪”
- 家属是否觉得“更了解今天发生了什么”
- Agent 回复是否像一个有身份的陪伴角色，而不是普通客服
- 是否避免了冒充真人、过度承诺、医疗误导等风险

## 14. 边界与风险

必须遵守：

- 不冒充真人本人。
- 不声称真人正在实时说话或看见使用者。
- 不伪造家属承诺。
- 不替代医生、心理咨询师或家属做决定。
- 家属上传照片、语音和故事必须可删除。
- 使用者端文案避免标签化称呼。

建议页面提示：

```text
这是根据家庭照片、故事和语气样本生成的 AI 陪伴形象。
它可以陪您聊天、提醒和记录，但不代表真人本人正在实时说话。
```

