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
    const fallbackMessage =
      error.code === 'ECONNABORTED'
        ? '请求超时，请稍后重试'
        : !error.response
          ? '网络连接异常，请检查网络后重试'
          : '请求失败，请稍后重试'
    const message = error.response?.data?.message || fallbackMessage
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
