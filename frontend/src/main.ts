import { createApp } from 'vue'
import { createPinia } from 'pinia'
import './styles/global.css'
import App from './App.vue'
import { elementPlugin } from './plugins/element'
import router from './router'

createApp(App).use(createPinia()).use(router).use(elementPlugin).mount('#app')
