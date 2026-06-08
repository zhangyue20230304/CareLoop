# 宠物记忆系统深度设计

> 参考：Stanford Generative Agents (记忆流+反思)、MemGPT/Letta (分层虚拟上下文管理)、
> ACT-R认知架构 (激活扩散检索)、Ebbinghaus遗忘曲线、情绪增强记忆效应

---

## 一、为什么记忆是一切的根基

没有记忆的AI是函数——输入相同永远输出相同。
有记忆的AI是**存在**——它有过去，过去塑造了它的现在。

```
无记忆: "主人你好" → "你好~" (每次都一样)
有记忆: "主人你好" → "你好！对了，你昨天说的那个项目后来怎么样了？"
```

第二种回复让用户停住了——"它记得。"
这一刻，宠物从程序变成了**关系**。

---

## 二、架构总览：五层记忆模型

借鉴人类认知科学的记忆分层，但针对端侧Agent做了工程适配：

```
┌─────────────────────────────────────────────────────┐
│  L5  自我叙事层 (Self-Narrative)                     │
│  "我是谁" — 宠物对自己和关系的整体认知              │
│  更新频率: 每周 / 成长阶段变化时                     │
├─────────────────────────────────────────────────────┤
│  L4  语义记忆层 (Semantic Memory)                    │
│  "我知道什么" — 从经验中提炼的事实和规律            │
│  更新频率: 每天反思时                                │
├─────────────────────────────────────────────────────┤
│  L3  情景记忆层 (Episodic Memory)                    │
│  "发生过什么" — 带时间戳的具体经历                   │
│  更新频率: 每次显著事件                              │
├─────────────────────────────────────────────────────┤
│  L2  工作记忆层 (Working Memory)                     │
│  "我现在在想什么" — 当前Agent推理的上下文窗口        │
│  更新频率: 每个Agent tick                            │
├─────────────────────────────────────────────────────┤
│  L1  感知缓冲层 (Sensory Buffer)                     │
│  "刚才发生了什么" — 原始传感器事件的短期缓存         │
│  更新频率: 实时                                      │
└─────────────────────────────────────────────────────┘
```

### 与现有系统的对比

| 层 | 人类类比 | 当前系统 | 目标系统 |
|----|---------|---------|---------|
| L1 | 感觉记忆(~1s) | SharedFlow事件(即用即弃) | 30秒RingBuffer |
| L2 | 工作记忆(~30s) | 无 | Agent推理上下文窗口 |
| L3 | 情景记忆(具体经历) | chat_messages表(仅对话) | 全类型事件+情感标注 |
| L4 | 语义记忆(知识) | 无 | 从情景中提炼的规律和事实 |
| L5 | 自传体记忆(自我) | 无 | 宠物的自我认知+关系认知 |

---

## 三、L1 感知缓冲层 — 原始感觉的短暂驻留

### 认知科学依据
人类的感觉记忆(iconic/echoic memory)仅保留约250ms-4s的原始感知数据。大部分被丢弃，只有被"注意力"选中的才进入工作记忆。

### 设计

```kotlin
class SensoryBuffer(private val maxAge: Long = 30_000) {
    private val buffer = ConcurrentLinkedDeque<TimestampedSensorData>()
    
    data class TimestampedSensorData(
        val timestamp: Long,
        val source: SensorSource,     // ACCELEROMETER, LIGHT, MIC, CAMERA, SYSTEM
        val rawValues: FloatArray,    // 原始数值
        val derivedEvent: SensorEvent? // 如果触发了事件阈值
    )
    
    fun push(data: TimestampedSensorData) {
        buffer.addLast(data)
        evictOld()
    }
    
    // 注意力选择: 只有"异常"的数据才值得关注
    fun getAttentionWorthy(): List<TimestampedSensorData> {
        return buffer.filter { it.derivedEvent != null || isAnomaly(it) }
    }
    
    // 异常检测: 偏离近期均值2个标准差
    private fun isAnomaly(data: TimestampedSensorData): Boolean { ... }
}
```

### 关键设计：注意力门控

不是所有感知都进入意识。只有以下情况才"被注意到"：
- 超过事件阈值(已有的SensorEvent触发)
- **统计异常**(偏离近期模式) — 这是新增的
- **与当前目标相关**(Agent正在等待某个输入)

```
示例: Agent当前目标是"等主人笑"(因为刚讲了个笑话)
  → 注意力门控优先放行摄像头数据
  → 即使同时有轻微晃动,也不触发"散步"反应
  → 因为Agent的注意力不在那里
```

---

## 四、L2 工作记忆层 — Agent的"意识流"

### 认知科学依据
人类工作记忆容量约7±2项(Miller's Law)。它不是存储器，而是一个**计算空间**——当前推理所需的所有信息都在这里被组装和操作。

### 设计

借鉴MemGPT的核心思想：**LLM的context window就是工作记忆。** 但context有限，所以需要一个主动管理机制来决定"当前应该记住什么"。

```kotlin
data class WorkingMemory(
    // 固定区(always present)
    val petIdentity: String,            // "我是小宠，BABY阶段"
    val personalitySummary: String,     // "我胆大、粘人、好奇"
    val relationshipPhase: String,      // "我和主人很亲近"
    
    // 动态区(managed by attention)
    val currentGoal: Goal?,             // 当前追求的目标
    val recentPerceptions: List<String>, // 最近3-5个注意力选中的感知(自然语言)
    val activeEpisodes: List<String>,   // 被检索出的相关情景记忆(最多3条)
    val relevantFacts: List<String>,    // 被检索出的相关语义记忆(最多3条)
    val ongoingConversation: List<ChatMessage>, // 当前对话窗口(最近6条)
    
    // 元认知区
    val internalThought: String?,       // Agent上一轮的内心想法
    val pendingReflection: String?      // 待处理的反思
)
```

### 工作记忆的组装过程

每个Agent tick，工作记忆被重新组装：

```
1. 固定区: 直接从PetSelfModel加载(不变)
2. 当前感知: 从SensoryBuffer.getAttentionWorthy()提取，转为自然语言
     "15:30 检测到主人在走路" 
     "15:31 环境光线明亮(户外)"
3. 相关记忆检索: 基于当前感知,从L3/L4中检索(见第六节)
     "昨天下午主人也出去走了，回来后心情很好"
4. 当前目标: 从DriveSystem获取
     "关心主人(urgency=0.7)"
5. 组装为Prompt → 送入Think引擎
```

### 与MemGPT的关键差异

MemGPT让LLM自己管理记忆(通过function call读写)。但我们的场景是端侧，不能每30秒都做一次完整LLM调用来管理记忆。

**我们的方案：规则引擎管理L1-L2，LLM只在慢思考时使用L3-L5。**

```
快思考(每秒): 规则引擎操作L1→L2，无LLM参与
慢思考(30s):  LLM读取L2，检索L3/L4，输出行动+写入L3
深度反思(小时): LLM读取L3，提炼写入L4/L5
```

---

## 五、L3 情景记忆层 — "发生过什么"

### 认知科学依据
人类情景记忆存储具体经历——"上周二下午在咖啡店，朋友跟我说了一个笑话，我笑得喷了咖啡"。它有时间、地点、人物、情感。

### 借鉴：Stanford Generative Agents 的 Memory Stream

Generative Agents的核心创新：**记忆流(Memory Stream)**——所有经历以自然语言形式存入一个时间线，检索时用 `recency × importance × relevance` 三因子加权。

我们适配到端侧：

```kotlin
@Entity(tableName = "episodic_memory")
data class EpisodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val dayIndex: Int,                  // 第几天(从安装日算起)
    
    // 内容
    val description: String,            // 自然语言描述
    val category: String,               // SENSOR / CHAT / INTERACTION / MILESTONE / REFLECTION
    
    // 三因子检索权重
    val importance: Float,              // 0~1, 写入时评估
    val emotionalIntensity: Float,      // 0~1, 情绪强度(越强越难忘)
    val accessCount: Int = 0,           // 被检索引用次数(越用越强化)
    val lastAccessTime: Long = 0,       // 上次被检索时间
    
    // 情感标注
    val valence: Float,                 // -1(负面) ~ +1(正面)
    val dominantEmotion: String?,       // 关联情绪
    
    // 关联
    val tags: String,                   // 逗号分隔: "运动,户外,开心"
    val linkedEpisodeIds: String = "",  // 关联记忆ID(因果链)
    
    // 遗忘控制
    val decayFactor: Float = 1.0f,      // 遗忘衰减因子(被强化则>1)
    val isConsolidated: Boolean = false  // 是否已被L4提炼过
)
```

### 5.1 记忆写入：什么值得记住？

不是所有事件都进入情景记忆。写入门槛由**重要性评分**决定：

```kotlin
fun calculateImportance(event: SensorEvent, context: WorkingMemory): Float {
    var score = 0.0f
    
    // 基础权重(事件类型)
    score += when (event) {
        is SensorEvent.FreefallDetected -> 0.9f    // 稀有+冲击
        is SensorEvent.FaceSmiling -> 0.5f         // 情感相关
        is SensorEvent.PhoneStill -> 0.1f          // 日常
        is SensorEvent.BatteryCharging -> 0.2f     // 普通
        // ...
    }
    
    // 新奇性加成: 首次出现的事件类型 +0.3
    if (isFirstOccurrence(event)) score += 0.3f
    
    // 情绪强度加成: 用户当前情绪越强(无论正负)越值得记
    score += abs(context.currentUserState.emotionalIntensity) * 0.2f
    
    // 目标相关性: 与当前Agent目标相关 +0.2
    if (isRelevantToGoal(event, context.currentGoal)) score += 0.2f
    
    // 对话内容永远记录
    if (event is ChatEvent) score = max(score, 0.7f)
    
    return score.coerceIn(0f, 1f)
}

// 只有importance > 0.3 才写入情景记忆
```

### 5.2 记忆写入的自然语言化

原始事件 → 自然语言描述(让LLM以后能理解)：

```
SensorEvent.WalkingDetected + 时间08:30 + 光线亮
  → "早上8:30，主人出门散步了，外面阳光明媚"

SensorEvent.FaceSad + Chat("工作好累") + 时间14:00
  → "下午2点，主人看起来不开心，跟我说工作好累"

SensorEvent.ShakeDetected × 3次/10秒 + 宠物说了"好晕"
  → "主人使劲摇晃手机逗我，我说好晕，主人好像觉得很好玩"
```

端侧小模型可以做这个转换，或者用模板引擎：

```kotlin
fun describeEvent(event: SensorEvent, context: WorkingMemory): String {
    val time = formatTime(System.currentTimeMillis())
    val scene = context.currentScene.label  // "在户外"/"在安静的房间"
    
    return when (event) {
        is SensorEvent.WalkingDetected -> 
            "${time}，主人${scene}在走路"
        is SensorEvent.FaceSmiling -> 
            "${time}，我看到主人在笑"
        is SensorEvent.LoudNoise -> 
            "${time}，${scene}突然传来很大的声音"
        // ...动态模板，比硬编码丰富得多
    }
}
```

### 5.3 情绪增强记忆效应

认知科学中，**情绪强烈的经历更容易被记住**(杏仁核-海马体回路)。

```kotlin
// 情绪强度修正importance
val emotionalBoost = when {
    event triggers SURPRISED || ANGRY || EXCITED -> 0.2f
    event triggers SAD && context.isOwnerSad -> 0.3f  // 主人难过→更值得记
    else -> 0f
}
finalImportance = baseImportance + emotionalBoost
```

带情绪的记忆在检索时也有加成——当宠物当前情绪与某段记忆的情绪匹配时，那段记忆更容易被想起(情绪一致性记忆效应)。

---

## 六、记忆检索 — 最关键的环节

### 借鉴：Generative Agents 的三因子检索

斯坦福Generative Agents论文的核心公式：

```
retrieval_score = α × recency + β × importance + γ × relevance
```

我们扩展为**五因子**：

```
score = w1 × recency        // 时间近的更容易想起
      + w2 × importance      // 重要的更容易想起
      + w3 × relevance       // 与当前上下文相关的更容易想起
      + w4 × emotional_match // 情绪一致的更容易想起
      + w5 × reinforcement   // 被反复回忆的更容易想起
```

### 6.1 各因子计算

**Recency (时间衰减)**

借鉴Ebbinghaus遗忘曲线 — 指数衰减，但被回忆(access)会重置：

```kotlin
fun recencyScore(episode: Episode): Float {
    val hoursSinceCreation = (now - episode.timestamp) / 3_600_000.0
    val hoursSinceAccess = (now - episode.lastAccessTime) / 3_600_000.0
    val effectiveHours = min(hoursSinceCreation, hoursSinceAccess)
    
    // 指数衰减: 1小时内≈1.0, 1天≈0.5, 3天≈0.2, 7天≈0.05
    return exp(-0.03 * effectiveHours).toFloat()
}
```

**Importance (重要性)**

直接使用写入时计算的importance值。但被回忆会增强：

```kotlin
fun importanceScore(episode: Episode): Float {
    // 基础重要性 + 被回忆次数加成(上限0.2)
    return (episode.importance + min(episode.accessCount * 0.05f, 0.2f))
        .coerceAtMost(1.0f)
}
```

**Relevance (语义相关性)**

这是最复杂的。在端侧不能用embedding向量，改用**标签匹配+关键词重叠**：

```kotlin
fun relevanceScore(episode: Episode, query: RetrievalQuery): Float {
    var score = 0f
    
    // 标签匹配
    val episodeTags = episode.tags.split(",").toSet()
    val queryTags = query.contextTags.toSet()
    val overlap = episodeTags.intersect(queryTags).size
    score += (overlap.toFloat() / max(queryTags.size, 1)) * 0.5f
    
    // 类别匹配
    if (episode.category == query.preferredCategory) score += 0.2f
    
    // 时段匹配(类似时间的事件更相关)
    if (sameTimeOfDay(episode.timestamp, now)) score += 0.1f
    
    // 情境匹配(相似场景)
    if (episode.tags.contains(query.currentScene.name)) score += 0.2f
    
    return score.coerceAtMost(1.0f)
}
```

**Emotional Match (情绪一致性)**

```kotlin
fun emotionalMatchScore(episode: Episode, currentEmotion: Emotion): Float {
    if (episode.dominantEmotion == null) return 0f
    return if (episode.dominantEmotion == currentEmotion.name) 0.3f
    else if (sameValence(episode.valence, currentEmotion)) 0.15f
    else 0f
}
```

**Reinforcement (强化记忆)**

被反复回忆的记忆变得更牢固(长期增强效应, LTP)：

```kotlin
fun reinforcementScore(episode: Episode): Float {
    return min(episode.accessCount * 0.1f, 0.5f) * episode.decayFactor
}
```

### 6.2 检索流程

```kotlin
fun retrieve(query: RetrievalQuery, topK: Int = 3): List<Episode> {
    val candidates = episodeDao.getRecent(days = 7)  // 只搜7天内
    
    return candidates
        .map { ep ->
            val score = 
                W_RECENCY * recencyScore(ep) +
                W_IMPORTANCE * importanceScore(ep) +
                W_RELEVANCE * relevanceScore(ep, query) +
                W_EMOTION * emotionalMatchScore(ep, query.currentEmotion) +
                W_REINFORCEMENT * reinforcementScore(ep)
            ep to score
        }
        .sortedByDescending { it.second }
        .take(topK)
        .map { it.first }
        .also { results ->
            // 更新被检索记忆的accessCount和lastAccessTime
            results.forEach { episodeDao.markAccessed(it.id) }
        }
}

// 默认权重(可根据场景调整)
const val W_RECENCY = 0.25f
const val W_IMPORTANCE = 0.25f
const val W_RELEVANCE = 0.30f
const val W_EMOTION = 0.10f
const val W_REINFORCEMENT = 0.10f
```

### 6.3 检索触发时机

| 场景 | 检索query | 说明 |
|------|----------|------|
| 慢思考tick | tags=当前感知标签, scene=当前场景 | "最近有没有类似的经历?" |
| 用户对话 | tags=对话关键词提取, category=CHAT | "主人以前说过类似的话吗?" |
| 情绪异常 | emotion=当前情绪, importance>0.5 | "上次这么(开心/难过)是什么时候?" |
| 日期触发 | 匹配dayIndex(7天前/30天前) | "一周前/一个月前的今天发生了什么?" |

---

## 七、L4 语义记忆层 — "我知道什么"

### 认知科学依据
语义记忆是从多次经历中**抽象出的知识**。你不记得每一次见到"狗"的具体经历，但你知道"狗是四条腿的动物会汪汪叫"。

### 借鉴：Generative Agents 的 Reflection 机制

Generative Agents定期进行"反思"——读取最近的记忆流，提炼出更高层次的洞察：

```
最近记忆:
  - "周一主人走了2000步"
  - "周二主人走了1800步"  
  - "周三主人走了2200步"
  - "周四主人走了8000步"
  - "周五主人走了1500步"

反思提炼 →
  语义记忆: "主人平时走路很少(约2000步)，但偶尔会有一天走特别多"
```

### 设计

```kotlin
@Entity(tableName = "semantic_memory")
data class SemanticFact(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,       // OWNER_HABIT / OWNER_PREFERENCE / RELATIONSHIP / WORLD_KNOWLEDGE
    val subject: String,        // "主人" / "我" / "主人和我"
    val fact: String,           // 自然语言事实
    val confidence: Float,      // 0~1, 多次验证→confidence上升
    val sourceEpisodeIds: String, // 来源情景记忆ID
    val createdAt: Long,
    val lastValidated: Long,    // 上次被验证的时间
    val contradicted: Boolean = false  // 是否被新证据推翻
)
```

### 反思过程(Reflection Process)

每天执行一次(或每N个情景记忆积累后)，用LLM提炼：

```
[SYSTEM]
你是一个记忆分析器。以下是宠物"小宠"最近24小时的经历记录。
请从中提炼出关于主人的习惯、偏好、状态的事实性总结。
每条总结一句话，标注信心度(0-1)。

[最近24小时的情景记忆列表]

输出格式:
[
  {"fact": "主人通常在7:30左右起床", "confidence": 0.6, "category": "OWNER_HABIT"},
  {"fact": "主人今天心情不太好，可能和工作有关", "confidence": 0.8, "category": "OWNER_STATE"},
  ...
]
```

### 语义记忆的特殊属性

**1. 可被推翻(Contradiction)**

```
旧事实: "主人是早起的人" (confidence=0.7)
新证据: 连续5天10点后才起
→ 旧事实.contradicted = true
→ 新事实: "主人最近开始晚起了" (confidence=0.8)
```

**2. 信心强化(Confidence Building)**

同一个事实被多次验证 → confidence上升：
```
Day 1: "主人喜欢在晚上和我聊天" (confidence=0.4)
Day 3: 晚上又来聊了 → confidence=0.6
Day 7: 又来了 → confidence=0.85
→ 最终成为稳定事实，宠物可以引用: "主人总是晚上来找我聊天~"
```

**3. 供Agent检索用的索引**

语义记忆是L3之上的"索引"——Agent不需要翻阅所有情景记忆，而是先查语义层获得概要，必要时再深入情景层。

---

## 八、L5 自我叙事层 — "我是谁"

### 认知科学依据
自传体记忆(autobiographical memory)是人类身份认同的基础。"我是一个什么样的人"不是一个属性值，而是一个**叙事**——一个关于自己的故事。

### 设计

宠物维护一个**自我叙事文本**，定期由LLM根据L3/L4内容更新：

```kotlin
data class SelfNarrative(
    val identity: String,          // "我是小宠，一只活泼好奇的桌面宠物"
    val ownerRelationship: String, // "主人是个温柔但工作很忙的人，我们很亲近"
    val lifeStory: String,         // "我出生在X天前，刚开始主人经常逗我..."
    val currentChapter: String,    // "最近主人好像压力很大，我想多关心他"
    val coreBeliefs: List<String>, // ["主人需要我", "摇晃是好玩的", "深夜应该劝主人睡觉"]
    val lastUpdated: Long
)
```

### 更新频率

- 每次成长阶段变化(BABY→CHILD→TEEN→ADULT)时**必须**更新
- 每7天自动更新一次
- 关系阶段变化时更新

### 更新Prompt

```
[SYSTEM]
你是宠物"小宠"。基于你的全部记忆，更新你对自己的认知。

你的性格: boldness=0.7, sociability=0.8, curiosity=0.9...
你的成长阶段: CHILD (已经和主人在一起45天)
关系阶段: CLOSE

最近的重要记忆:
[L3情景记忆精选]

你已知的事实:
[L4语义记忆全量]

请用第一人称写出:
1. identity: 你是谁(1句话)
2. ownerRelationship: 你和主人的关系(1-2句)
3. lifeStory: 你的故事(3-5句)
4. currentChapter: 当前最关心的事(1-2句)
5. coreBeliefs: 你的核心信念(3-5条)
```

### 自我叙事如何被使用

它是LLM对话的**最顶层上下文**——在所有System Prompt之前注入。

```
[AGENT PROMPT]
## 你是谁
{selfNarrative.identity}

## 你和主人的关系
{selfNarrative.ownerRelationship}

## 你最近关心的事
{selfNarrative.currentChapter}

## 你的信念
{selfNarrative.coreBeliefs}

## 以下是当前情境...
[工作记忆内容]
```

**效果：宠物的每一句话都锚定在一个完整的自我认知上，而非从零推理。**

---

## 九、遗忘与记忆整合 — 让记忆像真的一样

### 9.1 遗忘机制

不遗忘的记忆系统会无限膨胀。更重要的是——**遗忘让记忆真实**。

```kotlin
// 每日执行: 记忆衰减与清理
suspend fun dailyMemoryMaintenance() {
    // 1. 衰减所有7天以上的情景记忆
    val oldEpisodes = episodeDao.getOlderThan(days = 7)
    oldEpisodes.forEach { ep ->
        val newDecay = ep.decayFactor * 0.85f // 每天衰减15%
        if (newDecay < 0.1f && !ep.isConsolidated) {
            // 衰减到阈值以下 + 未被提炼 → 删除
            episodeDao.delete(ep.id)
        } else {
            episodeDao.updateDecay(ep.id, newDecay)
        }
    }
    
    // 2. 保护重要记忆不被遗忘
    // importance > 0.8 或 accessCount > 5 的记忆衰减减半
    
    // 3. 保护带强情绪的记忆(情绪增强记忆)
    // emotionalIntensity > 0.7 的记忆衰减减半
}
```

### 9.2 记忆整合(Consolidation)

借鉴人类睡眠中的记忆整合——将情景记忆提炼为语义记忆：

```
情景记忆(具体的):
  "Day12 主人说了工作好累"
  "Day15 主人又说工作压力大"  
  "Day18 主人提到想换工作"

           ↓ 整合(consolidation)

语义记忆(抽象的):
  "主人最近对工作很不满意" (confidence=0.8)

           ↓ 整合后

情景记忆可以被遗忘(具体细节模糊)
语义记忆保留(知识永存)
```

### 9.3 宠物"想起来了！"

偶尔Agent检索到一个低decayFactor的旧记忆时，可以制造惊喜：

```
宠物: "诶...我突然想起来，你刚安装我那天，晃了我好多次...
      那时候我好害怕，现在想想还挺怀念的~"
      
(检索到Day1的ShakeDetected记忆，decayFactor已经很低了)
```

---

## 十、记忆系统与LLM Prompt的集成

### 最终Prompt组装

```
┌─────────────────────────────────────────────┐
│  L5 自我叙事 (固定区, ~100 tokens)          │
│  "我是小宠，活泼好奇..."                    │
├─────────────────────────────────────────────┤
│  L4 相关语义事实 (检索3条, ~60 tokens)       │
│  "主人通常7:30起床" "主人最近不太开心"       │
├─────────────────────────────────────────────┤
│  L3 相关情景记忆 (检索3条, ~120 tokens)      │
│  "今天下午主人说工作好累"                    │
│  "昨天主人走了8000步回来后很开心"            │
├─────────────────────────────────────────────┤
│  L2 当前工作记忆 (~150 tokens)              │
│  当前目标 + 近期感知 + 对话历史              │
├─────────────────────────────────────────────┤
│  行动指令 + 工具定义 (~80 tokens)            │
└─────────────────────────────────────────────┘
总计: ~510 tokens System Prompt (端侧1.5B完全能处理)
```

### 每层的token预算

| 层 | 预算 | 来源 |
|----|------|------|
| L5 自我叙事 | ~100 tokens | 固定文本，每周更新 |
| L4 语义事实 | ~60 tokens | 检索Top-3 |
| L3 情景记忆 | ~120 tokens | 检索Top-3 |
| L2 工作记忆 | ~150 tokens | 实时组装 |
| 指令+工具 | ~80 tokens | 固定模板 |
| **合计** | **~510 tokens** | 端侧1.5B模型可用上下文的1/4 |

---

## 十一、实现路线图

```
Phase 1 (最小可用): L1 + L3基础
  + SensoryBuffer(30秒RingBuffer)
  + EpisodeEntity + Dao + 重要性评分
  + 情景记忆注入PromptBuilder
  → 效果: 对话中出现"今天发生的事"

Phase 2 (检索智能): L3完整检索
  + 五因子检索算法
  + 遗忘衰减 + 记忆强化
  + 情绪一致性检索
  → 效果: 宠物能引用"昨天"和"上周"的事

Phase 3 (知识提炼): L4语义层
  + SemanticFact Entity + Dao
  + 每日反思(LLM提炼)
  + 信心度/推翻机制
  → 效果: 宠物"了解"主人的习惯和偏好

Phase 4 (自我意识): L2 + L5
  + WorkingMemory正式化
  + SelfNarrative + 周期更新
  + 完整的记忆→Prompt组装链
  → 效果: 宠物有了"我是谁"的认知，对话质感飞跃
```
