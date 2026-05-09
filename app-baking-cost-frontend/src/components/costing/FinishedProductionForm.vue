<template>
  <el-card shadow="never" class="mb-4">
    <div slot="header" class="flex items-center justify-between">
      <span class="font-medium">记录成品产量</span>
      <div class="space-x-2">
        <el-button v-if="!isEditing" type="primary" size="small" icon="el-icon-edit" @click="startEdit">编辑</el-button>
        <el-button v-else type="success" size="small" icon="el-icon-check" @click="saveEdit">保存</el-button>
        <el-button size="small" icon="el-icon-download" @click="exportExcel">导出</el-button>
      </div>
    </div>

    <!-- 成品列表：直接带出所有数据 -->
    <el-table :data="pagedSelectedFinished" border stripe height="420">
      <el-table-column type="index" label="序号" width="80" />
      <el-table-column prop="categoryName" label="品类" min-width="140" />
      <el-table-column prop="name" label="商品名称" min-width="160" />
      <el-table-column label="售价(元)" min-width="140" :formatter="formatPrice" />
      <el-table-column label="成本(元)" min-width="140" :formatter="formatFinishedCost" />
      <el-table-column label="成本率(%)" min-width="140" :formatter="formatCostRate" />
      <el-table-column label="产量(个)" min-width="140">
        <template slot-scope="{ row }">
          <span v-if="!isEditing">{{ Number(countMap[row.id]) || 0 }}</span>
          <el-input-number
            v-else
            v-model="countMap[row.id]"
            :min="0"
            :step="1"
            :precision="0"
            @change="emitValue"
            controls-position="right"
          />
        </template>
      </el-table-column>
      <el-table-column label="产值(元)" min-width="140" :formatter="formatValue" />
      <el-table-column label="生产成本(元)" min-width="160" :formatter="formatProductionCost" />
    </el-table>

    <div class="mt-2 flex items-center justify-between">
      <el-pagination
        layout="total, sizes, prev, pager, next"
        :total="selectedFinished.length"
        :current-page="currentPage"
        :page-size="pageSize"
        :page-sizes="[5,10,20]"
        @current-change="p => currentPage = p"
        @size-change="s => { pageSize = s; currentPage = 1 }"
      />
    </div>
    <div class="mt-4 grid grid-cols-3 gap-4">
      <el-card shadow="always"><div>总产量（个）：<b>{{ totalCount }}</b></div></el-card>
      <el-card shadow="always"><div>总产值（元）：<b>{{ totalValue.toFixed(2) }}</b></div></el-card>
      <el-card shadow="always"><div>总生产成本（元）：<b>{{ totalProductionCost.toFixed(2) }}</b></div></el-card>
    </div>
  </el-card>
</template>

<script>
import * as XLSX from 'xlsx'
import categoryService from '@/services/categoryService'

export default {
  name: 'FinishedProductionForm',
  props: {
    finished: { type: Array, default: () => [] },
    materials: { type: Array, default: () => [] },
    semis: { type: Array, default: () => [] },
    value: { type: Array, default: () => [] } // [{ finishedId, count }]
    // 保留 readOnly 兼容，但编辑由组件内部控制
  },
  data() {
    return {
      isEditing: true,
      selectedIds: [],
      countMap: {},
      currentPage: 1,
      pageSize: 10,
      // 产品品类：用于通过 categoryId 显示完整名称
      productCategories: [],
      categoryNameMap: {}
    }
  },
  created() { this.initCategories().then(() => this.initFromFinishedAndValue()) },
  watch: {
    value: { deep: true, handler() { this.initFromFinishedAndValue() } },
    finished: { deep: true, handler() { this.initFromFinishedAndValue() } }
  },
  computed: {
    decoratedFinished() {
      return (this.finished || []).map(f => this.decorateFinishedRow(f))
    },
    categoryOrderMap() {
      const map = {}
      let idx = 0
      for (const c of this.productCategories || []) { map[Number(c.id)] = idx++ }
      return map
    },
    selectedFinished() {
      const rows = [...this.decoratedFinished]
      rows.sort((a, b) => {
        const getCatId = (x) => Number(x.categoryId != null ? x.categoryId : (x.category_id != null ? x.category_id : NaN))
        const ao = this.categoryOrderMap[getCatId(a)] !== undefined ? this.categoryOrderMap[getCatId(a)] : Number.MAX_SAFE_INTEGER
        const bo = this.categoryOrderMap[getCatId(b)] !== undefined ? this.categoryOrderMap[getCatId(b)] : Number.MAX_SAFE_INTEGER
        if (ao !== bo) return ao - bo
        const ai = typeof a.orderIndex === 'number' ? a.orderIndex : (typeof a.order_index === 'number' ? a.order_index : Number.MAX_SAFE_INTEGER)
        const bi = typeof b.orderIndex === 'number' ? b.orderIndex : (typeof b.order_index === 'number' ? b.order_index : Number.MAX_SAFE_INTEGER)
        if (ai !== bi) return ai - bi
        return String(a.name || '').localeCompare(String(b.name || ''))
      })
      return rows
    },
    pageOffset() { return (this.currentPage - 1) * this.pageSize },
    pagedSelectedFinished() {
      const start = this.pageOffset
      return this.selectedFinished.slice(start, start + this.pageSize)
    },
    totalCount() {
      let sum = 0
      for (const id of this.selectedIds) sum += Number(this.countMap[id]) || 0
      return sum
    },
    totalValue() {
      let sum = 0
      for (const f of this.selectedFinished) {
        const c = Number(this.countMap[f.id]) || 0
        sum += c * (Number(f.price) || 0)
      }
      return sum
    },
    totalProductionCost() {
      let sum = 0
      for (const f of this.selectedFinished) {
        const c = Number(this.countMap[f.id]) || 0
        sum += c * this.computeFinishedCost(f)
      }
      return sum
    }
  },
  methods: {
    // 加载产品品类，后端查询并映射 categoryId -> 名称
    async initCategories() {
      try {
        const resp = await categoryService.list({ pageNum: 1, pageSize: 1000 })
        const rows = resp.rows || resp.data?.rows || []
        this.productCategories = rows.filter(c => String(c.type) === 'product').map(c => ({ id: c.id, name: c.name }))
        const map = {}
        for (const c of this.productCategories) map[c.id] = c.name
        this.categoryNameMap = map
      } catch (e) {
        this.productCategories = []
        this.categoryNameMap = {}
      }
    },
    // 初始化：默认带出所有成品，并根据传入的value设置产量
    initFromFinishedAndValue() {
      const ids = (this.finished || []).map(f => f.id)
      this.selectedIds = ids
      const map = {}
      for (const id of ids) map[id] = 0
      for (const s of (this.value || [])) {
        if (ids.includes(s.finishedId)) map[s.finishedId] = Number(s.count) || 0
      }
      this.countMap = map
    },
    startEdit() { this.isEditing = true },
    saveEdit() {
      this.isEditing = false
      this.emitValue()
    },
    emitValue() {
      const out = []
      for (const id of this.selectedIds) {
        out.push({ finishedId: id, count: Number(this.countMap[id]) || 0 })
      }
      this.$emit('input', out)
    },
    decorateFinishedRow(f) {
      // 优先使用 categoryId 映射的名称，其次用已有的 categoryName，最后用 code 兜底
      const nameById = f.categoryId ? (this.categoryNameMap[f.categoryId] || null) : null
      if (nameById) return { ...f, categoryName: nameById }
      if (f.categoryName) return { ...f, categoryName: f.categoryName }
      const code = String(f.code || '').toUpperCase()
      if (code.includes('BREAD')) return { ...f, categoryName: '面包' }
      if (code.includes('CAKE') || code.includes('SPONGE') || code.includes('PUFF') || code.includes('COOKIE') || code.includes('PIE')) return { ...f, categoryName: '蛋糕' }
      return { ...f, categoryName: '-' }
    },
    materialGramPrice(mid) {
      const m = (this.materials || []).find(x => x.id === mid) || {}
      const price = Number(m.purchasePrice || m.price) || 0
      let wg = Number(m.weightGram) || (String(m.unit || '').toLowerCase() === 'kg' ? 1000 : (String(m.unit || '').toLowerCase() === 'g' ? 1 : 1000))
      if (wg === 100 && price > 0) wg = 1000
      if (wg <= 0) return 0
      return price / wg
    },
    computeFinishedCost(row) {
      const v = Number(row.mgmtCost || row.cost || 0)
      return v
    },
    computeCostRate(row) {
      const price = Number(row.price) || 0
      const cost = this.computeFinishedCost(row)
      if (!price) return 0
      return (cost / price) * 100
    },
    // 展示格式化
    formatPrice(row) { return (Number(row.price) || 0).toFixed(2) },
    formatFinishedCost(row) { return (Number(row.mgmtCost || 0)).toFixed(2) },
    formatCostRate(row) { return this.computeCostRate(row).toFixed(2) },
    formatValue(row) {
      const c = Number(this.countMap[row.id]) || 0
      const price = Number(row.price) || 0
      return (c * price).toFixed(2)
    },
    formatProductionCost(row) {
      const c = Number(this.countMap[row.id]) || 0
      const cost = this.computeFinishedCost(row)
      return (c * cost).toFixed(2)
    },
    // 导出Excel，表头及内容与列表一致，并包含汇总
    exportExcel() {
      const header = ['序号', '品类', '商品名称', '售价(元)', '成本(元)', '成本率(%)', '产量(个)', '产值(元)', '生产成本(元)']
      const rows = []
      this.selectedFinished.forEach((f, idx) => {
        const count = Number(this.countMap[f.id]) || 0
        const price = Number(f.price) || 0
        const cost = this.computeFinishedCost(f)
        rows.push([
          idx + 1,
          f.categoryName || '-',
          f.name || '-',
          price.toFixed(2),
          cost.toFixed(2),
          this.computeCostRate(f).toFixed(2),
          count,
          (count * price).toFixed(2),
          (count * cost).toFixed(2)
        ])
      })
      const summary = ['合计', '', '', '', '', '', this.totalCount, this.totalValue.toFixed(2), this.totalProductionCost.toFixed(2)]
      const aoa = [header, ...rows, summary]
      const wb = XLSX.utils.book_new()
      const ws = XLSX.utils.aoa_to_sheet(aoa)
      XLSX.utils.book_append_sheet(wb, ws, '成品产量')
      XLSX.writeFile(wb, '成品产量统计.xlsx')
    }
  }
}
</script>

<style scoped>
</style>