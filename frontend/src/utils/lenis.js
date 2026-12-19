import Lenis from 'lenis'

// Lenis 单例：全站共享一个实例，autoRaf 是唯一帧驱动（无 GSAP）
let instance = null

/** 初始化（App 挂载后调用一次）；重复调用返回已有实例 */
export function initLenis() {
  if (!instance) {
    instance = new Lenis({
      autoRaf: true,
      stopInertiaOnNavigate: true, // 点击站内链接时停掉惯性，避免路由滚动被拖回
      allowNestedScroll: true, // 放行弹窗/档期表等嵌套滚动区
      autoToggle: true, // 弹层锁定 body 时同步暂停 Lenis
    })
  }
  return instance
}

/** 取实例（页面在挂载后再调用，未初始化时返回 null） */
export function getLenis() {
  return instance
}