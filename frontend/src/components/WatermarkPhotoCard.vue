<script setup>
// 水印照片卡：选片台/验收共用的单张照片容器（预览图自带后端斜向水印）
defineProps({
  src: { type: String, required: true },
  name: { type: String, default: '' },
  selected: { type: Boolean, default: false },
  selectable: { type: Boolean, default: false },
  remark: { type: String, default: '' }, // 单张修图备注（父组件 v-model:remark）
})
const emit = defineEmits(['toggle', 'update:remark'])
</script>

<template>
  <figure class="photo-card" :class="{ 'is-selected': selected }">
    <button
      v-if="selectable"
      type="button"
      class="photo-hit"
      :aria-pressed="selected"
      @click="emit('toggle')"
    >
      <img :src="src" :alt="name" loading="lazy" />
    </button>
    <img v-else :src="src" :alt="name" loading="lazy" class="photo-plain" />
    <figcaption class="photo-name ws-zh">{{ name }}</figcaption>
    <input
      v-if="selected"
      class="photo-remark ws-zh"
      :value="remark"
      placeholder="这张的修图要求"
      @input="emit('update:remark', $event.target.value)"
    />
  </figure>
</template>

<style scoped>
.photo-card {
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.photo-hit {
  padding: 0;
  border: none;
  background: none;
  cursor: pointer;
}
.photo-hit img,
.photo-plain {
  width: 100%;
  aspect-ratio: 4 / 5;
  object-fit: cover;
  border-radius: 12px;
  display: block;
  border: 1px solid transparent;
  transition: border-color var(--ws-press-duration);
}
/* 选中态只加青色细环，不叠色块 */
.is-selected .photo-hit img {
  border-color: var(--ws-halo);
  box-shadow: 0 0 8px rgba(141, 212, 233, 0.35);
}
.photo-name {
  font-size: var(--ws-fs-tag);
  letter-spacing: var(--ws-ls-tag);
  color: var(--ws-tertiary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.photo-remark {
  height: 32px;
  padding: 0 10px;
  border-radius: 8px;
  border: 0.5px solid var(--ws-glass-stroke);
  background: var(--ws-glass);
  color: var(--ws-ink);
  font-family: var(--ws-serif);
  font-size: var(--ws-fs-tag);
  outline: none;
}
.photo-remark:focus {
  border-color: var(--ws-halo);
}
</style>