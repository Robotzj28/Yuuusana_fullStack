import http from './http'

export default {
  list(params) {
    return http.get('/materials', { params })
  },
  reorder(items) {
    return http.post('/materials/reorder', items)
  },
  create(payload) {
    return http.post('/materials', payload)
  },
  update(id, payload) {
    return http.put(`/materials/${id}`, payload)
  },
  remove(id) {
    return http.delete(`/materials/${id}`)
  },
  import(file, duplicatePolicy = 'skip') {
    const fd = new FormData()
    try {
      const name = (file && file.name) ? file.name : 'import.xlsx'
      fd.append('file', file, name)
    } catch (e) {
      fd.append('file', file)
    }
    fd.append('duplicatePolicy', duplicatePolicy)
    return http.post('/materials/import', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
  },
  export(params) {
    return http.get('/materials/export', { params, responseType: 'blob' })
  }
}
