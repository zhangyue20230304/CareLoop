# CareLoop MVP 模块拆解

## 1. 已确认产品决策

1. TTS 语音回答使用云端接口。
2. 亲友端当前先不做，只预留数据结构和摘要输出。
3. 时光 Agent 声音先做“风格相近”，不做真人音色复刻。
4. 一键记录不要求选择早餐、午餐、晚餐。
5. 图片上传要强调图生文理解，再进入日记、记忆和健康线索。
6. 语音可以在任意时间补充，不一定依附图片。

## 2. 当前优先级

```text
P0 云端语音交互
P0 一键记录写入宠物记忆
P1 图片理解与时光档案候选
P1 时光 Agent 声音风格
P1 饮食图片与血糖风险线索
P2 今日小记输出优化
P3 亲友端预留
```

完整功能矩阵模块规格见：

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

## 3. P0-1 云端语音交互

目标：

让宠物可以听用户说话，并用云端 TTS 语音回答。

开发任务：

- 新增云端 STT 客户端。
- 新增云端 TTS 客户端。
- 聊天页 / 悬浮窗接入语音输入。
- 宠物回复后自动 TTS。
- 增加停止播放、再说一遍。
- 设置页增加自动语音回答开关。
- 当前 Agent 声音风格参与 TTS 参数。

验收：

- 语音输入能转文字。
- 文字回复能播放语音。
- TTS 失败不闪退。
- 切换时光 Agent 后声音风格变化。

对应文档：

- `docs/careloop-cloud-voice-interaction-spec.md`
- `docs/careloop-time-agent-voice-style-spec.md`

## 4. P0-2 一键记录写入宠物记忆

目标：

一键记录上传的图片、语音和文字，不只出现在今日时间流，也成为宠物可引用的记忆。

开发任务：

- 新增 `CareLoopMemoryBridge`。
- 保存 `DailyDiaryEntry` 后写入 `MemoryManager.recordEpisode()`。
- 聊天检索加入今日 CareLoop 片段。
- 保存记录后生成宠物即时回应。
- 即时回应接入 TTS。
- 删除记录时处理关联记忆。

验收：

- 上传图片保存后，AI 生成图生文。
- 记录写入今日时间流。
- 同步写入宠物情景记忆。
- 后续聊天能自然提到该记录。
- 保存后宠物能说一句回应。

对应文档：

- `docs/careloop-record-memory-bridge-spec.md`

## 5. P1-1 图片理解与时光档案候选

目标：

旧照、家人照片、回忆语音可以生成时光档案候选和小语录。

开发任务：

- 图片理解输出 sceneType。
- 旧照/家人/回忆场景生成 `TimeArchiveCandidate`。
- 生成标题、关键词、小语录。
- 支持收藏为正式时光档案。
- 当前时光 Agent 可引用候选内容。

验收：

- 上传旧照后生成小语录。
- 小语录不是字段报告。
- 可绑定当前时光 Agent。
- 可收藏或忽略。

对应文档：

- `docs/careloop-time-agent-voice-style-spec.md`
- `docs/careloop-family-time-agent-feature-spec.md`

## 6. P1-2 时光 Agent 声音风格

目标：

每个时光 Agent 有符合性格的声音风格。

开发任务：

- Agent 资料增加声音风格字段。
- 根据性格、时期、关系推荐声音。
- 新建/编辑 Agent 时支持试听。
- 聊天 TTS 使用当前 Agent 的声音配置。

验收：

- 开朗女生使用明亮轻快女声风格。
- 温柔陪伴使用柔和慢速风格。
- 可靠稳重使用清晰平稳风格。
- 不出现真人音色复刻文案。

对应文档：

- `docs/careloop-time-agent-voice-style-spec.md`

## 7. P1-3 饮食图片与血糖风险线索

目标：

饮食和血糖管理主要通过图片理解和少量设备/补录数据实现，而不是让用户填表。

开发任务：

- 餐食图片自动识别食物结构。
- 语音补充可修正饭量。
- 生成升糖风险粗评。
- 血糖值来自设备或少量手动补录。
- 健康摘要只做温和提醒。

验收：

- 不出现早餐/午餐/晚餐强制按钮。
- 上传餐食图能生成饮食线索。
- 语音“米饭只吃了一半”能修正分析。
- 输出明确是风险粗评，不替代医嘱。

对应文档：

- `docs/careloop-daily-diary-feature-spec.md`
- `docs/careloop-record-memory-bridge-spec.md`

## 8. P2 今日小记输出优化

目标：

让一日日记输出更像“亲人在场的一天”，而不是冷冰冰报告。

开发任务：

- 今日小记按时间流生成自然叙事。
- 照片生成配文。
- 回忆生成时光小语录。
- 健康线索单独温和列出。
- 宠物或当前 Agent 可朗读今日小记。

验收：

- 今日小记包含图片、语音、聊天片段。
- 健康内容不压过陪伴感。
- 时光输出优先小语录。
- 可播放今日小记语音。

## 9. P3 亲友端预留

当前不开发亲友端。只做预留：

- `FamilyCareReport` 数据结构。
- 今日摘要字段。
- 风险摘要字段。
- 建议问候语字段。
- 授权范围字段。

不做：

- 关联号页面。
- 亲友端 App。
- 服务端绑定流程。
- 原始照片或语音同步。

## 10. 推荐开发顺序

```text
1. 云端 TTS 客户端
2. 聊天回复自动播放
3. 当前 Agent 声音风格映射
4. 一键记录写入 MemoryManager
5. 保存记录后的宠物即时回应
6. 聊天检索今日 CareLoop 记录
7. 旧照生成时光档案候选
8. 餐食图片生成饮食和血糖风险线索
9. 今日小记朗读
```

## 11. 版本建议

### v1.7

- 云端 TTS。
- 宠物语音回答。
- 自动语音回答开关。
- 再说一遍。

### v1.8

- 一键记录写入宠物记忆。
- 保存后宠物即时回应。
- 聊天可引用今日记录。

### v1.9

- 时光 Agent 声音风格。
- 旧照小语录。
- 时光档案候选。

### v2.0

- 餐食图片理解增强。
- 升糖风险粗评。
- 今日小记朗读。
