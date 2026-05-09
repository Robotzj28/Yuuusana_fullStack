import http from './http'

export default {
  list(params) {
    return http.get('/finished', { params })
  },
  get(id) {
    return http.get(`/finished/${id}`)
  },
  reorder(items) {
    return http.post('/finished/reorder', items)
  },
  export(params) {
    return http.get('/finished/export', { params, responseType: 'blob' })
  },
  create(payload) {
    return http.post('/finished', payload)
  },
  update(id, payload) {
    return http.put(`/finished/${id}`, payload)
  },
  remove(id) {
    return http.delete(`/finished/${id}`)
  }
}
