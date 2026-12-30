import axios from 'axios'

declare module 'axios' {
  export interface InternalAxiosRequestConfig {
    _retried?: boolean
  }
}

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081',
  headers: { 'Content-Type': 'application/json' },
})

api.interceptors.request.use((config) => {
  const token = sessionStorage.getItem('dairyos.accessToken')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const original = error.config
    const refreshToken = sessionStorage.getItem('dairyos.refreshToken')
    if (error.response?.status === 401 && refreshToken && original && !original._retried && !original.url?.includes('/auth/refresh')) {
      original._retried = true
      try {
        const { data } = await axios.post(`${api.defaults.baseURL}/api/v1/auth/refresh`, { refreshToken, clientType: 'WEB' })
        sessionStorage.setItem('dairyos.accessToken', data.accessToken)
        if (data.refreshToken) sessionStorage.setItem('dairyos.refreshToken', data.refreshToken)
        original.headers.Authorization = `Bearer ${data.accessToken}`
        return api(original)
      } catch {
        sessionStorage.removeItem('dairyos.accessToken')
        sessionStorage.removeItem('dairyos.refreshToken')
        window.dispatchEvent(new Event('dairyos:unauthorized'))
      }
    }
    return Promise.reject(error)
  },
)

export default api