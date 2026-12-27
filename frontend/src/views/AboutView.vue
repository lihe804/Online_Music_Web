<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { ArrowLeft, ArrowUpRight } from '@lucide/vue'

const chapters = [
  {
    number: '01',
    overline: 'TEMPO · TIMBRE · MODE',
    title: '声音提供线索',
    body: '较快的速度和鲜明的节奏常与较高的唤醒感相伴，较慢的速度则更常被听成平静或悲伤。但这不是固定公式。音色、调式、文化经验和聆听场景，都会参与我们对情绪的判断。',
    note: '可以先留意速度、强弱和音色，不必急着给一种感受命名。',
  },
  {
    number: '02',
    overline: 'MUSICAL EXPECTANCY',
    title: '大脑会预测下一拍',
    body: '听音乐时，大脑会根据已经听到的旋律、和声与节奏预测接下来的声音。期待被满足时会带来稳定感；延迟解决、意外和弦或突然留白，则可能制造紧张与释放。音乐期待是情绪产生的重要机制之一。',
    note: '副歌到来之前的停顿之所以有效，往往正因为我们已经在等待它。',
  },
  {
    number: '03',
    overline: 'AUTOBIOGRAPHICAL MEMORY',
    title: '熟悉的歌连着记忆',
    body: '一首歌可能和某个人、某个地点或某段生活经历联系在一起。再次听到时，音乐会把这些自传体记忆带回当前。因此，歌曲本身的情绪线索与听者自己的经历会共同作用，同一首歌也可能让不同人产生不同感受。',
    note: '个人意义越强，音乐唤起的情绪往往也越鲜明。',
  },
  {
    number: '04',
    overline: 'MUSICAL CHILLS',
    title: '战栗不是统一反应',
    body: '有些人在和声转变、人声爆发或期待已久的高潮出现时，会起鸡皮疙瘩或感到脊背发凉。这类反应常被称为音乐战栗。研究发现它与情绪峰值及奖赏系统活动有关，但并非人人都会出现，也没有一种编曲手法能保证触发。',
    note: '熟悉度、音乐偏好和个人经历，都会改变这种反应。',
  },
]

const artworks = [
  {
    artist: '瓦西里·康定斯基',
    artistEnglish: 'WASSILY KANDINSKY',
    title: 'Composition VII',
    translation: '构图 VII',
    year: '1913',
    image: '/art/kandinsky-composition-vii.jpg',
    width: 1920,
    height: 1330,
    layout: 'landscape',
    alt: '康定斯基构图 VII 中交错的颜色 线条与抽象形体',
    noteTitle: '同时发生的声音',
    note: '密集的色块与线条像同时出现的声部 画面没有给出单一叙事 却让人感觉到冲突 平衡和释放 观看从这里开始接近聆听',
    sourceLabel: 'Russia Beyond',
    sourceUrl: 'https://www.russiabeyond.com/lifestyle/328002-3-talented-russian-men-who-became-famous-abroad',
  },
  {
    artist: '希尔玛·阿夫·克林特',
    artistEnglish: 'HILMA AF KLINT',
    title: 'The Ten Largest No 3 Youth',
    translation: '十幅最大的画 第三号 青春',
    year: '1907',
    image: '/art/hilma-the-ten-largest-no3.jpg',
    width: 980,
    height: 1464,
    layout: 'portrait',
    alt: '希尔玛阿夫克林特作品中橙色背景上的环形 螺旋与有机符号',
    noteTitle: '生长中的秩序',
    note: '螺旋 环形与有机曲线让画面接近生长中的生命 情绪在这里不是一种表情 而是一种不断生成又不断变化的关系',
    sourceLabel: 'Harper’s Bazaar · Tate',
    sourceUrl: 'https://www.harpersbazaar.com/uk/culture/bazaar-art/a43739649/tate-modern-piet-mondrian-hilma-af-klint-exhibition/',
  },
  {
    artist: '皮特·蒙德里安',
    artistEnglish: 'PIET MONDRIAN',
    title: 'Composition with Red Blue and Yellow',
    translation: '红蓝黄构图',
    year: '1930',
    image: '/art/mondrian-composition-red-blue-yellow.jpg',
    width: 870,
    height: 882,
    layout: 'square',
    alt: '蒙德里安以黑色网格分隔红蓝黄与白色块面的抽象绘画',
    noteTitle: '秩序并不消灭节奏',
    note: '色块与网格让人想到步行速度 路口和停顿 看似稳定的结构里仍存在细微的不平衡 正如节拍让时间前进 留白让时间显形',
    sourceLabel: 'Smarthistory',
    sourceUrl: 'https://smarthistory.org/mondrian-composition-ii-in-red-blue-and-yellow/',
  },
  {
    artist: '卡西米尔·马列维奇',
    artistEnglish: 'KAZIMIR MALEVICH',
    title: 'Suprematist Composition White on White',
    translation: '至上主义构图 白上白',
    year: '1918',
    image: '/art/malevich-white-on-white.jpg',
    width: 2000,
    height: 1998,
    layout: 'quiet',
    alt: '马列维奇白上白作品中两种相近白色构成的倾斜方形',
    noteTitle: '空白也在表达',
    note: '相近的白色让观看慢下来 空白不再是没有内容 而是让细微差异变得可感 音乐中的休止也让前后的声音获得新的重量',
    sourceLabel: 'Art RKL · MoMA',
    sourceUrl: 'https://artrkl.com/blogs/news/the-hidden-meanings-of-color-in-art-history',
  },
]

const references = [
  {
    title: '音乐期待 战栗与情绪机制',
    publication: 'Frontiers in Psychology · PMC',
    url: 'https://pmc.ncbi.nlm.nih.gov/articles/PMC4107937/',
  },
  {
    title: '音乐情绪与自传体记忆',
    publication: 'Frontiers in Psychology · PMC',
    url: 'https://pmc.ncbi.nlm.nih.gov/articles/PMC8121320/',
  },
  {
    title: '悲伤音乐为何也能带来愉悦',
    publication: 'Frontiers in Psychology · PMC',
    url: 'https://pmc.ncbi.nlm.nih.gov/articles/PMC4513245/',
  },
  {
    title: '音乐感知与奖赏系统',
    publication: 'Proceedings of the National Academy of Sciences',
    url: 'https://www.pnas.org/doi/full/10.1073/pnas.1301228110',
  },
]
</script>

<template>
  <main class="about-page">
    <header class="about-hero">
      <div>
        <p class="eyebrow">MUSIC AND EMOTION</p>
        <h1>音乐为什么<br /><span>会影响情绪</span></h1>
      </div>
      <p>一段旋律带来的感受，既与声音本身有关，也与听者的经历有关。这里从声音线索、音乐期待、记忆和身体反应四个角度，理解这个并不简单的过程。</p>
    </header>

    <section class="visual-essay" aria-labelledby="visual-essay-title">
      <header class="visual-essay__intro">
        <div>
          <p class="eyebrow">VISUAL NOTES ON LISTENING</p>
          <h2 id="visual-essay-title">聆听也是<br /><span>一种自我观察</span></h2>
        </div>
        <div class="visual-essay__intro-body">
          <p>音乐让时间变得可感知 抽象绘画则把不可见的秩序留在画布上 两者都不急于叙述 而是让人注意色彩 节奏 空白与自身经验之间的关系</p>
          <span>以下是作品与聆听之间的观看联想 不是对艺术的唯一解释</span>
        </div>
      </header>

      <div class="art-gallery">
        <figure v-for="(artwork, index) in artworks" :key="artwork.image" class="artwork" :class="`artwork--${artwork.layout}`">
          <a class="artwork__image" :href="artwork.sourceUrl" target="_blank" rel="noopener noreferrer" :aria-label="`查看${artwork.translation}的作品来源`">
            <img :src="artwork.image" :alt="artwork.alt" :width="artwork.width" :height="artwork.height" loading="lazy" decoding="async" />
            <span class="artwork__view">查看作品来源 <ArrowUpRight :size="14" /></span>
          </a>
          <figcaption class="artwork__caption">
            <span class="artwork__index">{{ String(index + 1).padStart(2, '0') }}</span>
            <p class="artwork__artist">{{ artwork.artistEnglish }} · {{ artwork.year }}</p>
            <h3>{{ artwork.title }}</h3>
            <span class="artwork__translation">{{ artwork.artist }} · {{ artwork.translation }}</span>
            <div class="artwork__note">
              <h4>{{ artwork.noteTitle }}</h4>
              <p>{{ artwork.note }}</p>
            </div>
            <a class="artwork__source" :href="artwork.sourceUrl" target="_blank" rel="noopener noreferrer">
              {{ artwork.sourceLabel }} <ArrowUpRight :size="14" />
            </a>
          </figcaption>
        </figure>
      </div>
    </section>

    <section class="emotion-chapters" aria-label="音乐影响情绪的四个角度">
      <header class="science-intro">
        <div>
          <p class="eyebrow">THE SCIENCE OF LISTENING</p>
          <h2>感受如何发生</h2>
        </div>
        <p>从观看回到声音 以下四种机制并不能解释全部体验 却能帮助我们更具体地理解聆听</p>
      </header>
      <article v-for="chapter in chapters" :key="chapter.number" class="chapter">
        <span class="chapter__number">{{ chapter.number }}</span>
        <header>
          <p>{{ chapter.overline }}</p>
          <h2>{{ chapter.title }}</h2>
        </header>
        <div class="chapter__body">
          <p>{{ chapter.body }}</p>
          <span>{{ chapter.note }}</span>
        </div>
      </article>
    </section>

    <section class="sad-music">
      <div>
        <p class="eyebrow">THE PLEASURE OF SAD MUSIC</p>
        <h2>为什么悲伤的歌<br />也会让人喜欢</h2>
      </div>
      <div class="sad-music__body">
        <p>喜欢悲伤音乐，并不等于喜欢悲伤本身。研究综述提出了几种常见解释：音乐提供了相对安全的情绪距离，旋律本身带来审美愉悦，回忆与共情让人产生连接，聆听过程也可能帮助我们整理和调节情绪。</p>
        <p>这也说明“悲伤”与“愉悦”并不总是互相排斥。一首歌可以同时包含失落、安慰和被理解的感受。</p>
      </div>
    </section>

    <section class="listening-guide">
      <div class="listening-guide__heading">
        <p class="eyebrow">A SIMPLE LISTENING NOTE</p>
        <h2>把听感说得具体</h2>
      </div>
      <div class="listening-guide__grid">
        <article>
          <span>01</span>
          <h3>先听声音</h3>
          <p>注意速度、强弱、节奏和音色发生了什么变化。</p>
        </article>
        <article>
          <span>02</span>
          <h3>再听身体</h3>
          <p>留意呼吸、紧绷感和跟随节拍的冲动是否改变。</p>
        </article>
        <article>
          <span>03</span>
          <h3>最后想记忆</h3>
          <p>如果某个场景浮现出来，它可能正是感受的一部分。</p>
        </article>
      </div>
    </section>

    <section class="references" aria-labelledby="references-title">
      <div>
        <p class="eyebrow">FURTHER READING</p>
        <h2 id="references-title">延伸阅读</h2>
        <p>以上内容是面向日常聆听的简化介绍，具体反应会因人而异。</p>
      </div>
      <div class="references__list">
        <a v-for="(reference, index) in references" :key="reference.url" :href="reference.url" target="_blank" rel="noopener noreferrer">
          <span>{{ String(index + 1).padStart(2, '0') }}</span>
          <span class="references__title">
            <strong>{{ reference.title }}</strong>
            <small>{{ reference.publication }}</small>
          </span>
          <ArrowUpRight :size="17" />
        </a>
      </div>
    </section>

    <RouterLink class="back-home" to="/"><ArrowLeft :size="16" /> 回到首页继续听</RouterLink>
  </main>
</template>

<style scoped>
.about-page {
  width: min(100% - 80px, 1200px);
  min-height: 100vh;
  margin: auto;
  padding: 72px 0 150px;
}

.about-hero {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  align-items: end;
  gap: 80px;
  padding: 44px 0 112px;
}

.about-hero h1 {
  margin: 0;
  font-size: clamp(48px, 5.8vw, 78px);
  font-weight: 600;
  letter-spacing: -0.06em;
  line-height: 1.08;
}

.about-hero h1 span {
  color: var(--text-body);
}

.about-hero > p {
  max-width: 480px;
  margin: 0 0 6px;
  color: var(--text-muted);
  font-size: 16px;
  line-height: 1.95;
}

.visual-essay {
  padding-bottom: 150px;
}

.visual-essay__intro {
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
  align-items: end;
  gap: 100px;
  padding: 20px 0 110px;
}

.visual-essay__intro h2 {
  margin: 0;
  font-size: clamp(42px, 5vw, 64px);
  font-weight: 500;
  letter-spacing: -0.055em;
  line-height: 1.15;
}

.visual-essay__intro h2 span {
  color: var(--text-body);
}

.visual-essay__intro-body > p {
  margin: 0;
  color: var(--text-body);
  font-size: 16px;
  line-height: 2;
}

.visual-essay__intro-body > span {
  display: block;
  margin-top: 24px;
  color: var(--text-faint);
  font-size: 12px;
  line-height: 1.8;
}

.artwork {
  --image-start: 1;
  --image-span: 8;
  --caption-start: 10;
  --caption-span: 3;
  display: grid;
  grid-template-columns: repeat(12, minmax(0, 1fr));
  align-items: center;
  gap: 28px;
  margin: 0 0 150px;
}

.artwork:last-child {
  margin-bottom: 0;
}

.artwork--portrait {
  --image-start: 7;
  --image-span: 4;
  --caption-start: 3;
  --caption-span: 3;
}

.artwork--square {
  --image-start: 2;
  --image-span: 5;
  --caption-start: 8;
  --caption-span: 3;
}

.artwork--quiet {
  --image-start: 7;
  --image-span: 5;
  --caption-start: 2;
  --caption-span: 3;
}

.artwork__image {
  position: relative;
  grid-column: var(--image-start) / span var(--image-span);
  grid-row: 1;
  display: block;
  overflow: hidden;
  padding: 18px;
  background: #e7e3da;
  border-radius: 2px;
  box-shadow: 0 24px 70px rgb(0 0 0 / 18%);
}

.artwork__image img {
  display: block;
  width: 100%;
  height: auto;
  transition: transform 700ms var(--ease);
}

.artwork__view {
  position: absolute;
  right: 30px;
  bottom: 30px;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 9px 12px;
  color: #f5f5f2;
  background: rgb(20 20 18 / 68%);
  border: 1px solid rgb(255 255 255 / 12%);
  border-radius: 999px;
  backdrop-filter: blur(16px);
  font-size: 11px;
  opacity: 0;
  transform: translateY(6px);
  transition: opacity 200ms var(--ease), transform 200ms var(--ease);
}

.artwork__image:hover img {
  transform: scale(1.012);
}

.artwork__image:hover .artwork__view,
.artwork__image:focus-visible .artwork__view {
  opacity: 1;
  transform: translateY(0);
}

.artwork__caption {
  grid-column: var(--caption-start) / span var(--caption-span);
  grid-row: 1;
}

.artwork__index {
  display: block;
  margin-bottom: 48px;
  color: var(--text-faint);
  font-size: 11px;
  font-variant-numeric: tabular-nums;
}

.artwork__artist {
  margin-bottom: 14px;
  color: var(--text-faint);
  font-size: 10px;
  letter-spacing: 0.12em;
  line-height: 1.6;
}

.artwork h3 {
  margin: 0;
  color: var(--text);
  font-family: Georgia, 'Times New Roman', serif;
  font-size: clamp(26px, 2.5vw, 36px);
  font-weight: 400;
  letter-spacing: -0.035em;
  line-height: 1.15;
}

.artwork__translation {
  display: block;
  margin-top: 16px;
  color: var(--text-muted);
  font-size: 12px;
  line-height: 1.8;
}

.artwork__note {
  margin-top: 36px;
  padding-top: 28px;
  border-top: 1px solid var(--border);
}

.artwork__note h4 {
  margin: 0 0 14px;
  color: var(--text-body);
  font-size: 15px;
  font-weight: 500;
}

.artwork__note p {
  margin: 0;
  color: var(--text-muted);
  font-size: 14px;
  line-height: 1.95;
}

.artwork__source {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 44px;
  margin-top: 18px;
  color: var(--text-faint);
  font-size: 11px;
  transition: color 150ms var(--ease);
}

.artwork__source:hover {
  color: var(--text);
}

.emotion-chapters {
  border-bottom: 1px solid var(--border);
}

.science-intro {
  display: grid;
  grid-template-columns: 1fr 1fr;
  align-items: end;
  gap: 80px;
  padding: 64px 0;
  border-top: 1px solid var(--border);
}

.science-intro > p {
  max-width: 480px;
  margin: 0 0 4px;
  color: var(--text-muted);
  font-size: 14px;
  line-height: 1.9;
}

.chapter {
  display: grid;
  grid-template-columns: 64px minmax(220px, 0.7fr) minmax(0, 1.3fr);
  gap: 40px;
  padding: 52px 0;
  border-top: 1px solid var(--border);
}

.chapter__number {
  padding-top: 5px;
  color: var(--text-faint);
  font-size: 12px;
  font-variant-numeric: tabular-nums;
}

.chapter header > p {
  margin-bottom: 12px;
  color: var(--text-faint);
  font-size: 10px;
  letter-spacing: 0.12em;
}

.chapter h2,
.science-intro h2,
.sad-music h2,
.listening-guide h2,
.references h2 {
  margin: 0;
  font-size: 30px;
  font-weight: 500;
  letter-spacing: -0.04em;
  line-height: 1.35;
}

.chapter__body > p {
  max-width: 680px;
  margin-bottom: 18px;
  color: var(--text-body);
  font-size: 16px;
  line-height: 1.95;
}

.chapter__body > span {
  color: var(--text-muted);
  font-size: 13px;
  line-height: 1.8;
}

.sad-music {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 100px;
  padding: 110px 0;
}

.sad-music__body p {
  margin-bottom: 18px;
  color: var(--text-muted);
  font-size: 15px;
  line-height: 1.95;
}

.sad-music__body p:last-child {
  margin-bottom: 0;
}

.listening-guide {
  padding: 64px 0 80px;
  border-top: 1px solid var(--border);
}

.listening-guide__heading {
  margin-bottom: 40px;
}

.listening-guide__grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 48px;
}

.listening-guide__grid article > span {
  display: block;
  margin-bottom: 24px;
  color: var(--text-faint);
  font-size: 11px;
}

.listening-guide__grid h3 {
  margin-bottom: 12px;
  color: var(--text-body);
  font-size: 18px;
  font-weight: 500;
}

.listening-guide__grid p {
  margin: 0;
  color: var(--text-muted);
  font-size: 14px;
  line-height: 1.85;
}

.references {
  display: grid;
  grid-template-columns: 0.75fr 1.25fr;
  gap: 80px;
  padding: 64px 0;
  border-top: 1px solid var(--border);
}

.references > div:first-child > p:last-child {
  max-width: 340px;
  margin: 20px 0 0;
  color: var(--text-muted);
  font-size: 13px;
  line-height: 1.8;
}

.references__list {
  border-top: 1px solid var(--border);
}

.references__list a {
  display: flex;
  align-items: center;
  gap: 18px;
  min-height: 76px;
  padding: 14px 4px;
  color: var(--text-muted);
  border-bottom: 1px solid var(--border);
  transition: color 150ms var(--ease), background-color 150ms var(--ease);
}

.references__list a:hover {
  color: var(--text);
  background: rgb(255 255 255 / 3%);
}

.references__list a > span:first-child {
  color: var(--text-faint);
  font-size: 10px;
}

.references__title {
  display: grid;
  flex: 1;
  gap: 5px;
}

.references__title strong {
  color: var(--text-body);
  font-size: 14px;
  font-weight: 500;
}

.references__title small {
  color: var(--text-faint);
  font-size: 11px;
}

.back-home {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-height: 44px;
  margin-top: 24px;
  color: var(--text-muted);
  font-size: 13px;
  transition: color 150ms var(--ease);
}

.back-home:hover {
  color: var(--text);
}

@media (prefers-reduced-motion: reduce) {
  .artwork__image img,
  .artwork__view {
    transition: none;
  }

  .artwork__image:hover img {
    transform: none;
  }
}

@media (max-width: 1000px) {
  .about-hero {
    grid-template-columns: 1fr;
    gap: 32px;
  }

  .visual-essay__intro {
    gap: 48px;
  }

  .artwork {
    --image-start: 1;
    --image-span: 7;
    --caption-start: 9;
    --caption-span: 4;
    margin-bottom: 110px;
  }

  .artwork:nth-child(even) {
    --image-start: 6;
    --caption-start: 1;
  }

  .artwork__index {
    margin-bottom: 28px;
  }

  .science-intro {
    gap: 48px;
  }

  .chapter {
    grid-template-columns: 48px 1fr;
    gap: 24px;
  }

  .chapter__body {
    grid-column: 2;
  }

  .sad-music,
  .references {
    gap: 48px;
  }
}

@media (max-width: 767px) {
  .about-page {
    width: calc(100% - 36px);
    padding: 32px 0 120px;
  }

  .about-hero {
    gap: 28px;
    padding: 30px 0 72px;
  }

  .about-hero h1 {
    font-size: 44px;
  }

  .about-hero > p {
    font-size: 15px;
  }

  .visual-essay {
    padding-bottom: 76px;
  }

  .visual-essay__intro {
    grid-template-columns: 1fr;
    gap: 32px;
    padding: 10px 0 76px;
  }

  .visual-essay__intro h2 {
    font-size: 38px;
  }

  .visual-essay__intro-body > p {
    font-size: 15px;
  }

  .artwork,
  .artwork:nth-child(even) {
    --image-start: 1;
    --image-span: 12;
    --caption-start: 1;
    --caption-span: 12;
    grid-template-columns: 1fr;
    gap: 28px;
    margin-bottom: 88px;
  }

  .artwork__image,
  .artwork__caption {
    grid-column: 1;
    grid-row: auto;
  }

  .artwork__image {
    padding: 10px;
  }

  .artwork__view {
    right: 20px;
    bottom: 20px;
    opacity: 1;
    transform: none;
  }

  .artwork__index {
    margin-bottom: 24px;
  }

  .artwork h3 {
    font-size: 30px;
  }

  .artwork__note {
    margin-top: 28px;
    padding-top: 24px;
  }

  .science-intro {
    grid-template-columns: 1fr;
    gap: 24px;
    padding: 48px 0;
  }

  .chapter {
    grid-template-columns: 1fr;
    gap: 18px;
    padding: 40px 0;
  }

  .chapter__body {
    grid-column: auto;
  }

  .chapter h2,
  .science-intro h2,
  .sad-music h2,
  .listening-guide h2,
  .references h2 {
    font-size: 26px;
  }

  .chapter__body > p {
    font-size: 15px;
  }

  .sad-music,
  .references {
    grid-template-columns: 1fr;
    gap: 32px;
  }

  .sad-music {
    padding: 72px 0;
  }

  .listening-guide {
    padding: 48px 0 64px;
  }

  .listening-guide__grid {
    grid-template-columns: 1fr;
    gap: 32px;
  }

  .listening-guide__grid article > span {
    margin-bottom: 10px;
  }

  .references {
    padding: 48px 0;
  }
}
</style>
