import axios from 'axios'

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080',
  headers: { 'Content-Type': 'application/json' },
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('reelhouse-token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('reelhouse-token')
      localStorage.removeItem('reelhouse-user')
      window.dispatchEvent(new Event('auth:expired'))
    }
    return Promise.reject(error)
  },
)

export function getErrorMessage(error) {
  if (!error?.response) return error?.isAxiosError ? 'Cannot reach the service. Check your connection and try again.' : error?.message || 'The request could not be completed.'
  const data = error.response.data
  return data?.message || data?.detail || data?.error || `Request failed (${error.response.status}).`
}

export function unwrapList(payload) {
  if (Array.isArray(payload)) return payload
  return payload?.content || payload?.items || payload?.data || payload?.results || []
}

export function formatDate(value, options = { dateStyle: 'medium' }) {
  if (!value) return 'Date to be announced'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? String(value) : new Intl.DateTimeFormat(undefined, options).format(date)
}

export function money(value, currency = 'INR') {
  if (value === undefined || value === null || value === '') return null
  const amount = Number(value)
  try {
    return Number.isFinite(amount) ? new Intl.NumberFormat(undefined, { style: 'currency', currency }).format(amount) : null
  } catch {
    return Number.isFinite(amount) ? `${amount.toFixed(2)} ${currency}` : null
  }
}
