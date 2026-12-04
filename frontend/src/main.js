import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'
import axios from 'axios'
axios.defaults.baseURL = import.meta.env.VITE_API_BASE_URL || '/api'
createApp(App).use(ElementPlus).mount('#app')
