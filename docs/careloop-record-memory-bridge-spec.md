# CareLoop 一键记录与宠物记忆联动规格

## 1. 功能定位

一键记录不能只保存在 CareLoop 今日页面。它必须成为宠物和时光 Agent 之后能引用的记忆。

目标链路：

```text
拍照 / 上传图片 / 说一段 / 文字补充
  -> AI 理解
  -> 保存今日时间流
  -> 写入宠物情景记忆
  -> 生成时光档案候选或健康线索
  -> 宠物即时回应
```

## 2. 当前问题

现有一键记录主要完成：

- 保存今日时间流。
- 图片图生文。
- 语音转文字补充。
- 今日小结和健康摘要。

需要补齐：

- 保存后写入 `MemoryManager.recordEpisode()`。
- 聊天时能检索今天的一键记录。
- 旧照/家人照片能变成时光档案候选。
- 餐食图片能变成饮食和升糖风险线索。
- 保存后宠物能主动回应一句。

## 3. 新增模块

建议新增 `CareLoopMemoryBridge`。

职责：

```text
DailyDiaryEntry
  -> PetMemoryEpisode
  -> SemanticFact
  -> TimeArchiveCandidate
  -> HealthSignal
```

模块方法建议：

```kotlin
class CareLoopMemoryBridge {
    suspend fun indexEntry(entry: DailyDiaryEntry): CareLoopIndexResult
    suspend fun buildEpisode(entry: DailyDiaryEntry): PetMemoryEpisode
    suspend fun extractSemanticFacts(entry: DailyDiaryEntry): List<SemanticFactDraft>
    suspend fun buildTimeArchiveCandidate(entry: DailyDiaryEntry): TimeArchiveCandidate?
    suspend fun buildHealthSignals(entry: DailyDiaryEntry): List<HealthSignal>
    fun buildPetAcknowledgement(entry: DailyDiaryEntry): String
}
```

## 4. 一键记录保存流程

```text
用户点击“记到今天”
  -> 如果有图片：AI 图生文
  -> 如果有语音：STT 转文字
  -> AI 判断场景
  -> 保存 DailyDiaryEntry
  -> CareLoopMemoryBridge.indexEntry(entry)
  -> MemoryManager.recordEpisode()
  -> 生成时光档案候选 / 健康线索
  -> 页面显示“已记到今天”
  -> 宠物显示并播放一句回应
```

## 5. 场景判断

一键记录不需要用户选择类型。系统自动识别：

| 场景 | 触发线索 | 后续动作 |
| --- | --- | --- |
| 餐食 | 饭菜图片、米饭、菜、粥、面、吃了一半 | 写入饮食线索和升糖风险粗评 |
| 旧照 | 旧照片、小时候、以前、上学、工作时 | 写入时光档案候选 |
| 家人 | 家人称呼、人物照片、关系词 | 写入时光 Agent 相关记忆 |
| 外出 | 公园、散步、出门、天气、路上 | 写入生活片段 |
| 健康 | 血糖、药、检查单、读数、医院 | 写入健康线索 |
| 心情 | 想念、开心、难过、睡不好 | 写入情绪陪伴线索 |
| 日常 | 其他生活片段 | 写入普通情景记忆 |

## 6. 记忆写入规则

### 6.1 情景记忆

每条一键记录默认写入情景记忆，除非内容为空或置信度极低。

示例：

```text
今天中午，您上传了一张餐食照片。AI 看到有米饭、青菜和鸡蛋，您补充说米饭只吃了一半。
```

```text
今天下午，您上传了一张旧照，提到这是女儿小时候去公园拍的照片。
```

### 6.2 语义记忆

只有稳定、可长期复用的信息才写入语义记忆：

- 您喜欢散步。
- 您常提到某个家人。
- 您更喜欢被某个称呼称呼。
- 您对某类回忆比较温暖或敏感。
- 您饮食上经常出现某类结构。

不写入：

- 未确认的隐私细节。
- 一次性健康读数。
- 长段原始语音。
- 可能误识别的人物关系。

### 6.3 时光档案候选

满足以下条件时生成：

- 图片疑似旧照。
- 描述中出现“以前、小时候、上学、工作时、那时候”等词。
- 出现家人称呼。
- 用户语音讲述照片故事。
- 当前选中了时光 Agent。

候选内容：

```text
标题：上学时候的她
小语录：那时候的笑很亮，像把那一天又轻轻带回来了。
关键词：上学、女儿、旧照、开心
状态：待确认
```

### 6.4 健康线索

满足以下条件时生成：

- 餐食图片。
- 血糖读数。
- 检查单。
- 用药、睡眠、身体不适等语音。

健康线索只做粗评：

```text
这顿饭包含主食和蔬菜，升糖风险需结合平时血糖情况判断。
```

不能写：

```text
这顿饭会导致血糖升高到某个具体数值。
```

## 7. 宠物即时回应

保存记录后，宠物应马上回应一句。这句话也可以走云端 TTS。

| 场景 | 回应 |
| --- | --- |
| 餐食 | 这顿饭我帮您记下来了，晚点整理今日小记时会放进去。 |
| 旧照 | 这张照片很适合慢慢讲，我先替您收进今天的时光线索里。 |
| 家人 | 和家人有关的这一段，我会轻轻帮您记好。 |
| 外出 | 今天出门这件事也被记下来了，回看时会很有生活气。 |
| 健康 | 这条健康线索我记下了，之后会放进今日小结里温和提醒。 |
| 心情 | 我在呢，这段心情不用急着说完，我先陪您记下。 |
| 日常 | 今天这个小片段已经收好了。 |

## 8. 聊天检索联动

聊天时，工作记忆应加入 CareLoop 记录：

```text
用户聊天
  -> WorkingMemoryAssembler 检索最近情景记忆
  -> 额外检索今天 CareLoop 记录
  -> Prompt 注入“今日片段”
  -> 宠物可自然引用
```

Prompt 注入示例：

```text
今日片段：
- 今天中午用户记录了一张餐食照片，补充说米饭只吃了一半。
- 今天下午用户上传了一张旧照，提到这是女儿小时候的照片。

回复时可以温和引用，但不要造成监控感，不要说“我一直看着您”。
```

## 9. 开发落点

当前代码相关位置：

| 文件/模块 | 改造 |
| --- | --- |
| `CareLoopFragment.addEntry` | 保存 entry 后调用记忆桥接 |
| `MemoryManager.recordEpisode` | 接收 CareLoop 摘要 |
| `WorkingMemoryAssembler` | 检索 CareLoop 相关记忆 |
| `PromptBuilder` | 注入今日片段和边界 |
| `GeneratedSpriteSkinStore` | 提供当前时光 Agent 信息 |

## 10. 验收标准

- 上传图片后能保存今日时间流。
- 同一条记录能写入宠物情景记忆。
- 再聊天时宠物能自然提到今日记录。
- 旧照生成时光档案候选。
- 餐食图生成饮食健康线索。
- 保存后宠物能回应一句，并可语音播放。
- 用户删除今日记录时，关联候选应可同步删除或标记失效。

