import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import { pinia } from './stores/pinia'
import './styles/main.css'

// 某些依赖仍然会读取 `global`，这里统一补齐浏览器环境下的兼容对象。
// 这样后续业务代码就不需要重复处理运行时差异。
const globalScope = globalThis as typeof globalThis & { global?: typeof globalThis }
if (!globalScope.global) {
  globalScope.global = globalScope
}

// 创建应用实例，并在挂载前注册全局状态和路由能力。
const app = createApp(App)

app.use(pinia)
app.use(router)
app.mount('#app')
