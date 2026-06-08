export default {
  nav: {
    features: '功能',
    characters: '角色',
    quiz: '性格测试',
    download: '下载'
  },
  hero: {
    title1: '一只住在手机里的',
    title2: 'AI 宠物',
    subtitle1: '能看见你、听见你、记住你说过的话。',
    subtitle2: '拥有独一无二的性格，由你塑造。',
    cta: '立即下载',
    secondary: '测测你的宠物性格',
    petStates: ['待机中…', '开心！', '喜欢你~', '散步去~']
  },
  features: {
    title: '它能做的，远超你的想象',
    tabs: [
      {
        label: 'AI 大脑',
        icon: '🧠',
        hero: '它真的在"记住"你',
        features: [
          { title: '五层记忆系统', desc: '从瞬时感知到自我认知，像人一样分层记忆' },
          { title: '遗忘曲线模拟', desc: '不重要的事会慢慢淡忘，反复提起的才刻骨铭心' },
          { title: '深度对话', desc: '"我记得你30天前说过想去旅行……后来去了吗？"' },
          { title: '性格涌现', desc: '不是预设的剧本，是从互动中自然生长的个性' }
        ]
      },
      {
        label: '感知系统',
        icon: '👁',
        hero: '它能"看见"你的世界',
        features: [
          { title: '摄像头', desc: '检测你的微笑、表情变化，看到你开心它也开心' },
          { title: '麦克风', desc: '感知环境声音——安静的深夜、热闹的聚会、嘈杂的地铁' },
          { title: '加速度计', desc: '知道你在走路、跑步、摇手机，还是把手机摔了' },
          { title: '光线传感器', desc: '天亮了会叫你起床，天黑了催你早睡' }
        ]
      },
      {
        label: '成长养成',
        icon: '🌱',
        hero: '看着它一天天长大',
        features: [
          { title: '四阶段进化', desc: 'Baby → Child → Teen → Adult，外观和性格都在变' },
          { title: '关系深度', desc: '从陌生人到羁绊——"主人…谢谢你一直陪着我"' },
          { title: '属性系统', desc: '饥饿、快乐、精力、亲密度，忘了喂它会生气哦' },
          { title: '性格塑造', desc: '你的互动方式决定它的性格——每只宠物都独一无二' }
        ]
      },
      {
        label: '互动玩法',
        icon: '🎮',
        hero: '每天都有新花样',
        features: [
          { title: '传感器小游戏', desc: '摇骰子、走路挑战、遮光躲猫猫、拍手节奏' },
          { title: '日常互动', desc: '摸头、喂食、聊天、哄睡，像照顾真的小生命' },
          { title: '稀有事件', desc: '深夜哲学对话、久别重逢台词、突然的撒娇攻击' },
          { title: '情绪联动', desc: '检测到你7天没笑，它会主动找你聊天开解' }
        ]
      }
    ]
  },
  petLibrary: {
    title: '选择你的伙伴',
    subtitle: '两种风格，同样有灵魂',
    originalBadge: '原创手绘',
    originalDesc: '独家原创角色，每一帧都是手工绘制的 GIF 动画',
    live2dBadge: 'Live2D 驱动',
    live2dDesc: '基于 {link} 技术，实时参数驱动，表情丝滑流畅。社区海量模型可轻松导入——你喜欢的角色都能成为桌面宠物。',
    live2dLink: '访问 Live2D 官网 →',
    expandNote: '更多模型持续扩展中',
    expandHint: '支持导入 {booth}、{nizima} 等平台的 Live2D 模型',
    originalPets: [
      { name: '小死神', tag: '高冷毒舌', desc: '看起来冷漠无情，但某个深夜会突然说出让你破防的话。' },
      { name: '小恶魔', tag: '调皮捣蛋', desc: '永远精力充沛，会偷偷改你的闹钟、藏你的通知。' },
      { name: '粉毛球', tag: '软糯治愈', desc: '不会说什么大道理，但它在就让人安心。' }
    ],
    live2dPets: [
      { name: 'Pio酱', tag: '元气少女', desc: '活力满满，每天有说不完的话' },
      { name: 'Shizuku', tag: '温柔学姐', desc: '知性优雅，擅长倾听和安慰' },
      { name: 'Bilibili22', tag: '二次元偶像', desc: '来自B站的经典形象' },
      { name: 'Reaper', tag: '暗黑萌系', desc: '镰刀下藏着一颗温柔的心' }
    ]
  },
  quiz: {
    title: '测测你的宠物性格',
    subtitle: '4 道题，发现你们的缘分',
    hint: '你的选择决定宠物的灵魂',
    start: '开始测试',
    questions: [
      {
        text: '深夜一个人走在陌生的小路上，你会——',
        options: ['加快脚步大步向前', '小心翼翼观察四周', '戴上耳机哼歌壮胆']
      },
      {
        text: '周末终于有空了，你更想——',
        options: ['约朋友出去浪', '一个人宅家充电', '视频聊天但不出门']
      },
      {
        text: '朋友在你旁边打瞌睡了，你会——',
        options: ['偷偷在ta脸上画东西', '安静陪伴不打扰', '拍个丑照留作把柄']
      },
      {
        text: '路边有个没去过的神秘小巷子——',
        options: ['钻进去探险！', '拍张照回来查查', '没兴趣，继续走']
      }
    ],
    results: {
      boldness: { title: '勇敢冒险型', desc: '你的宠物会是个天不怕地不怕的小勇士，遇到新鲜事第一个冲上去。', pet: '小恶魔' },
      sociability: { title: '热情社交型', desc: '你的宠物超爱聊天，会主动找你说话，还会吃醋你和别人玩太久。', pet: 'Pio酱' },
      playfulness: { title: '鬼马精灵型', desc: '你的宠物调皮到骨子里，但正因如此每天都不无聊。', pet: '小恶魔' },
      stubbornness: { title: '独立倔强型', desc: '你的宠物有自己的主张，不会百依百顺，但一旦认定你就是一辈子。', pet: '小死神' },
      curiosity: { title: '探索求知型', desc: '你的宠物对一切充满好奇，会记住你生活中的每个细节。', pet: '粉毛球' }
    },
    matchPet: '最匹配的宠物：',
    cta: '下载 App 领养它',
    retry: '重新测试'
  },
  download: {
    title: '把它带回家',
    subtitle: '一个会记住你、会长大、会生气也会撒娇的 AI 伙伴',
    stats: [
      { num: '144', label: '种动画表情' },
      { num: '7', label: '种宠物角色' },
      { num: '30+', label: '种互动玩法' }
    ],
    apk: '下载 APK',
    store: '应用商店',
    comingSoon: '即将上架',
    note: '支持 Android 8.0 及以上版本 · 安装包约 25MB',
    footer: '© 2024 桌面宠物 Desktop Pet. All rights reserved.'
  },
  widget: {
    greetings: ['嘿嘿，你好呀~', '来测测你的宠物性格吧！', '我是Pio，你的桌面宠物哦~', '下载App把我带回家吧~'],
    clickLines: ['别戳我啦~', '哎呀！轻点！', '嘻嘻，好痒~', '你好像很闲呀~', '再戳就生气了哦！', '想和我玩吗？下载App呀~'],
    idleLines: ['怎么不理我了...', '无聊~戳戳我嘛', '我在这里等你哦', '你在看什么呢？']
  }
}
