import http from './http'

export default {
  tree() {
    return http.get('/categories/tree')
  },
  list(params) {
    return http.get('/categories', { params })
  },
  order(type, items) {
    const body = { type, items: (items || []).filter(i => Number.isFinite(i.categoryId)) }
    return http.post('/categories/order', body).catch(async (e) => {
      const map = { material: '/material/categories/order', product: '/product/categories/order', semi: '/semi/categories/order' }
      const alt = map[type]
      if (alt) {
        try { return await http.post(alt, { items: body.items }) } catch (e2) {}
      }
      // 尝试发送数组格式以兼容旧后端
      try { return await http.post('/categories/order', body.items) } catch (e3) { throw e }
    })
  },
  create(payload) {
    const p = { name: payload?.name, type: payload?.type, orderIndex: payload?.orderIndex }
    const t = String(p.type || '').toLowerCase()
    const map = { material: '/material/categories', product: '/product/categories', semi: '/semi/categories' }
    const primary = map[t] || '/categories'
    return http.post(primary, p).catch(async (e) => {
      try { return await http.post('/categories', p) } catch (e2) {}
      try { return await http.post(primary + '/create', p) } catch (e3) {}
      try { return await http.post('/categories/create', p) } catch (e4) { throw e }
    })
  },
  update(id, payload) {
    return http.put(`/categories/${id}`, payload)
  },
  remove(id) {
    return http.delete(`/categories/${id}`)
  }
}
