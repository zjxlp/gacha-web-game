<script setup lang="ts">
import LoginWin from './login/LoginView.vue'
import { authStore } from '@/stores/authStore'
import { startGame } from '@/lib/authStorage'

function LoginStatus() {
  console.log(authStore.loginStatus)
  return authStore.loginStatus
}


</script>

<template>
  <div class="all-window">
      <div class="backdrop" v-show="!LoginStatus()" @click.stop></div>
      <LoginWin class="login-window" v-if="!LoginStatus()" />
      <!-- <form> -->
        <button class="start-game-btn" @click="startGame()">开始游戏</button>
      <!-- </form> -->
      <div class="menu">
        <button>设置</button>
        <button>退出游戏</button>
      </div>
  </div>
</template>

<style scoped>
.all-window {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  position: fixed;
  top: 0;
  left: 0;
  height: 100vh;
  width: 100vw;
  z-index: 1;
  /* background-color: #f5f5f5; */
}

/* .loading-window {
  position: relative;
  background-color: #fff;

  z-index: 100;
} */

.backdrop {
  position: fixed;
  top: 0;
  left: 0;
  height: 100vh;
  width: 100vw;
  background-color: rgba(0, 0, 0, 0.5);
  z-index: 1000;
}

.login-window {
  position: fixed;
  height: 70%;
  width: 50%;
  /* background-color: black; */
  z-index: 1001;
}

.start-game-btn {
  position: absolute;
  bottom: 10%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 15%;
  height: 5%;
}

.menu {
  position: absolute;
  width: 5%;
  height: 20%;
  bottom: 20px;
  right: 20px;
  background-color: #fff;
}
</style>