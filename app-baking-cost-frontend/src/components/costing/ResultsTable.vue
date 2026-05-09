<template>
  <el-card shadow="never" class="mb-4">
    <div slot="header" class="flex items-center justify-between">
      <span class="font-medium">核算结果与浪费分析</span>
      <div class="space-x-2">
        <el-button type="success" icon="el-icon-download" size="small" @click="exportExcel">导出</el-button>
      </div>
    </div>

    <el-table :data="pagedRows" border stripe height="440">
      <el-table-column label="序号" width="80" fixed="left">
        <template slot-scope="{ $index }">{{ pageOffset + $index + 1 }}</template>
      </el-table-column>
      <el-table-column prop="name" label="原材料" min-width="160" fixed="left" />
      <el-table-column label="购入重量(g)" width="160">
        <template slot-scope="{ row }">{{ row.purchased.toFixed(0) }}</template>
      </el-table-column>
      <el-table-column label="消耗重量(g)" width="160">
        <template slot-scope="{ row }">{{ row.consumed.toFixed(0) }}</template>
      </el-table-column>
      <el-table-column label="浪费重量(g)" width="160">
        <template slot-scope="{ row }">
          <span :class="row.waste >= 0 ? 'text-gray-800' : 'text-red-600'">{{ row.waste.toFixed(0) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="克单价(元/g)" width="160">
        <template slot-scope="{ row }">{{ row.gramPrice.toFixed(4) }}</template>
      </el-table-column>
      <el-table-column label="消耗成本(元)" width="160">
        <template slot-scope="{ row }">{{ row.consumeCost.toFixed(2) }}</template>
      </el-table-column>
      <el-table-column label="浪费成本(元)" width="160">
        <template slot-scope="{ row }">{{ row.wasteCost.toFixed(2) }}</template>
      </el-table-column>
    </el-table>
    <div class="mt-2 flex items-center justify-end">
      <el-pagination
        layout="total, sizes, prev, pager, next"
        :total="rows.length"
        :current-page="currentPage"
        :page-size="pageSize"
        :page-sizes="[5,10,20]"
        @current-change="p => currentPage = p"
        @size-change="s => { pageSize = s; currentPage = 1 }"
      />
    </div>
    <div class="mt-4 grid grid-cols-3 gap-4">
      <el-card shadow="always"><div>购入合计(g)：<b>{{ totals.purchased.toFixed(0) }}</b></div></el-card>
      <el-card shadow="always"><div>消耗合计(g)：<b>{{ totals.consumed.toFixed(0) }}</b></div></el-card>
      <el-card shadow="always"><div>浪费合计(g)：<b :class="totals.waste >= 0 ? 'text-gray-800' : 'text-red-600'">{{ totals.waste.toFixed(0) }}</b></div></el-card>
    </div>
  </el-card>
</template>

<script>
import * as XLSX from 'xlsx'
export default {
  name: 'ResultsTable',
  props: {
    materialsMap: { type: Object, default: () => ({}) },
    purchases: { type: Array, default: () => [] }, // [{ materialId, weightGram }]
    consumptionMap: { type: Object, default: () => ({}) } // { materialId: gramsConsumed }
  },
  data() {
    return { currentPage: 1, pageSize: 10 }
  },
  computed: {
    rows() {
      const rows = []
      const ids = new Set([
        ...this.purchases.map(p => p.materialId),
        ...Object.keys(this.consumptionMap).map(id => Number(id))
      ])
      for (const id of ids) {
        const m = this.materialsMap[id] || {}
        const purchased = Number((this.purchases.find(p => p.materialId === id) || {}).weightGram) || 0
        const consumed = Number(this.consumptionMap[id]) || 0
        const waste = Math.max(purchased - consumed, 0)
        const price = Number(m.purchasePrice ?? m.price) || 0
        const unit = String(m.unit || '').toLowerCase()
        const wg = Number(m.weightGram)
        const pack = (Number.isFinite(wg) && wg > 0) ? wg : (unit==='kg' ? 1000 : (unit==='g' ? 1 : 1000))
        const gramPrice = pack > 0 ? (price / pack) : 0
        const consumeCost = consumed * gramPrice
        const wasteCost = waste * gramPrice
        rows.push({ id, name: m.name || ('#'+id), purchased, consumed, waste, gramPrice, consumeCost, wasteCost })
      }
      return rows
    },
    pageOffset() { return (this.currentPage - 1) * this.pageSize },
    pagedRows() {
      const start = this.pageOffset
      return this.rows.slice(start, start + this.pageSize)
    },
    totals() {
      let p = 0, c = 0, w = 0
      for (const r of this.rows) { p += r.purchased; c += r.consumed; w += Math.max(r.purchased - r.consumed, 0) }
      return { purchased: p, consumed: c, waste: w }
    }
  },
  methods: {
    // 导出Excel，表头与列表一致，并包含购入/消耗/浪费合计
    exportExcel() {
      const header = ['序号','原材料','购入重量(g)','消耗重量(g)','浪费重量(g)','克单价(元/g)','消耗成本(元)','浪费成本(元)']
      const rows = this.rows.map((r, idx) => [
        idx + 1,
        r.name,
        Number(r.purchased).toFixed(0),
        Number(r.consumed).toFixed(0),
        Number(r.waste).toFixed(0),
        Number(r.gramPrice).toFixed(4),
        Number(r.consumeCost).toFixed(2),
        Number(r.wasteCost).toFixed(2)
      ])
      const summary = [
        '',
        '合计',
        this.totals.purchased.toFixed(0),
        this.totals.consumed.toFixed(0),
        this.totals.waste.toFixed(0),
        '',
        '',
        ''
      ]
      const aoa = [header, ...rows, summary]
      const wb = XLSX.utils.book_new()
      const ws = XLSX.utils.aoa_to_sheet(aoa)
      XLSX.utils.book_append_sheet(wb, ws, '核算结果与浪费分析')
      XLSX.writeFile(wb, '核算结果与浪费分析.xlsx')
    }
  }
}
</script>

<style scoped>
</style>