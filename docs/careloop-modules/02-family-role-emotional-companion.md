# 情感陪伴：亲人进入手机模块规格

## 1. 模块目标

这个模块是 CareLoop 的情感核心。目标不是做一个普通 AI 助手，而是让“家人不同时期的陪伴形象”进入手机，成为用户日常聊天、提醒、记录和回忆时的陪伴角色。

核心闭环：

```text
照片 + 关系 + 称呼您 + 性格 + 语气样本 + 时光档案
  -> 生成亲人角色 Agent
  -> 参与聊天、语音回应、日记整理和回忆唤起
```

## 2. 核心原理

亲人角色 Agent 由三层信息构成：

1. **身份层**：名字、关系、时期、称呼您。
2. **风格层**：性格摘要、安慰方式、常用表达、声音风格。
3. **记忆层**：照片故事、时光档案、今日相关片段。

对话时，系统把这三层注入 Prompt，让 AI 按该身份说话，但必须保持边界：它是 AI 陪伴形象，不是真人本人实时在线。

## 3. 输入

| 输入 | 说明 |
| --- | --- |
| 照片 | 家人照片、旧照、阶段照片 |
| 名字 | 形象显示名 |
| 关系 | 女儿、儿子、孙辈、伴侣、朋友等 |
| 时期 | 童年、大学、工作初期、近期、旧照时期 |
| 称呼您 | 如“妈妈”“爸”“阿姨”等 |
| 性格 | 开朗活泼、温柔陪伴、可靠稳重等 |
| 安慰方式 | 倾听、轻松转移、理性提醒、温柔陪伴 |
| 语气样本 | 文字或语音转写，不用于真人音色复刻 |
| 时光档案 | 照片故事、关键词、小语录 |

## 4. 输出

| 输出 | 用途 |
| --- | --- |
| 亲人角色 Prompt | 聊天和日记生成 |
| 声音风格参数 | 云端 TTS |
| 形象卡片 | 前端形象库 |
| 时光小语录 | 今日小记和回忆卡片 |
| 对话边界提示 | 防止真人冒充 |

## 5. Agent 数据结构

```kotlin
data class FamilyRoleAgentProfile(
    val agentId: String,
    val displayName: String,
    val relation: String,
    val periodLabel: String,
    val ownerAddressing: String,
    val personalitySummary: String,
    val comfortStyle: String,
    val voiceStyleId: String,
    val voiceStyleSummary: String,
    val archiveSummary: String,
    val enabled: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)
```

## 6. 对话注入模板

```text
你现在以 CareLoop 时光陪伴 Agent 的方式回应。
你的显示名是：{displayName}
你与用户的关系是：{relation}
你称呼用户为：{ownerAddressing}
你来自的时期是：{periodLabel}
你的性格是：{personalitySummary}
你的安慰方式是：{comfortStyle}
你的语气摘要是：{voiceStyleSummary}
可引用的时光档案：{archiveSummary}

边界：
你是根据照片、故事和语气样本生成的 AI 陪伴形象。
不要声称自己是真人本人，不要伪造真人承诺，不要制造真人实时在线的错觉。
```

## 7. 前端页面

### 7.1 形象库

显示：

- 形象头像。
- 名字。
- 关系。
- 时期。
- 当前陪伴标记。
- 最近小语录。

操作：

- 新建形象。
- 编辑形象。
- 设为当前陪伴。
- 试听声音。
- 查看时光档案。
- 删除或停用。

### 7.2 编辑页

字段：

- 名字：输入。
- 关系：选择。
- 时期：选择。
- 称呼您：输入或语音。
- 性格：选择。
- 安慰方式：选择。
- 声音风格：系统推荐 + 试听。
- 故事补充：语音或文字。

## 8. 与其他模块的连接

| 模块 | 连接方式 |
| --- | --- |
| 语音交互 | 当前 Agent 决定 TTS 声音风格 |
| 日记 Agent | 今日小记可使用当前 Agent 的陪伴语气 |
| 时光记忆库 | Agent 绑定照片故事和小语录 |
| 心理陪伴 | 根据 Agent 安慰方式调整回应 |
| 风险守护 | 提醒时仍保持当前 Agent 的温和语气 |

## 9. 开发任务

- 完善 `GeneratedSpriteSkinStore` 中的 Agent 字段。
- 增加声音风格字段。
- 聊天 Prompt 注入当前 Agent。
- TTS 请求带当前 Agent 的声音风格。
- CareLoop 今日页显示当前 Agent 的时光小语录。
- 保存旧照记录时可绑定 Agent。

## 10. 验收标准

- 可创建多个亲人陪伴形象。
- 每个形象有名字、关系、时期、称呼您、性格、安慰方式。
- 聊天回复能体现当前形象语气。
- 语音回复能体现当前形象声音风格。
- 不出现“真人正在说话”的误导。
- 旧照和故事能进入该 Agent 的时光档案候选。

