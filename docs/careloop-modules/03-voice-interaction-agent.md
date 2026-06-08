# 语音交互 Agent 模块规格

## 1. 模块目标

语音交互是 CareLoop 的低门槛入口。用户可以用说话完成聊天、记日记、补充照片故事、询问健康建议和播放回忆。

本模块明确使用云端 STT 和云端 TTS：

```text
用户说话
  -> 云端 STT
  -> 主陪伴 Agent 理解
  -> 子 Agent 处理
  -> 云端 TTS
  -> 宠物语音回答
```

## 2. 核心原理

语音交互 Agent 负责“听”和“说”，但不负责所有内容理解。它把语音转成文字，把 Agent 回复转成声音，并提供慢速确认、重播和错误兜底。

分层：

| 层 | 职责 |
| --- | --- |
| 录音层 | 麦克风权限、录音文件、停止录音 |
| STT 层 | 云端语音转文字 |
| 会话层 | 把转写文字交给主陪伴 Agent |
| TTS 层 | 云端语音合成 |
| 播放层 | 播放、停止、重播 |
| 状态层 | 正在听、正在整理、正在回应 |

## 3. 语音输入场景

| 场景 | 处理 |
| --- | --- |
| 语音聊天 | 转文字后直接发送给宠物 |
| 语音记日记 | 转文字后作为今日记录 |
| 图片语音补充 | 自动关联最近图片 |
| 讲旧照故事 | 转成时光档案候选描述 |
| 问健康 | 转给健康 Agent，输出温和建议 |
| 睡前回顾 | 播放今日小记或小语录 |

## 4. 语音输出场景

| 输出 | 说明 |
| --- | --- |
| 聊天回复 | 默认自动播放 |
| 保存记录后的回应 | 如“我帮您记下来了” |
| 今日小记朗读 | 整理今日后可播放 |
| 时光小语录 | 回看照片时可播放 |
| 健康提醒 | 慢速、清晰、短句 |
| 情绪安慰 | 柔和、低打扰 |

## 5. 声音风格选择

声音由当前时光 Agent 决定：

```text
当前 Agent 性格
  -> AgentVoiceStyleResolver
  -> voiceStyleId + rate + pitch + emotion
  -> TTS 请求
```

示例：

- 性格开朗的女生：明亮、轻快、亲切。
- 温柔陪伴型：柔和、慢一点。
- 可靠稳重型：清晰、平稳。

## 6. 数据结构

```kotlin
data class VoiceTurn(
    val turnId: String,
    val direction: String,
    val rawAudioPath: String?,
    val transcript: String?,
    val ttsText: String?,
    val ttsAudioPath: String?,
    val voiceStyleId: String?,
    val status: String,
    val createdAt: Long
)
```

```kotlin
data class VoiceInteractionState(
    val isRecording: Boolean,
    val isTranscribing: Boolean,
    val isThinking: Boolean,
    val isSpeaking: Boolean,
    val lastSpokenText: String?,
    val lastAudioPath: String?
)
```

## 7. 云端接口

STT：

```text
POST /audio/transcriptions
输入：音频文件、语言、模型
输出：text
```

TTS：

```text
POST /audio/speech
输入：text、voiceStyleId、speed、emotion、format
输出：音频二进制或 URL
```

## 8. 前端交互

按钮：

- 语音输入。
- 停止。
- 再说一遍。
- 自动语音开关。

状态：

- 正在听。
- 正在整理。
- 正在回应。

文案避免：

- “调用接口中”
- “TTS 合成失败”

建议：

- “这次声音没放出来，但文字已经在这里。”
- “刚才没听清，可以再说一次。”

## 9. 错误处理

| 错误 | 处理 |
| --- | --- |
| 无麦克风权限 | 引导授权 |
| 录音太短 | 重新录音 |
| STT 失败 | 不发送空消息 |
| TTS 失败 | 保留文字回复 |
| 网络慢 | 先显示文字 |
| 用户切换页面 | 停止播放或后台播放按设置 |

## 10. 开发任务

- 新增 `CloudSpeechClient`。
- 新增 `VoiceRecorder`。
- 新增 `VoiceReplyManager`。
- 聊天页接入语音输入。
- 悬浮聊天窗接入语音输出。
- 设置页增加自动语音回答开关。
- 当前 Agent 声音风格接入 TTS。

## 11. 验收标准

- 语音可以转文字。
- 宠物回复可以播放。
- 可停止播放。
- 可重播最近回复。
- 声音风格随 Agent 切换。
- 失败不闪退。

