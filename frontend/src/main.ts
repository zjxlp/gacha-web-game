import axios from 'axios'
import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import './assets/game.css'


// ========== 新增：全局 axios 拦截器 ==========
axios.interceptors.request.use(config => {
  const token = localStorage.getItem('gacha_jwt_token')
  if (token) {
    config.headers['Authorization'] = `Bearer ${token}`
  }
  return config
})
// ============================================


createApp(App).use(router).mount('#app')