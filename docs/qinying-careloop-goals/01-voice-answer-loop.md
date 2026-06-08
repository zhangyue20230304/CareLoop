# 小目标 1：云端语音回答闭环

## 要解决的问题

当前用户和宠物/时光 Agent 发消息后，只能看到文字回复，缺少“它真的在回答我”的听觉陪伴。亲影成伴的核心体验是“熟悉的人在手机里陪您说话”，因此语音回答必须成为默认闭环。

## 用户体验

1. 用户发送文字或语音消息。
2. 系统生成文字回复。
3. 系统根据当前 Agent 的性格和身份选择语音风格。
4. 调用云端 TTS 生成音频。
5. 手机自动播放语音，同时保留文字气泡。
6. 如果 TTS 失败，页面要显示可理解的失败原因，不影响文字回复。

## 关键配置

AI 大脑页面需要包含：

- Ark API Key。
- 文本模型。
- 图片理解模型。
- 语音转文字接口和模型。
- 语音回答接口。
- 语音回答模型或 Endpoint ID。
- 默认音色风格。
- 测试语音按钮。

## 音色风格映射

语音风格先不做真人克隆，先做“风格相近”：

| Agent 性格 | 建议音色风格 |
| --- | --- |
| 开朗、活泼、爱笑 | cheerful_female / cheerful_young |
| 温柔、安慰型 | gentle_female |
| 稳重、可靠 | calm_male / warm_male |
| 俏皮、陪玩型 | bright_young |
| 怀旧、慢节奏 | soft_slow |

## 数据流

```text
ChatViewModel / PetForegroundService
-> ProcessChatUseCase 生成文字回复
-> TimeAgentVoiceProfileStore 读取当前 Agent 语音画像
-> AgentVoiceStyleResolver 解析风格
-> VoiceReplyManager 调用 CloudSpeechClient
-> ArkCloudSpeechClient 调用 ArkApiClient.synthesizeSpeech
-> AndroidVoiceAudioPlayer 播放音频
```

## 验收标准

- 用户在聊天页收到回复时能自动听到语音。
- 桌面宠物执行 SayAndEmote 时能播放语音。
- AI 大脑页面可以手动测试 TTS。
- 未配置 TTS 模型时，测试按钮提示“请先填写语音回答模型”。
- TTS 调用失败时不闪退，文字回复仍保留。
