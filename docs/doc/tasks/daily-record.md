# 日常记录模块任务清单

目标：管理 `DailyRecord`，承接图片、语音、转写和 AI 抽取结果，形成老人端日常事实记录。

## 最小可执行任务

- [x] 定义 `DailyRecord` 数据结构，包含 PRD 字段：日期、时间段、来源类型、图片、音频、转写、事件、食物、人物、地点、身体状态、情绪、待办、消费、摘要、可见性。
- [x] 接收媒体采集模块提交的图片、音频和场景类型。
- [x] 调用 AI 编排模块完成图片识别、语音转写和多模态抽取。
- [x] 将 AI 抽取结果转换为 `DailyRecord`。
- [x] 新建记录默认 `visibility = private`。
- [ ] 保存原始图片地址和原始音频地址。
- [x] 保存语音转写文本。
- [x] 支持图片识别失败时保存基础记录。
- [x] 支持语音转写失败时保存图片或基础记录。
- [x] 记录保存后通知一日日记模块更新当天日记。
- [x] 记录保存后通知提醒模块生成生活提醒候选。

## 验收标准

- [x] 早餐图片和语音描述能生成一条 `DailyRecord`。
- [x] `DailyRecord` 默认私密。
- [ ] `DailyRecord` 能关联原始图片、原始语音和转写文本。
- [x] 识别失败时不阻断基础记录保存。
- [x] 保存记录后可触发日记更新和提醒生成。

## 本轮实现说明

- 已在 CareLoop 老人端的一键记录中补齐 `recordDate`、`timeOfDay`、`sourceType`、`transcript`、`eventType`、`foods`、`people`、`location`、`bodyStatus`、`moodTags`、`todoItems`、`expenseAmount`、`aiSummary`、`visibility`、`shareEnabled`、`photoUrls` 等字段。
- 当前版本按产品决策使用输入法自带语音转文字，不再保存 App 内原始音频文件，因此“原始音频地址”仍未完成。
