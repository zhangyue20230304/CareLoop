# 多模态记忆系统设计

> 核心原则：人类也不"录像"记忆——你记得朋友笑的样子，但你脑子里存的不是一段视频，
> 而是"笑的感觉"+"关键画面"+"当时的情绪"。宠物的记忆也应如此。

---

## 一、问题分析

### 为什么需要多模态记忆？

当前记忆系统只存文本描述：`"14:00 主人看起来不太开心"`。
但宠物通过摄像头**看到了**主人的脸，通过麦克风**听到了**声音——
这些丰富的感知信息被丢弃了，只留下一句干巴巴的文字。

如果宠物能说：
> "主人，我记得你上周三晚上说话声音特别低沉，和平时不一样...那天是不是发生了什么？"

这种**跨模态的细腻回忆**才是真正让用户破防的设计。

### 存储挑战

| 数据类型 | 原始大小 | 1天累计 | 30天累计 |
|---------|---------|---------|---------|
| 音频(16kHz 16bit) | ~32KB/s | ~2.7GB | ~81GB |
| 视频(720p 30fps) | ~3MB/s | ~259GB | 不可能 |
| 人脸特征向量 | ~2KB/次 | ~5.7MB(每秒1次) | ~170MB |
| 文本描述 | ~100B/条 | ~100KB | ~3MB |

**结论：存原始音视频是不可能的。必须压缩到特征+切片级别。**

---

## 二、三级压缩流水线 — 从原始感知到记忆

```
原始感知              特征提取              记忆存储
(秒级，不落盘)    →  (实时，内存缓存)   →  (选择性持久化)

┌────────────┐     ┌────────────────┐     ┌─────────────────┐
│ 摄像头帧流  │ ──→ │ ML Kit特征向量  │ ──→ │ 文本: "主人在笑"  │
│ (30fps原始) │     │ smile=0.8      │     │ 情绪值: +0.8     │
│ 不存储      │     │ 2KB/帧, 缓存5帧│     │ 100字节          │
└────────────┘     └────────────────┘     └─────────────────┘

┌────────────┐     ┌────────────────┐     ┌─────────────────┐
│ 麦克风音流  │ ──→ │ 声学特征提取    │ ──→ │ 文本: "主人声音低沉"│
│ (16kHz原始) │     │ RMS/pitch/语速  │     │ 音频指纹: 32字节   │
│ 不存储      │     │ 内存驻留1秒     │     │ 关键3秒切片(可选) │
└────────────┘     └────────────────┘     └─────────────────┘
```

### 核心思想：每一级都在丢弃信息，但保留"意义"

| 级别 | 内容 | 大小 | 保留时间 |
|------|------|------|---------|
| L0 原始流 | 摄像头帧/音频PCM | MB/s | **0秒**(不存盘) |
| L1 特征缓冲 | 数值向量(笑容概率/音量/音高) | KB/s | **30秒**(内存) |
| L2 感知摘要 | 结构化JSON(情绪/音量等级/关键词) | ~200B/条 | **7天**(Room DB) |
| L3 文本记忆 | 自然语言描述 | ~100B/条 | **永久**(Room DB) |
| L4 关键切片 | 压缩音频片段/低分辨率缩略图 | ~10KB/条 | **30天**(文件系统) |

---

## 三、视觉记忆系统 (Camera → Memory)

### 3.1 实时特征提取(L1)

ML Kit已经在做了，只是结果被丢弃。现在要缓存：

```kotlin
data class VisualPerception(
    val timestamp: Long,
    val faceDetected: Boolean,
    val smileProbability: Float,    // 0~1
    val leftEyeOpen: Float,        // 0~1
    val rightEyeOpen: Float,
    val headEulerAngleY: Float,    // 头部偏转(看向哪里)
    val headEulerAngleZ: Float,    // 头部倾斜
    val faceCount: Int,
    val dominantExpression: String  // "smile"/"neutral"/"frown"
)
```

**内存成本：** ~100字节/次，缓存最近10次 = 1KB。忽略不计。

### 3.2 视觉摘要生成(L2)

每30秒，从缓冲的视觉特征中生成一条摘要：

```kotlin
fun summarizeVisualBuffer(buffer: List<VisualPerception>): VisualSummary {
    val avgSmile = buffer.map { it.smileProbability }.average()
    val facePresenceRate = buffer.count { it.faceDetected }.toFloat() / buffer.size
    val headMovement = buffer.map { abs(it.headEulerAngleY) }.average()
    
    return VisualSummary(
        period = "最近30秒",
        facePresent = facePresenceRate > 0.5,
        expressionTrend = when {
            avgSmile > 0.6 -> "开心"
            avgSmile < 0.25 -> "不开心"
            else -> "平静"
        },
        attentionLevel = when {
            headMovement < 5 -> "专注(一直看着屏幕)"
            headMovement < 15 -> "正常"
            else -> "分心(经常转头)"
        },
        eyeContact = facePresenceRate > 0.7,
        rawAvgSmile = avgSmile.toFloat()
    )
}
```

### 3.3 关键画面捕获(L4) — 可选的"照片记忆"

**只在"重要时刻"保存一张低分辨率缩略图：**

触发条件：
- 笑容概率从<0.3突然跳到>0.7(表情巨变)
- 首次检测到人脸(主人回来了)
- 成长阶段变化时(里程碑合影)
- 用户主动触发("和宠物合影")

```kotlin
fun captureKeyMoment(frame: ImageProxy, reason: String) {
    // 1. 缩小到 48x48 像素(极低分辨率，无法识别身份，仅保留轮廓)
    val thumbnail = frame.toBitmap().scale(48, 48)
    
    // 2. 压缩为WebP (质量30%)
    val bytes = thumbnail.compress(Bitmap.CompressFormat.WEBP_LOSSY, 30)
    // 大约 0.5~2KB
    
    // 3. 存入文件系统(30天后自动清理)
    val file = File(context.filesDir, "memory_snapshots/${timestamp}.webp")
    file.writeBytes(bytes)
    
    // 4. 在情景记忆中关联这张缩略图
    episodeDao.insert(EpisodeEntity(
        description = "[$reason] 捕获了一个画面",
        category = "VISUAL_MOMENT",
        snapshotPath = file.absolutePath,  // 新增字段
        importance = 0.8f
    ))
}
```

**存储预算：** 每天最多捕获10张 × 2KB = 20KB/天，30天 = 600KB。忽略不计。

### 3.4 隐私设计

- 缩略图48×48像素，人眼无法辨认具体面部特征
- 不传输到云端，仅本地使用
- 宠物引用时说"我记得你当时的表情"而非展示图片
- 用户可在设置中关闭视觉记忆

---

## 四、听觉记忆系统 (Microphone → Memory)

### 4.1 实时声学特征(L1)

```kotlin
data class AudioPerception(
    val timestamp: Long,
    val rmsDb: Float,             // 音量分贝
    val zeroCrossingRate: Float,  // 过零率(区分语音vs噪音)
    val spectralCentroid: Float,  // 频谱质心(声音的"亮度")
    val isSpeech: Boolean,        // 简单语音活动检测(VAD)
    val isMusic: Boolean,         // 是否有节奏/旋律
    val pitchHz: Float?,          // 基频(仅语音时)
    val energyProfile: String     // "安静"/"说话"/"吵闹"/"音乐"
)
```

### 4.2 声学特征提取(端侧轻量级)

不需要复杂的ASR(语音识别)，只做信号级分析：

```kotlin
fun extractAudioFeatures(pcmBuffer: ShortArray, sampleRate: Int): AudioPerception {
    // RMS能量 → 音量
    val rms = sqrt(pcmBuffer.map { it.toDouble().pow(2) }.average())
    val db = 20 * log10(rms / Short.MAX_VALUE) + 90
    
    // 过零率 → 区分语音(低ZCR)和噪音(高ZCR)
    var zcr = 0
    for (i in 1 until pcmBuffer.size) {
        if ((pcmBuffer[i] > 0) != (pcmBuffer[i-1] > 0)) zcr++
    }
    val zcrRate = zcr.toFloat() / pcmBuffer.size
    
    // 简单VAD: 音量>45dB + 过零率在合理范围
    val isSpeech = db > 45 && zcrRate in 0.02f..0.15f
    
    // 基频估计(自相关法，仅语音时)
    val pitch = if (isSpeech) estimatePitch(pcmBuffer, sampleRate) else null
    
    return AudioPerception(
        timestamp = System.currentTimeMillis(),
        rmsDb = db.toFloat(),
        zeroCrossingRate = zcrRate,
        spectralCentroid = 0f, // 可选
        isSpeech = isSpeech,
        isMusic = detectRhythm(pcmBuffer),
        pitchHz = pitch,
        energyProfile = classifyEnergy(db, zcrRate, isSpeech)
    )
}
```

### 4.3 听觉摘要(L2)

```kotlin
fun summarizeAudioBuffer(buffer: List<AudioPerception>): AudioSummary {
    val avgDb = buffer.map { it.rmsDb }.average()
    val speechRate = buffer.count { it.isSpeech }.toFloat() / buffer.size
    val avgPitch = buffer.mapNotNull { it.pitchHz }.average()
    
    return AudioSummary(
        period = "最近30秒",
        environmentType = when {
            avgDb < 30 -> "非常安静"
            avgDb < 50 -> "安静"
            avgDb < 65 -> "正常"
            avgDb < 80 -> "嘈杂"
            else -> "非常吵"
        },
        speechDetected = speechRate > 0.3,
        voiceMood = when {
            !speechRate.isFinite() || speechRate < 0.1 -> null
            avgPitch > 250 -> "兴奋/高昂"    // 高音调
            avgPitch < 150 -> "低落/疲惫"    // 低音调
            else -> "平静"
        },
        isMusic = buffer.any { it.isMusic }
    )
}
```

### 4.4 关键音频切片(L4) — "声音快照"

**只在特殊时刻保存3秒音频片段：**

触发条件：
- 主人说了一句包含强烈情感的话(音量突变+语速变化)
- 检测到笑声(高音量+高频+短促间断)
- 检测到哭声(低频+持续+音量波动)
- 首次检测到主人声音(声纹建立)

```kotlin
fun captureAudioMoment(pcmBuffer: ShortArray, sampleRate: Int, reason: String) {
    // 1. 取最近3秒(48000 samples at 16kHz)
    val clip = pcmBuffer.takeLast(sampleRate * 3).toShortArray()
    
    // 2. 降采样到8kHz + 压缩为OGG/Opus
    val compressed = encodeOpus(downsample(clip, sampleRate, 8000), 8000, bitrate=16000)
    // 大约 6KB/3秒
    
    // 3. 存文件(30天自动清理)
    val file = File(context.filesDir, "memory_audio/${timestamp}.opus")
    file.writeBytes(compressed)
    
    // 4. 提取声纹摘要(32字节向量，用于后续匹配)
    val voiceprint = extractVoiceprint(clip, sampleRate)  // MFCC特征
    
    // 5. 写入情景记忆
    episodeDao.insert(EpisodeEntity(
        description = "[$reason] 听到了主人的声音(${classifyVoiceMood(clip)})",
        category = "AUDIO_MOMENT",
        audioPath = file.absolutePath,
        audioVoiceprint = voiceprint.toBase64(),
        importance = 0.7f
    ))
}
```

**存储预算：** 每天最多10条 × 6KB = 60KB/天，30天 = 1.8MB。忽略不计。

---

## 五、声纹识别 — 宠物认出主人的声音

### 5.1 声纹建立

首次安装后，在多次对话中收集主人的语音特征(MFCC向量)，建立声纹模板：

```kotlin
data class VoiceprintProfile(
    val mfccMean: FloatArray,        // 13维MFCC均值
    val mfccStd: FloatArray,         // 13维MFCC标准差
    val avgPitch: Float,
    val avgSpeakingRate: Float,
    val sampleCount: Int,            // 已采集样本数
    val isCalibrated: Boolean        // >10个样本后标记为已校准
)
```

### 5.2 声纹应用

```
检测到语音
  → 提取MFCC → 与主人声纹对比
  → 匹配度 > 0.7 → 确认是主人 → 正常交互
  → 匹配度 < 0.4 → 陌生声音！
    → 宠物反应: "诶？这个声音好像不是主人...你是谁？"
    → 如果主人声纹已校准+高sociability → "主人身边有其他人吗？"
```

**这创造了"宠物认识我"的强烈归属感。**

---

## 六、多模态记忆的融合检索

### 情景记忆扩展

```kotlin
@Entity(tableName = "episodic_memory")
data class EpisodeEntity(
    // ... 现有字段 ...
    
    // 多模态附件(新增)
    val snapshotPath: String? = null,     // 视觉快照路径
    val audioClipPath: String? = null,    // 音频切片路径
    val visualSummary: String? = null,    // "主人在笑,专注看屏幕"
    val audioSummary: String? = null,     // "环境安静,主人声音低沉"
    val voiceprintMatch: Float? = null    // 声纹匹配度
)
```

### 多模态记忆描述生成

```
纯文本记忆: "14:00 主人看起来不太开心"
                    ↓ 升级为
多模态记忆: "14:00 主人看起来不太开心(笑容概率0.15, 
            说话声音比平时低沉, 语速偏慢, 环境安静)"
```

注入LLM后，宠物的回复质量飞跃：

```
旧: "主人怎么了？不开心吗？"  (泛泛而谈)
新: "主人...你说话声音比平时低好多，是不是很累？
     我刚才看你一直看着屏幕没怎么笑..." (精准洞察)
```

---

## 七、存储预算与清理策略

### 30天总存储预算

| 类型 | 每日 | 30天 | 占比 |
|------|------|------|------|
| 情景记忆(文本) | ~50KB | 1.5MB | 6% |
| 语义记忆(文本) | ~5KB | 150KB | 1% |
| 视觉快照(48px WebP) | ~20KB | 600KB | 3% |
| 音频切片(3s Opus) | ~60KB | 1.8MB | 8% |
| 声纹模型 | 一次性 | ~2KB | 0% |
| 声学/视觉摘要(JSON) | ~30KB | 900KB | 4% |
| **合计** | **~165KB/天** | **~5MB/月** | — |

**5MB/月——任何手机都无压力。**

### 自动清理

```kotlin
suspend fun cleanupOldMedia() {
    val thirtyDaysAgo = System.currentTimeMillis() - 30L * 86_400_000
    
    // 清理音频切片
    val audioDir = File(context.filesDir, "memory_audio")
    audioDir.listFiles()?.filter { it.lastModified() < thirtyDaysAgo }
        ?.forEach { it.delete() }
    
    // 清理视觉快照
    val snapshotDir = File(context.filesDir, "memory_snapshots")
    snapshotDir.listFiles()?.filter { it.lastModified() < thirtyDaysAgo }
        ?.forEach { it.delete() }
    
    // 清理数据库中的过期引用
    episodeDao.clearMediaPaths(thirtyDaysAgo)
}
```

---

## 八、隐私与安全设计

| 原则 | 实现 |
|------|------|
| **最小化存储** | 不存原始音视频，只存特征和极低分辨率切片 |
| **本地优先** | 所有多模态数据仅在设备端处理和存储 |
| **不可还原** | 48px缩略图无法还原出人脸细节 |
| **用户控制** | 设置中可单独关闭视觉记忆/听觉记忆 |
| **加密存储** | 音频切片用AndroidKeyStore加密(可选) |
| **透明告知** | 首次使用时明确告知记忆机制 |
| **一键清除** | 提供"清除所有记忆"按钮 |

---

## 九、实现优先级

```
P0 (立刻做): 
  视觉/听觉摘要(L2) → 注入PromptBuilder
  几乎零成本：只是把已有的传感器数据结构化存入情景记忆

P1 (下一步):
  声学特征提取增强(音高/语速/情绪)
  声纹识别基础版

P2 (之后):
  关键时刻视觉快照
  关键时刻音频切片
  多模态融合检索

P3 (远期):
  端侧ASR(语音→文字，存文字不存音频)
  情绪语音合成(宠物用声音回应)
```
