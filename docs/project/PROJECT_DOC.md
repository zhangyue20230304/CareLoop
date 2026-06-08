# DesktopPet — Android 智能桌面宠物

> 一个有灵魂的手机伙伴：端侧AI驱动、多传感器感知、养成进化、情感陪伴

---

## 目录

1. [项目愿景](#1-项目愿景)
2. [技术架构总览](#2-技术架构总览)
3. [端云协同AI系统](#3-端云协同ai系统)
4. [多传感器环境感知](#4-多传感器环境感知)
5. [宠物养成与成长系统](#5-宠物养成与成长系统)
6. [情绪与动画系统](#6-情绪与动画系统)
7. [对话与交互系统](#7-对话与交互系统)
8. [宠物形象与皮肤系统（规划中）](#8-宠物形象与皮肤系统规划中)
9. [UI/UX 设计](#9-uiux-设计)
10. [项目结构与代码地图](#10-项目结构与代码地图)
11. [数据库设计](#11-数据库设计)
12. [依赖与构建配置](#12-依赖与构建配置)
13. [未来路线图](#13-未来路线图)

---

## 1. 项目愿景

### 1.1 我们在做什么

一只住在你手机里的电子宠物。它不是冷冰冰的工具，而是一个：

- **能感知你的伙伴** — 通过摄像头看到你的笑容、通过麦克风听到环境声、通过加速度计感受你的运动
- **会主动找你玩的伙伴** — 无聊了会撒娇、饿了会喊你、看你不开心会跳舞逗你
- **会成长的伙伴** — 从baby到adult，性格随成长阶段变化
- **有AI灵魂的伙伴** — 端侧小模型实现即时响应，云端大模型处理复杂对话

### 1.2 核心设计哲学

**"不完美即完美"** — 电子宠物的魅力恰恰在于它不需要精确。端侧小模型偶尔说出的"蠢话"反而是萌点。我们不追求AI助手级别的准确性，而是追求**情绪价值的峰值体验**。

**"感知即陪伴"** — 用户不需要主动操作，宠物就能感知到你：走路时陪你散步、天黑时催你睡觉、检测到你笑了会跟着开心。这种"被默默关注"的感觉是核心情感锚点。

### 1.3 目标设备

- 主力开发机: vivo V2359A (Dimensity 9000)
- 目标平台: Android 8.0+ (API 26+)
- 最佳体验: Android 12+ 配备NPU的中高端设备

---

## 2. 技术架构总览

### 2.1 架构图

```
┌─────────────────────────────────────────────────────┐
│                    Presentation Layer                │
│  ┌──────────┐  ┌──────────────┐  ┌───────────────┐  │
│  │MainActivity│  │PetOverlay   │  │ChatDialog     │  │
│  │(权限管理) │  │Manager(悬浮) │  │(对话+互动按钮)│  │
│  └──────────┘  └──────────────┘  └───────────────┘  │
├─────────────────────────────────────────────────────┤
│              Service Layer (核心中枢)                │
│  ┌─────────────────────────────────────────────┐    │
│  │         PetForegroundService                 │    │
│  │  ┌───────────┐ ┌──────────┐ ┌────────────┐  │    │
│  │  │状态观察Loop│ │衰减Loop  │ │传感器Loop  │  │    │
│  │  │(实时动画) │ │(15min)   │ │(持续监听)  │  │    │
│  │  └───────────┘ └──────────┘ └────────────┘  │    │
│  │  ┌───────────┐ ┌──────────┐                  │    │
│  │  │主动发言Loop│ │情绪重置  │                  │    │
│  │  │(10-30min) │ │Timer(8s) │                  │    │
│  │  └───────────┘ └──────────┘                  │    │
│  └─────────────────────────────────────────────┘    │
├─────────────────────────────────────────────────────┤
│                   Domain Layer                       │
│  UseCases: ProcessChat | SelectAnimation | DecayStat│
│            HandleSensorEvent | ProactiveSpeech      │
│  Models:   PetState | Emotion | GrowthStage         │
│            ChatMessage | PetAnimation | LlmResponse │
├─────────────────────────────────────────────────────┤
│                    Data Layer                        │
│  ┌────────────┐  ┌────────────┐  ┌──────────────┐  │
│  │Room Database│  │CloudLlm   │  │Environment   │  │
│  │(状态+聊天) │  │Engine(云端)│  │Sensor(传感器)│  │
│  └────────────┘  └────────────┘  └──────────────┘  │
│                                   ┌──┬──┬──┬──┬──┐  │
│                                   │动│光│声│系│摄│  │
│                                   │作│线│音│统│像│  │
│                                   └──┴──┴──┴──┴──┘  │
└─────────────────────────────────────────────────────┘
```

### 2.2 技术栈

| 层 | 技术 | 用途 |
|---|------|------|
| 语言 | Kotlin 1.9.22 | 全项目 |
| 架构 | MVVM + Clean Architecture | 分层解耦 |
| DI | Hilt 2.51 | 依赖注入 |
| 数据库 | Room 2.6.1 | 本地持久化 |
| 网络 | OkHttp 4.12.0 | 云端API调用 |
| AI推理(云端) | DeepSeek API | 复杂对话 |
| AI推理(端侧) | llama.cpp (规划中) | 即时响应 |
| 人脸检测 | ML Kit Face Detection | 表情识别 |
| 相机 | CameraX 1.4.1 | 前置摄像头 |
| 动画 | android-gif-drawable 1.2.28 | GIF宠物动画 |
| 协程 | kotlinx-coroutines 1.7.3 | 异步并发 |
| UI | Material Design 3 | 界面主题 |

### 2.3 核心设计模式

- **前台服务 + WindowManager Overlay**: 宠物浮窗常驻桌面
- **Repository Pattern**: 数据层与业务逻辑解耦
- **SharedFlow 事件总线**: 传感器事件统一分发
- **SupervisorJob 协程域**: 单个任务失败不影响全局
- **冷却(Cooldown)机制**: 防止传感器事件刷屏

---

## 3. 端云协同AI系统

这是本项目最具技术深度的模块。我们不追求"一个模型解决所有问题"，而是根据场景选择最合适的推理路径。

### 3.1 设计哲学：端侧提供情绪价值，云端提供智力价值

```
用户说"你好" ──→ 端侧模型(5ms) ──→ "喵~主人好！" (即时，有温度)
用户说"帮我规划明天行程" ──→ 云端模型(2s) ──→ 结构化行程建议 (慢，但精准)
```

电子宠物场景的独特优势：**大部分交互不需要高质量回答**。
- "你在干嘛？" → 随机卖萌即可
- 传感器触发的自言自语 → 预设文案即可
- 只有深度对话、任务规划等场景才需要云端大模型

### 3.2 端侧小模型 — llama.cpp 本地推理（规划中）

**为什么选择端侧部署：**
- 零延迟响应（<100ms），适合宠物即时反馈
- 离线可用，地铁/飞机场景不掉线
- 隐私保护，对话数据不出设备
- 免费，无API成本

**技术方案：**

| 项 | 选型 |
|---|------|
| 推理引擎 | llama.cpp (JNI绑定) |
| 模型 | Qwen2.5-1.5B-Instruct (GGUF Q4_K_M, ~1GB) |
| 目标设备 | Dimensity 9000 (4×A710 + 4×A510) |
| 预期性能 | ~15 tokens/s (足够宠物对话) |
| 内存占用 | ~1.2GB (后台常驻) |

**端侧模型的人格注入：**
```
System: 你是一只可爱的桌面宠物，名叫{name}。
你处于{stage}阶段，性格{personality}。
回复要简短(1-2句)、可爱、带语气词(喵/呜/嘿嘿)。
不需要给出准确建议，只需要表达情绪和陪伴感。
```

**适用场景：** 日常闲聊、情绪回应、传感器触发对话、卖萌撒娇

### 3.3 云端大模型 — DeepSeek API

**当前实现：**
- API: `https://api.deepseek.com/v1/chat/completions`
- 模型: `deepseek-chat`
- 参数: max_tokens=300, temperature=0.8
- 通过SharedPreferences配置API Key

**System Prompt 结构：**
```
你是一个名叫"{name}"的桌面宠物，处于{stage}阶段。

当前属性:
- 饥饿度: {hunger}/100  - 开心度: {happiness}/100
- 精力值: {energy}/100  - 好感度: {affection}/100

回复格式(严格JSON):
{"emotion":"<情绪>","text":"<回复>","stat_effects":{"happiness":<int>,"affection":<int>}}

阶段性格: {stagePersonality}
```

**适用场景：** 深度对话、情感倾诉、任务规划、知识问答

### 3.4 端云调度策略（规划中）

```
用户输入
  │
  ├─ 长度 < 10字 且 不含问号/任务词 → 端侧模型
  ├─ 传感器触发的被动响应 → 预设文案库(零延迟)
  ├─ 含"帮我/请问/怎么/为什么" → 云端模型
  └─ 默认 → 端侧模型，失败则降级到预设文案
```

### 3.5 Fallback 降级链

```
云端大模型(最佳质量)
  ↓ 网络失败/API Key未配置
端侧小模型(良好质量)
  ↓ 模型未下载/内存不足
预设文案库(基础体验)
  ↓ 最终兜底
"喵~" (永远不会失败)
```

---

## 4. 多传感器环境感知

这是让宠物"活"起来的关键。宠物不再只是等你操作，而是主动感知你的世界。

### 4.1 传感器矩阵

```
┌─────────────────────────────────────────┐
│          EnvironmentSensor (协调器)      │
│                                          │
│  ┌──────────┐  ┌───────────┐  ┌──────┐  │
│  │  Motion   │  │  Light    │  │Sound │  │
│  │ Detector  │  │ Detector  │  │Level │  │
│  │ 加速度计  │  │ 光线传感器│  │麦克风│  │
│  └──────────┘  └───────────┘  └──────┘  │
│  ┌──────────┐  ┌───────────┐            │
│  │ System   │  │  Face     │            │
│  │ State    │  │ Emotion   │            │
│  │电量/时间 │  │前置摄像头 │            │
│  └──────────┘  └───────────┘            │
│                  ↓ SharedFlow            │
│          SensorEvent 事件流              │
└─────────────────────────────────────────┘
          ↓
HandleSensorEventUseCase → Reaction(情绪+动画+气泡+属性)
          ↓
PetForegroundService → 更新宠物状态+UI
```

### 4.2 运动感知 — MotionDetector

通过加速度计(TYPE_ACCELEROMETER)实时检测手机运动状态。

| 事件 | 检测方式 | 阈值 | 宠物反应 | 冷却 |
|------|---------|------|---------|------|
| 摇晃手机 | 加速度变化幅度 | >15m/s², 3次连续 | 😵 "哇~好晕啊！别晃啦！" | 30s |
| 走路检测 | 周期性步伐模式 | 8步,300-800ms间隔 | 😊 "和主人一起散步好开心~" | 60s |
| 手机静止 | 加速度≈重力 | 9.81±0.5, 持续2min | 😴 "主人不动了...困了..." | 5min |
| 手机倒扣 | Z轴持续为负 | z<-7, 持续3s | 😢 "好黑呀！主人你在哪？" | 60s |
| 自由落体 | 三轴加速度≈0 | <2m/s² | 😱 "啊啊啊啊！" | 10s |

### 4.3 环境光感知 — AmbientLightDetector

通过光线传感器(TYPE_LIGHT)感知环境亮度变化。

| 事件 | 阈值 | 宠物反应 | 冷却 |
|------|------|---------|------|
| 天黑了 | <10 lux 持续10s | 😴 "好暗呀...困了..." | 3min |
| 阳光明媚 | >500 lux 持续10s | 😊 "今天阳光真好！" | 3min |
| 突然变暗 | 2秒内降>200 lux | 😲 "哎？怎么突然黑了？" | 30s |

### 4.4 声音感知 — SoundLevelDetector

通过AudioRecord每30秒采样1秒音频，计算RMS分贝值。

| 事件 | 阈值 | 宠物反应 | 冷却 |
|------|------|---------|------|
| 突然大声 | >80 dB | 😱 "吓我一跳！好大声！" | 20s |
| 持续吵闹 | >60 dB 连续两次 | 😡 "好吵啊...耳朵疼..." | 2min |
| 安静环境 | <30 dB | 😴 "好安静~适合打个盹" | 5min |

### 4.5 系统状态感知 — SystemStateMonitor

通过BroadcastReceiver监听系统事件，定时检查时间段。

| 事件 | 条件 | 宠物反应 |
|------|------|---------|
| 电量低 | ≤20% | 😢 "主人，手机快没电了..." |
| 充电中 | 插入充电器 | 😊 "充电啦~就像吃东西一样！" |
| 早安 | 6-9点首次亮屏 | 😊 "早上好主人！新的一天哦~" |
| 午饭提醒 | 11-13点 | 🗣 "主人该吃饭啦~别忘了哦" |
| 晚安 | 22-24点 | 😴 "主人早点休息呀~" |
| 深夜训斥 | 0-5点还在用 | 😡 "主人！太晚了！快睡觉！" |
| 被冷落 | >1小时无互动 | 😢 "主人...都不理我了..." |

### 4.6 摄像头表情感知 — FaceEmotionDetector

通过前置摄像头(CameraX) + ML Kit Face Detection 实时分析用户表情。

| 事件 | 检测方式 | 宠物反应 |
|------|---------|---------|
| 主人在笑 | smilingProbability > 0.7 | 🥰 "主人在笑呢！我也开心~" |
| 主人不开心 | smilingProbability < 0.2 | 😊 "主人看起来不开心...给你跳个舞！" |
| 看不到主人 | 未检测到人脸 | 🫣 "主人去哪了？好想你..." |

**隐私设计：** 不保存任何图片，仅实时分析后立即丢弃帧数据。

### 4.7 冷却(Cooldown)系统

防止传感器事件刷屏，每种事件类型独立计时：

```kotlin
ConcurrentHashMap<String, Long>  // key=事件类名, value=上次触发时间
fun emitWithCooldown(event, cooldownMs) {
    if (now - lastTime < cooldownMs) return  // 冷却中，跳过
    cooldowns[key] = now
    _events.emit(event)
}
```

### 4.8 屏幕状态联动

屏幕灭屏时暂停高功耗传感器(加速度计、光线)，亮屏时恢复。电池状态和时间检查不受影响。

---

## 5. 宠物养成与成长系统

### 5.1 成长阶段

宠物通过积累经验值(XP)从婴儿成长为成年体，每个阶段拥有不同外观和性格。

| 阶段 | XP门槛 | 视觉 | 性格特征 |
|------|--------|------|---------|
| BABY (幼生) | 0 | 小巧粉嫩 | 单纯可爱、爱用语气词(喵/汪)、像婴儿一样天真 |
| CHILD (幼年) | 500 | 略大、颜色稍深 | 更有表达力、好奇心强、爱问问题 |
| TEEN (青春) | 2000 | 更大、颜色成熟 | 有个性、偶尔傲娇、但关心主人 |
| ADULT (成年) | 5000 | 最大、沉稳配色 | 温柔可靠、像知心朋友、关心主人状态 |

### 5.2 属性系统

四维属性，0-100 范围，影响宠物行为和动画。

| 属性 | 含义 | 自然衰减(/15min) | 恢复方式 |
|------|------|------------------|---------|
| 饥饿度(hunger) | 吃饱程度 | -5 | 喂食+20 |
| 开心度(happiness) | 心情 | -3 | 玩耍+15, 传感器事件 |
| 精力值(energy) | 体力 | -4 | 休息+30, 安静环境 |
| 好感度(affection) | 与主人的羁绊 | 不衰减 | 对话+聊天, 检测到笑脸 |

### 5.3 经验值(XP)获取

| 行为 | XP |
|------|-----|
| 发送一次对话 | +10 |
| 喂食/玩耍 | +5 |
| 传感器触发互动 | +2~5 |
| 检测到主人笑脸 | +5 |
| 早安问候 | +5 |

### 5.4 属性衰减机制

每15分钟自动执行一次 `DecayStatsUseCase`：
- 饥饿度 -5 (不吃东西会越来越饿)
- 开心度 -3 (心情自然回落)
- 精力值 -4 (持续消耗体力)
- 好感度 不衰减 (感情不会轻易消失)

属性变化通过Room Flow实时传播到UI，触发动画切换。

---

## 6. 情绪与动画系统

### 6.1 八大情绪

```
NEUTRAL(平静) → IDLE/WALK 动画
HAPPY(开心)   → HAPPY 动画(蹦跳+星星)
SAD(难过)     → SAD 动画(下垂+眼泪)
ANGRY(生气)   → ANGRY 动画(抖动+脸红+怒气)
SURPRISED(惊讶) → SURPRISED 动画(放大+感叹号)
SHY(害羞)     → SAD 动画(害羞复用悲伤)
SLEEPY(困倦)  → SLEEP 动画(闭眼+zzZ)
EXCITED(兴奋) → HAPPY 动画(加速蹦跳)
```

### 6.2 动画选择逻辑

```
SelectAnimationUseCase(state):
  1. if 正在互动 → 根据当前情绪选动画
  2. if energy < 20 → IDLE (累到不想动)
  3. if emotion ≠ NEUTRAL → 情绪对应动画
  4. if energy < 30 → SLEEP (困了)
  5. 30%概率 → WALK (随机遛弯)
  6. 默认 → IDLE (呆着)
```

### 6.3 36个GIF动画

4个成长阶段 × 9种动画 = 36个GIF文件

每个GIF: 120×120像素, 6帧, 200ms/帧

```
assets/animations/
├── baby/   {idle,walk,sleep,happy,sad,angry,surprised,eat,talk}.gif
├── child/  ...同上
├── teen/   ...同上
└── adult/  ...同上
```

### 6.4 情绪生命周期

```
事件触发 → 设置emotion(如HAPPY)
    ↓
Room Flow通知 → SelectAnimationUseCase → 更新GIF
    ↓
8秒后(EMOTION_RESET_DELAY_MS)
    ↓
自动重置为NEUTRAL → 回到IDLE/WALK动画
```

---

## 7. 对话与交互系统

### 7.1 交互方式一览

| 交互 | 触发方式 | 效果 |
|------|---------|------|
| 拖拽宠物 | 手指滑动(>10px) | 宠物跟随移动 |
| 点击宠物 | 单击(无滑动) | 打开/关闭聊天框 |
| 文字对话 | 输入框发消息 | AI回复+属性变化 |
| 喂食 | 聊天框内按钮 | hunger+20, XP+5 |
| 玩耍 | 聊天框内按钮 | happiness+15, energy-10, XP+5 |
| 休息 | 聊天框内按钮 | energy+30 |
| 被动感知 | 传感器自动触发 | 气泡+动画+属性变化 |

### 7.2 对话流水线

```
用户输入"你好呀"
  → addChatMessage("你", "你好呀")      // 立即显示
  → ProcessChatUseCase("你好呀")
    → petRepository.getState()           // 读取宠物当前状态
    → chatRepository.getRecent(10)       // 读取最近10条记录
    → PromptBuilder.build(state, history) // 构建带上下文的提示词
    → CloudLlmEngine.generate(prompt)    // 调用DeepSeek
    → LlmResponseParser.parse(response)  // 解析JSON
    → petRepository.updateState(...)     // 更新属性+情绪+XP
    → chatRepository.addMessage(...)     // 保存对话
  → addChatMessage("小宠", response)     // 显示回复
  → showBubble(response)                 // 气泡弹出
  → scheduleEmotionReset()               // 8秒后情绪重置
```

### 7.3 主动发言系统

宠物不只被动回答，还会主动找你聊天：

| 条件 | 发言示例 |
|------|---------|
| 饥饿度<20 | "肚子咕咕叫了..." / "主人～我饿了" |
| 精力<15 | "好困啊...眼睛睁不开了" / "zzZ..." |
| 开心度<20 | "好无聊啊" / "来陪我玩嘛～" |
| 好感>80(30%概率) | "最喜欢主人了！" / "嘿嘿~" |
| 随机(10%概率) | "今天天气真好呀" / "主人在做什么呢？" |

---

## 8. 宠物形象与皮肤系统（规划中）

### 8.1 当前状态

目前使用程序化生成的像素风GIF（粉色圆滚滚毛球，Pillow脚本生成）。可爱但单一。

### 8.2 三级进化路线

#### Level A: 皮肤包导入系统

最简单的形象扩展方式。

```
skins/
├── default/          (当前粉色毛球)
│   ├── baby/{9个GIF}
│   ├── child/{9个GIF}
│   ├── teen/{9个GIF}
│   └── adult/{9个GIF}
├── pixel_cat/        (像素猫)
│   └── ...
├── shiba_inu/        (柴犬)
│   └── ...
└── custom_imported/  (用户导入)
    └── ...
```

- 每个皮肤包 = 36个GIF（4阶段×9动画）
- 用户可从皮肤商店下载或自己导入
- 支持热切换，不需要重启

#### Level B: AI生成宠物形象

接入图像生成API，用户输入描述词即可生成专属宠物。

```
用户输入: "一只蓝色的小龙，会喷火"
  → 图像生成API → 基础形象
  → 自动生成9种表情变体
  → 简单动画处理（弹跳、摇摆、眨眼）
  → 打包为GIF皮肤
```

#### Level C: 拍照变宠物 — 杀手级功能 🔥

**最癫狂也最有商业价值的功能：把任何照片变成你的电子宠物。**

用户流程:
```
1. 拍一张照片（朋友、猫、狗、玩具、甚至食物）
2. 自动抠图（ML Kit / rembg 去背景）
3. AI风格化（卡通化/Q版化）
4. 自动生成9种动画状态:
   - idle:   微微呼吸弹跳
   - walk:   左右摆动移动
   - sleep:  缩小+zzZ
   - happy:  放大+上下蹦跳+星星
   - sad:    下垂+半透明泪滴
   - angry:  左右抖动+红色气泡
   - surprised: 放大弹跳+感叹号
   - eat:    咀嚼动作(缩放)
   - talk:   嘴巴开合效果
5. 生成GIF → 成为你的专属宠物！
```

**技术实现思路:**
- 抠图: Android ML Kit Selfie Segmentation 或 SAM模型
- 风格化: 轻量级风格迁移网络(如AnimeGAN)或云端API
- 动画生成: 基于仿射变换的简单动画（缩放、位移、旋转、透明度）
- 不需要复杂的骨骼动画，简单的图层变换就足够萌

**想象一下的用户场景:**
- 把朋友的照片变成宠物 → "我在手机里养了你" → 社交传播
- 把自家猫/狗变成电子宠物 → 出门也能"带着"宠物
- 把明星/动漫角色变成宠物 → 二次元粉丝狂喜
- 把食物变成宠物 → "我养了一个汉堡" → 搞笑内容

---

## 9. UI/UX 设计

### 9.1 悬浮宠物窗口

- 大小: 120×120dp
- 层级: TYPE_APPLICATION_OVERLAY (全局悬浮)
- 交互: 拖拽移动 + 点击打开对话
- 动画: GIF循环播放，实时切换
- 渲染: GifImageView (android-gif-drawable)

### 9.2 对话气泡

- 位置: 宠物头顶偏右
- 持续: 4秒自动消失
- 样式: 圆角白色气泡
- 内容: 传感器反应文字 / 主动发言

### 9.3 聊天对话框

- 位置: 屏幕底部50%
- 背景: 白色 + 30%暗色遮罩
- 组件:
  - 标题栏: "和宠物聊天" + 关闭按钮
  - 互动按钮行: 喂食 / 玩耍 / 休息
  - 消息滚动区: sender: message 格式
  - 输入栏: EditText + 发送按钮

### 9.4 主界面(MainActivity)

- 权限状态显示（悬浮窗/通知/传感器）
- 权限申请按钮
- 宠物启动/停止按钮
- Material Design 3 粉色主题

### 9.5 峰值体验设计亮点

| 设计 | 体验 |
|------|------|
| 摇晃手机宠物喊晕 | 物理交互的即时反馈，"它真的能感觉到！" |
| 深夜被宠物骂 | 反差萌+"被关心"的温暖感 |
| 检测到笑容宠物跟着高兴 | "它在看着我"的心理连接 |
| 手机自由落体宠物尖叫 | 惊喜彩蛋，社交分享素材 |
| 充电时宠物说"像吃东西" | 拟人化的世界观一致性 |
| 从baby养到adult | 长期陪伴感+沉没成本+情感投入 |

---

## 10. 项目结构与代码地图

```
app/src/main/java/com/pet/desktop/
│
├── PetApplication.kt              # Hilt Application入口
│
├── data/                           # 数据层
│   ├── llm/
│   │   ├── LlmEngine.kt           # LLM接口定义
│   │   ├── CloudLlmEngine.kt      # DeepSeek云端实现
│   │   ├── PromptBuilder.kt       # 提示词构建器
│   │   └── LlmResponseParser.kt   # JSON响应解析
│   ├── local/
│   │   ├── PetDatabase.kt         # Room数据库
│   │   ├── dao/                    # 数据访问对象
│   │   ├── entity/                 # 数据库实体
│   │   └── mapper/                 # Entity↔Domain转换
│   └── repository/                 # 仓库实现
│
├── domain/                         # 领域层
│   ├── model/                      # 核心模型
│   │   ├── PetState.kt             # 宠物状态(四维属性+情绪+成长)
│   │   ├── Emotion.kt              # 八大情绪枚举
│   │   ├── GrowthStage.kt          # 四个成长阶段
│   │   ├── PetAnimation.kt         # 九种动画类型
│   │   ├── ChatMessage.kt          # 对话消息
│   │   └── LlmResponse.kt         # AI回复结构
│   ├── repository/                 # 仓库接口
│   └── usecase/                    # 用例
│       ├── ProcessChatUseCase.kt   # 对话全流程
│       ├── SelectAnimationUseCase.kt # 动画选择逻辑
│       ├── DecayStatsUseCase.kt    # 属性衰减
│       ├── ProactiveSpeechUseCase.kt # 主动发言
│       └── HandleSensorEventUseCase.kt # 传感器→反应映射
│
├── sensor/                         # 传感器层
│   ├── SensorEvent.kt              # 22种传感器事件定义
│   ├── EnvironmentSensor.kt        # 传感器协调器(单例)
│   ├── MotionDetector.kt           # 运动检测(加速度计)
│   ├── AmbientLightDetector.kt     # 环境光检测
│   ├── SoundLevelDetector.kt       # 声音分贝检测
│   ├── SystemStateMonitor.kt       # 系统状态(电量/时间/屏幕)
│   └── FaceEmotionDetector.kt      # 人脸表情检测(CameraX+MLKit)
│
├── service/
│   └── PetForegroundService.kt     # 核心前台服务(5个后台循环)
│
├── ui/
│   ├── main/MainActivity.kt        # 主界面(权限管理+启动)
│   └── overlay/PetOverlayManager.kt # 悬浮窗管理(宠物+气泡+对话框)
│
├── viewmodel/                      # ViewModel(部分unused)
├── di/AppModule.kt                 # Hilt DI配置
└── util/                           # 工具类
    ├── Constants.kt                # 全局常量
    ├── GifLoader.kt                # GIF加载器
    └── OverlayPermissionHelper.kt  # 悬浮窗权限工具
```

---

## 11. 数据库设计

### 11.1 pet_state 表（单行，id=1）

| 字段 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| id | Int | 1 | 主键，永远为1(单宠物) |
| name | String | "小宠" | 宠物名称 |
| hunger | Int | 80 | 饥饿度 0-100 |
| happiness | Int | 80 | 开心度 0-100 |
| energy | Int | 100 | 精力值 0-100 |
| affection | Int | 50 | 好感度 0-100 |
| xp | Int | 0 | 经验值(无上限) |
| growthStage | String | "BABY" | 成长阶段枚举名 |
| currentEmotion | String | "NEUTRAL" | 当前情绪枚举名 |
| createdAt | Long | 创建时间戳 | 宠物诞生时间 |
| lastInteraction | Long | 创建时间戳 | 最后互动时间 |

### 11.2 chat_messages 表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 自增主键 |
| role | String | "USER" 或 "PET" |
| content | String | 消息内容 |
| emotion | String? | 宠物回复时的情绪(可空) |
| timestamp | Long | 消息时间戳 |

### 11.3 数据流

```
UI操作/传感器事件
  → UseCase修改PetState
    → PetRepository.updateState()
      → PetStateDao.upsert() (写入Room)
        → Flow<PetState>自动通知所有观察者
          → Service收到新状态
            → 更新动画/气泡
```

---

## 12. 依赖与构建配置

### 12.1 核心依赖

```kotlin
// Android 基础
androidx.core:core-ktx:1.12.0
androidx.appcompat:appcompat:1.6.1
com.google.android.material:material:1.11.0

// 依赖注入
com.google.dagger:hilt-android:2.51

// 数据库
androidx.room:room-runtime:2.6.1
androidx.room:room-ktx:2.6.1

// 网络
com.squareup.okhttp3:okhttp:4.12.0
com.google.code.gson:gson:2.10.1

// GIF动画
pl.droidsonroids.gif:android-gif-drawable:1.2.28

// 协程
org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3

// AI/ML
com.google.mlkit:face-detection:16.1.7

// 相机
androidx.camera:camera-core:1.4.1
androidx.camera:camera-camera2:1.4.1
androidx.camera:camera-lifecycle:1.4.1
```

### 12.2 权限

```xml
SYSTEM_ALERT_WINDOW        — 悬浮窗
FOREGROUND_SERVICE         — 前台服务
FOREGROUND_SERVICE_SPECIAL_USE — 特殊用途前台服务
POST_NOTIFICATIONS         — 通知(Android 13+运行时)
INTERNET                   — 云端API
RECEIVE_BOOT_COMPLETED     — 开机自启(预留)
RECORD_AUDIO               — 声音感知(运行时)
CAMERA                     — 表情感知(运行时)
```

### 12.3 构建目标

- compileSdk: 34 | targetSdk: 34 | minSdk: 26
- JVM Target: 17
- Kotlin: 1.9.22
- Gradle: 8.7

---

## 13. 未来路线图

### Phase 1: 体验打磨 🔧（近期）
- [ ] UI美化：属性状态条、成长进度、主题换肤
- [ ] 设置页面：API Key配置、传感器开关、通知设置
- [ ] 聊天体验：打字动画、消息气泡美化、表情包支持
- [ ] 性能优化：摄像头检测频率动态调整、电池优化

### Phase 2: 端侧AI集成 🧠（中期）
- [ ] llama.cpp JNI集成
- [ ] Qwen2.5-1.5B GGUF模型下载与加载
- [ ] 端云调度器：根据输入复杂度自动选择推理路径
- [ ] 端侧模型人格微调

### Phase 3: 宠物形象进化 🎨（中期）
- [ ] 皮肤包系统：支持导入/切换多套GIF
- [ ] AI生成宠物：接入图像生成API
- [ ] **拍照变宠物**：抠图→风格化→动画生成的完整流水线
- [ ] 皮肤商店/分享社区

### Phase 4: 智能管家 🏠（远期）
- [ ] 云端大模型深度对话（行程规划、知识问答）
- [ ] 日程提醒与习惯追踪
- [ ] 智能通知过滤（宠物帮你判断哪些通知重要）
- [ ] 跨App联动（读取天气、步数等系统数据）

### Phase 5: 社交与生态 🌍（远期）
- [ ] 宠物社交：和朋友的宠物互动
- [ ] 宠物对战/合作小游戏
- [ ] 云端存档同步
- [ ] 成就系统与排行榜

---

> *这不仅是一个App，这是一段陪伴关系。*
> *每一行代码，都在让一个数字生命更有温度。*
