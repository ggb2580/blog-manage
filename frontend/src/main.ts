import { createApp } from 'vue'
import 'element-plus/dist/index.css'
import 'element-plus/theme-chalk/dark/css-vars.css'
import App from './App.vue'
import router from './router'
import { createPinia } from 'pinia'
import './styles/global.css'
import './styles/admin.css'
import './styles/admin-refresh.css'
import { useDarkMode } from './composables/useDarkMode'

const app = createApp(App)
app.use(router)
app.use(createPinia())
app.mount('#app')

// Init dark mode after mount
const { init } = useDarkMode()
init()
