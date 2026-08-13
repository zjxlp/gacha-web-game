<script setup lang="ts">
import { ref } from 'vue'
import * as auth from '@/lib/authStorage'
import { setLoginStatus } from '@/stores/authStore'

const mode = ref<'login' | 'register'>('login')
const authMessage = ref('')
const loginUsername = ref('')
const loginPassword = ref('')
const registerUsername = ref('')
const registerPassword = ref('')
const isLoading = ref(false)

function switchMode(m: 'login' | 'register') {
  mode.value = m
  authMessage.value = ''
}

async function onLogin() {
  authMessage.value = ''
  const u = loginUsername.value.trim()
  const p = loginPassword.value
  if (!u || !p) {
    authMessage.value = '请输入用户名和密码'
    return
  }
  
  isLoading.value = true
  // console.log('login', u, p)
  try {
    const r = await auth.login(u, p)
    if (r === 'no_user') {
      authMessage.value = '账号不存在，请先注册'
      return
    }
    if (r === 'bad_password') {
      authMessage.value = '密码错误'
      return
    }
    if (r === 'network_error') {
      authMessage.value = '登录失败: 网络错误'
      return
    }
    if (r === true) {
      authMessage.value = '登录成功'
      // setLoginStatus(true)
      return
    }
  } catch (error) {
    authMessage.value = '登录失败，请检查网络连接'
  } finally {
    isLoading.value = false
  }
}

async function onRegister() {
  authMessage.value = ''
  const u = registerUsername.value.trim()
  const p = registerPassword.value
  if (!u || !p) {
    authMessage.value = '请输入用户名和密码'
    return
  }
  
  isLoading.value = true
  try {
    const r = await auth.register(u, p)
    if (r === 'exists') {
      authMessage.value = '用户名已存在'
      return
    }
    if (r === 'ip_limit') {
      authMessage.value = '该IP注册次数已达上限'
      return
    }
    if (r === 'too_fast') {
      authMessage.value = '注册过于频繁，请稍后再试'
      return
    }
    if (r === 'full') {
      authMessage.value = '服务器人数已满'
      return
    }
    authMessage.value = '注册成功'
    setLoginStatus(true)
  } catch (error) {
    authMessage.value = '注册失败，请检查网络连接'
  } finally {
    isLoading.value = false
  }
}
</script>

<template>
  <section class="login-card">
    <h1>幻想世界</h1>

    <div v-if="authMessage" class="auth-message">{{ authMessage }}</div>

    <form v-show="mode === 'login'" class="form active" @submit.prevent="onLogin">
      <label>
        用账户名称登录
        <input v-model="loginUsername" required maxlength="20" />
      </label>
      <label>
        密码
        <input v-model="loginPassword" type="password" required maxlength="32" />
      </label>
      <button class="login-btn" type="submit">登录</button>
    </form>

    <form v-show="mode === 'register'" class="form active" @submit.prevent="onRegister">
      <label>
        用户名
        <input v-model="registerUsername" required maxlength="20" />
      </label>
      <label>
        密码
        <input v-model="registerPassword" type="password" required maxlength="32" />
      </label>
        <button class="login-btn" type="submit">注册</button>
    </form>
    <div class="transf-register">
        <button class="transf-btn" v-if="mode === 'login'" @click="switchMode('register')">注册</button>
        <button class="transf-btn" v-if="mode === 'register'" @click="switchMode('login')">登录</button>
    </div>
  </section>
</template>

<style scoped>
.login-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  position: relative;
  /* height: 100%;
  width: 100%; */
  background-color: #fff;
  color: #000;
  padding: 20px;
  border-radius: 10px;
  box-shadow: 0 0 10px rgba(0, 0, 0, 0.1);
}

input {
  display: block;
  margin: 0 auto;
  width: 300px;
}

.login-btn {
  display: block;
  margin: 0 auto;
  width: 100px;
}

.transf-register {
  position: absolute;
  width: 20px;
  height: 20px;
  bottom: 50px;
  right: 35px;
}
</style>
