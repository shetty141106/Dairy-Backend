import api from './api'

export type User = {
  id: number
  fullName: string
  phone?: string
  email?: string
  roles: string[]
  permissions: string[]
}

export type AuthResponse = {
  accessToken: string
  refreshToken: string
  isNewUser: boolean
  user: User
}

export async function login(identifier: string, password: string) {
  const { data } = await api.post<AuthResponse>('/api/v1/auth/login', {
    identifier, password, clientType: 'WEB', deviceInfo: navigator.userAgent,
  })
  sessionStorage.setItem('dairyos.accessToken', data.accessToken)
  sessionStorage.setItem('dairyos.refreshToken', data.refreshToken)
  return data.user
}

export async function getCurrentUser() {
  const { data } = await api.get<User>('/api/v1/auth/me')
  return data
}

export async function logout() {
  const refreshToken = sessionStorage.getItem('dairyos.refreshToken')
  try {
    if (refreshToken) await api.post('/api/v1/auth/logout', { refreshToken })
  } finally {
    sessionStorage.removeItem('dairyos.accessToken')
    sessionStorage.removeItem('dairyos.refreshToken')
  }
}