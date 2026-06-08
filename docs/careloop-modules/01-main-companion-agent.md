# 主陪伴 Agent / 调度中枢模块规格

## 1. 模块目标

主陪伴 Agent 是 CareLoop 的统一入口。用户说话、上传图片、记录日记、询问健康、表达想念时，不应该由前端让用户选择复杂功能，而应由主陪伴 Agent 判断“现在应该调用哪个子 Agent”。

核心表达：

```text
用户自然输入
  -> 主陪伴 Agent 判断意图和风险
  -> 调用合适的子 Agent
  -> 统一生成温和回应
  -> 写入记忆和今日时间流
```

## 2. 核心原理

主陪伴 Agent 不是单个大模型回答所有问题，而是一个“意图识别 + 上下文组装 + 子 Agent 调度 + 回复聚合”的中枢。

工作步骤：

1. **输入归一化**：把文字、语音转写、图片理解结果、健康数据统一成 `CareLoopEvent`。
2. **意图识别**：判断用户是在聊天、记日记、讲回忆、问健康、表达低落，还是触发风险。
3. **上下文组装**：读取当前时光 Agent、最近聊天、今日时间流、重要记忆、健康线索。
4. **子 Agent 调度**：调用日记、饮食、血糖、时光、心理或风险 Agent。
5. **回复聚合**：把子 Agent 输出整理成一个自然回应。
6. **记忆写入**：把值得保存的片段写入情景记忆或语义记忆。

## 3. 输入与输出

### 输入

| 输入 | 来源 |
| --- | --- |
| 用户文字 | 聊天输入框 |
| 用户语音 | STT 转写 |
| 图片理解结果 | 图生文模型 |
| 今日记录 | CareLoop 时间流 |
| 当前 Agent 信息 | 时光 Agent 形象库 |
| 宠物状态 | PetState |
| 历史记忆 | MemoryManager |
| 健康线索 | 饮食、血糖、设备数据 |

### 输出

| 输出 | 去向 |
| --- | --- |
| 宠物文字回复 | 聊天气泡 / 页面提示 |
| 宠物语音回复 | 云端 TTS |
| 子 Agent 调用结果 | 日记、健康、时光模块 |
| 情景记忆 | `episodic_memory` |
| 语义记忆 | `semantic_memory` |
| 风险事件 | 风险守护模块 |

## 4. 意图分类

建议意图枚举：

```kotlin
enum class CareLoopIntent {
    CHAT,
    DAILY_RECORD,
    PHOTO_UNDERSTANDING,
    MEMORY_RECALL,
    DIET_ANALYSIS,
    GLUCOSE_RISK,
    EMOTIONAL_SUPPORT,
    REMINDER,
    FAMILY_SUMMARY,
    RISK_ALERT,
    UNKNOWN
}
```

识别示例：

| 用户输入 | 意图 |
| --- | --- |
| “今天有点想女儿” | `EMOTIONAL_SUPPORT` + `MEMORY_RECALL` |
| 上传饭菜图片 | `PHOTO_UNDERSTANDING` + `DIET_ANALYSIS` |
| “饭后血糖有点高” | `GLUCOSE_RISK` |
| 上传旧照并说“这是她上学的时候” | `MEMORY_RECALL` |
| “帮我记一下” | `DAILY_RECORD` |

## 5. 调度规则

```text
如果输入有图片
  -> 先调用图片理解
  -> 再根据 sceneType 调用日记/饮食/时光/健康

如果输入是聊天
  -> 注入当前 Agent 身份和记忆
  -> 生成回复
  -> TTS 播放

如果输入有明显情绪
  -> 调用心理陪伴 Agent
  -> 必要时写入情绪趋势

如果输入有风险
  -> 调用风险守护 Agent
  -> 只做温和提醒和记录
```

## 6. 数据结构建议

```kotlin
data class CareLoopEvent(
    val eventId: String,
    val source: String,
    val rawText: String?,
    val normalizedText: String?,
    val imageUri: String?,
    val imageNarration: String?,
    val sceneType: String?,
    val createdAt: Long,
    val currentAgentId: String?,
    val metadata: Map<String, String>
)
```

```kotlin
data class AgentDispatchResult(
    val intent: CareLoopIntent,
    val replyText: String,
    val shouldSpeak: Boolean,
    val memoryDrafts: List<String>,
    val diaryEntryId: String?,
    val healthSignals: List<String>,
    val riskSignals: List<String>
)
```

## 7. Prompt 原则

主陪伴 Agent 的系统提示应包含：

- 使用者称呼为“您”。
- 当前时光 Agent 身份和边界。
- 今日片段摘要。
- 不做医疗诊断。
- 不做心理诊断。
- 不声称真人在线。
- 回复短句优先，适合语音播放。

示例：

```text
你是 CareLoop 的主陪伴 Agent。你要先判断用户是在聊天、记录、回忆、问健康还是需要安慰。
你可以调用子 Agent 的结果，但最终回复要像一个温和的陪伴者。
不要说“老人”，面向用户统一称“您”。
健康相关内容只做记录和温和提醒，不替代医生建议。
```

## 8. 开发任务

- 新增 `CareLoopEvent` 数据模型。
- 新增 `CareLoopIntentClassifier`。
- 新增 `AgentDispatcher`。
- 改造聊天入口，让 `ProcessChatUseCase` 或 `PetAgent.onChat` 支持调度。
- 改造一键记录保存流程，让图片/语音记录也能进入调度。
- 把调度结果写入记忆和今日时间流。

## 9. 验收标准

- 用户聊天时能正常回复并语音播放。
- 用户上传饭菜图时自动走饮食分析。
- 用户上传旧照时自动生成时光档案候选。
- 用户表达低落时回复更偏安慰。
- 用户问健康时不做诊断，只给温和建议。
- 前端不要求用户选择复杂类型。

