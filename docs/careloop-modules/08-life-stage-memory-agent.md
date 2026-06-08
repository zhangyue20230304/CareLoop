# 不同年龄段亲人 Memory Agent 模块规格

## 1. 模块目标

不同年龄段亲人 Memory Agent 允许同一个家人在不同人生阶段拥有不同陪伴形象。例如“小时候的女儿”“大学时期的儿子”“工作时的伴侣”。这些形象承载不同记忆和语气。

核心价值：

```text
同一个家人
  -> 多个时期形象
  -> 不同照片、性格、声音风格、时光档案
  -> 可切换陪伴
```

## 2. 核心原理

一个真实人物可以有一个 `PersonProfile`，其下有多个 `LifeStageAgent`。

```text
PersonProfile：女儿小宇
  -> 童年小宇 Agent
  -> 大学小宇 Agent
  -> 近期小宇 Agent
```

每个 Agent 有独立：

- 形象图。
- 时期。
- 性格摘要。
- 声音风格。
- 时光档案。
- 对话边界。

## 3. 输入

| 输入 | 说明 |
| --- | --- |
| 阶段照片 | 不同时期照片 |
| 人物关系 | 女儿、儿子、伴侣等 |
| 时期标签 | 童年、大学、工作初期等 |
| 故事 | 该阶段相关故事 |
| 性格 | 该阶段印象 |
| 声音风格 | 风格相近，不复刻真人 |

## 4. 数据结构

```kotlin
data class PersonProfile(
    val personId: String,
    val displayName: String,
    val relation: String,
    val notes: String
)
```

```kotlin
data class LifeStageAgent(
    val agentId: String,
    val personId: String,
    val stageLabel: String,
    val displayName: String,
    val photoUri: String?,
    val personalitySummary: String,
    val comfortStyle: String,
    val voiceStyleId: String,
    val archiveIds: List<String>,
    val isCurrent: Boolean
)
```

## 5. 创建流程

```text
选择照片
  -> 选择或创建人物
  -> 选择时期
  -> 填写名字和称呼您
  -> 选择性格与安慰方式
  -> 系统推荐声音风格
  -> 语音/文字补充故事
  -> 保存为阶段 Memory Agent
```

## 6. 对话差异

不同阶段 Agent 的说话方式不同：

| 阶段 | 语气 |
| --- | --- |
| 童年 | 更轻快、短句、天真但不幼稚化 |
| 青春/大学 | 明亮、有活力 |
| 工作初期 | 清晰、认真、带朝气 |
| 近期 | 成熟、稳定 |
| 老照片时期 | 柔和、带回忆感 |

## 7. 前端交互

形象库应支持：

- 同一人物分组展示。
- 横向查看不同阶段。
- 设置当前陪伴。
- 查看该阶段档案。
- 补充故事。
- 试听声音。

示例卡片：

```text
小宇 · 大学时期
关键词：开朗、上学、照片
小语录：那时候的笑很亮，像把那一天又轻轻带回来。
```

## 8. 与其他模块连接

| 模块 | 连接 |
| --- | --- |
| 时光记忆库 | 每个阶段绑定对应档案 |
| 语音交互 | 阶段影响声音风格 |
| 日记 Agent | 今日旧照可转为某阶段候选 |
| 亲人角色 Agent | 阶段 Agent 是亲人角色的子类型 |

## 9. 开发任务

- 增加人物与阶段 Agent 的关系模型。
- 形象库支持同一人物多阶段。
- 上传旧照时建议绑定阶段。
- Prompt 注入阶段信息。
- TTS 使用阶段声音风格。

## 10. 验收标准

- 同一人物可创建多个阶段形象。
- 阶段形象可独立设置性格和声音。
- 聊天能体现当前阶段。
- 上传旧照可绑定阶段。
- 不混淆真实人物和 AI 阶段形象。

