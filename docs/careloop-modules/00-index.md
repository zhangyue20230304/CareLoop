# CareLoop 功能矩阵模块拆解索引

本目录按 [老年人情感陪伴 App 功能矩阵](../product/elderly_emotional_companion_app_matrix.md) 拆解待开发模块。每个模块文档都说明：

- 模块目标
- 核心原理
- 输入与输出
- Agent 职责
- 数据结构
- 前端交互
- 与其他模块的连接
- 开发任务
- 验收标准
- 风险边界

## 模块列表

| 矩阵模块 | 对应文档 | 当前优先级 |
| --- | --- | --- |
| 主陪伴 Agent / 调度中枢 | `01-main-companion-agent.md` | P0 |
| 情感陪伴：亲人进入手机 | `02-family-role-emotional-companion.md` | P0 |
| 语音交互 | `03-voice-interaction-agent.md` | P0 |
| 图文日记：亲人在场的一天 | `04-daily-diary-agent.md` | P0 |
| 拍照饭量 / 饮食健康 | `05-diet-health-agent.md` | P1 |
| 血糖风险管理 | `06-glucose-risk-agent.md` | P1 |
| 时光记忆库 | `07-time-memory-library-agent.md` | P1 |
| 不同年龄段亲人 Memory Agent | `08-life-stage-memory-agent.md` | P1 |
| 个性化亲人风格还原 | `09-family-style-personalization.md` | P1 |
| 心理健康陪伴 | `10-psychological-companion-agent.md` | P2 |
| 风险守护 | `11-risk-guardian-agent.md` | P2 |
| 家属协同 | `12-family-collaboration-agent.md` | P3，当前暂缓 |

## 当前开发顺序建议

```text
1. 主陪伴 Agent 调度
2. 云端语音交互
3. 亲人角色 / 时光 Agent 对话注入
4. 一键记录与宠物记忆联动
5. 图文日记输出
6. 饮食图片理解
7. 血糖风险粗评
8. 时光记忆库和阶段 Memory Agent
9. 心理陪伴与风险守护
10. 家属协同预留和后续上线
```

## 跨模块核心数据流

```text
语音 / 文字 / 图片 / 健康数据
  -> 主陪伴 Agent 判断意图
  -> 调用子 Agent
  -> 生成回应、日记、记忆、健康线索
  -> 写入本地记忆与今日时间流
  -> 必要时生成亲友端摘要预留
```

## 已确认产品决策

- TTS 使用云端接口。
- 亲友端当前先不开发，只预留摘要与权限模型。
- 声音做“风格相近”，不做真人音色复刻。
- 一键记录不要求用户选择早餐、午餐、晚餐。
- 图片上传重点是图生文理解，再自动判断场景。
- 语音可以作为任意时间补充，不必须绑定图片。
