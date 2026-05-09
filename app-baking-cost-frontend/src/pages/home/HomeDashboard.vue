<template>
  <div class="p-4">
    <!-- 核算记录卡片列表 -->
  <CostingRecordList
      v-if="mode==='list'"
      :records="records"
      @viewRecord="openRecord"
      @exportRecord="exportRecord"
      @deleteRecord="deleteRecord"
      @createNew="startNew"
    />

    <!-- 原有核算流程（按日/周/月、购入/产量、结果） -->
    <div v-if="mode==='calc'">
    <el-steps :active="step" finish-status="success" align-center class="mb-4">
      <el-step title="周期选择" description="选择日/周/月与时间" @click.native="goSection(1)" />
      <el-step title="购入原材料" description="勾选并填写重量(g)" @click.native="goSection(2)" />
      <el-step title="成品产量" description="勾选并填写数量(个)" @click.native="goSection(3)" />
      <el-step title="结果与浪费" description="查看消耗/浪费与成本" @click.native="goSection(4)" />
    </el-steps>

    <div ref="periodSec">
      <PeriodSelector :periodType.sync="periodType" :periodValue.sync="periodValue" />
    </div>

    <div v-loading="loading">
      <div ref="purchaseSec">
        <MaterialPurchaseForm v-if="step>=1" :materials="materials" v-model="purchases" />
      </div>
      <div ref="productionSec">
        <FinishedProductionForm v-if="step>=2" :finished="finished" :materials="materials" :semis="semis" v-model="productions" />
      </div>
      <div ref="resultSec">
        <ResultsTable v-if="step>=3" :materialsMap="materialMap" :purchases="purchases" :consumptionMap="consumptionMap" />
      </div>
    </div>

    <div class="flex items-center justify-between mt-4">
      <div class="space-x-2">
        <el-button icon="el-icon-refresh" @click="resetAll">清空数据</el-button>
      </div>
      <div class="space-x-2">
        <el-button :disabled="step===0" @click="prev">上一步</el-button>
        <el-button v-if="step<3" type="primary" @click="next">下一步</el-button>
        <el-button v-else type="primary" @click="recalc">重新核算</el-button>
        <el-button v-if="step===3" type="success" icon="el-icon-check" @click="saveRecord">保存核算</el-button>
      </div>
    </div>
    </div>
  </div>
</template>

<script>
import CostingRecordList from '@/components/costing/CostingRecordList.vue'
import PeriodSelector from '@/components/costing/PeriodSelector.vue'
import MaterialPurchaseForm from '@/components/costing/MaterialPurchaseForm.vue'
import FinishedProductionForm from '@/components/costing/FinishedProductionForm.vue'
import ResultsTable from '@/components/costing/ResultsTable.vue'
import costingService from '@/services/costingService'
import materialService from '@/services/materialService'
import semiService from '@/services/semiService'
import finishedService from '@/services/finishedService'
import categoryService from '@/services/categoryService'

export default {
  name: 'HomeDashboard',
  components: { CostingRecordList, PeriodSelector, MaterialPurchaseForm, FinishedProductionForm, ResultsTable },
  data() {
    return {
      // 展示模式：list(记录列表) / calc(核算流程)
      mode: 'list',
      step: 1,
      loading: false,
      error: '',
      periodType: 'cycle',
      periodValue: [new Date(), new Date()],
      records: [],
      materials: [],
      finished: [],
      semis: [],
      materialMap: {},
      semiMap: {},
      purchases: [], // [{ materialId, weightGram }]
      productions: [], // [{ finishedId, count }]
      consumptionMap: {} // { materialId: grams }
    }
  },
  created() { this.loadRecords(); this.loadData() },
  watch: {
    productions: { handler() { this.recalc() }, deep: true }
  },
  methods: {
    // 加载核算记录列表（通过详情补齐周期与条目数）
    async loadRecords() {
      try {
        const resp = await costingService.list({ pageNum: 1, pageSize: 100 })
        const rows = resp.rows || resp.data?.rows || []
        const detailPromises = rows.map(r => costingService.get(r.id).catch(() => null))
        const details = await Promise.all(detailPromises)
        const out = rows.map((r, idx) => {
          const d = details[idx]
          const data = d ? (d.data || d) : null
          const rec = data && data.record ? data.record : {}
          const type = rec.periodType || r.periodType || 'cycle'
          let periodValue
          if (type === 'cycle') {
            const s = rec.periodStart || r.periodStart
            const e = rec.periodEnd || r.periodEnd || s
            periodValue = [s, e]
          } else {
            periodValue = rec.periodStart || r.periodStart
          }
          const purchases = Array.isArray(data && data.purchases) ? data.purchases : []
          const productions = Array.isArray(data && data.productions) ? data.productions : []
          return {
            id: r.id,
            createdAt: r.createTime || rec.createTime,
            periodType: type,
            periodValue,
            purchases,
            productions
          }
        })
        this.records = out
      } catch (e) {
        this.$message.error('加载记录失败')
      }
    },
    async loadData() {
      this.loading = true
      this.error = ''
      try {
        const [matsResp, semisResp, finsResp, catsResp] = await Promise.all([
          materialService.list({ pageNum: 1, pageSize: 1000 }),
          semiService.list({ pageNum: 1, pageSize: 1000 }),
          finishedService.list({ pageNum: 1, pageSize: 1000 }),
          categoryService.list({ type: 'material', pageNum: 1, pageSize: 1000 })
        ])
        const matsRaw = matsResp.rows || matsResp.data?.rows || []
        const semiBase = semisResp.rows || semisResp.data?.rows || []
        const finBase = finsResp.rows || finsResp.data?.rows || []
        const cats = catsResp.rows || catsResp.data?.rows || []
        // 详情拉取（用于核算展开）
        const semiDetails = {}
        for (const s of semiBase) {
          const d = await semiService.get(s.id)
          semiDetails[s.id] = d.data || d
        }
        const finDetails = {}
        for (const f of finBase) {
          const d = await finishedService.get(f.id)
          finDetails[f.id] = d.data || d
        }
        const catIdToName = {}; for (const c of cats) catIdToName[Number(c.id)] = c.name
        const mats = matsRaw.map(m => ({
          id: m.id,
          name: m.name,
          purchasePrice: Number(m.purchasePrice) || 0,
          weightGram: Number(m.weightGram) || 0,
          categoryId: Number(m.categoryId) || null,
          category: catIdToName[Number(m.categoryId)] || ''
        }))
        this.materials = mats
        this.materialMap = {}; for (const m of mats) this.materialMap[m.id] = m
        this.semis = semiBase
        this.semiMap = semiDetails
        this.finished = finBase.map(f => {
          const detail = finDetails[f.id]
          const mgmtCost = this.computeFinishedMgmtCost(detail)
          return { ...f, detail, mgmtCost }
        })
        this.recalc()
      } catch (e) {
        this.error = e.message || '数据加载失败'
        this.$message.error(this.error)
      } finally {
        this.loading = false
      }
    },
    materialGramPrice(mid) {
      const m = this.materialMap[mid] || (this.materials || []).find(x => x.id === mid) || {}
      const price = Number(m.purchasePrice || m.price) || 0
      let wg = Number(m.weightGram) || (String(m.unit || '').toLowerCase() === 'kg' ? 1000 : (String(m.unit || '').toLowerCase() === 'g' ? 1 : 1000))
      if (wg === 100 && price > 0) wg = 1000
      if (wg <= 0) return 0
      return price / wg
    },
    gramPriceOfSemi(id) {
      const s = this.semiMap[id] || {}
      const ings = s.ingredients || []
      let semiEffTotal = 0
      let direct = 0
      for (const i of ings) {
        const w = Number(i.weightGram) || 0
        let r = (Number(i.lossRate) || 0) / 100
        if (r < 0) r = 0; if (r > 0.95) r = 0.95
        const eff = r >= 1 ? 0 : w / (1 - r)
        semiEffTotal += eff
        const gp = this.materialGramPrice(Number(i.materialId))
        direct += gp * eff
      }
      const indirect = Number(s.indirectCost || (s.data && s.data.indirectCost)) || 0
      const lossRate = ((Number(s.lossRate || (s.data && s.data.lossRate)) || 0) / 100)
      const total = direct + indirect + (direct + indirect) * lossRate
      const costTotal = Number(s.costTotal || (s.data && s.data.costTotal)) || 0
      if (costTotal > 0) return costTotal / 1000
      if (semiEffTotal > 0) return total / semiEffTotal
      return 0
    },
    computeFinishedMgmtCost(finDetail) {
      const detail = finDetail || {}
      const ings = detail.ingredients || []
      let cost = 0
      for (const ing of ings) {
        const w = Number(ing.weightGram) || 0
        let r = (Number(ing.lossRate) || 0) / 100
        if (r < 0) r = 0; if (r > 0.95) r = 0.95
        const effUse = r >= 1 ? 0 : w / (1 - r)
        if (String(ing.refType).toLowerCase() === 'material') {
          cost += effUse * this.materialGramPrice(ing.refId)
        } else if (String(ing.refType).toLowerCase() === 'semi') {
          cost += effUse * this.gramPriceOfSemi(ing.refId)
        }
      }
      return Number(cost || 0)
    },
    // 切换到新增核算流程
    startNew() {
      this.mode = 'calc'
      this.resetAll()
      this.$nextTick(() => this.goSection(1))
    },
    // 打开记录详情页
    openRecord(id) {
      this.$router.push({ name: 'costingDetail', params: { id } })
    },
    async exportRecord(id) {
      try {
        const blob = await costingService.export(id)
        const url = URL.createObjectURL(blob)
        const a = document.createElement('a')
        a.href = url
        a.download = `核算记录-${id}.xlsx`
        document.body.appendChild(a)
        a.click()
        document.body.removeChild(a)
        URL.revokeObjectURL(url)
      } catch (e) { this.$message.error(e.message || '导出失败') }
    },
    async deleteRecord(id) {
      try {
        await this.$confirm(`确认删除核算记录【#${id}】?`, '提示', { type: 'warning' })
        await costingService.delete(id)
        this.$message.success('删除成功')
        await this.loadRecords()
      } catch (e) { if (e && e.message) this.$message.error(e.message) }
    },
    next() { if (this.step < 3) this.step += 1; if (this.step===3) this.recalc() },
    prev() { if (this.step > 1) this.step -= 1 },
    goSection(idx) {
      // 高亮对应步骤（结果与浪费对应 step=3）
      this.step = Math.min(idx, 3)
      const map = { 1: 'periodSec', 2: 'purchaseSec', 3: 'productionSec', 4: 'resultSec' }
      const refName = map[idx]
      this.$nextTick(() => {
        const el = this.$refs[refName]
        const dom = el && (el.$el || el)
        if (dom && dom.scrollIntoView) dom.scrollIntoView({ behavior: 'smooth', block: 'start' })
      })
    },
    resetAll() {
      this.purchases = []
      this.productions = []
      this.consumptionMap = {}
      this.step = 1
    },
    recalc() {
      const out = {}
      for (const p of this.productions || []) {
        const fin = this.finished.find(f => f.id === p.finishedId)
        if (!fin || !fin.detail) continue
        const perUnit = this.expandFinishedToMaterialsUsingBackend(fin.detail)
        const count = Number(p.count) || 0
        for (const mid in perUnit) {
          out[mid] = (out[mid] || 0) + perUnit[mid] * count
        }
      }
      this.consumptionMap = out
    },
    // 后端结构：finished.detail.ingredients [{refType, refId, weightGram, lossRate}]
    // semi.detail.ingredients [{materialId, weightGram, lossRate}]
    expandFinishedToMaterialsUsingBackend(finDetail) {
      const result = {}
      const ings = finDetail.ingredients || []
      for (const ing of ings) {
        const w = Number(ing.weightGram) || 0
        if (String(ing.refType).toLowerCase() === 'material') {
          result[ing.refId] = (result[ing.refId] || 0) + w
        } else if (String(ing.refType).toLowerCase() === 'semi') {
          const semi = this.semiMap[ing.refId] || {}
          const sIngs = semi.ingredients || []
          let semiRawTotal = 0
          const parts = []
          for (const si of sIngs) {
            const sw = Number(si.weightGram) || 0
            semiRawTotal += sw
            parts.push({ materialId: si.materialId, raw: sw })
          }
          if (semiRawTotal > 0) {
            for (const part of parts) {
              const share = part.raw / semiRawTotal
              const mGrams = w * share
              result[part.materialId] = (result[part.materialId] || 0) + mGrams
            }
          }
        }
      }
      return result
    },
    async saveRecord() {
      if (this.step !== 3) return
      try {
        const periodRange = Array.isArray(this.periodValue) ? this.periodValue : []
        const payload = {
          periodType: this.periodType,
          periodStart: periodRange[0] ? this.formatDateTime(periodRange[0]) : null,
          periodEnd: periodRange[1] ? this.formatDateTime(periodRange[1]) : null,
          purchases: (this.purchases || []).map(p => ({ materialId: p.materialId, weightGram: Number(p.weightGram) || 0 })),
          productions: (this.productions || []).map(p => ({ finishedId: p.finishedId, count: Number(p.count) || 0 })),
          results: Object.keys(this.consumptionMap || {}).map(mid => ({ materialId: Number(mid), grams: Number(this.consumptionMap[mid]) || 0 }))
        }
        await costingService.create(payload)
        this.$message.success('已保存到核算记录列表')
        this.mode = 'list'
        await this.loadRecords()
      } catch (e) {
        this.$message.error(e.message || '保存失败')
      }
    },
    formatDateTime(d) {
      const dt = d instanceof Date ? d : new Date(d)
      const y = dt.getFullYear()
      const mm = String(dt.getMonth() + 1).padStart(2, '0')
      const dd = String(dt.getDate()).padStart(2, '0')
      const hh = String(dt.getHours()).padStart(2, '0')
      const mi = String(dt.getMinutes()).padStart(2, '0')
      const ss = String(dt.getSeconds()).padStart(2, '0')
      return `${y}-${mm}-${dd} ${hh}:${mi}:${ss}`
    },
    formatPeriodValue(type, val) {
      try {
        // 周期核算（自定义范围）：val 可能是 [Date, Date]
        if (type === 'cycle') {
          const arr = Array.isArray(val) ? val : []
          const [start, end] = arr
          const fmt = (d) => {
            const date = d instanceof Date ? d : new Date(d)
            const y = date.getFullYear()
            const mm = String(date.getMonth() + 1).padStart(2, '0')
            const dd = String(date.getDate()).padStart(2, '0')
            return `${y}-${mm}-${dd}`
          }
          if (start && end) return `${fmt(start)} ~ ${fmt(end)}`
          if (start) return `${fmt(start)} ~ `
          return ''
        }
        // 日/周/月核算
        const d = val instanceof Date ? val : new Date(val)
        const y = d.getFullYear()
        const mm = String(d.getMonth() + 1).padStart(2, '0')
        const dd = String(d.getDate()).padStart(2, '0')
        if (type === 'day') return `${y}-${mm}-${dd}`
        if (type === 'month') return `${y}-${mm}`
        if (type === 'week') {
          const res = this.getISOWeek(d)
          return `${res.year}-W${String(res.week).padStart(2, '0')}`
        }
        return `${y}-${mm}-${dd}`
      } catch (_) {
        return String(val || '')
      }
    },
    getISOWeek(date) {
      const d = new Date(Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()))
      const dayNum = d.getUTCDay() || 7
      d.setUTCDate(d.getUTCDate() + 4 - dayNum)
      const yearStart = new Date(Date.UTC(d.getUTCFullYear(), 0, 1))
      const weekNo = Math.ceil((((d - yearStart) / 86400000) + 1) / 7)
      return { year: d.getUTCFullYear(), week: weekNo }
    }
  }
}
</script>

<style scoped>
.horizontal-scroll-card { overflow-x: auto }
</style>
