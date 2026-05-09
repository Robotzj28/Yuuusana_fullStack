<template>
  <div class="p-4">
    <el-card shadow="never" class="mb-4">
      <div class="flex items-center justify-between">
        <div>
          <div class="text-lg font-semibold">核算详情</div>
          <div class="text-gray-600 text-sm">记录ID：{{ recordId }}</div>
        </div>
        <div class="space-x-2">
          <el-button icon="el-icon-back" @click="goBack">返回列表</el-button>
        </div>
      </div>
    </el-card>

    <el-steps :active="step" finish-status="success" align-center class="mb-4">
      <el-step title="周期选择" description="选择日/周/月与时间" />
      <el-step title="购入原材料" description="勾选并填写重量(g)" />
      <el-step title="成品产量" description="勾选并填写数量(个)" />
      <el-step title="结果与浪费" description="查看消耗/浪费与成本" />
    </el-steps>

    <div>
      <PeriodSelector :periodType.sync="periodType" :periodValue.sync="periodValue" :readOnly="true" />
    </div>

    <div v-loading="loading">
      <div>
        <MaterialPurchaseForm v-if="step>=1" :materials="materials" v-model="purchases" :readOnly="true" />
      </div>
      <div>
        <FinishedProductionForm v-if="step>=2" :finished="finished" :materials="materials" :semis="semis" v-model="productions" :readOnly="true" />
      </div>
      <div>
        <ResultsTable v-if="step>=3" :materialsMap="materialMap" :purchases="purchases" :consumptionMap="consumptionMap" />
      </div>
    </div>
  </div>
  </template>

<script>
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
  name: 'CostingDetail',
  components: { PeriodSelector, MaterialPurchaseForm, FinishedProductionForm, ResultsTable },
  data() {
    return {
      recordId: Number(this.$route.params.id),
      step: 3,
      loading: false,
      error: '',
      periodType: 'day',
      periodValue: new Date(),
      materials: [],
      finished: [],
      semis: [],
      materialMap: {},
      semiMap: {},
      purchases: [],
      productions: [],
      consumptionMap: {}
    }
  },
  created() { this.init() },
  watch: {
    productions: { handler() { this.recalc() }, deep: true }
  },
  methods: {
    async init() {
      await this.loadDataFromBackend()
      await this.loadRecordFromBackend()
      this.step = 3
      this.recalc()
    },
    async loadDataFromBackend() {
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
        this.semis = semiBase
        this.materialMap = {}; for (const m of mats) this.materialMap[m.id] = m
        this.semiMap = semiDetails
        this.finished = finBase.map(f => {
          const detail = finDetails[f.id]
          const mgmtCost = this.computeFinishedMgmtCost(detail)
          return { ...f, detail, mgmtCost }
        })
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
      let wg = Number(m.weightGram) || 0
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
    async loadRecordFromBackend() {
      try {
        const resp = await costingService.get(this.recordId)
        const data = resp.data || resp
        if (!data || !data.record) { this.$message.error('记录不存在'); return }
        const rec = data.record
        this.periodType = rec.periodType || 'day'
        if (this.periodType === 'cycle') {
          const s = rec.periodStart ? new Date(rec.periodStart) : new Date()
          const e = rec.periodEnd ? new Date(rec.periodEnd) : s
          this.periodValue = [s, e]
        } else {
          this.periodValue = rec.periodStart ? new Date(rec.periodStart) : new Date()
        }
        this.purchases = Array.isArray(data.purchases) ? data.purchases : []
        this.productions = Array.isArray(data.productions) ? data.productions : []
        const results = Array.isArray(data.results) ? data.results : []
        const map = {}
        for (const r of results) { map[r.materialId] = Number(r.grams) || 0 }
        this.consumptionMap = map
      } catch (e) {
        this.$message.error(e.message || '加载详情失败')
      }
    },
    goBack() { this.$router.push('/home') },
    recalc() {
      const out = {}
      for (const p of this.productions || []) {
        const fin = this.finished.find(f => f.id === p.finishedId)
        if (!fin) continue
        const detail = fin.detail || {}
        const perUnit = this.expandFinishedToMaterialsUsingBackend(detail)
        for (const mid in perUnit) {
          const gramsPerUnit = perUnit[mid]
          out[mid] = (out[mid] || 0) + gramsPerUnit * (Number(p.count) || 0)
        }
      }
      this.consumptionMap = out
    },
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
    parsePeriodValue(type, val) {
      try {
        // 周期核算（自定义范围）解析：字符串 "YYYY-MM-DD ~ YYYY-MM-DD" -> [Date, Date]
        if (type === 'cycle') {
          if (Array.isArray(val)) return val
          const s = String(val || '')
          const parts = s.split('~').map(x => x.trim()).filter(Boolean)
          if (parts.length >= 2) {
            const start = parts[0]
            const end = parts[1]
            return [new Date(start), new Date(end)]
          }
          // 兜底：单值或非法格式
          const d = val instanceof Date ? val : new Date(val)
          return [d, d]
        }
        if (type === 'day') {
          return val instanceof Date ? val : new Date(val)
        }
        if (type === 'month') {
          const s = String(val || '')
          const m = s.match(/(\d{4})-(\d{1,2})/)
          if (m) return new Date(Number(m[1]), Number(m[2]) - 1, 1)
          return val instanceof Date ? val : new Date(val)
        }
        if (type === 'week') {
          const s = String(val || '')
          const m = s.match(/(\d{4})-W(\d{1,2})/)
          if (m) {
            const year = Number(m[1]), week = Number(m[2])
            const simple = new Date(year, 0, 1 + (week - 1) * 7)
            const dow = simple.getDay() || 7
            if (dow <= 4) simple.setDate(simple.getDate() - (dow - 1))
            else simple.setDate(simple.getDate() + (8 - dow))
            return simple
          }
          return val instanceof Date ? val : new Date(val)
        }
        return val instanceof Date ? val : new Date(val)
      } catch (e) {
        return val instanceof Date ? val : new Date()
      }
    },
    expandFinishedToMaterials(fin) {
      const result = {}
      for (const b of fin.bom || []) {
        if (b.materialId) {
          const grams = (Number(b.qty) || 0) * 1000
          result[b.materialId] = (result[b.materialId] || 0) + grams
        } else if (b.semiId) {
          const semi = this.semiMap[b.semiId]
          if (!semi) continue
          const semiKgPerUnit = Number(b.qty) || 0
          for (const sb of semi.bom || []) {
            const grams = (Number(sb.qty) || 0) * semiKgPerUnit * 1000
            result[sb.materialId] = (result[sb.materialId] || 0) + grams
          }
        }
      }
      return result
    }
  }
}
</script>

<style scoped>
</style>
