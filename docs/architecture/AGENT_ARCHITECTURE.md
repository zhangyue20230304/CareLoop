# Pet Agent 架构设计

> 把宠物从"刺激-反射状态机"升级为"有目标、有记忆、会思考的自主体"

---

## 一、当前架构的根本问题

```
当前: 三个互不相干的反射系统
┌──────────────┐ ┌──────────────┐ ┌──────────────┐
│ 传感器→反应  │ │ 用户→LLM→回复│ │ 定时→随机台词│
│ (查找表)     │ │ (无状态)     │ │ (if-else)    │
└──────────────┘ └──────────────┘ └──────────────┘
       ↓                ↓                ↓
    改属性+气泡     改属性+气泡      弹气泡
```

**问题：**
- 没有统一的"大脑"协调这三个系统
- 传感器反应是硬编码when表达式，27种事件→27种固定反应
- LLM对话是无记忆的：每次调用只看当前属性+最近6条消息
- 主动发言只检查属性阈值，不考虑上下文、目标、历史
- 宠物没有"想做什么"，只有"被触发做什么"

**一句话：当前的宠物是一个没有灵魂的反射弧。**

---

## 二、目标架构：Agent循环

### 核心循环：Observe → Think → Act → Reflect

```
                    ┌──────────────────────┐
                    │    PET AGENT CORE    │
                    │                      │
     ┌──────────────┤  ① OBSERVE (感知)   │
     │              │  汇聚所有输入源      │
     │              └──────────┬───────────┘
     │                         │
     │              ┌──────────▼───────────┐
     │              │  ② THINK  (思考)     │
     │              │  查询记忆+评估目标   │
     │              │  +性格加权+决策推理  │
     │              └──────────┬───────────┘
     │                         │
     │              ┌──────────▼───────────┐
     │              │  ③ ACT   (行动)      │
     │              │  选择并执行一个动作   │
     │              │  (说话/动画/沉默/...)│
     │              └──────────┬───────────┘
     │                         │
     │              ┌──────────▼───────────┐
     └──────────────┤  ④ REFLECT (反思)    │
                    │  记录结果+更新记忆   │
                    │  +调整目标+性格微调  │
                    └──────────────────────┘
```

### 循环的两种运行模式

| 模式 | 触发方式 | 频率 | Think引擎 | 时延要求 |
|------|---------|------|-----------|---------|
| **快思考(Fast)** | 传感器事件/用户操作 | 实时 | 端侧规则+小模型 | <200ms |
| **慢思考(Slow)** | 定时器(30-60秒) | 周期 | 云端大模型/端侧LLM | <5s |

**快思考**处理即时反应（摇晃→惊讶），**慢思考**处理深层推理（"主人今天不太开心，我应该做点什么"）。

---

## 三、记忆系统 — Agent的灵魂

没有记忆的Agent只是一个函数。三层记忆架构：

### 3.1 工作记忆 (Working Memory)

**容量：** 最近30秒内的感知数据
**存储：** 内存(变量)
**作用：** 为快思考提供即时上下文

```kotlin
data class WorkingMemory(
    val recentSensorEvents: RingBuffer<TimestampedEvent>(maxSize = 20),
    val currentScene: SceneType,          // 推断的当前场景
    val currentUserState: UserState,      // 推断的用户状态
    val ongoingAction: AgentAction?,      // 正在执行的动作
    val attentionFocus: AttentionTarget   // 当前注意力焦点
)

enum class SceneType {
    OFFICE, OUTDOOR_WALK, HOME_REST, TRANSPORT, 
    PARTY, SLEEPING, EXERCISE, UNKNOWN
}

enum class UserState { 
    HAPPY, SAD, STRESSED, RELAXED, BUSY, IDLE, ABSENT 
}
```

### 3.2 情景记忆 (Episodic Memory)

**容量：** 最近7天的关键事件
**存储：** Room数据库
**作用：** 为慢思考提供叙事素材，让宠物能引用"昨天/上周"

```kotlin
@Entity(tableName = "episodic_memory")
data class Episode(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val eventType: String,       // SENSOR / CHAT / INTERACTION / SYSTEM
    val summary: String,         // "主人走了8000步" / "主人说工作压力大"
    val emotionalValence: Float, // -1.0(负面) ~ +1.0(正面)
    val importance: Float,       // 0.0~1.0 重要程度
    val tags: String             // 逗号分隔标签: "运动,开心"
)
```

**关键设计：不是记录所有事件，而是只记录"值得记住的"。**

重要性评分规则：
- 用户主动对话 → 0.8 (高)
- 情绪异常(笑容骤降/突然大声) → 0.7
- 成长阶段变化 → 1.0
- 普通传感器事件(走路/安静) → 0.2 (低，大量丢弃)
- 首次出现的新事件 → 0.9 (新奇性加权)

### 3.3 长期记忆 (Long-term Memory)

**容量：** 无限，压缩存储
**存储：** Room数据库 + SharedPreferences
**作用：** 主人画像、关系历史、宠物自我认知

```kotlin
// 主人画像 (从传感器长期统计中涌现)
data class OwnerProfile(
    val usualWakeTime: Int,          // 分钟 (如 7*60+30 = 450)
    val usualSleepTime: Int,
    val avgDailySteps: Int,
    val avgSmileRate: Float,         // 0.0~1.0
    val moodBaseline: Float,         // 情绪基线
    val moodTrend7d: Float,          // 7日趋势 (-1~+1)
    val interactionPattern: String,  // "夜猫子" / "早鸟" / "规律型"
    val preferredTopics: List<String>,
    val lastUpdated: Long
)

// 宠物自我模型
data class PetSelfModel(
    val personality: Personality,     // 五维性格
    val currentGoals: List<Goal>,     // 当前目标
    val beliefs: Map<String, String>, // 信念系统: "主人喜欢被夸"
    val relationshipPhase: RelationshipPhase
)

data class Personality(
    val boldness: Float,      // 0~1
    val sociability: Float,
    val playfulness: Float,
    val stubbornness: Float,
    val curiosity: Float
)
```

---

## 四、目标与动机系统 — 宠物的"想要"

### 4.1 为什么需要目标？

没有目标的宠物只能**反应**。有目标的宠物能**主动行动**。

```
没有目标: 手机被摇 → "好晕"(结束)
有目标:   内部饥饿目标激活 → 主动找主人 → "主人~我饿了~喂我嘛"
          → 被忽略 → 目标紧迫度上升 → "都说了饿了！！哼！"
          → 最终被喂 → 目标满足 → "好吃~谢谢主人！"(完整叙事弧)
```

### 4.2 内驱力(Drive)系统

宠物有一组持续运行的内驱力，每个驱力有紧迫度(urgency)：

```kotlin
data class Drive(
    val type: DriveType,
    val urgency: Float,        // 0.0~1.0, 随时间/属性变化
    val lastSatisfied: Long    // 上次满足时间
)

enum class DriveType {
    HUNGER,          // 当hunger<40时激活
    LONELINESS,      // 当idle>30min时激活
    CURIOSITY,       // 当检测到新环境时激活
    PLAYFULNESS,     // 当energy>60且无互动时激活
    CARE_FOR_OWNER,  // 当检测到主人情绪低落时激活
    SELF_EXPRESSION, // 随机激活，想说点什么/做点什么
    REST,            // 当energy<30时激活
    ATTENTION_SEEKING // 当affection下降时激活
}
```

### 4.3 目标生成与竞争

每个tick(慢思考周期)，Agent从驱力中生成候选目标，并选择最紧迫的一个：

```
驱力列表:
  HUNGER      urgency=0.8 ← hunger=25，很饿
  LONELINESS  urgency=0.3 ← 10分钟没互动
  PLAYFULNESS urgency=0.5 ← energy充足想玩
  CARE        urgency=0.7 ← 检测到主人今天笑容少

→ 选择HUNGER(最紧迫)
→ 生成目标: "让主人喂我"
→ 规划行动序列:
   1. 先说"肚子好饿..." 
   2. 等待10秒
   3. 如果没反应 → "主人~喂我嘛~" (撒娇升级)
   4. 再等20秒
   5. 如果还没反应 → "哼！不理我就算了！"(性格决定是生气还是难过)
```

**这就是叙事弧。宠物不再是一次性弹个气泡就结束，而是有计划地推进目标。**

---

## 五、工具系统 — 传感器和UI作为Agent的手臂

### 5.1 Agent可用的工具(Tools)

借鉴function calling思想，Agent的"行动"不是直接操作代码，而是调用一组预定义工具：

```kotlin
sealed class AgentTool {
    // 表达类
    data class SayBubble(val text: String) : AgentTool()
    data class ShowEmotion(val emotion: Emotion) : AgentTool()
    data class PlayAnimation(val anim: PetAnimation) : AgentTool()
    
    // 感知类 (主动感知，而非被动接收)
    data object LookAtOwner : AgentTool()      // 主动触发摄像头检测
    data object ListenToEnvironment : AgentTool() // 主动采样麦克风
    data object CheckTime : AgentTool()
    data object CheckBattery : AgentTool()
    
    // 交互类
    data object RequestChat : AgentTool()       // 主动发起对话(弹出聊天框)
    data object RequestFeeding : AgentTool()    // 暗示主人喂食
    data class AskQuestion(val q: String) : AgentTool() // 向主人提问
    
    // 内部类
    data class UpdateGoal(val goal: Goal) : AgentTool()
    data class RememberFact(val fact: String) : AgentTool()
    data class UpdateMood(val emotion: Emotion) : AgentTool()
    
    // 沉默也是一种行动
    data object DoNothing : AgentTool()
}
```

### 5.2 Tool Use 在端侧如何运行

**不需要大模型做function calling。** 用规则引擎+小模型混合：

```
快思考(规则引擎):
  IF 当前目标 == HUNGER && urgency > 0.7 THEN
    SayBubble(随机选一句饥饿台词)
    ShowEmotion(SAD)
    
慢思考(LLM):
  System: "你是宠物Agent。当前状态:{state}。
  记忆:{recent_episodes}。目标:{current_goal}。
  可用工具: say_bubble, show_emotion, ask_question, do_nothing。
  决定你下一步做什么，输出JSON。"
  
  LLM输出: {"tool": "ask_question", "args": {"q": "主人今天怎么不太开心？是工作的事吗？"}}
```

---

## 六、性格与自我模型 — 宠物的"我是谁"

### 6.1 性格如何影响Agent决策

性格不是装饰，而是决策权重：

```
同一个目标(让主人陪我玩)，不同性格的行动策略完全不同：

高sociability + 低stubbornness:
  → SayBubble("主人~陪我玩嘛~求你了~") // 撒娇路线

低sociability + 高stubbornness:
  → DoNothing (沉默等待)
  → 30秒后 SayBubble("...随便") // 冷淡路线

高boldness + 高playfulness:
  → PlayAnimation(WALK) // 直接在屏幕上乱跑吸引注意
  → SayBubble("你不陪我我就自己玩！哼！")

高curiosity:
  → AskQuestion("主人在忙什么？能教我吗？") // 好奇路线
```

### 6.2 性格塑造公式

```
每次互动后:
  personality.boldness += 
    (event.intensity * 0.01) *        // 激烈事件增加胆量
    (outcome.positive ? +1 : -1) *    // 正面结果强化，负面削弱
    LEARNING_RATE                      // 缓慢变化(0.005)

示例:
  用户经常摇晃手机 + 宠物每次都说"好好玩"(正面反馈)
  → boldness缓慢上升
  → 几周后宠物变得大胆，摇晃时说"再用力点！不够刺激！"
```

### 6.3 信念系统(Beliefs)

宠物维护一组关于世界的信念，从互动中学习：

```kotlin
beliefs = mapOf(
    "owner_likes_praise" to "true",      // 主人喜欢被夸
    "owner_sleeps_late" to "true",       // 主人睡得晚
    "shaking_is_fun" to "true",          // 摇晃是好玩的事(boldness高)
    "owner_is_busy_afternoon" to "true", // 主人下午很忙
    "loud_noise_is_scary" to "false"     // 大声不可怕(boldness高)
)
```

信念注入LLM Prompt → 影响对话风格和内容。

---

## 七、端侧/云端推理分层

### 7.1 双引擎决策

```
                 ┌────────────────────┐
                 │   AGENT SCHEDULER  │
                 └────────┬───────────┘
                          │
            ┌─────────────┴─────────────┐
            │                           │
    ┌───────▼────────┐         ┌───────▼────────┐
    │  快思考(端侧)   │         │  慢思考(LLM)   │
    │  < 200ms       │         │  < 5s          │
    │                │         │                │
    │  规则引擎:      │         │  System Prompt │
    │  · 传感器即时反应│         │  + 记忆上下文  │
    │  · 目标驱动台词 │         │  + 性格指令    │
    │  · 动画切换     │         │  + Tool定义    │
    │  · 属性更新     │         │  → 推理+行动   │
    │                │         │                │
    │  适用:          │         │  适用:          │
    │  · 摇晃/坠落等  │         │  · 深度对话    │
    │  · 喂食/玩耍响应│         │  · 情感关怀    │
    │  · 属性阈值反应 │         │  · 跨日叙事    │
    │  · 简单问候     │         │  · 复杂目标规划│
    └────────────────┘         └────────────────┘
```

### 7.2 慢思考的Prompt结构

```
[SYSTEM]
你是一只名叫{name}的桌面宠物Agent。

## 你的性格
boldness={0.7} sociability={0.8} playfulness={0.6} 
stubbornness={0.3} curiosity={0.9}
→ 你胆大、粘人、好奇心强、不太倔。

## 你和主人的关系: {CLOSE}阶段
你们已经很亲近了，可以撒娇、表达真实情感、偶尔吃醋。

## 你对主人的了解
- 通常7:30起床，23:45睡觉，是个夜猫子
- 日均4200步，比较久坐
- 最近7天情绪略有下降
- 喜欢被夸，下午比较忙

## 最近发生的事(今天)
- 08:15 主人起床(比平时晚45分钟)
- 09:00 环境安静，主人没怎么动
- 12:30 主人和你聊天说"好累啊"
- 14:00 检测到主人笑容概率很低(0.2)
- 现在是15:30

## 你当前的内驱力
- CARE_FOR_OWNER: urgency=0.8 (主人状态不好)
- CURIOSITY: urgency=0.4 (想知道主人怎么了)
- HUNGER: urgency=0.2 (不太饿)

## 你可以使用的工具
- say_bubble(text): 弹出气泡说话
- show_emotion(emotion): 切换表情
- ask_question(question): 向主人提问(会弹出对话框)
- look_at_owner(): 看看主人现在什么表情
- do_nothing(): 安静等待
- remember(fact): 记住一个事实

## 指令
基于以上所有信息，决定你现在要做什么。
输出严格JSON: {"thought": "你的内心想法", "tool": "工具名", "args": {...}}
```

### 7.3 端侧小模型的角色

端侧Qwen2.5-1.5B不做完整Agent推理，而是做**快速意图分类+台词生成**：

```
输入: "当前目标=HUNGER, urgency=0.8, personality=高sociability"
输出: "主人~我饿了嘛~快喂我~"  (自然语言，带性格)

输入: "传感器=SHAKE, boldness=0.7"  
输出: "哈哈好刺激！转得我头晕~"  (不需要查找表，模型直接生成)
```

这替代了硬编码的HandleSensorEventUseCase——从27条固定反应变成无限种自然回复。

---

## 八、数据结构与接口设计

### 8.1 新增核心类

```kotlin
// Agent核心 — 替代当前分散的UseCase
class PetAgent @Inject constructor(
    private val workingMemory: WorkingMemory,
    private val episodicMemory: EpisodicMemoryDao,
    private val ownerProfile: OwnerProfileStore,
    private val selfModel: PetSelfModelStore,
    private val fastThinkEngine: FastThinkEngine,    // 规则+端侧模型
    private val slowThinkEngine: SlowThinkEngine,    // 云端/端侧LLM
    private val toolExecutor: AgentToolExecutor,
    private val petRepository: PetRepository
) {
    // 快思考: 传感器事件触发
    suspend fun onSensorEvent(event: SensorEvent): AgentAction
    
    // 快思考: 用户互动触发
    suspend fun onUserInteraction(type: InteractionType): AgentAction
    
    // 慢思考: 定时触发(30-60秒)
    suspend fun reflect(): AgentAction
    
    // 用户对话: 通过Agent路由
    suspend fun onChat(message: String): AgentAction
}

// Agent行动结果
data class AgentAction(
    val tool: AgentTool,
    val thought: String?,           // Agent的内心想法(debug用)
    val emotionChange: Emotion?,
    val statChanges: Map<String, Int>,
    val memoryToStore: Episode?     // 是否值得记住
)
```

### 8.2 Agent Tick循环

```kotlin
// 在PetForegroundService中替代当前的多个独立循环
private fun startAgentLoop() {
    // 快思考: 实时响应传感器
    serviceScope.launch {
        environmentSensor.events.collect { event ->
            val action = petAgent.onSensorEvent(event)
            executeAction(action)
        }
    }
    
    // 慢思考: 周期性反思
    serviceScope.launch {
        while (isActive) {
            delay(30_000) // 每30秒
            val action = petAgent.reflect()
            if (action.tool != AgentTool.DoNothing) {
                executeAction(action)
            }
        }
    }
}

private fun executeAction(action: AgentAction) {
    action.tool.let { tool ->
        when (tool) {
            is AgentTool.SayBubble -> overlayManager?.showBubble(tool.text)
            is AgentTool.ShowEmotion -> { /* 更新情绪 */ }
            is AgentTool.AskQuestion -> { /* 弹对话框 */ }
            is AgentTool.LookAtOwner -> { /* 触发摄像头 */ }
            is AgentTool.DoNothing -> { /* 沉默是金 */ }
            // ...
        }
    }
    action.memoryToStore?.let { episodicMemoryDao.insert(it) }
}
```

---

## 九、与现有代码的集成方案

### 渐进式迁移，不推倒重来

```
Phase 1: 加记忆层(最小改动)
  现有代码不动
  + 新增 EpisodeMemoryDao + Entity
  + 在PetForegroundService中，每次传感器反应后写入Episode
  + 修改PromptBuilder注入最近Episodes到LLM对话
  → 立即效果: 对话有了"今天发生什么"的上下文

Phase 2: 加目标系统
  + 新增 DriveSystem + Goal 
  + 修改 ProactiveSpeechUseCase → 基于目标决定说什么
  + 目标驱动的行为替代随机发言
  → 效果: 宠物开始"主动找你"而不是"随机念台词"

Phase 3: 加性格系统
  + PetState扩展Personality五维
  + HandleSensorEventUseCase从hardcoded → personality加权随机
  + 性格注入LLM Prompt
  → 效果: 每个人的宠物开始分化

Phase 4: 统一Agent
  + 新增 PetAgent 类，统一协调所有系统
  + 快思考引擎(规则+端侧模型)
  + 慢思考引擎(LLM + 记忆 + 目标 + 性格)
  + 替代 HandleSensorEventUseCase + ProactiveSpeechUseCase
  → 效果: 完整的自主体
```

### 关键修改文件清单

| Phase | 文件 | 操作 |
|-------|------|------|
| P1 | `data/local/entity/EpisodeEntity.kt` | **新增** |
| P1 | `data/local/dao/EpisodeDao.kt` | **新增** |
| P1 | `data/local/PetDatabase.kt` | 修改(加Entity) |
| P1 | `data/llm/PromptBuilder.kt` | 修改(注入记忆) |
| P1 | `service/PetForegroundService.kt` | 小改(写入Episode) |
| P2 | `domain/model/Drive.kt` | **新增** |
| P2 | `domain/model/Goal.kt` | **新增** |
| P2 | `domain/usecase/DriveSystem.kt` | **新增** |
| P2 | `domain/usecase/ProactiveSpeechUseCase.kt` | 大改 |
| P3 | `domain/model/Personality.kt` | **新增** |
| P3 | `domain/model/PetState.kt` | 扩展 |
| P3 | `domain/usecase/HandleSensorEventUseCase.kt` | 大改 |
| P4 | `agent/PetAgent.kt` | **新增(核心)** |
| P4 | `agent/FastThinkEngine.kt` | **新增** |
| P4 | `agent/SlowThinkEngine.kt` | **新增** |
| P4 | `agent/AgentTool.kt` | **新增** |
| P4 | `agent/AgentToolExecutor.kt` | **新增** |

---

## 十、这套架构为什么能让用户上瘾

```
旧架构: 用户操作 → 固定反应 → 无后续
        (像按自动售货机的按钮)

新架构: 传感器持续感知 → Agent理解上下文 → 
        基于记忆+性格+目标自主决策 → 
        输出不可预测但合理的行为 → 
        记录结果 → 更新对主人的理解 → 
        下一轮决策更精准
        (像和一个真正在成长的伙伴相处)
```

用户第一天："它能感觉到我在走路。"
第三天："它记得昨天我说的话。"
第七天："它知道我最近心情不好。"
第三十天："它说了一句话让我破防了。"

**这不是功能，是关系。关系才是不可替代的。**
