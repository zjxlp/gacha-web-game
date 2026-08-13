import axios from 'axios'
import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import './assets/game.css'


// ========== 只注销指定文件名的 SW（最安全） ==========
// if ('serviceWorker' in navigator) {
//   navigator.serviceWorker.getRegistrations().then(function(registrations) {
//     for (let registration of registrations) {
//       // 检查注册的脚本 URL 是否以 sw.js 结尾（或包含你的项目名）
//       if (registration.active && registration.active.scriptURL.endsWith('sw.js')) {
//         registration.unregister();
//         console.log('已注销 sw.js');
//       }
//     }
//   });
// }
// =======================================================


// ========== 新增：全局 axios 拦截器 ==========
axios.interceptors.request.use(config => {
  const token = localStorage.getItem('gacha_jwt_token')
    console.log('拦截器触发，token:', token)  // ← 加这行调试
  if (token) {
    config.headers['Authorization'] = `Bearer ${token}`
  }
  return config
})
// ============================================


createApp(App).use(router).mount('#app')