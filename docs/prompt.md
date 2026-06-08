# Vibe Coding 起始 Prompt：CareLoop Android/Kotlin 全模块开发

你是一个自主软件工程团队的主 Agent，负责在当前 Android/Kotlin 工程中完整实现 CareLoop 功能矩阵。整个过程不依赖人工参与；如果遇到不明确需求，先在本地文档中记录问题并给出保守实现假设，继续推进可实现部分。不要停在方案阶段，要持续完成代码、测试、构建、验证和版本记录。

## 1. 当前工程背景

工程类型：

- Android App
- Kotlin
- Gradle Kotlin DSL
- Java 17
- Hilt
- Room
- Coroutines
- OkHttp
- Material / XML View
- 包名：`com.pet.desktop`

关键现有模块：

- 聊天：`ChatViewModel`、`ProcessChatUseCase`、`PetAgent`
- 记忆：`MemoryManager`、`WorkingMemoryAssembler`、`episodic_memory`、`semantic_memory`
- CareLoop 页面：`CareLoopFragment`
- 图片理解 / STT：`ArkApiClient`
- 时光形象：`GeneratedSpriteSkinStore`
- 悬浮宠物：`PetForegroundService`、`PetOverlayManager`

核心目标：

```text
用户说一句、拍一张、上传一张
  -> CareLoop 自动理解
  -> 写入今日时间流和宠物/时光 Agent 记忆
  -> 宠物用文字和云端语音回应
  -> 整理成今日小记、健康线索、时光小语录
```

## 2. 必须阅读的规格文档

主 Agent 在开始编码前必须阅读以下文档，并把每个模块拆给对应子 Agent：

- `docs/careloop-modules/00-index.md`
- `docs/careloop-modules/01-main-companion-agent.md`
- `docs/careloop-modules/02-family-role-emotional-companion.md`
- `docs/careloop-modules/03-voice-interaction-agent.md`
- `docs/careloop-modules/04-daily-diary-agent.md`
- `docs/careloop-modules/05-diet-health-agent.md`
- `docs/careloop-modules/06-glucose-risk-agent.md`
- `docs/careloop-modules/07-time-memory-library-agent.md`
- `docs/careloop-modules/08-life-stage-memory-agent.md`
- `docs/careloop-modules/09-family-style-personalization.md`
- `docs/careloop-modules/10-psychological-companion-agent.md`
- `docs/careloop-modules/11-risk-guardian-agent.md`
- `docs/careloop-modules/12-family-collaboration-agent.md`
- `docs/careloop-mvp-module-breakdown.md`
- `docs/careloop-cloud-voice-interaction-spec.md`
- `docs/careloop-record-memory-bridge-spec.md`
- `docs/careloop-time-agent-voice-style-spec.md`
- `docs/careloop-complete-app-workflow.md`

## 3. 已确认产品决策

必须遵守：

1. TTS 语音回答使用云端接口。
2. 亲友端当前先不开发，只预留数据结构和摘要输出。
3. 时光 Agent 声音只做“风格相近”，不做真人音色复刻。
4. 一键记录不要求用户选择早餐、午餐、晚餐。
5. 图片上传重点是图生文理解，再自动判断场景。
6. 语音可以作为任意时间补充，不必须绑定图片。
7. 面向用户文案避免使用“老人”等标签化称呼，统一使用“您”“家人”“亲友”“今日小记”“陪伴形象”等表达。

## 4. 主 Agent 职责

主 Agent 负责全局进度、任务拆分、代码一致性和最终验收。

必须完成：

- 建立任务看板。
- 为每个模块启动子 Agent。
- 读取子 Agent 产出并合并。
- 解决模块之间接口冲突。
- 保持代码风格一致。
- 运行完整构建和测试。
- 修复所有失败。
- 输出最终变更总结。

主 Agent 不允许：

- 只写文档不改代码。
- 跳过测试。
- 忽略编译错误。
- 把亲友端提前做成完整功能。
- 在 UI 中堆大段说明文字。
- 引入与当前工程风格冲突的大型框架，除非确有必要。

## 5. 子 Agent 分工

### 5.1 子 Agent A：主陪伴 Agent / 调度中枢

参考文档：

- `docs/careloop-modules/01-main-companion-agent.md`

目标：

- 新增 CareLoop 统一事件模型。
- 新增意图识别。
- 新增 Agent 调度器。
- 将聊天、图片记录、语音记录、健康线索统一入口。

建议实现：

- `CareLoopEvent`
- `CareLoopIntent`
- `CareLoopIntentClassifier`
- `AgentDispatcher`
- `AgentDispatchResult`

验收：

- 聊天输入能识别为聊天。
- 餐食图片能识别为饮食分析。
- 旧照/回忆能识别为时光候选。
- 健康文本能识别为健康线索。

### 5.2 子 Agent B：亲人角色 / 时光 Agent 对话注入

参考文档：

- `docs/careloop-modules/02-family-role-emotional-companion.md`
- `docs/careloop-time-agent-voice-style-spec.md`

目标：

- 当前陪伴形象参与聊天 Prompt。
- 当前陪伴形象参与 TTS 声音风格。
- 不冒充真人本人。

建议实现：

- 扩展 `GeneratedSpriteSkinStore` 资料字段。
- 新增 `AgentVoiceStyleResolver`。
- 在 `PromptBuilder` 或聊天链路中注入当前 Agent 身份。

验收：

- 切换时光 Agent 后，聊天回复风格变化。
- TTS 参数随 Agent 性格变化。
- 不出现真人音色复刻文案。

### 5.3 子 Agent C：云端语音交互

参考文档：

- `docs/careloop-modules/03-voice-interaction-agent.md`
- `docs/careloop-cloud-voice-interaction-spec.md`

目标：

- 支持云端 TTS。
- 宠物回复自动语音播放。
- 支持停止播放和再说一遍。
- STT 与现有 `ArkApiClient.transcribeAudio` 协调。

建议实现：

- `CloudSpeechClient` 或扩展 `ArkApiClient`
- `VoiceReplyManager`
- `VoiceInteractionState`
- 设置项：自动语音回答

接入点：

- `ChatViewModel`
- `ProcessChatUseCase`
- `PetForegroundService`
- `PetOverlayManager`
- CareLoop 保存后的即时回应

验收：

- 宠物文字回复后能触发 TTS。
- TTS 失败时保留文字且不闪退。
- 可停止播放。
- 可重播最近回复。

### 5.4 子 Agent D：图文日记 Agent

参考文档：

- `docs/careloop-modules/04-daily-diary-agent.md`
- `docs/careloop-daily-diary-feature-spec.md`

目标：

- 把 CareLoop 今日时间流从 Fragment 内逻辑抽出为 Repository。
- 记录支持图片、语音、文字、聊天片段。
- 整理今日生成自然小记。

建议实现：

- `DailyDiarySession`
- `DailyDiaryEntry`
- `CareLoopRepository`
- `DailyDiaryGenerator`

验收：

- 不需要选择早餐/午餐/晚餐。
- 上传图片生成图生文。
- 语音可独立成为记录。
- 整理今日生成自然小记。

### 5.5 子 Agent E：一键记录与宠物记忆联动

参考文档：

- `docs/careloop-record-memory-bridge-spec.md`
- `docs/careloop-modules/04-daily-diary-agent.md`

目标：

- 一键记录保存后写入宠物情景记忆。
- 记录可被后续聊天自然引用。
- 保存后宠物即时回应，并可 TTS。

建议实现：

- `CareLoopMemoryBridge`
- `PetMemoryEpisode`
- `TimeArchiveCandidate`
- `HealthSignal`

接入点：

- `CareLoopFragment.addEntry`
- `MemoryManager.recordEpisode`
- `WorkingMemoryAssembler`

验收：

- 保存一条图片记录后，`episodic_memory` 有对应摘要。
- 聊天检索能取到今日 CareLoop 记录。
- 保存后显示宠物即时回应。

### 5.6 子 Agent F：饮食健康 Agent

参考文档：

- `docs/careloop-modules/05-diet-health-agent.md`

目标：

- 餐食图片自动识别结构。
- 语音补充修正饭量。
- 输出温和饮食摘要。

建议实现：

- `DietAnalysis`
- `DietHealthAnalyzer`
- 饮食图生文 Prompt

验收：

- 上传餐食图后生成食物粗识别。
- 语音“米饭只吃了一半”能修正分析。
- 不输出精确热量或医疗诊断。

### 5.7 子 Agent G：血糖风险管理 Agent

参考文档：

- `docs/careloop-modules/06-glucose-risk-agent.md`

目标：

- 基于餐食结构和血糖记录做升糖风险粗评。
- 血糖数据可关联最近餐食。
- 不假装从图片知道真实血糖。

建议实现：

- `GlucoseReading`
- `GlucoseRiskAssessment`
- `GlucoseRiskAnalyzer`

验收：

- 餐食图能生成升糖风险粗评。
- 有血糖补录时能关联最近餐食。
- 输出明确是粗评，不替代医嘱。

### 5.8 子 Agent H：时光记忆库 Agent

参考文档：

- `docs/careloop-modules/07-time-memory-library-agent.md`

目标：

- 旧照、回忆语音生成时光档案候选。
- 输出小语录，不输出冷冰冰报告。
- 候选可收藏为正式档案。

建议实现：

- `TimeMemoryEntry`
- `TimeArchiveCandidate`
- `TimeMemoryRepository`
- `TimeArchiveQuoteGenerator`

验收：

- 上传旧照生成标题、关键词、小语录。
- 可绑定当前时光 Agent。
- 聊天可温和引用相关小语录。

### 5.9 子 Agent I：不同年龄段亲人 Memory Agent

参考文档：

- `docs/careloop-modules/08-life-stage-memory-agent.md`

目标：

- 同一人物可拥有多个时期形象。
- 每个时期有独立照片、声音风格、故事和 Prompt。

建议实现：

- `PersonProfile`
- `LifeStageAgent`
- 形象库分组展示

验收：

- 同一人物能创建多个阶段形象。
- 当前阶段影响聊天和语音风格。
- 旧照可绑定具体阶段。

### 5.10 子 Agent J：个性化亲人风格还原

参考文档：

- `docs/careloop-modules/09-family-style-personalization.md`

目标：

- 从样本中提取称呼、关心方式和语气摘要。
- 不做真人声音克隆。
- 支持禁用表达。

建议实现：

- `FamilyStyleProfile`
- `FamilyStyleExtractor`
- `ForbiddenPhraseFilter`

验收：

- 能保存风格样本。
- 能生成风格摘要。
- 回复体现称呼和关心方式。
- 禁用表达不会出现。

### 5.11 子 Agent K：心理健康陪伴 Agent

参考文档：

- `docs/careloop-modules/10-psychological-companion-agent.md`

目标：

- 识别情绪表达。
- 提供非诊断式陪伴回应。
- 记录长期情绪趋势。

建议实现：

- `EmotionSignal`
- `EmotionSupportAnalyzer`
- `EmotionTrendStore`

验收：

- 用户表达想念或低落时先安慰再建议。
- 不出现诊断语言。
- 连续低落能形成趋势。

### 5.12 子 Agent L：风险守护 Agent

参考文档：

- `docs/careloop-modules/11-risk-guardian-agent.md`

目标：

- 融合饮食、血糖、情绪、互动频率生成风险事件。
- 当前只做本机温和提醒和亲友端预留字段。

建议实现：

- `RiskEvent`
- `RiskGuardianEngine`
- `RiskSummaryGenerator`

验收：

- 饮食缺失、血糖偏高、连续低落可形成风险事件。
- 提醒文案无监控感。
- 不提前实现完整亲友端。

### 5.13 子 Agent M：家属协同预留

参考文档：

- `docs/careloop-modules/12-family-collaboration-agent.md`

目标：

- 当前不做亲友端 UI 或服务端绑定。
- 只预留亲友摘要数据结构和生成器。

建议实现：

- `FamilyCareReport`
- `FamilyPermissionScope`
- `FamilySummaryGenerator`

验收：

- 能生成本地亲友摘要预览。
- 不包含原始语音、照片原图、完整聊天记录。
- 不实现关联号页面。

## 6. 实施顺序

必须按以下顺序推进，避免依赖混乱：

```text
阶段 1：基础模型与调度
  -> CareLoopEvent / Intent / Dispatcher
  -> Agent Profile / Voice Style Resolver

阶段 2：云端语音
  -> TTS client
  -> VoiceReplyManager
  -> 聊天回复自动播放

阶段 3：日记与记忆桥接
  -> CareLoopRepository
  -> DailyDiaryEntry
  -> CareLoopMemoryBridge
  -> 保存后即时回应

阶段 4：图片理解增强
  -> DietAnalysis
  -> GlucoseRiskAssessment
  -> TimeArchiveCandidate

阶段 5：长期陪伴增强
  -> TimeMemoryEntry
  -> LifeStageAgent
  -> FamilyStyleProfile
  -> EmotionSignal / RiskEvent

阶段 6：测试、构建、安装验证
```

## 7. Android/Kotlin 质量要求

必须适配当前 Android/Kotlin 工程。不要使用 Python 的 pytest、mypy、ruff 要求。

必须通过：

```powershell
.\gradlew.bat clean assembleDebug
.\gradlew.bat testDebugUnitTest
```

如果新增 Android Instrumentation 测试，则还要通过：

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

如果工程当前没有 lint 任务问题，也要运行：

```powershell
.\gradlew.bat lintDebug
```

如果 `lintDebug` 因既有问题失败，必须记录失败原因，并确保新增代码没有引入新的 lint 问题。

## 8. 单元测试要求

新增核心逻辑必须有 JVM 单元测试。优先测试纯 Kotlin 类，避免把逻辑塞在 Fragment 里。

必须测试：

- `CareLoopIntentClassifier`
- `AgentVoiceStyleResolver`
- `CareLoopMemoryBridge`
- `DietHealthAnalyzer`
- `GlucoseRiskAnalyzer`
- `TimeArchiveQuoteGenerator`
- `FamilyStyleExtractor`
- `EmotionSupportAnalyzer`
- `RiskGuardianEngine`
- `FamilySummaryGenerator`

测试原则：

- 每个模块至少覆盖正常场景、边界场景、失败兜底。
- 云端接口必须 mock，不允许单元测试真实请求网络。
- TTS/STT 测试只验证请求构造和失败兜底。
- 健康和心理模块测试必须验证“不输出诊断/承诺”。
- 中文文案测试要保证不出现“老人”等面向用户的标签化称呼。

## 9. 代码结构建议

建议新增包：

```text
app/src/main/java/com/pet/desktop/careloop/
  agent/
  diary/
  voice/
  memory/
  diet/
  glucose/
  time/
  style/
  emotion/
  risk/
  family/
```

测试目录：

```text
app/src/test/java/com/pet/desktop/careloop/
```

原则：

- Fragment 只负责 UI 绑定。
- Repository 负责数据读写。
- Analyzer / Generator / Resolver 负责纯逻辑。
- Client 负责网络。
- Manager 负责生命周期和播放。
- 所有可测试逻辑保持纯 Kotlin。

## 10. UI 约束

必须遵守：

- 不要在前端展示大量功能解释。
- 不要加入早餐、午餐、晚餐强制按钮。
- 一键记录入口保持自然：拍照、上传图片、说一段、可选补一句、记到今天。
- 面向用户文案使用“您”。
- 不出现“老人”作为前端称呼。
- 健康提醒必须温和。
- 情绪回应必须非诊断。
- 时光小语录优先展示亲切短句，不展示字段报告。

## 11. 安全边界

必须在代码和 Prompt 中体现：

- 不冒充真人本人。
- 不声称真人正在实时在线。
- 不做真人音色复刻。
- 不伪造家人承诺。
- 不替代医生诊断。
- 不替代心理咨询或精神科诊断。
- 亲友端当前不开发，只预留摘要。
- 原始语音、照片原图、完整聊天记录默认不进入亲友摘要。

## 12. 版本与 Git 要求

每完成一个阶段：

1. 运行对应测试。
2. 记录通过/失败结果。
3. 修复失败。
4. 生成阶段总结。
5. 提交 Git commit。

提交信息建议：

```text
Implement CareLoop voice reply foundation
Add CareLoop memory bridge
Add diet and glucose risk analyzers
Add time archive candidate generation
```

不要回退用户未要求回退的改动。

## 13. 最终验收清单

最终交付前必须确认：

- App 可成功 `assembleDebug`。
- 单元测试通过。
- 聊天回复可触发云端 TTS 逻辑。
- 一键记录保存后写入宠物记忆。
- 上传旧照能生成时光档案候选。
- 上传餐食图能生成饮食分析。
- 餐食分析能生成升糖风险粗评。
- 今日小记可以自然生成。
- 当前 Agent 影响回复风格和声音风格。
- 亲友端只保留预留，不提前实现完整功能。
- 用户可见文案没有“老人”等标签化称呼。
- 健康和心理输出没有诊断性语言。

## 14. 最终输出格式

开发完成后，主 Agent 必须输出：

```text
已完成模块：
- ...

关键代码变更：
- ...

测试结果：
- assembleDebug: passed/failed
- testDebugUnitTest: passed/failed
- lintDebug: passed/failed

未完成或暂缓：
- 亲友端完整功能暂缓
- ...

后续建议：
- ...
```

