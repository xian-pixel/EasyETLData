import axios, { type AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'

/** 后端统一响应体：code === 0 表示成功 */
export interface Result<T = unknown> {
  code: number
  msg?: string
  data?: T
}

export interface RequestOptions {
  /** 静默模式：失败时不自动弹出错误提示，由调用方自行兜底 */
  silent?: boolean
}

interface RequestConfig extends AxiosRequestConfig {
  silent?: boolean
}

/** 开发环境留空（由 Vite 代理 /api 到后端），生产环境可指向网关 */
const baseURL = import.meta.env.VITE_API_BASE || ''

const http = axios.create({
  baseURL,
  timeout: 60_000
})

function notify(message: string, type: 'success' | 'warning' | 'info' | 'error' = 'error'): void {
  ElMessage({ message, type, duration: 3200 })
}

http.interceptors.response.use(
  (response) => {
    const silent = Boolean((response.config as RequestConfig).silent)
    const body = response.data as Result | undefined

    // 兼容未包装 Result 的接口（如 /api/dev/run-once 直接返回业务对象）
    if (!body || typeof body.code === 'undefined') {
      return body as never
    }
    if (body.code === 0) {
      return (body.data ?? null) as never
    }

    const message = body.msg || '操作失败'
    if (!silent) {
      notify(message)
    }
    const error = new Error(message) as Error & { code?: number }
    error.code = body.code
    return Promise.reject(error)
  },
  (error) => {
    const silent = Boolean((error?.config as RequestConfig | undefined)?.silent)
    const status = error?.response?.status as number | undefined
    const message = status
      ? `请求失败：HTTP ${status}`
      : '网络异常，无法连接后端服务'
    if (!silent) {
      notify(message)
    }
    return Promise.reject(new Error(message))
  }
)

export function get<T = any>(url: string, options: RequestOptions = {}): Promise<T> {
  return http.get(url, { silent: options.silent } as RequestConfig) as unknown as Promise<T>
}

export function post<T = any>(url: string, data?: unknown): Promise<T> {
  return http.post(url, data ?? {}) as unknown as Promise<T>
}

export function put<T = any>(url: string, data?: unknown): Promise<T> {
  return http.put(url, data ?? {}) as unknown as Promise<T>
}

export function del<T = any>(url: string): Promise<T> {
  return http.delete(url) as unknown as Promise<T>
}

export function upload<T = any>(url: string, formData: FormData): Promise<T> {
  return http.post(url, formData) as unknown as Promise<T>
}

export const api = { get, post, put, del, upload, notify }
export default api
