import http from './http'

export default {
  list(params) {
    return http.get('/semi-finished', { params })
  },
  get(id) {
    return http.get(`/semi-finished/${id}`)
  },
  reorder(items) {
    return http.post('/semi-finished/reorder', items)
  },
  export(params) {
    return http.get('/semi-finished/export', { params, responseType: 'blob' })
  },
  create(payload) {
    return http.post('/semi-finished', payload)
  },
  update(id, payload) {
    return http.put(`/semi-finished/${id}`, payload)
  },
  remove(id) {
    return http.delete(`/semi-finished/${id}`)
  }
}
