import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import http from '@/api/http'

export type Role = 'ADMIN' | 'TEACHER' | 'STUDENT'
export interface User {
  id: number
  username: string
  realName: string
  email?: string
  role: Role
  enabled: boolean
}

export const useAuthStore = defineStore('auth', () => {
  const saved = localStorage.getItem('examflow_user')
  const user = ref<User | null>(saved ? JSON.parse(saved) : null)
  const token = ref(localStorage.getItem('examflow_token') || '')
  const isAuthenticated = computed(() => Boolean(token.value && user.value))

  async function login(username: string, password: string) {
    const response = await http.post('/auth/login', { username, password })
    token.value = response.data.data.token
    user.value = response.data.data.user
    localStorage.setItem('examflow_token', token.value)
    localStorage.setItem('examflow_user', JSON.stringify(user.value))
  }

  async function register(payload: {
    username: string
    password: string
    realName: string
    email?: string
  }) {
    await http.post('/auth/register', payload)
  }

  async function refreshMe() {
    const response = await http.get('/auth/me')
    user.value = response.data.data
    localStorage.setItem('examflow_user', JSON.stringify(user.value))
  }

  async function logout() {
    try {
      await http.post('/auth/logout')
    } finally {
      token.value = ''
      user.value = null
      localStorage.removeItem('examflow_token')
      localStorage.removeItem('examflow_user')
    }
  }

  return { user, token, isAuthenticated, login, register, refreshMe, logout }
})
