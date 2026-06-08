# 交互动作库分层设计

> 从9个基础表情 → 系统化的动作语言，让宠物的"身体语言"和"内心世界"一样丰富

---

## 一、当前问题

9个动画(idle/walk/sleep/happy/sad/angry/surprised/eat/talk)全是**静态情绪**。
宠物能"表达感受"，但不能"做动作"。

缺失的维度：
- 没有**物理动作**(跳跃、翻滚、摇尾巴、伸懒腰)
- 没有**交互回应**(被摸头、被摇晃时的反应动画)
- 没有**环境动作**(打伞、戴墨镜、缩成球)
- 没有**过渡动画**(从一个状态平滑切到另一个)
- 没有**稀有/彩蛋动画**(解锁特殊成就时)

---

## 二、动作库分层体系

```
Layer 4  稀有动作 ─── 成就解锁、节日限定、彩蛋
Layer 3  环境动作 ─── 传感器驱动的情境动画
Layer 2  交互动作 ─── 用户操作触发的反应动画
Layer 1  情绪动作 ─── 表达内心状态（当前已有）
Layer 0  基础姿态 ─── idle/sleep/walk 循环底层
```

### Layer 0: 基础姿态 (Base Pose) — 常驻循环

宠物没有任何触发时的默认状态。

| ID | 动画 | 描述 | 帧数 | 循环 |
|----|------|------|------|------|
| `idle` | 呼吸待机 | 微微上下浮动 | 6 | ✅ |
| `idle_blink` | 眨眼待机 | idle基础上加眨眼 | 8 | ✅ |
| `sleep` | 睡觉 | 闭眼+zzZ浮动 | 6 | ✅ |
| `walk` | 走路 | 左右摆动前进 | 6 | ✅ |
| `sit` | 坐下 | 蹲坐姿势微呼吸 | 6 | ✅ |

### Layer 1: 情绪动作 (Emotion) — 内心状态表达

| ID | 动画 | 描述 | 触发 |
|----|------|------|------|
| `happy` | 开心蹦跳 | 上下弹跳+星星 | happiness高 |
| `sad` | 难过低垂 | 下垂+泪滴 | happiness低 |
| `angry` | 生气抖动 | 左右抖+脸红+怒气 | 被忽视/反复打扰 |
| `surprised` | 惊讶放大 | 弹大+感叹号 | 突发事件 |
| `shy` | 害羞脸红 | 缩小+脸红+遮脸 | 被夸/亲密互动 |
| `excited` | 兴奋旋转 | 快速旋转+彩色粒子 | 极度开心 |
| `love` | 爱心冒泡 | 头顶冒爱心 | 好感极高 |
| `think` | 思考 | 头顶问号+歪头 | 处理复杂对话 |
| `smug` | 得意 | 叉腰+闪光 | 赢了小游戏 |

### Layer 2: 交互动作 (Interaction) — 用户操作的肉身反应

| ID | 动画 | 触发方式 | 描述 |
|----|------|---------|------|
| `shake_dizzy` | 摇晃晕眩 | 手机摇晃 | 眼睛转圈+左右摇摆+头顶星星 |
| `pet_head` | 被摸头 | 轻触宠物 | 闭眼享受+脸红 |
| `poke_react` | 被戳 | 快速点击 | 弹跳+不满表情"别戳了！" |
| `throw_up` | 被抛起 | 手机向上甩 | 飞到空中→落下→bounce |
| `flip_panic` | 翻转惊慌 | 手机倒扣 | 四脚朝天挣扎 |
| `freefall_scream` | 自由落体 | 手机坠落 | 张嘴尖叫+手脚乱蹬 |
| `eat_chomp` | 吃东西 | 喂食按钮 | 大口咀嚼+满足表情 |
| `play_ball` | 玩球 | 玩耍按钮 | 追球+拍球+开心 |
| `stretch` | 伸懒腰 | 休息按钮 | 伸长身体+打哈欠 |
| `wave` | 招手 | 打开App/亮屏 | 举手挥动"主人回来了！" |
| `hug` | 拥抱 | 好感>80+点击 | 张开手臂+爱心 |
| `refuse` | 拒绝 | 喂食时已饱/倔强 | 摇头+推开+转身 |

### Layer 3: 环境动作 (Environment) — 传感器情境动画

| ID | 动画 | 传感器 | 描述 |
|----|------|--------|------|
| `umbrella` | 打伞 | 光线暗+时间白天 | 撑一把小伞 |
| `sunglasses` | 戴墨镜 | 光线强>1000lux | 戴上墨镜+酷酷的 |
| `shiver` | 发抖 | (预留)温度低 | 缩成球+哆嗦 |
| `dance` | 跳舞 | 检测到音乐/节奏 | 左右摇摆+音符 |
| `peek` | 偷看 | 检测到人脸→移开 | 从屏幕边缘探头偷看 |
| `run_away` | 跑开 | 突然大声 | 缩小+快速跑出画面 |
| `come_back` | 跑回来 | 大声后安静 | 从画面外探头回来 |
| `night_glow` | 发光 | 极暗环境 | 身体微微发光照亮 |
| `exercise` | 做操 | 主人在走路 | 跟着做伸展运动 |
| `meditate` | 冥想 | 手机倒扣静止>5min | 盘腿+光环 |
| `charge_eat` | 充电吃 | 手机充电中 | 吸电动画+满足 |
| `low_battery` | 没电瘫软 | 电量<10% | 四肢无力瘫倒 |

### Layer 4: 稀有动作 (Rare/Special) — 惊喜和仪式

| ID | 动画 | 解锁条件 | 描述 |
|----|------|---------|------|
| `evolve` | 进化 | 成长阶段变化 | 闪光→变大→新形态 |
| `birthday` | 生日 | 安装周年 | 戴帽子+吹蜡烛 |
| `first_meet` | 初见 | 首次安装 | 从蛋里孵化 |
| `secret_dance` | 秘密舞蹈 | 深夜2-3AM+主人不在 | 偷偷跳舞被发现就停 |
| `mirror` | 照镜子 | 前置摄像头打开 | 看着自己+臭美 |
| `dream` | 做梦 | 睡着时 | 头顶梦境泡泡 |
| `sneeze` | 打喷嚏 | 随机0.5%/小时 | 啊...啊...阿嚏！ |
| `trip` | 绊倒 | 走路中随机1% | 走着走着摔一跤 |
| `rainbow` | 彩虹 | 连续7天happy>80 | 头顶出现彩虹 |

---

## 三、动画技术规格

### 统一规格
- 画布: 120×120 px
- 帧率: 6-12帧 (100-200ms/帧)
- 格式: GIF (透明背景)
- 颜色: RGBA，按成长阶段配色

### 文件组织
```
assets/animations/
├── baby/
│   ├── base/          # Layer 0
│   │   ├── idle.gif
│   │   ├── idle_blink.gif
│   │   ├── sleep.gif
│   │   ├── walk.gif
│   │   └── sit.gif
│   ├── emotion/       # Layer 1
│   │   ├── happy.gif
│   │   ├── sad.gif
│   │   ├── angry.gif
│   │   ├── shy.gif
│   │   ├── love.gif
│   │   ├── think.gif
│   │   ├── excited.gif
│   │   └── smug.gif
│   ├── interact/      # Layer 2
│   │   ├── shake_dizzy.gif
│   │   ├── pet_head.gif
│   │   ├── poke_react.gif
│   │   ├── eat_chomp.gif
│   │   ├── play_ball.gif
│   │   ├── stretch.gif
│   │   ├── wave.gif
│   │   ├── hug.gif
│   │   └── refuse.gif
│   ├── environ/       # Layer 3
│   │   ├── umbrella.gif
│   │   ├── sunglasses.gif
│   │   ├── dance.gif
│   │   ├── night_glow.gif
│   │   ├── exercise.gif
│   │   ├── charge_eat.gif
│   │   └── low_battery.gif
│   └── rare/          # Layer 4
│       ├── evolve.gif
│       ├── sneeze.gif
│       ├── trip.gif
│       └── dream.gif
├── child/ ...
├── teen/  ...
└── adult/ ...
```

### 向后兼容
旧路径 `animations/baby/idle.gif` 继续生效。
新路径 `animations/baby/base/idle.gif` 为扩展。
GifLoader优先查新路径，fallback到旧路径。

---

## 四、AI生成适配规范

未来用户拍照→AI生成宠物时，需要生成的动画列表：

### 最小集（必须生成，才能作为可用皮肤）
```
base:     idle, sleep, walk           (3个)
emotion:  happy, sad, angry           (3个)  
interact: eat_chomp, wave             (2个)
                              总计: 8个GIF
```

### 标准集（良好体验）
```
base:     idle, idle_blink, sleep, walk, sit     (5个)
emotion:  happy, sad, angry, surprised, shy,
          love, think                             (7个)
interact: shake_dizzy, eat_chomp, play_ball,
          stretch, wave, hug, refuse              (7个)
                                          总计: 19个GIF
```

### 完整集（极致体验）
全部Layer 0-4动画 = ~35个GIF/阶段

### AI生成流水线
```
用户拍照
  → 抠图(SAM/rembg)
  → 风格化(卡通化)
  → 基础形象(1张静态PNG)
  → 动画生成引擎:
      对每个动画ID，应用预定义的变换序列:
      idle:        [微缩放0.95-1.05, Y轴微移±3px, 循环]
      walk:        [X偏移±5px, 身体微倾±5°, 脚部交替]
      happy:       [Y轴大幅弹跳, 缩放1.0-1.15, 加星星粒子]
      sad:         [Y轴下沉, 缩放0.9, 加泪滴贴图]
      shake_dizzy: [旋转±15°, 加螺旋星星]
      eat_chomp:   [缩放脉冲0.95-1.1, 加食物粒子]
      ...
  → 逐帧渲染为GIF
```
