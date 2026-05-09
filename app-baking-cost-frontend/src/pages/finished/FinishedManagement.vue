<template>
  <div class="page-container">
    <div class="flex items-center justify-between mb-4">
      <div class="section-title">成品管理</div>
      <div class="space-x-2">
        <el-input v-model="keyword" placeholder="查询商品名称" clearable size="small" style="width:180px" />
        <el-select v-model="selectedCategoryId" clearable filterable placeholder="筛选品类" size="small" style="width:180px">
          <el-option v-for="c in productCategories" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <el-select v-model="sortKey" size="small" style="width:120px" placeholder="请选择排序">
          <el-option label="售价" value="price" />
          <el-option label="成本" value="cost" />
          <el-option label="成本率" value="rate" />
        </el-select>
        <el-select v-model="sortOrder" size="small" style="width:100px">
          <el-option label="升序" value="asc" />
          <el-option label="降序" value="desc" />
        </el-select>
        <el-button size="small" @click="resetSort">恢复默认排序</el-button>
        <el-button type="primary" icon="el-icon-plus" @click="openCreate">新增成品</el-button>
        <el-button icon="el-icon-refresh" @click="loadList">刷新</el-button>
        <el-button type="success" icon="el-icon-download" @click="exportSelected" :disabled="!multipleSelection.length && !filteredList.length">批量导出</el-button>
      </div>
    </div>

    <el-card class="card-shadow horizontal-scroll-card">
      <el-table ref="finishedTable" :key="maxIngredientColumns.length" :data="pagedSortedFilteredList" stripe border v-loading="loading" @selection-change="handleSelectionChange" height="560" style="min-width: 1200px">
        <!-- 左侧固定：选择、序号、品类、商品名称、售价、成本、成本率 -->
        <el-table-column label="序号" width="60" fixed="left">
          <template slot-scope="{ $index }">{{ $index + 1 }}</template>
        </el-table-column>
        <el-table-column prop="categoryName" label="品类" min-width="60" fixed="left" />
        <el-table-column prop="name" label="商品名称" min-width="120" fixed="left" />
        <el-table-column label="原料重量合计(g)" width="110">
          <template slot-scope="{ row }">{{ computeWeightTotal(row.ingredients) }}</template>
        </el-table-column>
        <el-table-column label="售价(元)" width="80" fixed="left">
          <template slot-scope="{ row }">{{ row.price | currency }}</template>
        </el-table-column>
        <el-table-column label="成本(元)" width="80" fixed="left">
          <template slot-scope="{ row }">{{ computeFinishedCost(row.ingredients) | currency }}</template>
        </el-table-column>
        <el-table-column label="成本率" width="80" fixed="left">
          <template slot-scope="{ row }">{{ computeCostRate(row) | percent }}</template>
        </el-table-column>

        <!-- 动态分组列：配料N（名称、成本、重量、损耗率） -->
        <el-table-column v-for="(col, idx) in maxIngredientColumns" :key="idx" :label="`配料${idx+1}`" align="center">
          <el-table-column label="名称" min-width="100">
            <template slot-scope="{ row }">{{ getIngredientLabel((row.ingredients || [])[idx]) || '-' }}</template>
          </el-table-column>
          <el-table-column label="成本(元)" width="80">
            <template slot-scope="{ row }">{{ computeIngredientCost((row.ingredients || [])[idx]) | currency }}</template>
          </el-table-column>
          <el-table-column label="重量(g)" width="70">
            <template slot-scope="{ row }">{{ ((row.ingredients || [])[idx]?.weight) || 0 }}</template>
          </el-table-column>
          <el-table-column label="损耗率(%)" width="90">
            <template slot-scope="{ row }">{{ formatPercent(((row.ingredients || [])[idx]?.lossRate) || 0) }}</template>
          </el-table-column>
        </el-table-column>

        <!-- 操作列固定在右侧 -->
        <el-table-column label="操作" width="200" fixed="right">
          <template slot-scope="{ row, $index }">
            <el-button type="text" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button type="text" size="small" style="color:#ef4444" @click="remove(row)">删除</el-button>
            <el-button type="text" size="small" @click="moveUpRow(row)" :disabled="isUpDisabled(row)">上移</el-button>
            <el-button type="text" size="small" @click="moveDownRow(row)" :disabled="isDownDisabled(row)">下移</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 分页 -->
    <div class="flex justify-end mt-3">
      <el-pagination
        background
        layout="total, sizes, prev, pager, next, jumper"
        :total="sortedFilteredList.length"
        :page-sizes="[10, 20, 50, 100]"
        :page-size="pageSize"
        :current-page="currentPage"
        @size-change="onPageSizeChange"
        @current-change="onPageChange"
      />
    </div>

    <!-- 新增/编辑弹框 -->
    <el-dialog :title="dialogTitle" :visible.sync="dialogVisible" width="1040px">
      <el-form :model="form" :rules="rules" ref="form" label-width="120px">
        <el-form-item label="品类" prop="categoryId">
          <el-select v-model="form.categoryId" filterable placeholder="选择产品品类" style="width:320px">
            <el-option v-for="c in productCategories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="商品名称" prop="name"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="原料重量合计(g)">
          <el-input :value="computedFormWeightTotal" disabled />
        </el-form-item>
        <el-form-item label="售价(元)" prop="price"><el-input-number v-model="form.price" :min="0" :step="0.1" :controls="false" style="width:100px" /></el-form-item>
        <el-form-item label="成本(元)">
          <el-input :value="computedFormCost | currency" disabled />
        </el-form-item>
        <el-form-item label="成本率(%)">
          <el-input :value="(computedFormRate * 100).toFixed(2)" disabled />
        </el-form-item>

        <el-form-item label="配料">
          <div class="space-y-3">
            <div v-for="(ing, idx) in form.ingredients" :key="idx" class="ingredient-block">
              <div class="ingredient-line single">
                <el-tag size="small" type="info">配料{{ idx + 1 }}</el-tag>
                <span class="field-label">类型</span>
                <el-select v-model="ing.type" placeholder="选择类型" style="width:140px" @change="onIngredientTypeChange(idx)">
                  <el-option label="原材料" value="material" />
                  <el-option v-for="c in semiCategoryOptions" :key="c.id" :label="c.name" :value="c.id" />
                </el-select>
                <template v-if="ingTypeIsMaterial(ing)">
                  <span class="field-label">品类</span>
                  <el-select v-model="ing.categoryId" :disabled="!ing.type" filterable placeholder="选择品类" style="width:160px" @change="onIngredientCategoryChange(idx)">
                    <el-option v-for="c in materialCategoryOptions" :key="c.id" :label="c.name" :value="c.id" />
                  </el-select>
                </template>
                <span class="field-label">名称</span>
                <el-select
                  v-model="ing.optionValue"
                  :disabled="ingTypeIsMaterial(ing) ? !ing.categoryId : !ing.type"
                  filterable
                  placeholder="选择名称"
                  style="width:220px"
                  @change="onIngredientSelected(idx)"
                >
                  <el-option v-for="opt in getIngredientNameOptions(ing.type, ing.categoryId)" :key="opt.value" :label="opt.label" :value="opt.value" />
                </el-select>
                <span class="field-label">重量(g)</span>
                <el-input-number v-model="ing.weight" :min="0" :step="1" :precision="0" :controls="false" style="width:90px" />
                <span class="field-label">损耗率(%)</span>
                <el-input-number v-model="ing.lossRate" :min="0" :max="100" :step="0.1" :controls="false" style="width:90px" />
                <span class="cost-pair"><span class="field-label">成本(元)</span><span class="field-value tight">{{ computeIngredientCost(ing) | currency }}</span></span>
                <el-button icon="el-icon-delete" type="text" @click="removeIngredient(idx)" />
              </div>
            </div>
            <el-button icon="el-icon-plus" type="primary" plain size="mini" @click="addIngredient">新增配料</el-button>
          </div>
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="dialogVisible=false">取 消</el-button>
        <el-button type="primary" :loading="submitting" :disabled="submitting" @click="submit">确 定</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import { calcDirectCostFromBom, calcLossCost, calcTotalCost, calcCostRate, round4 } from '@/utils/cost'
import finishedService from '@/services/finishedService'
import * as XLSX from 'xlsx'
import semiService from '@/services/semiService'
import materialService from '@/services/materialService'
import categoryService from '@/services/categoryService'

  export default {
    name: 'FinishedManagement',
    components: {},
  data() {
    return {
      list: [], // 原始列表
      loading: false,
      submitting: false,
      dialogVisible: false,
      isEdit: false,
      // 查询与选择
      keyword: '',
      multipleSelection: [],
      selectedCategoryId: null,
      sortKey: '',
      sortOrder: 'asc',
      pageSize: 10,
      currentPage: 1,

      // 数据源映射
      materials: [],
      materialMap: {},
      semis: [],
      semiMap: {},
      categories: [],

      // 表单
      form: { id: null, categoryId: null, name: '', price: 0, ingredients: [] },
      loading: false,
      rules: {
        name: [{ required: true, message: '请输入商品名称', trigger: 'blur' }],
        categoryId: [{ required: true, message: '请选择品类', trigger: 'change' }]
      }
    }
  },
  created() { this.loadList() },
  mounted() { window.addEventListener('resize', this.forceTableLayout) },
  beforeDestroy() { window.removeEventListener('resize', this.forceTableLayout) },
  computed: {
    dialogTitle() { return this.isEdit ? '编辑成品' : '新增成品' },
    productCategories() {
      // 从categories中筛选 type=product，展开children
      const result = []
      for (const c of this.categories) {
        if (c.type === 'product') {
          result.push({ id: c.id, name: c.name })
          for (const ch of c.children || []) result.push({ id: ch.id, name: `${c.name}-${ch.name}` })
        }
      }
      return result
    },
    // 品类排序映射（按 CategoryManagement 的顺序）
    categoryOrderMap() {
      const order = {}
      let idx = 0
      for (const c of this.categories) {
        if (c.type === 'product') {
          order[c.id] = idx++
          for (const ch of c.children || []) order[ch.id] = idx++
        }
      }
      return order
    },
    // 原料/半成品 品类选项
    materialCategoryOptions() {
      return (this.categories || []).filter(c => c.type === 'material').map(c => ({ id: c.id, name: c.name }))
    },
    semiCategoryOptions() {
      return (this.categories || []).filter(c => c.type === 'semi').map(c => ({ id: c.id, name: c.name }))
    },
    ingredientOptions() {
      const mats = this.materials.map(m => ({ value: `mat-${m.id}`, label: `原材料-${m.name}` }))
      const sem = this.semis.map(s => ({ value: `semi-${s.id}`, label: `半成品-${s.name}` }))
      return [...mats, ...sem]
    },
    maxIngredientColumns() {
      const source = this.sortedFilteredList
      const max = source.reduce((m, r) => Math.max(m, (r.ingredients || []).length), 0)
      return Array.from({ length: max })
    },
    filteredList() {
      const k = (this.keyword || '').trim().toLowerCase()
      const catId = this.selectedCategoryId
      let rows = this.list
      const hasCatSelected = !(catId === null || catId === undefined || catId === '')
      if (hasCatSelected) {
        const catNum = typeof catId === 'string' ? Number(catId) : catId
        rows = rows.filter(item => item.categoryId === catNum)
      }
      if (!k) return rows
      return rows.filter(item => ((item.name || '').toLowerCase().includes(k)))
    },
    sortedFilteredList() {
      const rows = [...this.filteredList]
      // 默认按品类顺序排序
      if (!this.sortKey) {
        rows.sort((a, b) => {
          const ao = (this.categoryOrderMap[a.categoryId] !== undefined) ? this.categoryOrderMap[a.categoryId] : Number.MAX_SAFE_INTEGER
          const bo = (this.categoryOrderMap[b.categoryId] !== undefined) ? this.categoryOrderMap[b.categoryId] : Number.MAX_SAFE_INTEGER
          if (ao !== bo) return ao - bo
          return (a._originalIndex - b._originalIndex)
        })
        return rows
      }
      const orderMul = this.sortOrder === 'asc' ? 1 : -1
      rows.sort((a, b) => {
        let va = 0, vb = 0
        if (this.sortKey === 'price') { va = Number(a.price) || 0; vb = Number(b.price) || 0 }
        else if (this.sortKey === 'cost') { va = this.computeFinishedCost(a.ingredients); vb = this.computeFinishedCost(b.ingredients) }
        else if (this.sortKey === 'rate') { va = this.computeCostRate(a); vb = this.computeCostRate(b) }
        return (va - vb) * orderMul
      })
      return rows
    },
    // 分页后的数据
    pagedSortedFilteredList() {
      const start = (this.currentPage - 1) * this.pageSize
      return this.sortedFilteredList.slice(start, start + this.pageSize)
    },
    computedFormWeightTotal() { return this.computeWeightTotal(this.form.ingredients) },
    computedFormCost() { return this.computeFinishedCost(this.form.ingredients) },
    computedFormRate() { return this.form.price ? round4(this.computedFormCost / this.form.price) : 0 }
  },
  watch: {
    maxIngredientColumns() { this.$nextTick(this.forceTableLayout) },
    keyword() { this.currentPage = 1; this.$nextTick(this.forceTableLayout) },
    selectedCategoryId() { this.currentPage = 1; this.$nextTick(this.forceTableLayout) },
    sortKey() { this.currentPage = 1; this.$nextTick(this.forceTableLayout) },
    sortOrder() { this.currentPage = 1; this.$nextTick(this.forceTableLayout) }
  },
  filters: {
    currency(n) { return (n || 0).toFixed(2) },
    percent(n) { return `${((n || 0) * 100).toFixed(2)}%` }
  },
  methods: {
    forceTableLayout() { const t = this.$refs.finishedTable; if (t && t.doLayout) t.doLayout() },
    persistReorder(items) { try { finishedService.reorder(items) } catch (e) {} },
    isUpDisabled(row) {
      if (this.sortKey) return true
      const view = this.sortedFilteredList
      const vIdx = view.findIndex(i => i.id === row.id)
      if (vIdx <= 0) return true
      const prev = view[vIdx - 1]
      return Number(prev.categoryId) !== Number(row.categoryId)
    },
    isDownDisabled(row) {
      if (this.sortKey) return true
      const view = this.sortedFilteredList
      const vIdx = view.findIndex(i => i.id === row.id)
      if (vIdx < 0 || vIdx >= view.length - 1) return true
      const next = view[vIdx + 1]
      return Number(next.categoryId) !== Number(row.categoryId)
    },
    // ===================== 数据加载与转换 =====================
    async loadList() {
      this.loading = true
      try {
        const [finResp, matsResp, semiResp, catsResp] = await Promise.all([
          finishedService.list({ pageNum: 1, pageSize: 1000 }),
          materialService.list({ pageNum: 1, pageSize: 1000 }),
          semiService.list({ pageNum: 1, pageSize: 1000 }),
          categoryService.list({ pageNum: 1, pageSize: 1000 })
        ])
        const finBase = finResp.rows || finResp.data?.rows || []
        const mats = matsResp.rows || matsResp.data?.rows || []
        const semisRaw = semiResp.rows || semiResp.data?.rows || []
        const semis = (() => {
          const seen = new Set()
          const out = []
          for (const s of semisRaw) {
            const key = `${Number(s.categoryId)||0}|${String(s.name||'').trim()}`
            if (seen.has(key)) continue
            seen.add(key)
            out.push(s)
          }
          return out
        })()
        const cats = catsResp.rows || catsResp.data?.rows || []

        this.materials = mats; this.materialMap = {}; for (const m of mats) this.materialMap[m.id] = { id: m.id, name: m.name, price: Number(m.purchasePrice) || 0, weightGram: Number(m.weightGram) || 1000, categoryId: Number(m.categoryId), category: (cats.find(c => c.id === m.categoryId)?.name) || '' }
        this.semis = semis
        this.semiMap = {}
        this.categories = cats

        const list = []
        const finDetails = []
        const limit = 5
        for (let i = 0; i < finBase.length; i += limit) {
          const batch = finBase.slice(i, i + limit)
          const part = await Promise.all(batch.map(f => finishedService.get(f.id).catch(() => f)))
          finDetails.push(...part)
        }
        for (let i = 0; i < finBase.length; i++) {
          const f = finBase[i]
          const detail = finDetails[i]
          const ingList = (detail?.data?.ingredients || detail?.ingredients || [])
          const ingredients = ingList.map(i => {
            const isSemi = String(i.refType) === 'semi'
            const optionValue = isSemi ? `semi-${i.refId}` : `mat-${i.refId}`
            const categoryId = isSemi ? (this.semiMap[i.refId]?.categoryId || null) : (this.materialMap[i.refId]?.categoryId || null)
            return { optionValue, weight: Number(i.weightGram)||0, lossRate: Number(i.lossRate)||0 }
          })
          const categoryName = f.categoryId ? (this.categories.find(c => c.id === f.categoryId)?.name || '-') : '-'
          const oi = (typeof f.orderIndex === 'number') ? f.orderIndex : (list.length)
          list.push({ id: f.id, name: f.name, price: f.price || 0, categoryId: f.categoryId || null, categoryName, ingredients, _originalIndex: oi })
        }
        this.list = list

        // 仅加载页面使用到的半成品详情，降低接口并发
        const usedSemiIds = new Set()
        for (const r of this.list) {
          for (const ing of r.ingredients || []) {
            if (String(ing.optionValue).startsWith('semi-')) {
              const sid = Number(String(ing.optionValue).split('-')[1])
              usedSemiIds.add(sid)
            }
          }
        }
        const needIds = Array.from(usedSemiIds)
        const semiDetailsMap = {}
        for (let i = 0; i < needIds.length; i += limit) {
          const batchIds = needIds.slice(i, i + limit)
          const resps = await Promise.all(batchIds.map(id => semiService.get(id).catch(() => (this.semis || []).find(s => s.id === id) || {})))
          for (let j = 0; j < batchIds.length; j++) {
            const id = batchIds[j]
            const d = resps[j]
            semiDetailsMap[id] = d && d.data ? d.data : d
          }
        }
        this.semiMap = semiDetailsMap
        this.$nextTick(() => { const t = this.$refs.finishedTable; if (t && t.doLayout) t.doLayout() })
      } catch (e) {
        this.$message.error(e.message)
      } finally {
        this.loading = false
      }
    },

    // ===================== 计算相关 =====================
    formatPercent(v) { const n = Number(v) || 0; return `${n.toFixed(2)}%` },
    gramPriceOfMaterial(id) {
      const m = this.materialMap[id] || (this.materials || []).find(x => x.id === id)
      if (!m) return 0
      const price = Number(m.price ?? m.purchasePrice) || 0
      let wg = Number(m.weightGram)
      if (!Number.isFinite(wg) || wg <= 0) wg = 1000
      if (wg === 100 && price > 0) wg = 1000
      return wg > 0 ? (price / wg) : 0
    },
    gramPriceOfSemi(id) {
      const s = this.semiMap[id]; if (!s) return 0
      const ings = (s.ingredients || (s.data && s.data.ingredients) || [])
      let semiEffTotal = 0
      let direct = 0
      for (const i of ings) {
        const w = Number(i.weightGram) || Number(i.weight) || 0
        const r = (Number(i.lossRate) || 0) / 100
        const eff = r >= 1 ? 0 : w / (1 - r)
        semiEffTotal += eff
        const gp = this.gramPriceOfMaterial(Number(i.materialId))
        direct += gp * eff
      }
      const indirect = Number(s.indirectCost || (s.data && s.data.indirectCost)) || 0
      const lossRate = ((Number(s.lossRate || (s.data && s.data.lossRate)) || 0) / 100)
      const lossCost = calcLossCost(direct + indirect, lossRate)
      const total = calcTotalCost(direct, indirect, lossCost)
      const costTotal = Number(s.costTotal || (s.data && s.data.costTotal)) || 0
      if (costTotal > 0) return costTotal / 1000
      if (semiEffTotal > 0) return total / semiEffTotal
      return 0
    },
    computeIngredientCost(ing) {
      if (!ing || !ing.optionValue) return 0
      const isSemi = String(ing.optionValue).startsWith('semi-')
      const id = Number(String(ing.optionValue).split('-')[1])
      const gramPrice = isSemi ? this.gramPriceOfSemi(id) : this.gramPriceOfMaterial(id)
      const weight = Number(ing.weight) || 0
      const r = (Number(ing.lossRate) || 0) / 100
      if (r >= 1) return 0
      return round4(gramPrice * (weight / (1 - r)))
    },
    computeFinishedCost(ingredients) {
      let sum = 0
      for (const ing of ingredients || []) sum += this.computeIngredientCost(ing)
      return round4(sum)
    },
    computeWeightTotal(ingredients) {
      return round4((ingredients || []).reduce((s, i) => s + (Number(i.weight) || 0), 0))
    },
    computeCostRate(row) {
      const cost = this.computeFinishedCost(row.ingredients)
      const price = Number(row.price) || 0
      if (!price) return 0
      return round4(cost / price)
    },

    getIngredientLabel(ing) {
      if (!ing) return ''
      if (String(ing.optionValue).startsWith('semi-')) {
        const id = Number(String(ing.optionValue).split('-')[1])
        const s = this.semiMap[id]
        const name = (s && s.name) || (s && s.data && s.data.name) || ((this.semis || []).find(x => x.id === id)?.name)
        return name || ''
      } else if (String(ing.optionValue).startsWith('mat-')) {
        const id = Number(String(ing.optionValue).split('-')[1])
        const m = this.materialMap[id]
        const name = (m && m.name) || ((this.materials || []).find(x => x.id === id)?.name)
        return name || ''
      }
      return ''
    },

    // ===================== 查询、排序、导出 =====================
    handleSelectionChange(val) { this.multipleSelection = val },
    setSort(key, order) { this.sortKey = key; this.sortOrder = order },
    resetSort() { this.sortKey = ''; this.sortOrder = 'asc'; this.currentPage = 1 },
    onPageSizeChange(size) { this.pageSize = size; this.currentPage = 1; this.$nextTick(this.forceTableLayout) },
    onPageChange(page) { this.currentPage = page; this.$nextTick(this.forceTableLayout) },
    async exportSelected() {
      try {
        const finRows = this.sortedFilteredList.length ? this.sortedFilteredList : this.list
        const getFinIng = (r) => (r.ingredients || [])
        let maxIng = 0
        for (const r of finRows) maxIng = Math.max(maxIng, getFinIng(r).length)
        const makeTh = (text, attrs='') => `<th ${attrs}>${text}</th>`
        const makeTd = (text, attrs='') => `<td ${attrs}>${text}</td>`
        const borderStyle = 'style="border:1px solid #000; text-align:center; vertical-align:middle;"'
        let html = '<!DOCTYPE html><html><head><meta charset="UTF-8"></head><body>'
        html += '<table border="1" style="border-collapse:collapse">'
        // header row 1
        html += '<tr>'
        const mainCols = ['序号','品类','商品名称','售价(元)','成本(元)','成本率(%)','原料重量合计(g)']
        for (const h of mainCols) html += makeTh(h, `${borderStyle} rowspan="2"`)
        for (let i = 1; i <= maxIng; i++) html += makeTh(`配料${i}`, `${borderStyle} colspan="4"`)
        html += '</tr>'
        // header row 2
        html += '<tr>'
        for (let i = 1; i <= maxIng; i++) {
          html += makeTh('名称', borderStyle)
          html += makeTh('成本(元)', borderStyle)
          html += makeTh('重量(g)', borderStyle)
          html += makeTh('损耗率(%)', borderStyle)
        }
        html += '</tr>'
        let idx = 1
        for (const r of finRows) {
          const cat = (this.categories.find(c => c.id === r.categoryId)?.name) || '-'
          const price = Number(r.price) || 0
          const cost = this.computeFinishedCost(r.ingredients)
          const rate = price ? (cost / price * 100) : 0
          html += '<tr>'
          html += makeTd(idx++, borderStyle)
          html += makeTd(cat, borderStyle)
          html += makeTd(r.name || '', borderStyle)
          html += makeTd(price.toFixed(2), borderStyle)
          html += makeTd(cost.toFixed(2), borderStyle)
          html += makeTd(rate.toFixed(2), borderStyle)
          const wt = this.computeWeightTotal(r.ingredients)
          html += makeTd(wt.toFixed(2), borderStyle)
          const ings = getFinIng(r)
          for (let i = 0; i < maxIng; i++) {
            const ing = ings[i]
            if (!ing) { html += makeTd('', borderStyle) + makeTd('', borderStyle) + makeTd('', borderStyle) + makeTd('', borderStyle); continue }
            const n = this.getIngredientLabel(ing) || ''
            const c = this.computeIngredientCost(ing) || 0
            const w = Number(ing.weight) || 0
            const lr = Number(ing.lossRate) || 0
            html += makeTd(n, borderStyle)
            html += makeTd(c.toFixed(2), borderStyle)
            html += makeTd(w.toString(), borderStyle)
            html += makeTd(lr.toString(), borderStyle)
          }
          html += '</tr>'
        }
        html += '</table></body></html>'
        const blob = new Blob([html], { type: 'application/vnd.ms-excel' })
        const url = URL.createObjectURL(blob)
        const a = document.createElement('a')
        a.href = url
        const d = new Date(); const ds = `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`
        a.download = `成品列表-${ds}.xls`
        document.body.appendChild(a)
        a.click()
        document.body.removeChild(a)
        URL.revokeObjectURL(url)
        this.$message.success('导出成功')
      } catch (e) {
        this.$message.error(e.message || '导出失败')
      }
    },

    // ===================== 表单操作 =====================
    openCreate() {
      this.isEdit = false
      this.form = { id: null, categoryId: null, name: '', price: 0, ingredients: [] }
      this.dialogVisible = true
    },
    openEdit(row) {
      this.isEdit = true
      this.form = {
        id: row.id,
        categoryId: row.categoryId || null,
        name: row.name,
        price: row.price,
        ingredients: (row.ingredients || []).map(i => {
          const isSemi = String(i.optionValue).startsWith('semi-')
          if (isSemi) {
            const semiId = Number(String(i.optionValue).split('-')[1])
            const byMap = this.semiMap[semiId]?.categoryId
            const byList = (this.semis.find(s => Number(s.id) === semiId) || {}).categoryId
            const semiCatId = (byMap !== undefined && byMap !== null) ? byMap : (byList !== undefined && byList !== null) ? byList : null
            return { type: semiCatId, categoryId: null, optionValue: i.optionValue, weight: i.weight, lossRate: i.lossRate }
          } else {
            const matId = Number(String(i.optionValue).split('-')[1])
            const matCatId = this.findCategoryIdByNameAndType(this.materialMap[matId]?.category, 'material')
            return { type: 'material', categoryId: matCatId || null, optionValue: i.optionValue, weight: i.weight, lossRate: i.lossRate }
          }
        })
      }
      this.dialogVisible = true
    },
    addIngredient() { this.form.ingredients.push({ type: null, categoryId: null, optionValue: null, weight: 0, lossRate: 0 }) },
    removeIngredient(idx) { this.form.ingredients.splice(idx, 1) },
    // 类型、品类、名称联动
    onIngredientTypeChange(idx) {
      const ing = this.form.ingredients[idx]
      if (!ing) return
      // 切换类型时重置品类与名称
      ing.categoryId = null
      ing.optionValue = null
    },
    onIngredientCategoryChange(idx) {
      const ing = this.form.ingredients[idx]
      if (!ing) return
      // 切换品类时重置名称
      ing.optionValue = null
    },
    async onIngredientSelected(idx) {
      // 可根据选择类型设定默认损耗率
      const ing = this.form.ingredients[idx]
      if (!ing || !ing.optionValue) return
      const isSemi = String(ing.optionValue).startsWith('semi-')
      const id = Number(String(ing.optionValue).split('-')[1])
      ing.lossRate = isSemi ? ((this.semiMap[id]?.lossRate || 0) * 100) : ((this.materialMap[id]?.lossRate || 0) * 100)
      // 选择名称后，补齐类型与品类：半成品 -> type=半成品品类id；原材料 -> type='material' 且设置原料品类
      if (isSemi) {
        const byMap = this.semiMap[id]?.categoryId
        const byList = (this.semis.find(s => Number(s.id) === id) || {}).categoryId
        const typeVal = (byMap !== undefined && byMap !== null) ? byMap : (byList !== undefined && byList !== null) ? byList : ing.type
        ing.type = typeVal
        ing.categoryId = null
        await this.ensureSemiDetailLoaded(id)
      } else {
        ing.type = 'material'
        const matCat = this.materialMap[id]?.categoryId
        const matListCat = (this.materials.find(m => Number(m.id) === id) || {}).categoryId
        ing.categoryId = (matCat !== undefined && matCat !== null) ? matCat : (matListCat !== undefined && matListCat !== null) ? matListCat : null
        this.$forceUpdate()
      }
    },
    async ensureSemiDetailLoaded(id) {
      try {
        const current = this.semiMap[id]
        const hasDetail = !!(current && (current.ingredients || (current.data && current.data.ingredients)))
        if (hasDetail) return
        const resp = await semiService.get(id).catch(() => null)
        const detail = resp && resp.data ? resp.data : resp
        if (detail) {
          this.$set(this.semiMap, id, detail)
        } else {
          const s = (this.semis || []).find(x => Number(x.id) === Number(id)) || {}
          this.$set(this.semiMap, id, s)
        }
        this.$forceUpdate()
      } catch (_) {}
    },
    // 类型判断与名称选项生成
    ingTypeIsMaterial(ing) { return (ing && ing.type === 'material') },
    getIngredientNameOptions(type, categoryId) {
      // 原材料：按 categoryId 过滤
      if (type === 'material') {
        if (categoryId === null || categoryId === undefined || categoryId === '') return []
        const cid = Number(categoryId)
        return this.materials.filter(m => Number(m.categoryId) === cid).map(m => ({ value: `mat-${m.id}`, label: `原材料-${m.name}` }))
      }
      // 半成品：type 为具体半成品品类 id，直接按该品类过滤半成品列表
      const semiCatId = (type === null || type === undefined) ? null : Number(type)
      if (!semiCatId) return []
      const list = this.semis.filter(s => Number(s.categoryId) === semiCatId)
      const seen = new Set()
      const opts = []
      for (const s of list) {
        const key = String(s.name||'').trim()
        if (seen.has(key)) continue
        seen.add(key)
        opts.push({ value: `semi-${s.id}`, label: `半成品-${s.name}` })
      }
      return opts
    },
    getCategoryNameById(id) { return (this.categories.find(c => c.id === id)?.name) || '' },
    findCategoryIdByNameAndType(name, type) {
      if (!name || !type) return null
      const c = (this.categories || []).find(c => c.type === type && c.name === name)
      return c ? c.id : null
    },
    submit() {
      if (this.submitting) return
      this.$refs.form.validate(async (valid) => {
        if (!valid) return
        this.submitting = true
        const payload = {
          categoryId: this.form.categoryId,
          name: this.form.name,
          price: Number(this.form.price) || 0,
          ingredients: (this.form.ingredients || []).map(i => {
            const isSemi = String(i.optionValue).startsWith('semi-')
            const id = Number(String(i.optionValue).split('-')[1])
            return { refType: isSemi ? 'semi' : 'material', refId: id, weightGram: Math.round(Number(i.weight)||0), lossRate: Number(i.lossRate)||0 }
          })
        }
        try {
          if (this.isEdit) {
            const currentIdx = this.list.findIndex(i => i.id === this.form.id)
            payload.orderIndex = currentIdx >= 0 ? currentIdx : 0
            await finishedService.update(this.form.id, payload)
            this.$message.success('编辑成功')
          } else {
            await finishedService.create(payload)
            this.$message.success('创建成功')
          }
          this.dialogVisible = false
          try { await this.loadList() } catch (e) { this.$message.error(e.message || '刷新失败') }
        } catch (e) {
          this.$message.error(e.message || '保存失败')
        } finally {
          this.submitting = false
        }
      })
    },

    // ===================== 行操作 =====================
    async remove(row) {
      try {
        await this.$confirm(`确认删除成品【${row.name}】?`, '提示', { type: 'warning' })
        await finishedService.remove(row.id)
        this.list = this.list.filter(i => i.id !== row.id)
        this.$message.success('删除成功')
      } catch (e) {
        if (e && e.message) this.$message.error(e.message)
      }
    },
    async moveUpRow(row) {
      const view = this.sortedFilteredList
      const vIdx = view.findIndex(i => i.id === row.id)
      if (vIdx <= 0) return
      const prev = view[vIdx - 1]
      if (Number(prev.categoryId) !== Number(row.categoryId)) { this.$message.warning('只能在同品类间上下移动'); return }
      const idx = this.list.findIndex(i => i.id === row.id)
      const pIdx = this.list.findIndex(i => i.id === prev.id)
      if (idx < 0 || pIdx < 0) return
      const tmp = this.list[pIdx]
      this.$set(this.list, pIdx, this.list[idx])
      this.$set(this.list, idx, tmp)
      this.list.forEach((r, i) => r._originalIndex = i)
      const items = [
        { id: this.list[pIdx].id, orderIndex: pIdx },
        { id: this.list[idx].id, orderIndex: idx }
      ]
      this.persistReorder(items)
      this.$nextTick(this.forceTableLayout)
    },
    async moveDownRow(row) {
      const view = this.sortedFilteredList
      const vIdx = view.findIndex(i => i.id === row.id)
      if (vIdx < 0 || vIdx >= view.length - 1) return
      const next = view[vIdx + 1]
      if (Number(next.categoryId) !== Number(row.categoryId)) { this.$message.warning('只能在同品类间上下移动'); return }
      const idx = this.list.findIndex(i => i.id === row.id)
      const nIdx = this.list.findIndex(i => i.id === next.id)
      if (idx < 0 || nIdx < 0) return
      const tmp = this.list[nIdx]
      this.$set(this.list, nIdx, this.list[idx])
      this.$set(this.list, idx, tmp)
      this.list.forEach((r, i) => r._originalIndex = i)
      const items = [
        { id: this.list[nIdx].id, orderIndex: nIdx },
        { id: this.list[idx].id, orderIndex: idx }
      ]
      this.persistReorder(items)
      this.$nextTick(this.forceTableLayout)
    }
  }
}
</script>

<style scoped>
.horizontal-scroll-card { overflow-x: auto; }
::v-deep .el-table__header th { background-color: #f7f7f7; }
::v-deep .el-table__header th .cell { font-weight: 600; text-align: center; }
.sort-arrows { margin-left: 6px; }
.arrow { cursor: pointer; margin: 0 2px; color: #888; }
.ingredient-block { display: flex; flex-direction: column; gap: 6px; }
 .ingredient-line { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
 .ingredient-line.single { flex-wrap: nowrap; }
.ingredient-line .el-tag { margin-right: 8px; }
::v-deep .el-tag.el-tag--info { background-color: #e5e7eb; color: #111827; }
 .field-label { color: #555; font-size: 12px; white-space: nowrap; }
 .field-value { color: #333; font-size: 12px; min-width: 64px; text-align: right; }
 .field-value.tight { min-width: 40px; text-align: left; }
 .cost-pair { display: flex; align-items: center; gap: 2px; }
</style>
