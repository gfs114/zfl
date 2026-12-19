import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import 'element-plus/theme-chalk/dark/css-vars.css'
import './assets/theme/element-plus.css'
import 'lenis/dist/lenis.css'
import './style.css'
import App from './App.vue'
import router from './router'

// 链式注册：组件库（中文语言包）→ 路由 → 挂载
createApp(App).use(ElementPlus, { locale: zhCn }).use(router).mount('#app')
