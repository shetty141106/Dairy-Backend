import axios, { AxiosError, InternalAxiosRequestConfig } from 'axios';
import * as SecureStore from 'expo-secure-store';

const BASE = process.env.EXPO_PUBLIC_API_BASE_URL?.replace(/\/$/, '');
if (!BASE) {
  console.warn('[DairyOS] EXPO_PUBLIC_API_BASE_URL is missing. Check customer-app/.env and restart Expo.');
}

type AuthTokens = { accessToken: string; refreshToken: string };
type RetryConfig = InternalAxiosRequestConfig & { _retry?: boolean };
type AuthListener = (authenticated: boolean) => void;

const authListeners = new Set<AuthListener>();

export function subscribeToAuthChanges(listener: AuthListener): () => void {
  authListeners.add(listener);
  return () => {
    authListeners.delete(listener);
  };
}

function notifyAuthChanges(authenticated: boolean) {
  authListeners.forEach(listener => listener(authenticated));
}

export const api = axios.create({ baseURL: BASE, timeout: 20000 });

let refreshPromise: Promise<string> | null = null;

async function saveTokens(tokens: AuthTokens) {
  if (!tokens?.accessToken || !tokens?.refreshToken) {
    throw new Error('The server returned an invalid authentication response.');
  }
  await Promise.all([
    SecureStore.setItemAsync('accessToken', tokens.accessToken),
    SecureStore.setItemAsync('refreshToken', tokens.refreshToken),
  ]);
  notifyAuthChanges(true);
  return tokens;
}

export async function clearSession() {
  await Promise.all([
    SecureStore.deleteItemAsync('accessToken'),
    SecureStore.deleteItemAsync('refreshToken'),
  ]);
  notifyAuthChanges(false);
}

async function refreshAccessToken(): Promise<string> {
  if (refreshPromise) return refreshPromise;

  refreshPromise = (async () => {
    const refreshToken = await SecureStore.getItemAsync('refreshToken');
    if (!refreshToken) throw new Error('No refresh token is stored.');

    // Use a separate Axios request so the refresh call cannot recurse through
    // the protected API response interceptor.
    const response = await axios.post<AuthTokens>(
      `${BASE}/auth/refresh`,
      { refreshToken, clientType: 'MOBILE' },
      { timeout: 20000 },
    );
    const tokens = await saveTokens(response.data);
    return tokens.accessToken;
  })().finally(() => {
    refreshPromise = null;
  });

  return refreshPromise;
}

api.interceptors.request.use(async config => {
  if (!BASE) throw new Error('Set EXPO_PUBLIC_API_BASE_URL in customer-app/.env and restart Expo.');

  const accessToken = await SecureStore.getItemAsync('accessToken');
  config.headers = config.headers || {};
  if (accessToken) config.headers.Authorization = `Bearer ${accessToken}`;

  if (__DEV__) {
    console.log('[DairyOS API] request', {
      baseURL: config.baseURL,
      url: config.url,
      hasAccessToken: Boolean(accessToken),
    });
  }
  return config;
});

api.interceptors.response.use(
  response => {
    if (__DEV__) console.log('[DairyOS API] response', response.status, response.config.url);
    return response;
  },
  async (error: AxiosError) => {
    const config = error.config as RetryConfig | undefined;
    const status = error.response?.status;
    const isAuthEndpoint = Boolean(config?.url?.includes('/auth/'));

    if (__DEV__) {
      console.log('[DairyOS API] error', {
        message: error.message,
        code: error.code,
        status,
        url: config?.url,
        baseURL: config?.baseURL,
        response: error.response?.data,
      });
    }

    if (status !== 401 || !config || config._retry || isAuthEndpoint) {
      throw error;
    }

    config._retry = true;
    try {
      const newAccessToken = await refreshAccessToken();
      config.headers = config.headers || {};
      config.headers.Authorization = `Bearer ${newAccessToken}`;
      return api(config);
    } catch (refreshError) {
      const refreshStatus = (refreshError as AxiosError).response?.status;
      // Only discard credentials when the server explicitly rejects the
      // refresh token. Network/server outages must not log the customer out.
      if (refreshStatus === 401 || refreshStatus === 403) {
        await clearSession();
      }
      throw refreshError;
    }
  },
);

export async function restoreSession(): Promise<boolean> {
  const [accessToken, refreshToken] = await Promise.all([
    SecureStore.getItemAsync('accessToken'),
    SecureStore.getItemAsync('refreshToken'),
  ]);

  if (!accessToken && !refreshToken) return false;

  if (!accessToken && refreshToken) {
    try {
      await refreshAccessToken();
      return true;
    } catch (error) {
      const status = (error as AxiosError).response?.status;
      if (status === 401 || status === 403) {
        await clearSession();
        return false;
      }
      // Keep the refresh token during temporary connectivity failures.
      return true;
    }
  }

  try {
    await api.get('/auth/me');
    return true;
  } catch (error) {
    const status = (error as AxiosError).response?.status;
    if (status === 401 || status === 403) {
      await clearSession();
      return false;
    }
    // A timeout or offline phone is not proof that the session is invalid.
    return true;
  }
}

export const auth = {
  login: async (identifier: string, password: string, role: string) => {
    const response = await api.post('/auth/login', {
      identifier,
      password,
      clientType: 'MOBILE',
    });
    if (!response.data.user.roles.includes(role)) {
      throw new Error('This account cannot use this app');
    }
    return saveTokens(response.data);
  },
  requestOtp: (phone: string) => api.post('/auth/customer/otp/request', { phone }),
  verifyOtp: async (phone: string, otp: string, fullName: string) =>
    saveTokens((await api.post('/auth/customer/otp/verify', { phone, otp, fullName })).data),
  logout: async () => {
    const token = await SecureStore.getItemAsync('refreshToken');
    try {
      if (token) await api.post('/auth/logout', { refreshToken: token });
    } finally {
      await clearSession();
    }
  },
  me: () => api.get('/auth/me'),
};

export function errorMessage(error: any) {
  if (error?.response?.data?.message) return error.response.data.message;
  if (error?.code === 'ECONNABORTED') return 'The server took too long to respond. Check your connection and try again.';
  if (error?.message === 'Network Error') {
    return 'Cannot reach the dairy server. Check that your phone and laptop are on the same Wi-Fi, the backend is running, and Android allows HTTP traffic.';
  }
  return error?.message || 'Something went wrong';
}
