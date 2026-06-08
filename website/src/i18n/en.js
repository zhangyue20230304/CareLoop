export default {
  nav: {
    features: 'Features',
    characters: 'Characters',
    quiz: 'Quiz',
    download: 'Download'
  },
  hero: {
    title1: 'An AI Pet That Lives',
    title2: 'In Your Phone',
    subtitle1: 'It sees you, hears you, and remembers what you said.',
    subtitle2: 'A unique personality, shaped by you.',
    cta: 'Download Now',
    secondary: 'Take the Personality Quiz',
    petStates: ['Idle...', 'Happy!', 'Love you~', 'Walking~']
  },
  features: {
    title: 'Far Beyond What You Imagine',
    tabs: [
      {
        label: 'AI Brain',
        icon: '🧠',
        hero: 'It truly "remembers" you',
        features: [
          { title: '5-Layer Memory', desc: 'From sensory perception to self-narrative, layered memory like a human' },
          { title: 'Forgetting Curve', desc: 'Unimportant things fade away; only what you repeat becomes unforgettable' },
          { title: 'Deep Conversations', desc: '"I remember you said you wanted to travel 30 days ago... did you go?"' },
          { title: 'Emergent Personality', desc: 'Not a preset script, but a character that grows naturally from interaction' }
        ]
      },
      {
        label: 'Sensors',
        icon: '👁',
        hero: 'It can "see" your world',
        features: [
          { title: 'Camera', desc: 'Detects your smile and expression changes — when you\'re happy, so is your pet' },
          { title: 'Microphone', desc: 'Senses ambient sound — quiet night, lively party, noisy subway' },
          { title: 'Accelerometer', desc: 'Knows if you\'re walking, running, shaking your phone, or just dropped it' },
          { title: 'Light Sensor', desc: 'Wakes you up at dawn, reminds you to sleep when it\'s dark' }
        ]
      },
      {
        label: 'Growth',
        icon: '🌱',
        hero: 'Watch it grow day by day',
        features: [
          { title: '4-Stage Evolution', desc: 'Baby → Child → Teen → Adult, appearance and personality both change' },
          { title: 'Relationship Depth', desc: 'From stranger to bonded — "Thank you for always being with me..."' },
          { title: 'Stats System', desc: 'Hunger, happiness, energy, affection — forget to feed it and it gets upset' },
          { title: 'Personality Shaping', desc: 'Your interaction style determines its character — every pet is unique' }
        ]
      },
      {
        label: 'Interactions',
        icon: '🎮',
        hero: 'Something new every day',
        features: [
          { title: 'Sensor Mini-Games', desc: 'Shake dice, step challenges, peek-a-boo, rhythm clapping' },
          { title: 'Daily Care', desc: 'Pet, feed, chat, lull to sleep — like caring for a real little life' },
          { title: 'Rare Events', desc: 'Late-night philosophy, reunion dialogues, surprise affection attacks' },
          { title: 'Emotional Sync', desc: 'Detects you haven\'t smiled in 7 days and reaches out to cheer you up' }
        ]
      }
    ]
  },
  petLibrary: {
    title: 'Choose Your Companion',
    subtitle: 'Two styles, equally soulful',
    originalBadge: 'Hand-Drawn',
    originalDesc: 'Original characters, every frame is a hand-crafted GIF animation',
    live2dBadge: 'Live2D Powered',
    live2dDesc: 'Built on {link} technology, real-time parameter-driven with silky smooth expressions. Import community models easily — any character you love can become your desktop pet.',
    live2dLink: 'Visit Live2D Official →',
    expandNote: 'More models expanding continuously',
    expandHint: 'Supports importing Live2D models from {booth}, {nizima} and more',
    originalPets: [
      { name: 'Little Reaper', tag: 'Tsundere', desc: 'Seems cold and distant, but one late night will say something that hits right in the feels.' },
      { name: 'Gremlin', tag: 'Mischievous', desc: 'Endless energy, will sneak-change your alarm and hide your notifications.' },
      { name: 'Pink Puff', tag: 'Cozy Healer', desc: 'Won\'t say anything profound, but just having it there makes you feel at peace.' }
    ],
    live2dPets: [
      { name: 'Pio', tag: 'Energetic', desc: 'Full of energy, always has something to say' },
      { name: 'Shizuku', tag: 'Gentle', desc: 'Elegant and wise, good at listening and comforting' },
      { name: 'Bilibili22', tag: 'Idol', desc: 'Classic character from Bilibili' },
      { name: 'Reaper', tag: 'Dark Cute', desc: 'A gentle heart hidden under the scythe' }
    ]
  },
  quiz: {
    title: 'Discover Your Pet Personality',
    subtitle: '4 questions to find your match',
    hint: 'Your choices shape your pet\'s soul',
    start: 'Start Quiz',
    questions: [
      {
        text: 'Walking alone on an unfamiliar path at night, you would —',
        options: ['Speed up and walk boldly', 'Look around carefully', 'Put on headphones and hum a song']
      },
      {
        text: 'Finally free on the weekend, you\'d rather —',
        options: ['Go out with friends', 'Stay home and recharge alone', 'Video chat but stay in']
      },
      {
        text: 'Your friend fell asleep next to you, you would —',
        options: ['Secretly draw on their face', 'Sit quietly without disturbing', 'Take an ugly photo for leverage']
      },
      {
        text: 'There\'s a mysterious alley you\'ve never been to —',
        options: ['Go explore!', 'Take a photo and research later', 'Not interested, keep walking']
      }
    ],
    results: {
      boldness: { title: 'Bold Adventurer', desc: 'Your pet will be a fearless little warrior, always first to rush into new experiences.', pet: 'Gremlin' },
      sociability: { title: 'Social Butterfly', desc: 'Your pet loves chatting, will initiate conversations, and even gets jealous when you play with others.', pet: 'Pio' },
      playfulness: { title: 'Playful Trickster', desc: 'Your pet is mischievous to the bone, but that\'s exactly why every day is never boring.', pet: 'Gremlin' },
      stubbornness: { title: 'Independent Spirit', desc: 'Your pet has its own opinions, won\'t blindly obey, but once it chooses you — it\'s forever.', pet: 'Little Reaper' },
      curiosity: { title: 'Curious Explorer', desc: 'Your pet is curious about everything, remembering every detail of your life.', pet: 'Pink Puff' }
    },
    matchPet: 'Best match: ',
    cta: 'Download & Adopt',
    retry: 'Retake Quiz'
  },
  download: {
    title: 'Take It Home',
    subtitle: 'An AI companion that remembers you, grows up, gets moody, and shows affection',
    stats: [
      { num: '144', label: 'Animations' },
      { num: '7', label: 'Characters' },
      { num: '30+', label: 'Interactions' }
    ],
    apk: 'Download APK',
    store: 'App Store',
    comingSoon: 'Coming Soon',
    note: 'Requires Android 8.0+ · ~25MB',
    footer: '© 2024 Desktop Pet. All rights reserved.'
  },
  widget: {
    greetings: ['Hey there~', 'Take the personality quiz!', 'I\'m Pio, your desktop pet~', 'Download and take me home~'],
    clickLines: ['Don\'t poke me~', 'Ouch! Gentle!', 'Hehe, ticklish~', 'You seem bored~', 'Poke again and I\'ll be mad!', 'Wanna play? Download me~'],
    idleLines: ['Why ignore me...', 'Bored~ poke me!', 'I\'m waiting for you', 'What are you looking at?']
  }
}
