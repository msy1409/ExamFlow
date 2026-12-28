import axios, { AxiosError } from 'axios'
import { ElMessage } from 'element-plus'

export interface ApiEnvelope<T> {
  code: number
  message: string
  data: T
}

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 20000,
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('examflow_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiEnvelope<unknown>>) => {
    const status = error.response?.status
    const message = error.response?.data?.message || error.message || '请求失败'
    const isLogin = error.config?.url?.includes('/auth/login')
    if (status === 401 && !isLogin) {
      localStorage.removeItem('examflow_token')
      localStorage.removeItem('examflow_user')
      if (!location.pathname.startsWith('/login')) location.href = '/login'
    }
    if (!isLogin && status !== 409) ElMessage.error(message)
    return Promise.reject(error)
  },
)

export default http
