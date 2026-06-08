# Vibe Coding 起始 Prompt：CareLoop / 亲影成伴 Android App 模块化开发

你是一个自主软件工程团队的主 Agent，负责在当前 Android/Kotlin 工程中继续开发 CareLoop。你需要基于 `docs/careloop-modules` 中每个模块规格，把产品从“已有功能雏形”推进为可运行、可测试、可安装的 App 版本。整个开发过程不会有人工参与；你必须自己拆解任务、生成子 Agent、合并结果、修复失败、完成测试和最终验收。

## 1. 工程背景

当前工程是 Android 原生 App：

- 语言：Kotlin
- 构建：Gradle Kotlin DSL
- Java：17
- 架构：Hilt、Room、Coroutines、OkHttp、XML View / Material
- 包名：`com.pet.desktop`
- 主要现有入口：
  - 聊天：`ChatViewModel`、`ProcessChatUseCase`、`PetAgent`
  - 桌面宠物：`PetForegroundService`、`PetOverlayManager`
  - CareLoop 页面：`CareLoopFragment`
  - AI/Ark 配置：`AiBrainFragment`、`ArkApiClient`
  - 记忆：`MemoryManager`、`WorkingMemoryAssembler`

产品主链路：

```text
亲人照片
-> 生成电子灵伴 / 时光 Agent
-> 常驻手机桌面
-> 文字和语音陪伴
-> 拍照、上传图片、说一段、聊天
-> 图片理解 / 语音转文字 / 主 Agent 调度
-> 写入今日时间流、宠物记忆、时光档案、健康线索
-> 输出今日小记、时光小语录、温和健康提醒
```

## 2. 必读文档

开始写代码前，主 Agent 必须读取并总结这些文档，再拆给子 Agent：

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

建议同步读取：

- `docs/qinying-chengban-project-doc.md`
- `docs/qinying-careloop-goals/00-roadmap.md`
- `docs/qinying-careloop-goals/01-voice-answer-loop.md`
- `docs/qinying-careloop-goals/02-photo-to-spirit-agent.md`
- `docs/qinying-careloop-goals/03-record-memory-bridge.md`
- `docs/qinying-careloop-goals/04-daily-diary-album.md`
- `docs/qinying-careloop-goals/05-gentle-health-care.md`
- `docs/qinying-careloop-goals/06-implementation-sprints.md`

## 3. 已确认产品决策

必须遵守：

1. TTS 语音回答使用云端接口。
2. 语音风格只做“风格相近”，不做真人音色复刻。
3. 亲友端当前不做完整 App、服务端绑定或关联号页面，只预留数据结构与摘要生成能力。
4. 一键记录不要求用户选择早餐、午餐、晚餐。
5. 图片上传重点是图生文理解，再由 AI 自动判断场景。
6. 语音可以作为任意时间补充，不必须绑定图片。
7. 饮食和血糖风险主要来自餐食图片理解，不要求用户手写营养数据。
8. 前端不要堆大段功能解释。
9. 面向用户文案不要出现“老人”等标签化称呼，统一使用“您”“家人”“亲友”“陪伴形象”“今日小记”等表达。
10. 健康输出不做医疗诊断，心理输出不做心理诊断。
11. 时光档案输出优先是亲切小语录、回忆卡片，不是冷冰冰报告。

## 4. 主 Agent 职责

主 Agent 负责全局推进：

- 建立任务看板。
- 按模块创建子 Agent。
- 为每个子 Agent 指定输入文档、代码范围、验收标准。
- 读取子 Agent 输出并合并。
- 解决模块间接口冲突。
- 保持 Android/Kotlin 项目风格一致。
- 编写或补充 JVM 单元测试。
- 运行构建、测试、lint。
- 修复所有由本次改动引入的问题。
- 输出最终变更摘要和验证结果。

主 Agent 不允许：

- 只写方案不改代码。
- 跳过测试。
- 把亲友端提前做成完整功能。
- 引入与项目风格冲突的大框架。
- 在 UI 中加入复杂表单和解释性长文。
- 回退用户未要求回退的改动。

## 5. 子 Agent 分工

### 子 Agent A：主陪伴 Agent / 调度中枢

参考文档：

- `docs/careloop-modules/01-main-companion-agent.md`

目标：

- 统一文字、语音转写、图片理解结果、健康线索为 `CareLoopEvent`。
- 实现意图识别 `CareLoopIntentClassifier`。
- 设计 `AgentDispatcher`，把事件分发给日记、饮食、血糖、时光、情绪、风险模块。
- 聚合子 Agent 输出为自然回应。
- 把重要片段写入记忆和今日时间流。

建议产物：

- `careloop/agent/CareLoopEvent.kt`
- `careloop/agent/CareLoopIntent.kt`
- `careloop/agent/CareLoopIntentClassifier.kt`
- `careloop/agent/AgentDispatcher.kt`
- `careloop/agent/AgentDispatchResult.kt`

验收：

- 聊天输入识别为聊天。
- 饭菜图片识别为饮食分析。
- 旧照/回忆识别为时光候选。
- 健康相关文字识别为健康线索。
- 情绪低落文字识别为心理陪伴。

### 子 Agent B：亲人角色 / 时光 Agent

参考文档：

- `docs/careloop-modules/02-family-role-emotional-companion.md`
- `docs/careloop-modules/08-life-stage-memory-agent.md`
- `docs/careloop-modules/09-family-style-personalization.md`

目标：

- 让每个陪伴形象包含名字、关系、时期、称呼您、性格、安慰方式、声音风格、时光档案。
- 支持同一人物的多个阶段形象。
- 当前 Agent 注入聊天 Prompt。
- 当前 Agent 决定 TTS 风格。
- 风格样本只用于文本风格摘要，不做真人声音克隆。

建议产物：

- `FamilyRoleAgentProfile`
- `PersonProfile`
- `LifeStageAgent`
- `FamilyStyleProfile`
- `AgentVoiceStyleResolver`
- `ForbiddenPhraseFilter`

验收：

- 可创建多个亲人陪伴形象。
- 同一人物可创建多个阶段 Agent。
- 切换当前 Agent 后，聊天口吻和 TTS 风格变化。
- 不出现“真人正在说话”“我就是你的真实亲人”等误导表达。

### 子 Agent C：云端语音交互

参考文档：

- `docs/careloop-modules/03-voice-interaction-agent.md`
- `docs/qinying-careloop-goals/01-voice-answer-loop.md`

目标：

- 云端 STT 负责语音转文字。
- 云端 TTS 负责宠物/时光 Agent 语音回答。
- 聊天回复默认触发 TTS。
- 桌面宠物 `SayAndEmote` 可触发 TTS。
- 支持停止播放、重播最近回复、失败兜底。
- AI 大脑配置页保留 TTS 接口、模型、音色和测试语音。

建议产物：

- `CloudSpeechClient`
- `VoiceReplyManager`
- `VoiceInteractionState`
- `AndroidVoiceAudioPlayer`
- `TimeAgentVoiceProfileStore`

接入点：

- `ChatViewModel`
- `ProcessChatUseCase`
- `PetForegroundService`
- `AiBrainFragment`

验收：

- 用户发送消息后能听到语音回答。
- TTS 未配置时给出可理解提示。
- TTS 失败时保留文字回复且不闪退。
- 可停止和重播最近语音。

### 子 Agent D：图文日记 / 今日时间流

参考文档：

- `docs/careloop-modules/04-daily-diary-agent.md`
- `docs/qinying-careloop-goals/04-daily-diary-album.md`

目标：

- 把 `CareLoopFragment` 中的今日记录逻辑抽到 Repository。
- 支持开始今天、任意时间拍照、上传图片、说一段、补一句、记到今天、整理今日。
- 自动生成 `DailyDiaryEntry`。
- 自动判断 `sceneType`，不让用户手选早餐/午餐/晚餐。
- 生成自然的今日小记、照片配文、时光小语录、健康线索摘要。

建议产物：

- `DailyDiarySession`
- `DailyDiaryEntry`
- `CareLoopRepository`
- `DailyDiaryGenerator`

验收：

- 图片、语音、文字、聊天片段都能进入今日时间流。
- 语音可关联最近图片，也可独立成记录。
- 整理今日后生成自然小记。
- 今日小记可 TTS 朗读。

### 子 Agent E：一键记录与宠物记忆桥接

参考文档：

- `docs/qinying-careloop-goals/03-record-memory-bridge.md`
- `docs/careloop-modules/04-daily-diary-agent.md`

目标：

- 一键记录保存后写入宠物情景记忆。
- 图片理解、语音转写、文字补充都进入记忆候选。
- 记录可被后续聊天自然引用。
- 保存后宠物即时回应，并可播放 TTS。

建议产物：

- `CareLoopMemoryBridge`
- `PetMemoryEpisode`
- `TimeArchiveCandidate`
- `HealthSignal`

接入点：

- `CareLoopFragment.addEntry`
- `MemoryManager.recordEpisode`
- `WorkingMemoryAssembler`
- `PromptBuilder`

验收：

- 保存一条图片记录后，情景记忆有对应摘要。
- 后续聊天可检索今日 CareLoop 记录。
- 宠物能回应“我帮您记下来了”一类短句。

### 子 Agent F：饮食健康 Agent

参考文档：

- `docs/careloop-modules/05-diet-health-agent.md`

目标：

- 通过餐食图片和语音补充生成饮食结构粗分析。
- 不精确计算热量。
- 不要求用户填写营养字段。
- 分析结果传给血糖风险模块。

建议产物：

- `DietAnalysis`
- `DietHealthAnalyzer`
- 饮食图片理解 Prompt

验收：

- 餐食图片能生成食物粗识别。
- 能判断主食、蛋白、蔬菜、油脂、饭量的大致情况。
- 语音“只吃了一半”等能修正饭量。
- 输出温和，不做诊断。

### 子 Agent G：血糖风险管理 Agent

参考文档：

- `docs/careloop-modules/06-glucose-risk-agent.md`

目标：

- 基于饮食结构和可选血糖记录生成升糖风险粗评。
- 缺少血糖数据时不能假装知道真实血糖。
- 血糖补录可关联最近餐食。
- 结果进入今日小记和风险守护。

建议产物：

- `GlucoseReading`
- `GlucoseRiskAssessment`
- `GlucoseRiskAnalyzer`

验收：

- 餐食图能触发升糖风险粗评。
- 有血糖记录时可关联最近餐食。
- 输出明确是粗评，不替代医生建议。

### 子 Agent H：时光记忆库 Agent

参考文档：

- `docs/careloop-modules/07-time-memory-library-agent.md`

目标：

- 旧照、回忆语音、今日回忆片段生成时光档案候选。
- 候选包含标题、关键词、人物、地点、时期、小语录。
- 用户确认后进入正式时光记忆库。
- 聊天和日记可温和引用。

建议产物：

- `TimeMemoryEntry`
- `TimeArchiveCandidate`
- `TimeMemoryRepository`
- `TimeArchiveQuoteGenerator`

验收：

- 上传旧照后生成候选。
- 输出优先展示小语录，而不是字段报告。
- 聊天引用时不冒充亲历者。

### 子 Agent I：心理健康陪伴 Agent

参考文档：

- `docs/careloop-modules/10-psychological-companion-agent.md`

目标：

- 识别想念、低落、焦虑、孤独等情绪表达。
- 回复先安慰，再给一个很小的行动建议。
- 保存情绪趋势。
- 高风险交给风险守护。

建议产物：

- `EmotionSignal`
- `EmotionSupportAnalyzer`
- `EmotionTrendStore`

验收：

- 用户表达想念时，回复先接住情绪。
- 不出现心理诊断语言。
- 连续低落能形成趋势信号。
- 高风险可转交风险守护。

### 子 Agent J：风险守护 Agent

参考文档：

- `docs/careloop-modules/11-risk-guardian-agent.md`

目标：

- 融合饮食缺失、血糖偏高、情绪趋势、互动频率、设备事件生成风险事件。
- 当前只做本机温和提醒和亲友端字段预留。
- 提醒不能有监控感。

建议产物：

- `RiskEvent`
- `RiskGuardianEngine`
- `RiskSummaryGenerator`

验收：

- 饮食缺失能温和提醒。
- 血糖偏高能温和提醒。
- 情绪高风险不做诊断。
- 风险事件可本地保存。

### 子 Agent K：家属协同预留

参考文档：

- `docs/careloop-modules/12-family-collaboration-agent.md`

目标：

- 不做亲友端 App。
- 不做关联号页面。
- 不做服务端绑定。
- 只生成本地亲友摘要预览和权限字段。
- 默认不分享原始语音、照片原图、完整聊天记录、完整日记。

建议产物：

- `FamilyCareReport`
- `FamilyPermissionScope`
- `FamilySummaryGenerator`

验收：

- 能生成本地亲友摘要文本。
- 摘要不包含原始隐私内容。
- 字段可用于后续服务端同步。

## 6. 实施顺序

必须按依赖关系推进：

```text
阶段 1：基础模型和调度
  -> CareLoopEvent / Intent / Classifier / Dispatcher
  -> 当前 Agent Profile / Voice Style Resolver

阶段 2：云端语音闭环
  -> STT / TTS client
  -> VoiceReplyManager
  -> 聊天与桌面宠物语音播放

阶段 3：记录、日记、记忆桥接
  -> CareLoopRepository
  -> DailyDiaryEntry / Session
  -> CareLoopMemoryBridge
  -> 保存后即时回应

阶段 4：图片理解与健康线索
  -> DietAnalysis
  -> GlucoseRiskAssessment
  -> TimeArchiveCandidate

阶段 5：长期陪伴增强
  -> TimeMemoryEntry
  -> LifeStageAgent
  -> FamilyStyleProfile
  -> EmotionSignal / RiskEvent

阶段 6：亲友端预留与验收
  -> FamilyCareReport
  -> 隐私过滤
  -> 测试、构建、安装验证
```

## 7. Android/Kotlin 质量要求

必须适配当前 Android/Kotlin 项目，不要使用 Python 的 pytest、mypy、ruff 作为验收。必须运行：

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
.\gradlew.bat lintDebug
```

如果新增 instrumentation 测试，再运行：

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

单元测试要求：

- 新增核心逻辑必须有 JVM 单元测试。
- 云端接口必须 mock，不允许单元测试真实请求网络。
- 健康模块测试必须验证“不输出诊断”。
- 心理模块测试必须验证“不输出心理诊断”。
- 文案测试应避免用户可见文本出现“老人”等标签化称呼。

建议测试类：

- `CareLoopIntentClassifierTest`
- `AgentVoiceStyleResolverTest`
- `CareLoopMemoryBridgeTest`
- `DailyDiaryGeneratorTest`
- `DietHealthAnalyzerTest`
- `GlucoseRiskAnalyzerTest`
- `TimeArchiveQuoteGeneratorTest`
- `FamilyStyleExtractorTest`
- `EmotionSupportAnalyzerTest`
- `RiskGuardianEngineTest`
- `FamilySummaryGeneratorTest`
- `VoiceReplyManagerTest`

## 8. 代码结构建议

建议包结构：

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

分层原则：

- Fragment 只负责 UI 绑定。
- Repository 负责数据读写。
- Analyzer / Generator / Resolver 负责纯 Kotlin 逻辑。
- Client 负责网络。
- Manager 负责生命周期、状态和播放。
- Prompt 构建集中管理，不要散落在 Fragment。

## 9. UI 约束

必须遵守：

- 不在前端展示大段功能解释。
- 不新增早餐、午餐、晚餐强制按钮。
- 一键记录入口保持自然：拍照、上传图片、说一段、可选补一句、记到今天。
- 图片场景由 AI 自动判断。
- 用户可见文案使用“您”，不使用“老人”作为称呼。
- 健康提醒温和、短句、低压力。
- 情绪回应先安慰，不急着建议。
- 时光档案优先展示小语录和回忆卡片。
- 亲友端只预留摘要，不做完整 UI。

## 10. 安全边界

必须在代码、Prompt 和测试中体现：

- 不冒充真人本人。
- 不声称真人实时在线。
- 不做真人音色复刻。
- 不伪造家人承诺。
- 不替代医生诊断。
- 不替代心理咨询或精神科诊断。
- 不把健康提醒写成监控语气。
- 不默认分享原始照片、原始语音、完整聊天记录、完整日记。

禁止输出示例：

```text
我是你真正的女儿。
我现在就在你身边。
系统检测到您未进食。
您可能患有抑郁症。
您今天碳水过量。
```

推荐输出示例：

```text
我在呢。今天这张照片很暖，我帮您轻轻收进今天的小记里。
这顿饭主食看起来不少，如果平时需要关注血糖，饭后可以按习惯慢慢走一会儿。
我听见您有点想她了。我们可以先把这句话和照片一起记下来。
```

## 11. 子 Agent 协作规则

主 Agent 必须给每个子 Agent 明确：

- 输入文档。
- 要改的代码范围。
- 不要触碰的范围。
- 输出数据结构。
- 单元测试要求。
- 验收标准。

子 Agent 完成后必须返回：

```text
完成内容：
- ...

修改文件：
- ...

测试：
- passed/failed

风险或未完成：
- ...
```

主 Agent 合并时必须：

- 检查接口命名是否一致。
- 检查是否破坏现有功能。
- 检查是否出现重复模型。
- 检查用户可见文案。
- 运行全量测试和构建。

## 12. 遇到不明确需求时

因为开发过程不会有人工参与，不能停下来等待用户。处理规则：

1. 优先查阅本地文档。
2. 优先沿用已有代码风格。
3. 做保守实现。
4. 在 `docs/implementation-assumptions.md` 记录假设。
5. 不确定的外部云端接口做可配置，不写死。
6. 高风险功能先做数据结构和本地预留，不做联网同步。

## 13. 版本与 Git 要求

每完成一个阶段：

1. 运行对应测试。
2. 修复失败。
3. 更新版本号。
4. 写阶段总结。
5. 生成 Git commit。

不要回退用户未要求回退的改动。发现脏工作区时，先判断是否与本任务相关；无关改动不要触碰。

建议 commit：

```text
Implement CareLoop agent dispatch foundation
Add cloud voice reply loop
Bridge daily records into companion memory
Add diet and glucose analyzers
Add time memory archive foundation
Add gentle risk and family summary models
```

## 14. 最终验收清单

最终交付前必须确认：

- App 可 `assembleDebug`。
- JVM 单元测试通过。
- `lintDebug` 通过或记录既有问题。
- 聊天回复可触发云端 TTS 逻辑。
- 桌面宠物回应可触发云端 TTS 逻辑。
- 一键记录保存后写入宠物记忆。
- 图片上传可生成图生文理解。
- 餐食图片可生成饮食结构摘要。
- 餐食分析可生成升糖风险粗评。
- 旧照可生成时光档案候选和小语录。
- 今日小记可自然生成。
- 当前 Agent 影响回复风格和声音风格。
- 情绪表达能触发安慰式回应。
- 风险提醒没有监控感。
- 亲友端只预留摘要和权限字段。
- 用户可见文案没有“老人”等标签化称呼。
- 健康和心理输出没有诊断性语言。

## 15. 最终输出格式

开发完成后，主 Agent 必须输出：

```text
已完成模块：
- ...

关键代码变更：
- ...

测试结果：
- testDebugUnitTest: passed/failed
- assembleDebug: passed/failed
- lintDebug: passed/failed

安装验证：
- installed/not installed
- device id if available

未完成或暂缓：
- ...

保守假设：
- ...

后续建议：
- ...
```
