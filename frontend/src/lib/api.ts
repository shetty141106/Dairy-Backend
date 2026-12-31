import axios from 'axios'

declare module 'axios' {
  export interface InternalAxiosRequestConfig {
    _retried?: boolean
    _accessToken?: string
  }
}

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081',
  headers: { 'Content-Type': 'application/json' },
})

let refreshPromise: Promise<string> | null = null

function clearSession() {
  sessionStorage.removeItem('dairyos.accessToken')
  sessionStorage.removeItem('dairyos.refreshToken')
}

function refreshAccessToken(): Promise<string> {
  if (!refreshPromise) {
    const refreshToken = sessionStorage.getItem('dairyos.refreshToken')
    if (!refreshToken) return Promise.reject(new Error('No refresh token available'))

    refreshPromise = axios.post(
      `${api.defaults.baseURL}/api/v1/auth/refresh`,
      { refreshToken, clientType: 'WEB' },
      { headers: { 'Content-Type': 'application/json' } },
    ).then(({ data }) => {
      if (typeof data?.accessToken !== 'string' || typeof data?.refreshToken !== 'string') {
        throw new Error('The refresh endpoint returned an invalid token response')
      }
      sessionStorage.setItem('dairyos.accessToken', data.accessToken)
      sessionStorage.setItem('dairyos.refreshToken', data.refreshToken)
      return data.accessToken as string
    }).catch(error => {
      clearSession()
      window.dispatchEvent(new Event('dairyos:unauthorized'))
      throw error
    }).finally(() => {
      refreshPromise = null
    })
  }
  return refreshPromise
}

api.interceptors.request.use(config => {
  const token = sessionStorage.getItem('dairyos.accessToken')
  if (token) {
    config._accessToken = token
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

api.interceptors.response.use(
  response => response,
  async error => {
    const original = error.config
    const isAuthEndpoint = typeof original?.url === 'string' && /\/auth\/(login|refresh|logout|customer\/)/.test(original.url)
    const currentAccessToken = sessionStorage.getItem('dairyos.accessToken')
    const hasSession = Boolean(sessionStorage.getItem('dairyos.refreshToken'))

    if (error.response?.status === 401 && hasSession && original && !original._retried && !isAuthEndpoint) {
      original._retried = true
      try {
        // A delayed 401 may arrive after another request has already rotated the token.
        // Retry with that newer token instead of rotating the refresh token a second time.
        const accessToken = original._accessToken && currentAccessToken && original._accessToken !== currentAccessToken
          ? currentAccessToken
          : await refreshAccessToken()
        original.headers.Authorization = `Bearer ${accessToken}`
        return api(original)
      } catch {
        return Promise.reject(error)
      }
    }

    return Promise.reject(error)
  },
)

export default api
