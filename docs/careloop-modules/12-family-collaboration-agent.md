# 家属协同 Agent 模块规格（当前暂缓）

## 1. 模块目标

家属协同 Agent 负责把 CareLoop 的日记、饮食、血糖、情绪和风险信息整理成亲友能理解的摘要。它的目标不是监控用户，而是帮助家人更温和地参与陪伴。

当前版本先不开发亲友端，只预留数据结构和摘要生成能力。

## 2. 核心原理

家属协同不是同步原始数据，而是同步授权摘要：

```text
今日时间流 + 健康线索 + 情绪趋势 + 风险事件
  -> 隐私过滤
  -> 摘要生成
  -> 建议问候语
  -> 亲友端预留
```

## 3. 当前不做

- 不做亲友端 App。
- 不做关联号页面。
- 不做服务端绑定。
- 不同步照片原图。
- 不同步原始语音。
- 不同步完整聊天记录。

## 4. 当前要预留

- `FamilyCareReport` 数据结构。
- 授权范围字段。
- 今日摘要字段。
- 饮食摘要字段。
- 血糖风险摘要字段。
- 情绪趋势字段。
- 风险提醒字段。
- 建议问候语字段。

## 5. 数据结构

```kotlin
data class FamilyCareReport(
    val reportId: String,
    val careUserId: String,
    val dateText: String,
    val dailySummary: String,
    val dietSummary: String,
    val glucoseRiskSummary: String,
    val emotionTrendSummary: String,
    val riskAlerts: List<String>,
    val suggestedMessage: String,
    val permissionSnapshot: FamilyPermissionScope,
    val generatedAt: Long
)
```

```kotlin
data class FamilyPermissionScope(
    val dailySummary: Boolean = true,
    val dietSummary: Boolean = true,
    val glucoseRisk: Boolean = true,
    val emotionTrend: Boolean = false,
    val memoryFragments: Boolean = false,
    val rawPhotos: Boolean = false,
    val rawAudio: Boolean = false,
    val fullDiary: Boolean = false
)
```

## 6. 摘要生成原则

亲友摘要应该回答：

- 今天有没有记录？
- 饮食是否有明显线索？
- 血糖或健康是否需要留意？
- 情绪是否需要温和问候？
- 家人该怎么问，不该怎么追问？

示例：

```text
今天有 5 条记录，其中 2 条是餐食线索。下午有一段关于旧照的回忆，情绪偏想念但整体平稳。建议晚上发一句轻松问候，可以提到“今天那张照片挺暖的”，不要追问太多细节。
```

## 7. 隐私过滤

默认不分享：

- 原始语音。
- 照片原图。
- 完整日记。
- 完整聊天记录。
- 未确认的私密回忆。

默认可分享：

- 记录数量。
- 饮食结构摘要。
- 升糖风险粗评。
- 温和情绪趋势。
- 风险摘要。
- 建议问候语。

## 8. 未来关联号流程

```text
使用者生成关联号
  -> 亲友输入关联号
  -> 服务端校验
  -> 使用者确认授权范围
  -> 亲友端查看摘要
```

## 9. 与其他模块连接

| 模块 | 连接 |
| --- | --- |
| 日记 Agent | 提供今日摘要 |
| 饮食健康 | 提供饮食摘要 |
| 血糖风险 | 提供风险粗评 |
| 心理陪伴 | 提供趋势摘要 |
| 风险守护 | 提供风险事件 |

## 10. 开发任务

当前阶段：

- 增加数据结构。
- 今日整理时生成本地亲友摘要预览。
- 不做发送和绑定。

后续阶段：

- 关联号。
- 服务端授权。
- 亲友端页面。
- 留言和故事补充。

## 11. 验收标准

当前阶段：

- 能生成亲友摘要文本。
- 摘要不包含原始隐私内容。
- 字段可用于后续服务端同步。

后续阶段：

- 亲友端只能查看授权内容。
- 使用者可解除关联。
- 亲友补充故事需确认后入库。

