<template>
  <div class="page-container">
    <div class="flex items-center justify-between mb-4">
      <div class="section-title">半成品管理</div>
      <div class="space-x-2">
        <el-input v-model="keyword" placeholder="查询名称" clearable size="small" style="width:240px" @input="onSearch" />
        <el-select v-model="selectedCategoryId" clearable placeholder="筛选品类" size="small" style="width:200px" @change="resetPaginationAndLayout">
          <el-option v-for="c in semiCategories" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <el-button type="primary" icon="el-icon-plus" @click="openCreate">新增半成品</el-button>
        <el-button icon="el-icon-refresh" @click="loadList">刷新</el-button>
        <el-button type="success" icon="el-icon-download" @click="exportSelected" :disabled="!filteredList.length">批量导出</el-button>
      </div>
    </div>

    <el-card class="card-shadow horizontal-scroll-card">
      <el-table ref="semiTable" :data="pagedList" stripe border v-loading="loading" height="560" style="min-width: 960px">
        <el-table-column type="index" label="序号" width="60" fixed="left" />
        <el-table-column label="品类" min-width="100" fixed="left">
          <template slot-scope="{ row }">{{ getSemiCategoryName(row.categoryId) || '-' }}</template>
        </el-table-column>
        <el-table-column prop="name" label="名称" min-width="120" fixed="left" />
        <el-table-column label="元/克" width="100" fixed="left">
          <template slot-scope="{ row }">{{ (Number(row.costPerGram || 0)).toFixed(4) }}</template>
        </el-table-column>

        <!-- 分组列：配料N，参考截图表头样式 -->
        <el-table-column v-for="(col, idx) in maxIngredientColumns" :key="idx" :label="`配料${idx+1}`" align="center">
          <el-table-column label="名称" min-width="120">
            <template slot-scope="{ row }">{{ getIngredientLabel((row.ingredients || [])[idx]) || '-' }}</template>
          </el-table-column>
          <el-table-column label="成本(元)" width="90">
            <template slot-scope="{ row }">{{ computeIngredientCost((row.ingredients || [])[idx]) | currency }}</template>
          </el-table-column>
          <el-table-column label="重量(g)" width="90">
            <template slot-scope="{ row }">{{ ((row.ingredients || [])[idx]?.weight) || 0 }}</template>
          </el-table-column>
          <el-table-column label="损耗率" width="100">
            <template slot-scope="{ row }">{{ formatPercent(((row.ingredients || [])[idx]?.lossRate) || 0) }}</template>
          </el-table-column>
        </el-table-column>

        <el-table-column label="操作" width="200" fixed="right">
          <template slot-scope="{ row, $index }">
            <el-button type="text" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button type="text" size="small" style="color:#ef4444" @click="remove(row)">删除</el-button>
            <el-button type="text" size="small" @click="moveUp(row)" :disabled="isFirstInView(row)">上移</el-button>
            <el-button type="text" size="small" @click="moveDown(row)" :disabled="isLastInView(row)">下移</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <div class="mt-3 flex justify-end">
      <el-pagination
        background
        layout="total, sizes, prev, pager, next"
        :total="filteredList.length"
        :page-size="pageSize"
        :current-page="currentPage"
        :page-sizes="[10,20,50]"
        @size-change="handleSizeChange"
        @current-change="handlePageChange"
      />
    </div>

    <el-dialog :title="dialogTitle" :visible.sync="dialogVisible" width="1040px">
      <el-form :model="form" :rules="rules" ref="form" label-width="120px">
        <el-form-item label="品类" prop="categoryId">
          <el-select v-model="form.categoryId" filterable placeholder="选择半成品品类" style="width:280px">
            <el-option v-for="c in semiCategories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="名称" prop="name"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="元/克">
          <el-input :value="computedFormGramPriceDisplay" disabled />
        </el-form-item>
        <el-form-item label="配料">
          <div class="space-y-3">
            <div v-for="(ing, idx) in form.ingredients" :key="idx" class="ingredient-block">
              <div class="ingredient-line single">
                <el-tag size="small" type="info">配料{{ idx + 1 }}</el-tag>
                <span class="field-label">类型</span>
                <el-select v-model="ing.type" placeholder="选择类型" style="width:140px" @change="onIngredientTypeChange(idx)">
                  <el-option label="原材料" value="material" />
                  <el-option label="半成品" value="semi" />
                </el-select>
                <template v-if="ing.type === 'material'">
                  <span class="field-label">品类</span>
                  <el-select v-model="ing.materialCategoryId" filterable placeholder="选择原料品类" style="width:160px" @change="onIngredientCategoryChange(idx)">
                    <el-option v-for="c in materialCategories" :key="c.id" :label="c.name" :value="c.id" />
                  </el-select>
                  <span class="field-label">名称</span>
                  <el-select v-model="ing.optionValue" filterable placeholder="选择原材料" style="width:220px" @change="onIngredientSelected(idx)">
                    <el-option v-for="opt in getIngredientNameOptions('material', ing.materialCategoryId)" :key="opt.value" :label="opt.label" :value="opt.value" />
                  </el-select>
                </template>
                <template v-else>
                  <span class="field-label">品类</span>
                  <el-select v-model="ing.semiCategoryId" filterable placeholder="选择半成品品类" style="width:160px" @change="onIngredientCategoryChange(idx)">
                    <el-option v-for="c in semiCategories" :key="c.id" :label="c.name" :value="c.id" />
                  </el-select>
                  <span class="field-label">名称</span>
                  <el-select v-model="ing.optionValue" filterable placeholder="选择半成品" style="width:220px" @change="onIngredientSelected(idx)">
                    <el-option v-for="opt in getIngredientNameOptions('semi', ing.semiCategoryId)" :key="opt.value" :label="opt.label" :value="opt.value" />
                  </el-select>
                </template>
                <span class="field-label ml-1">重量(g)</span>
                <el-input-number v-model="ing.weight" :min="0" :step="1" :precision="0" :controls="false" style="width:90px" />
                <span class="field-label ml-1">损耗率(%)</span>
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
        <el-button type="primary" @click="submit">确 定</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import { round4 } from '@/utils/cost'
import semiService from '@/services/semiService'
import materialService from '@/services/materialService'
import categoryService from '@/services/categoryService'
import * as XLSX from 'xlsx'
export default {
  name: 'SemiFinishedManagement',
  data() {
    return {
      materials: [],
      materialMap: {},
      materialCategories: [],
      materialCategoryMap: {},
      materialCategoryNameToId: {},
      semis: [],
      semiMap: {},
      semiCategories: [],
      semiCategoryMap: {},
      list: [],
      loading: false,
      dialogVisible: false,
      isEdit: false,
      keyword: '',
      multipleSelection: [],
      selectedCategoryId: null,
      currentPage: 1,
      pageSize: 10,
      form: { id: null, categoryId: null, name: '', ingredients: [] },
      rules: {
        name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
        categoryId: [{ required: true, message: '请选择品类', trigger: 'change' }]
      }
    }
  },
  created() { this.loadList() },
  computed: {
    dialogTitle() { return this.isEdit ? '编辑半成品' : '新增半成品' },
    maxIngredientColumns() {
      const max = this.list.reduce((m, r) => Math.max(m, (r.ingredients || []).length), 0)
      return Array.from({ length: max })
    },
    // 根据「品类管理」中的半成品品类顺序，生成 id -> 顺序索引的映射
    semiCategoryOrderMap() {
      const map = {}
      ;(this.semiCategories || []).forEach((c, idx) => { map[c.id] = idx })
      return map
    },
    filteredList() {
      const kw = (this.keyword || '').trim().toLowerCase()
      const selectedId = this.selectedCategoryId
      return this.list.filter(item => {
        const matchKeyword = !kw || (item.name || '').toLowerCase().includes(kw)
        const matchCategory = !selectedId || item.categoryId === selectedId
        return matchKeyword && matchCategory
      })
    },
    sortedFilteredList() {
      const rows = [...this.filteredList]
      rows.sort((a, b) => {
        const ao = (this.semiCategoryOrderMap[a.categoryId] !== undefined) ? this.semiCategoryOrderMap[a.categoryId] : Number.MAX_SAFE_INTEGER
        const bo = (this.semiCategoryOrderMap[b.categoryId] !== undefined) ? this.semiCategoryOrderMap[b.categoryId] : Number.MAX_SAFE_INTEGER
        if (ao !== bo) return ao - bo
        return ((a._originalIndex || 0) - (b._originalIndex || 0))
      })
      return rows
    },
    pagedList() {
      const start = (this.currentPage - 1) * this.pageSize
      return this.sortedFilteredList.slice(start, start + this.pageSize)
    },
    computedFormTotalCost() {
      return this.computeSemiTotalCost(this.form.ingredients)
    },
    computedFormGramPrice() {
      return this.computeSemiGramPrice(this.form.ingredients)
    },
    computedFormGramPriceDisplay() {
      return (Number(this.computedFormGramPrice || 0)).toFixed(4)
    }
  },
  watch: {
    // 当最大配料列数变化时，重新布局表格，避免表头与内容错位
    maxIngredientColumns() {
      this.$nextTick(() => { const t = this.$refs.semiTable; if (t && t.doLayout) t.doLayout() })
    },
    keyword() { this.resetPaginationAndLayout() },
    selectedCategoryId() { this.resetPaginationAndLayout() }
  },
  filters: {
    currency(n) { return (n || 0).toFixed(2) }
  },
  methods: {
    resetPaginationAndLayout() {
      this.currentPage = 1
      this.$nextTick(() => { const t = this.$refs.semiTable; if (t && t.doLayout) t.doLayout() })
    },
    formatPercent(v) {
      const n = Number(v) || 0
      return `${n.toFixed(2)}%`
    },
    getMaterialName(id) {
      return this.materialMap[id]?.name || ''
    },
    getMaterialsByCategory(catId) {
      if (catId === null || catId === undefined || catId === '') return []
      const target = Number(catId)
      return this.materials.filter(m => Number(m.categoryId) === target)
    },
    getSemiCategoryName(id) {
      return this.semiCategoryMap[id]?.name || ''
    },
    getIngredientLabel(ing) {
      if (!ing) return ''
      const v = String(ing.optionValue || '')
      if (v.startsWith('semi-')) {
        const id = Number(v.split('-')[1])
        return (this.semiMap[id]?.name) || ((this.semis || []).find(s => Number(s.id) === id)?.name) || ''
      }
      const mid = ing.materialId ? Number(ing.materialId) : (v.startsWith('mat-') ? Number(v.split('-')[1]) : null)
      if (!mid) return ''
      return this.getMaterialName(mid) || ''
    },
    getIngredientNameOptions(type, categoryId) {
      if (type === 'semi') {
        const rows = (categoryId ? this.semis.filter(s => Number(s.categoryId) === Number(categoryId)) : this.semis)
        return rows.map(s => ({ value: `semi-${s.id}`, label: `半成品-${s.name}` }))
      }
      const mats = this.getMaterialsByCategory(categoryId)
      return mats.map(m => ({ value: `mat-${m.id}`, label: `原材料-${m.name}` }))
    },
    onIngredientTypeChange(idx) {
      const ing = this.form.ingredients[idx]
      if (!ing) return
      ing.optionValue = null
      ing.materialId = null
      ing.materialCategoryId = null
      ing.semiCategoryId = null
    },
    onIngredientCategoryChange(idx) {
      const ing = this.form.ingredients[idx]
      if (!ing) return
      ing.optionValue = null
      ing.materialId = null
    },
    async onIngredientSelected(idx) {
      const ing = this.form.ingredients[idx]
      if (!ing) return
      const v = String(ing.optionValue || '')
      if (v.startsWith('mat-')) {
        ing.materialId = Number(v.split('-')[1])
        this.$forceUpdate()
        return
      }
      if (v.startsWith('semi-')) {
        const sid = Number(v.split('-')[1])
        await this.ensureSemiDetailLoaded(sid)
        this.$forceUpdate()
      }
    },
    gramPrice(id) {
      const m = this.materialMap[id]
      if (!m) return 0
      const price = Number(m.purchasePrice || m.price) || 0
      let wg = Number(m.weightGram) || 0
      if (wg === 100 && price > 0) wg = 1000
      if (wg <= 0) return 0
      return price / wg
    },
    gramPriceOfSemi(id) {
      const s = this.semiMap[id]
      if (!s) return 0
      const ings = (s.ingredients || (s.data && s.data.ingredients) || [])
      let semiEffTotal = 0
      let totalDirect = 0
      for (const i of ings) {
        const w = Number(i.weightGram) || Number(i.weight) || 0
        const r = (Number(i.lossRate) || 0) / 100
        if (r >= 1) continue
        const eff = w / (1 - r)
        semiEffTotal += eff
        const gp = this.gramPrice(Number(i.materialId))
        totalDirect += gp * eff
      }
      const indirect = Number(s.indirectCost || (s.data && s.data.indirectCost)) || 0
      const lossRate = ((Number(s.lossRate || (s.data && s.data.lossRate)) || 0) / 100)
      const lossCost = (totalDirect + indirect) * lossRate
      const total = totalDirect + indirect + lossCost
      if (semiEffTotal > 0) return total / semiEffTotal
      return 0
    },
    computeIngredientCost(ing) {
      if (!ing) return 0
      let gp = 0
      if (String(ing.optionValue || '').startsWith('semi-')) {
        const id = Number(String(ing.optionValue).split('-')[1])
        gp = this.gramPriceOfSemi(id)
      } else if (ing.materialId || String(ing.optionValue || '').startsWith('mat-')) {
        const id = ing.materialId ? Number(ing.materialId) : Number(String(ing.optionValue).split('-')[1])
        gp = this.gramPrice(id)
      } else {
        return 0
      }
      const r = (Number(ing.lossRate) || 0) / 100
      const w = Number(ing.weight) || 0
      if (r >= 1) return 0
      const eff = w / (1 - r)
      return round4(gp * eff)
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
      } catch (_) {}
    },
    computeSemiTotalCost(ingredients) {
      let costSum = 0
      for (const ing of ingredients || []) {
        costSum += this.computeIngredientCost(ing)
      }
      return round4(costSum)
    },
    computeEffGrams(ingredients) {
      let grams = 0
      for (const ing of ingredients || []) {
        const r = (Number(ing.lossRate) || 0) / 100
        const w = Number(ing.weight) || 0
        if (r >= 1) continue
        grams += w / (1 - r)
      }
      return round4(grams)
    },
    computeSemiGramPrice(ingredients) {
      const total = this.computeSemiTotalCost(ingredients)
      const eff = this.computeEffGrams(ingredients)
      if (!eff) return 0
      return round4(total / eff)
    },
    async loadList() {
      this.loading = true
      try {
        const [matsResp, semiResp, matCatsResp, semiCatsResp] = await Promise.all([
          materialService.list({ pageNum: 1, pageSize: 1000 }),
          semiService.list({ pageNum: 1, pageSize: 1000 }),
          categoryService.list({ type: 'material', pageNum: 1, pageSize: 1000 }),
          categoryService.list({ type: 'semi', pageNum: 1, pageSize: 1000 })
        ])
        const mats = matsResp.rows || matsResp.data?.rows || []
        let semiBase = semiResp.rows || semiResp.data?.rows || []
        const matCats = matCatsResp.rows || matCatsResp.data?.rows || []
        const semiCats = semiCatsResp.rows || semiCatsResp.data?.rows || []

        this.materials = mats
        const matCatIdToName = {}; for (const c of matCats) matCatIdToName[Number(c.id)] = c.name
        this.materialMap = {}
        for (const m of mats) {
          const cid = Number(m.categoryId)
          this.materialMap[m.id] = {
            id: m.id,
            name: m.name,
            purchasePrice: Number(m.purchasePrice) || 0,
            weightGram: Number(m.weightGram) || 0,
            categoryId: cid,
            category: matCatIdToName[cid] || ''
          }
        }
        this.materialCategories = matCats.map(c => ({ id: c.id, name: c.name }))
        this.materialCategoryMap = {}; for (const c of this.materialCategories) this.materialCategoryMap[c.id] = c
        this.materialCategoryNameToId = {}; for (const c of this.materialCategories) this.materialCategoryNameToId[c.name] = c.id
        this.semiCategories = semiCats.map(c => ({ id: c.id, name: c.name }))
        this.semiCategoryMap = {}; for (const c of this.semiCategories) this.semiCategoryMap[c.id] = c
        this.semis = semiBase.map(s => ({ id: s.id, name: s.name, categoryId: s.categoryId }))

        const norm = v => String(v || '').trim().toLowerCase()
        const uniq = new Map()
        for (const s of semiBase) {
          const key = `${Number(s.categoryId) || 0}|${norm(s.name)}`
          const oi = (typeof s.orderIndex === 'number') ? s.orderIndex : Number.MAX_SAFE_INTEGER
          const ex = uniq.get(key)
          if (!ex || oi < ex.oi) uniq.set(key, { r: s, oi })
        }
        semiBase = Array.from(uniq.values()).map(v => v.r)

        const details = await Promise.all(semiBase.map(s => semiService.get(s.id).catch(() => s)))
        const list = []
        this.semiMap = {}
        for (let i = 0; i < semiBase.length; i++) {
          const s = semiBase[i]
          const detail = details[i]
          const ingList = (detail?.data?.ingredients || detail?.ingredients || [])
          const ingredients = ingList.map(b => ({
            type: 'material',
            optionValue: `mat-${b.materialId}`,
            materialId: b.materialId,
            materialCategoryId: this.materialCategoryNameToId[this.materialMap[b.materialId]?.category] || null,
            weight: Number(b.weightGram) || 0,
            lossRate: Number(b.lossRate) || 0
          }))
          const costTotal = this.computeSemiTotalCost(ingredients)
          const costPerGram = this.computeSemiGramPrice(ingredients)
          const oi = (typeof s.orderIndex === 'number') ? s.orderIndex : (list.length)
          list.push({ id: s.id, categoryId: s.categoryId || null, name: s.name, ingredients, costTotal, costPerGram, _originalIndex: oi })
          this.semiMap[s.id] = detail && detail.data ? detail.data : detail
        }
        this.list = list
      } catch (e) {
        this.$message.error(e.message)
      } finally {
        this.loading = false
      }
    },
    onSearch() { this.resetPaginationAndLayout() },
    handleSelectionChange(val) { this.multipleSelection = val },
    openCreate() {
      this.isEdit = false
      this.form = { id: null, categoryId: null, name: '', ingredients: [] }
      this.dialogVisible = true
    },
    openEdit(row) {
      this.isEdit = true
      this.form = {
        id: row.id,
        categoryId: row.categoryId || null,
        name: row.name,
        ingredients: (row.ingredients || []).map(i => ({ type: 'material', optionValue: `mat-${i.materialId}`, materialId: i.materialId, materialCategoryId: i.materialCategoryId || (this.materialCategoryNameToId[this.materialMap[i.materialId]?.category] || null), weight: i.weight, lossRate: i.lossRate }))
      }
      this.dialogVisible = true
    },
    addIngredient() {
      this.form.ingredients.push({ type: 'material', optionValue: null, materialCategoryId: null, semiCategoryId: null, materialId: null, weight: 0, lossRate: 0 })
    },
    removeIngredient(idx) {
      this.form.ingredients.splice(idx, 1)
    },
    async submit() {
      this.$refs.form.validate(async (valid) => {
        if (!valid) return
        const payload = {
          categoryId: this.form.categoryId,
          name: this.form.name,
          ingredients: []
        }
        for (const i of (this.form.ingredients || [])) {
          if (!i) continue
          const w = Math.round(Number(i.weight) || 0)
          const lr = Number(i.lossRate) || 0
          if (w <= 0) continue
          const isSemi = String(i.optionValue || '').startsWith('semi-')
          if (!isSemi) {
            const mid = i.materialId ? Number(i.materialId) : (String(i.optionValue || '').startsWith('mat-') ? Number(String(i.optionValue).split('-')[1]) : null)
            if (mid) payload.ingredients.push({ materialId: mid, weightGram: w, lossRate: lr })
            continue
          }
          const sid = Number(String(i.optionValue).split('-')[1])
          let s = this.semiMap[sid]
          if (!s) {
            try { const d = await semiService.get(sid); s = d && d.data ? d.data : d } catch (_) {}
          }
          const bom = (s && (s.ingredients || []) ) || []
          let effTotal = 0
          const effList = []
          for (const bi of bom) {
            const bw = Number(bi.weightGram) || Number(bi.weight) || 0
            const br = (Number(bi.lossRate) || 0) / 100
            if (br >= 1) { effList.push({ bi, eff: 0 }); continue }
            const eff = bw / (1 - br)
            effTotal += eff
            effList.push({ bi, eff })
          }
          const effSelected = w / (1 - (lr / 100))
          for (const { bi, eff } of effList) {
            if (!eff || effTotal <= 0) continue
            const portionEff = effSelected * (eff / effTotal)
            const br = (Number(bi.lossRate) || 0) / 100
            const rawGram = portionEff * (1 - br)
            const mid = Number(bi.materialId)
            if (!mid || rawGram <= 0) continue
            payload.ingredients.push({ materialId: mid, weightGram: Math.round(rawGram), lossRate: Number(bi.lossRate) || 0 })
          }
        }
        const merged = {}
        for (const x of payload.ingredients) {
          const k = String(x.materialId)
          if (!merged[k]) merged[k] = { materialId: x.materialId, weightGram: 0, lossRate: x.lossRate }
          merged[k].weightGram = Math.round((merged[k].weightGram || 0) + (x.weightGram || 0))
        }
        payload.ingredients = Object.values(merged)
        try {
          if (this.isEdit) {
            await semiService.update(this.form.id, payload)
            const costTotal = this.computeSemiTotalCost(this.form.ingredients)
            const costPerGram = this.computeSemiGramPrice(this.form.ingredients)
            const idx = this.list.findIndex(i => i.id === this.form.id)
            if (idx >= 0) this.$set(this.list, idx, { id: this.form.id, categoryId: this.form.categoryId, name: this.form.name, ingredients: this.form.ingredients, costTotal, costPerGram })
            this.$message.success('编辑成功')
          } else {
            await semiService.create(payload)
            const costTotal = this.computeSemiTotalCost(this.form.ingredients)
            const costPerGram = this.computeSemiGramPrice(this.form.ingredients)
            const newId = Date.now()
            this.list.unshift({ id: newId, categoryId: this.form.categoryId, name: this.form.name, ingredients: this.form.ingredients, costTotal, costPerGram })
            this.$message.success('创建成功')
          }
          this.dialogVisible = false
          this.$nextTick(() => { const t = this.$refs.semiTable; if (t && t.doLayout) t.doLayout() })
        } catch (e) {
          this.$message.error(e.message || '保存失败')
        }
      })
    },
    async remove(row) {
      try {
        await this.$confirm(`确认删除半成品【${row.name}】?`, '提示', { type: 'warning' })
        await semiService.remove(row.id)
        this.list = this.list.filter(i => i.id !== row.id)
        this.$message.success('删除成功')
      } catch (e) {
        if (e && e.message) this.$message.error(e.message)
      }
    },
    isFirstInView(row) {
      const view = this.sortedFilteredList
      const idx = view.findIndex(i => i.id === row.id)
      if (idx <= 0) return true
      const prev = view[idx - 1]
      return Number(prev.categoryId) !== Number(row.categoryId)
    },
    isLastInView(row) {
      const view = this.sortedFilteredList
      const idx = view.findIndex(i => i.id === row.id)
      if (idx < 0 || idx >= view.length - 1) return true
      const next = view[idx + 1]
      return Number(next.categoryId) !== Number(row.categoryId)
    },
    async moveUp(row) {
      const view = this.sortedFilteredList
      const vIdx = view.findIndex(i => i.id === row.id)
      if (vIdx <= 0) return
      const prev = view[vIdx - 1]
      if (Number(prev.categoryId) !== Number(row.categoryId)) { this.$message.warning('只能在同品类间上下移动'); return }
      const a = this.list.findIndex(i => i.id === row.id)
      const b = this.list.findIndex(i => i.id === prev.id)
      if (a < 0 || b < 0) return
      const tmp = this.list[b]
      this.$set(this.list, b, this.list[a])
      this.$set(this.list, a, tmp)
      this.list.forEach((r, idx) => r._originalIndex = idx)
      const items = [
        { id: this.list[b].id, orderIndex: b },
        { id: this.list[a].id, orderIndex: a }
      ]
      try { await semiService.reorder(items) } catch (e) {}
      this.$nextTick(() => { const t = this.$refs.semiTable; if (t && t.doLayout) t.doLayout() })
    },
    async moveDown(row) {
      const view = this.sortedFilteredList
      const vIdx = view.findIndex(i => i.id === row.id)
      if (vIdx < 0 || vIdx >= view.length - 1) return
      const next = view[vIdx + 1]
      if (Number(next.categoryId) !== Number(row.categoryId)) { this.$message.warning('只能在同品类间上下移动'); return }
      const a = this.list.findIndex(i => i.id === row.id)
      const b = this.list.findIndex(i => i.id === next.id)
      if (a < 0 || b < 0) return
      const tmp = this.list[b]
      this.$set(this.list, b, this.list[a])
      this.$set(this.list, a, tmp)
      this.list.forEach((r, idx) => r._originalIndex = idx)
      const items = [
        { id: this.list[b].id, orderIndex: b },
        { id: this.list[a].id, orderIndex: a }
      ]
      try { await semiService.reorder(items) } catch (e) {}
      this.$nextTick(() => { const t = this.$refs.semiTable; if (t && t.doLayout) t.doLayout() })
    },
    async exportSelected() {
      try {
        const rows = this.filteredList.length ? this.filteredList : this.list
        let maxIng = rows.reduce((m, r) => Math.max(m, (r.ingredients || []).length), 0)
        const makeTh = (text, attrs='') => `<th ${attrs}>${text}</th>`
        const makeTd = (text, attrs='') => `<td ${attrs}>${text}</td>`
        const borderStyle = 'style="border:1px solid #000; text-align:center; vertical-align:middle;"'
        let html = '<!DOCTYPE html><html><head><meta charset="UTF-8"></head><body>'
        html += '<table border="1" style="border-collapse:collapse">'
        html += '<tr>'
        const mainCols = ['序号','品类','名称','元/克']
        for (const h of mainCols) html += makeTh(h, `${borderStyle} rowspan="2"`)
        for (let i = 1; i <= maxIng; i++) html += makeTh(`配料${i}`, `${borderStyle} colspan="4"`)
        html += '</tr>'
        html += '<tr>'
        for (let i = 1; i <= maxIng; i++) {
          html += makeTh('名称', borderStyle)
          html += makeTh('成本(元)', borderStyle)
          html += makeTh('重量(g)', borderStyle)
          html += makeTh('损耗率(%)', borderStyle)
        }
        html += '</tr>'
        let idx = 1
        for (const r of rows) {
          html += '<tr>'
          html += makeTd(idx++, borderStyle)
          html += makeTd(this.getSemiCategoryName(r.categoryId) || '-', borderStyle)
          html += makeTd(r.name || '', borderStyle)
          html += makeTd((Number(r.costPerGram || 0)).toFixed(4), borderStyle)
          for (let i = 0; i < maxIng; i++) {
            const ing = (r.ingredients || [])[i]
            if (!ing) { html += makeTd('', borderStyle) + makeTd('', borderStyle) + makeTd('', borderStyle) + makeTd('', borderStyle); continue }
            const isSemi = String((ing && ing.optionValue) || '').startsWith('semi-')
            const name = isSemi ? (this.semiMap[Number(String(ing.optionValue).split('-')[1])]?.name || '') : (this.getMaterialName(ing.materialId) || '')
            const cost = this.computeIngredientCost(ing) || 0
            const weight = Number(ing.weight) || 0
            const loss = Number(ing.lossRate) || 0
            html += makeTd(name, borderStyle)
            html += makeTd(cost.toFixed(2), borderStyle)
            html += makeTd(weight.toString(), borderStyle)
            html += makeTd(loss.toString(), borderStyle)
          }
          html += '</tr>'
        }
        html += '</table></body></html>'
        const blob = new Blob([html], { type: 'application/vnd.ms-excel' })
        const url = URL.createObjectURL(blob)
        const a = document.createElement('a')
        a.href = url
        const d = new Date(); const ds = `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`
        a.download = `半成品列表-${ds}.xls`
        document.body.appendChild(a)
        a.click()
        document.body.removeChild(a)
        URL.revokeObjectURL(url)
        this.$message.success('导出成功')
      } catch (e) {
        this.$message.error(e.message || '导出失败')
      }
    },
    handlePageChange(page) { this.currentPage = page },
    handleSizeChange(size) { this.pageSize = size; this.currentPage = 1 }
  }
}
</script>

<style scoped>
.horizontal-scroll-card { overflow-x: auto; }
/* 表头对齐与背景，参考截图风格 */
::v-deep .el-table__header th { background-color: #f7f7f7; }
::v-deep .el-table__header th .cell { font-weight: 600; text-align: center; }
/* 弹框内配料字段标签样式 */
.ingredient-row { display: flex; align-items: center; gap: 6px; }
.field-label { color: #555; font-size: 12px; white-space: nowrap; }
.field-value { color: #333; font-size: 12px; min-width: 64px; text-align: right; }
/* 两行布局 */
.ingredient-block { display: flex; flex-direction: column; gap: 6px; }
.ingredient-line { display: flex; align-items: center; gap: 6px; flex-wrap: nowrap; }
.cost-pair { display: flex; align-items: center; gap: 2px; }
.field-value.tight { min-width: 40px; text-align: left; }
</style>
