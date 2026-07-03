<template>
  <div>

    <router-view></router-view>

    <CoinToast />
    <Header />
    <Sakura />
    <BrideText />
    <userFile />
    <ChatWindow v-if="showChatWindow" @close="showChatWindow = false" />

    <!-- 聊天浮动按钮（仅登录后可见，聊天窗口打开时隐藏） -->
    <button v-if="userStore.isAuthenticated && !showChatWindow" class="chat-fab" @click="showChatWindow = true" title="打开聊天">
      <svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
        <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
      </svg>
    </button>

    <!-- 更多功能（齿轮弹出） -->
    <MoreFunc />

    <!-- 欢迎页面 -->
    <WelcomePage ref="welcomeRef" />

  </div>
</template>

<script>
import { ref } from 'vue'
import { useUserInfoStore } from '@/stores/userInfo'
import CoinToast from '@/components/CoinToast.vue'
import ChatWindow from './components/ChatWindow.vue';
import userFile from './components/UserFile.vue'
import Header from './components/Header.vue';
import BrideText from './components/BrideText.vue';
import Sakura from './components/Sakura.vue';
import MoreFunc from './components/MoreFunc.vue';
import WelcomePage from './components/WelcomePage.vue';
import sakuraType1 from '@/assets/sakura/sakura-1.png'
import sakuraType2 from '@/assets/sakura/sakura-2.png'
import sakuraType3 from '@/assets/sakura/sakura-3.png'
import sakuraType4 from '@/assets/sakura/sakura-4.png'
import sakuraType5 from '@/assets/sakura/sakura-5.png'
import sakuraType6 from '@/assets/sakura/sakura-6.png'
import sakuraType7 from '@/assets/sakura/sakura-7.png'
import sakuraType8 from '@/assets/sakura/sakura-8.png'
// ...导入其他7种图片

export default {
  components: {
    Header,
    BrideText,
    Sakura,
    userFile,
    ChatWindow,
    CoinToast,
    MoreFunc,
    WelcomePage,
  },

  setup() {
    const userStore = useUserInfoStore()
    const showChatWindow = ref(false)
    return { userStore, showChatWindow }
  },

  //网页刷新的尝试代码
  created() {
    // 恢复路由状态
    const savedRoute = localStorage.getItem('currentRoute')
    if (savedRoute && this.$route.path !== savedRoute) {
      this.$router.push(savedRoute)
    }

    // 保存路由变化
    this.$router.afterEach((to) => {
      localStorage
        .setItem('currentRoute', to.path)
    })

    // 监听路由，登录跳转至主页时触发欢迎页（WelcomePage 内部有 session 级防重复）
    this.$watch(() => this.$route.path, (newPath, oldPath) => {
      if (newPath === '/' && oldPath !== '/') {
        this.$nextTick(() => this.$refs.welcomeRef?.show())
      }
    })
  },
  //网页刷新的尝试代码

  mounted() {
    // 预加载图片
    [sakuraType1, sakuraType2, sakuraType3, sakuraType4, sakuraType5, sakuraType6, sakuraType7, sakuraType8].forEach(src => {
      new Image().src = src
    })

    // 首次加载主页时展示欢迎页
    if (this.$route.path === '/') {
      this.$nextTick(() => this.$refs.welcomeRef?.show())
    }
  },
}

</script>

<style scoped>
#app {
  font-family: 'Arial', sans-serif;
  background-color: #fdeff3;
  /* 樱花粉色背景 */
  color: #6d4c41;
  margin: 0;
  padding: 0;
  position: relative;
}

/* 聊天浮动按钮 */
.chat-fab {
  position: fixed;
  left: 0;
  bottom: 50px;
  width: 48px;
  height: 48px;
  border: none;
  border-radius: 0 14px 14px 0;
  background: linear-gradient(135deg, #fa94c3, #e91e63);
  color: #fff;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 998;
  box-shadow: 2px 4px 16px rgba(233, 30, 99, 0.35);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  padding-left: 2px;
}
.chat-fab:hover {
  transform: translateX(8px) scale(1.12);
  box-shadow: 4px 6px 24px rgba(233, 30, 99, 0.5);
}
.chat-fab:active {
  transform: translateX(4px) scale(0.96);
}
</style>
