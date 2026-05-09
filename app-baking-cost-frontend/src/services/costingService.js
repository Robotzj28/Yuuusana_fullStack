import http from '@/services/http'

export default {
  list(params) {
    return http.get('/costing-records', { params })
  },
  get(id) {
    return http.get(`/costing-records/${id}`)
  },
  create(payload) {
    return http.post('/costing-records', payload)
  },
  delete(id) {
    return http.delete(`/costing-records/${id}`)
  },
  export(id) {
    return http.get(`/costing-records/${id}/export`, { responseType: 'blob' })
  }
}
