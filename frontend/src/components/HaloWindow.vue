<script setup>
// HaloWindow：Window Serif 的签名元件——圆形窗景 + 1pt 青色光环与回音弧
// 窗内黄昏景色为纯 CSS 渐变模拟（见 DESIGN.md Project overrides），接入真实照片后替换 .sky 为背景图
defineProps({
  diameter: { type: Number, default: 322 }, // 封面 322 / 网格瓷片 128
  variant: { type: String, default: 'glen' }, // 窗景色调：glen / coast / night / forest / dusk
  halo: { type: Boolean, default: true }, // 网格中仅 featured 瓷片保留光环
  image: { type: String, default: '' }, // 真实窗景照片 URL（有值时覆盖渐变模拟层）
  imageAlt: { type: String, default: '窗景作品' },
})
</script>

<template>
  <div
    class="halo-wrap"
    :class="{ 'with-halo': halo }"
    :style="{ width: `${diameter}px`, height: `${diameter}px` }"
  >
    <div class="halo-window" :class="`scene-${variant}`">
      <div class="sky"></div>
      <div class="ridge ridge-far"></div>
      <div class="ridge ridge-near"></div>
      <!-- 真实作品图：有数据时盖在渐变模拟层之上 -->
      <img v-if="image" :src="image" :alt="imageAlt" class="window-photo" loading="lazy" />
    </div>
    <span v-if="halo" class="echo echo-1" aria-hidden="true"></span>
    <span v-if="halo" class="echo echo-2" aria-hidden="true"></span>
  </div>
</template>

<style scoped>
.halo-wrap {
  position: relative;
  flex: none;
}

/* 1pt 青色光环 + 8pt 辉光（全屏唯一被允许的色相） */
.with-halo::before {
  content: '';
  position: absolute;
  inset: 0;
  border-radius: var(--ws-r-pill);
  border: 1px solid var(--ws-halo);
  box-shadow: 0 0 8px rgba(141, 212, 233, 0.35);
  pointer-events: none;
  z-index: 2;
}

.halo-window {
  position: absolute;
  inset: 0;
  border-radius: var(--ws-r-pill);
  overflow: hidden;
}

/* 非光环瓷片：4pt 提亮的底色描圈 */
.halo-wrap:not(.with-halo) .halo-window {
  border: 4px solid var(--ws-field-lifted);
  box-sizing: border-box;
}

.sky {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(
      46% 30% at 50% 32%,
      var(--sun) 0%,
      var(--sun-soft) 55%,
      rgba(240, 182, 130, 0) 100%
    ),
    linear-gradient(180deg, var(--sky-top) 0%, var(--sky-mid) 46%, var(--sky-low) 70%, var(--ground) 100%);
}

/* 远近两重山脊剪影 */
.ridge {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
}
.ridge-far {
  height: 46%;
  background: var(--ridge-far);
  clip-path: polygon(0 58%, 14% 40%, 30% 55%, 46% 34%, 62% 52%, 78% 38%, 92% 52%, 100% 44%, 100% 100%, 0 100%);
}
.ridge-near {
  height: 34%;
  background: var(--ridge-near);
  clip-path: polygon(0 66%, 18% 48%, 36% 62%, 54% 44%, 72% 60%, 88% 50%, 100% 58%, 100% 100%, 0 100%);
}

/* 真实窗景照片：叠在渐变之上，底部微暗化保持与夜色衔接 */
.window-photo {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

/* 回音弧：光环外 +10/+18pt 的 1pt 淡弧，各扫一段圆心角 */
.echo {
  position: absolute;
  border-radius: var(--ws-r-pill);
  border: 1px solid transparent;
  border-top-color: var(--ws-halo-echo);
  pointer-events: none;
}
.echo-1 { inset: -10px; transform: rotate(-38deg); }
.echo-2 { inset: -18px; transform: rotate(152deg); }

/* ---- 窗景色调（均为黄昏系，色彩克制） ---- */
.scene-glen {
  --sun: rgba(250, 214, 160, 0.9); --sun-soft: rgba(238, 178, 128, 0.4);
  --sky-top: #C7B6C4; --sky-mid: #9B8CA8; --sky-low: #4E5A70; --ground: #22303C;
  --ridge-far: #5E6A7E; --ridge-near: #33404E;
}
.scene-coast {
  --sun: rgba(252, 224, 178, 0.95); --sun-soft: rgba(244, 190, 140, 0.45);
  --sky-top: #F0C9A2; --sky-mid: #D8947F; --sky-low: #6E5A68; --ground: #2A2830;
  --ridge-far: #7A6472; --ridge-near: #3C3340;
}
.scene-night {
  /* 月夜：光晕转冷 */
  --sun: rgba(232, 238, 246, 0.85); --sun-soft: rgba(200, 214, 230, 0.3);
  --sky-top: #3E5A78; --sky-mid: #2E4258; --sky-low: #1B2A38; --ground: #0E1820;
  --ridge-far: #26374A; --ridge-near: #16222E;
}
.scene-forest {
  --sun: rgba(246, 226, 178, 0.85); --sun-soft: rgba(226, 200, 150, 0.35);
  --sky-top: #C9CDB6; --sky-mid: #8FA08E; --sky-low: #42584C; --ground: #1E2C26;
  --ridge-far: #4A6256; --ridge-near: #2A3C34;
}
.scene-dusk {
  --sun: rgba(244, 200, 168, 0.8); --sun-soft: rgba(226, 168, 148, 0.35);
  --sky-top: #B58E96; --sky-mid: #7E5E6C; --sky-low: #453137; --ground: #2E2226;
  --ridge-far: #5A424E; --ridge-near: #322428;
}
</style>