import axios from 'axios'
const url = new URL(window.location.href)
console.log('当前访问的地址：', url)
const local = url.origin.replace(/:\d+$/, '') + ':8080';
const http = axios.create({
  baseURL: local + '/api',
  timeout: 30000
})

http.interceptors.request.use((config) => {
  // 可在此添加鉴权token
  return config
})

http.interceptors.response.use(
  (resp) => {
    try {
      const url = String((resp && resp.config && resp.config.url) || '')
      if (url.includes('/costing-records')) console.log('api', url, resp.data)
    } catch (_) {}
    return resp.data
  },
  async (error) => {
    const cfg = error && error.config ? error.config : {}
    const code = error && error.code ? String(error.code) : ''
    const shouldRetry = (!error.response || code === 'ECONNABORTED') && String(cfg.method).toLowerCase() === 'get'
    const maxRetries = cfg.retry !== undefined ? cfg.retry : 2
    cfg.__retryCount = cfg.__retryCount || 0
    if (shouldRetry && cfg.__retryCount < maxRetries) {
      cfg.__retryCount += 1
      const delay = 500 * cfg.__retryCount
      await new Promise(r => setTimeout(r, delay))
      return http.request(cfg)
    }
    const msg = error?.response?.data?.message || error.message
    return Promise.reject(new Error(msg))
  }
)

export default http