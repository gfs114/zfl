<script setup>
// 约拍流程说明页：把订单 12 态状态机翻译成客户视角的七步旅程，建立平台信任
const steps = [
  { title: '选摄影师', desc: '在大厅按城市、风格、价格筛选，看真实作品集与成交评价' },
  { title: '锁档托管', desc: '选定套餐与上午/下午时段，支付后款项进平台托管，档期同时锁定' },
  { title: '按约拍摄', desc: '摄影师接单后按约定时间与风格完成拍摄' },
  { title: '在线选片', desc: '底片带平台水印在线勾选，超出套餐张数自动核算加修费' },
  { title: '精修等待', desc: '摄影师按你填写的单张备注逐张精修' },
  { title: '验收返修', desc: '不满意可在套餐约定的免费次数内提出返修' },
  { title: '解锁原图', desc: '验收后款项结算给摄影师，无水印原图开放下载' },
]

const promises = [
  { title: '款项托管', desc: '验收完成前，钱在平台账户，不全额直达摄影师' },
  { title: '超时罚则', desc: '接单与交付超时自动扣减摄影师信用分，严重者强制下架' },
  { title: '仲裁兜底', desc: '协商不成时平台人工介入，可裁定全额或部分退款' },
]
</script>

<template>
  <div class="ws-page guide">
    <header class="guide-hero">
      <span class="guide-halo" aria-hidden="true"></span>
      <h1 class="ws-page-title ws-zh">一次约拍的完整旅程</h1>
    </header>

    <!-- 步骤为真实先后序列，序号即信息 -->
    <ol class="step-list">
      <li v-for="(s, i) in steps" :key="i" class="step">
        <span class="step-no">{{ String(i + 1).padStart(2, '0') }}</span>
        <div class="step-body">
          <span class="step-title ws-zh">{{ s.title }}</span>
          <p class="step-desc ws-zh">{{ s.desc }}</p>
        </div>
      </li>
    </ol>

    <h2 class="promises-title ws-zh">平台的三个承诺</h2>
    <div class="promises">
      <div v-for="p in promises" :key="p.title" class="promise ws-panel">
        <span class="promise-title ws-zh">{{ p.title }}</span>
        <p class="promise-desc ws-zh">{{ p.desc }}</p>
      </div>
    </div>

    <router-link to="/" class="guide-cta ws-zh">
      <svg viewBox="0 0 24 24" width="14" height="14" fill="currentColor" aria-hidden="true"><path d="M8 5v14l11-7z" /></svg>
      去大厅找摄影师
    </router-link>
  </div>
</template>

<style scoped>
.guide {
  max-width: 760px;
}
.guide-hero {
  text-align: center;
  margin-bottom: 40px;
}
.guide-halo {
  display: block;
  width: 56px;
  height: 56px;
  margin: 0 auto 20px;
  border-radius: var(--ws-r-pill);
  border: 1px solid var(--ws-halo);
  background: linear-gradient(180deg, #F0C9A2 0%, #D8947F 48%, #3C3340 100%);
  box-shadow: 0 0 10px rgba(141, 212, 233, 0.35);
}

.step-list {
  list-style: none;
  margin: 0;
  padding: 0;
}
.step {
  position: relative;
  display: flex;
  gap: 22px;
  padding: 0 0 30px 2px;
}
/* 竖向发丝线串联步骤 */
.step:not(:last-child)::before {
  content: '';
  position: absolute;
  left: 27px;
  top: 34px;
  bottom: 0;
  width: 0.5px;
  background: var(--ws-hairline);
}
.step-no {
  flex: none;
  width: 52px;
  font-size: var(--ws-fs-figure);
  line-height: 1;
  color: var(--ws-initial);
  text-align: center;
  font-variant-numeric: lining-nums;
}
.step-title {
  font-size: var(--ws-fs-row);
  color: var(--ws-ink);
}
.step-desc {
  margin: 4px 0 0;
  font-size: var(--ws-fs-tag);
  line-height: 1.7;
  color: var(--ws-secondary);
}

.promises-title {
  margin: 12px 0 18px;
  font-size: var(--ws-fs-figure);
  font-weight: 400;
  color: var(--ws-ink);
  text-align: center;
}
.promises {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 14px;
}
.promise-title {
  font-size: var(--ws-fs-row);
  color: var(--ws-ink);
}
.promise-desc {
  margin: 8px 0 0;
  font-size: var(--ws-fs-tag);
  line-height: 1.7;
  color: var(--ws-secondary);
}

.guide-cta {
  margin: 40px auto 0;
  height: var(--ws-button-height);
  padding: 0 18px;
  display: flex;
  align-items: center;
  gap: 8px;
  width: fit-content;
  border-radius: var(--ws-r-capsule);
  border: 0.5px solid var(--ws-glass-stroke);
  background: var(--ws-glass);
  color: var(--ws-ink);
  font-size: var(--ws-fs-button);
  text-decoration: none;
}
</style>