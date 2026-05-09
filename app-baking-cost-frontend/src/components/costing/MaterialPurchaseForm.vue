<template>
  <el-card shadow="never" class="mb-4">
    <div slot="header" class="flex items-center justify-between">
      <span class="font-medium">记录原材料购入</span>
      <div class="space-x-2">
        <el-button type="primary" size="small" icon="el-icon-plus" @click="openSelector" :disabled="readOnly || !isEditing">选择原材料</el-button>
        <el-button size="small" :disabled="readOnly || !isEditing || mainSelection.length===0" icon="el-icon-delete" @click="removeSelected">移除已选</el-button>
        <el-button size="small" icon="el-icon-refresh" @click="reset" :disabled="readOnly || !isEditing">重置</el-button>
        <el-button v-if="!readOnly && isEditing" type="success" size="small" icon="el-icon-check" @click="save">保存</el-button>
        <el-button v-if="!readOnly && !isEditing" size="small" icon="el-icon-edit" @click="edit">编辑</el-button>
        <el-button size="small" icon="el-icon-download" @click="exportExcel">导出</el-button>
      </div>
    </div>

    <!-- 已选择的原材料列表，仅填写购入重量 -->
    <el-table :data="pagedSelectedMaterials" border stripe height="360" @selection-change="onMainSelectionChange" ref="mainTable">
      <el-table-column type="selection" width="60" fixed="left" :selectable="() => !readOnly && isEditing" />
      <!-- 序号 -->
      <el-table-column type="index" :index="indexMethod" label="序号" width="80" />
      <!-- 品类 -->
      <el-table-column prop="category" label="品类" />
      <!-- 名称 -->
      <el-table-column prop="name" label="名称" />
      <!-- 克单价(元) -->
      <el-table-column label="克单价(元)">
        <template slot-scope="{ row }">{{ getGramPrice(row).toFixed(4) }}</template>
      </el-table-column>
      <!-- 购入重量(g) -->
      <el-table-column label="购入重量(g)">
        <template slot-scope="{ row }">
          <template v-if="isEditing">
            <el-input-number v-model="weightMap[row.id]" :min="0" :step="10" :precision="0" @change="emitValue" :disabled="readOnly" />
          </template>
          <template v-else>
            <span>{{ displayWeight(row) }}</span>
          </template>
        </template>
      </el-table-column>
      <!-- 金额(元) = 克单价 * 购入重量 -->
      <el-table-column label="金额(元)">
        <template slot-scope="{ row }">{{ amountYuan(row).toFixed(2) }}</template>
      </el-table-column>
    </el-table>

    <div class="mt-2 flex items-center justify-end">
      <el-pagination
        layout="total, sizes, prev, pager, next"
        :total="selectedMaterials.length"
        :current-page="currentPage"
        :page-size="pageSize"
        :page-sizes="[5,10,20]"
        @current-change="p => currentPage = p"
        @size-change="s => { pageSize = s; currentPage = 1 }"
      />
    </div>

    <!-- 选择原材料弹框 -->
    <el-dialog title="选择原材料" :visible.sync="selectorVisible" width="60%" @open="syncSelectorSelection">
      <div class="mb-3 flex items-center justify-between">
        <el-input v-model="keyword" placeholder="按名称搜索原材料" size="small" style="width:280px" :disabled="readOnly" />
        <div class="text-gray-500 text-sm">已选 {{ tempSelectedIds.length }} 项</div>
      </div>
      <el-table :data="filteredMaterials" border stripe height="420" @selection-change="onSelectorChange" ref="selectorTable">
        <el-table-column type="selection" width="60" fixed="left" :selectable="() => !readOnly" />
        <el-table-column label="品类" min-width="140" fixed="left">
          <template slot-scope="{ row }">{{ getCategoryDisplay(row) }}</template>
        </el-table-column>
        <el-table-column prop="name" label="名称" min-width="180" />
        <el-table-column label="克单价(元)" width="140">
          <template slot-scope="{ row }">{{ getGramPrice(row).toFixed(4) }}</template>
        </el-table-column>
      </el-table>
      <span slot="footer" class="dialog-footer">
        <el-button @click="selectorVisible=false">取消</el-button>
        <el-button type="primary" :disabled="readOnly || tempSelectedIds.length===0" @click="confirmSelector">确定</el-button>
      </span>
    </el-dialog>
  </el-card>
</template>

<script>
import categoryService from '@/services/categoryService'
export default {
  name: 'MaterialPurchaseForm',
  props: {
    materials: { type: Array, default: () => [] },
    value: { type: Array, default: () => [] }, // [{ materialId, weightGram }]
    readOnly: { type: Boolean, default: false }
  },
  data() {
    return {
      selectorVisible: false,
      tempSelectedIds: [],
      keyword: '',
      selectedIds: [],
      weightMap: {},
      mainSelection: [],
      currentPage: 1,
      pageSize: 10,
      isEditing: true,
      materialCategories: [],
      categoryNameMap: {}
    }
  },
  created() { this.initFromValue(); this.loadCategories() },
  watch: {
    value: {
      deep: true,
      handler() { this.initFromValue() }
    }
  },
  computed: {
    // 读取原材料管理中的品类顺序映射（localStorage），与列表保持一致
    materialCategoryOrderMap() {
      const map = {}
      try {
        const raw = localStorage.getItem('materialCategoryOrder')
        const list = raw ? JSON.parse(raw) : []
        ;(list || []).forEach((c, idx) => {
          if (c && c.id !== undefined && c.id !== null) map['id:' + c.id] = idx
          if (c && c.name) map['name:' + c.name] = idx
        })
      } catch (e) {}
      return map
    },
    filteredMaterials() {
      const k = (this.keyword || '').trim().toLowerCase()
      const base = (this.materials || []).filter(m => !k || (String(m.name || '').toLowerCase().includes(k)))
      const orderMap = this.materialCategoryOrderMap || {}
      const getCatIdx = (id, name) => {
        if (id === null || id === undefined) return Number.POSITIVE_INFINITY
        let idx = orderMap['id:' + id]
        if (typeof idx !== 'number' && name) idx = orderMap['name:' + name]
        if (typeof idx === 'number') return idx
        // 回退：按名称字典序
        return Number.POSITIVE_INFINITY
      }
      return base.slice().sort((a, b) => {
        const an = String(a.category || '')
        const bn = String(b.category || '')
        const ao = getCatIdx(Number(a.categoryId), an)
        const bo = getCatIdx(Number(b.categoryId), bn)
        if (ao !== bo) return ao - bo
        const ai = typeof a.orderIndex === 'number' ? a.orderIndex : Number.POSITIVE_INFINITY
        const bi = typeof b.orderIndex === 'number' ? b.orderIndex : Number.POSITIVE_INFINITY
        if (ai !== bi) return ai - bi
        return String(a.name || '').localeCompare(String(b.name || ''))
      })
    },
    selectedMaterials() {
      const ids = this.selectedIds || []
      const base = (this.materials || []).filter(m => ids.includes(m.id))
      const orderMap = this.materialCategoryOrderMap || {}
      const getCatIdx = (id, name) => {
        if (id === null || id === undefined) return Number.POSITIVE_INFINITY
        let idx = orderMap['id:' + id]
        if (typeof idx !== 'number' && name) idx = orderMap['name:' + name]
        if (typeof idx === 'number') return idx
        return Number.POSITIVE_INFINITY
      }
      return base.slice().sort((a, b) => {
        const an = String(a.category || '')
        const bn = String(b.category || '')
        const ao = getCatIdx(Number(a.categoryId), an)
        const bo = getCatIdx(Number(b.categoryId), bn)
        if (ao !== bo) return ao - bo
        const ai = typeof a.orderIndex === 'number' ? a.orderIndex : Number.POSITIVE_INFINITY
        const bi = typeof b.orderIndex === 'number' ? b.orderIndex : Number.POSITIVE_INFINITY
        if (ai !== bi) return ai - bi
        return String(a.name || '').localeCompare(String(b.name || ''))
      })
    },
    pageOffset() { return (this.currentPage - 1) * this.pageSize },
    pagedSelectedMaterials() {
      const start = this.pageOffset
      return this.selectedMaterials.slice(start, start + this.pageSize)
    }
  },
  methods: {
    async loadCategories() {
      try {
        const resp = await categoryService.list({ type: 'material', pageNum: 1, pageSize: 1000 })
        const rows = resp.rows || resp.data?.rows || []
        this.materialCategories = rows.map(c => ({ id: c.id, name: c.name }))
        const map = {}
        for (const c of this.materialCategories) map[Number(c.id)] = c.name
        this.categoryNameMap = map
      } catch (e) { this.materialCategories = []; this.categoryNameMap = {} }
    },
    indexMethod(index) { return this.pageOffset + index + 1 },
    initFromValue() {
      const selected = this.value || []
      this.selectedIds = selected.map(s => s.materialId)
      const map = {}
      for (const s of selected) map[s.materialId] = s.weightGram
      this.weightMap = map
      this.tempSelectedIds = [...this.selectedIds]
    },
    openSelector() {
      if (this.readOnly || !this.isEditing) return
      this.selectorVisible = true
      this.keyword = ''
      this.tempSelectedIds = [...this.selectedIds]
      this.$nextTick(() => this.syncSelectorSelection())
    },
    syncSelectorSelection() {
      const table = this.$refs.selectorTable
      if (!table) return
      table.clearSelection()
      for (const row of this.filteredMaterials) {
        if (this.tempSelectedIds.includes(row.id)) table.toggleRowSelection(row, true)
      }
    },
    onSelectorChange(val) {
      this.tempSelectedIds = val.map(v => v.id)
    },
    onMainSelectionChange(val) { this.mainSelection = val },
    confirmSelector() {
      if (this.readOnly) return
      this.selectedIds = [...this.tempSelectedIds]
      // 清理已移除项的重量
      const map = {}
      for (const id of this.selectedIds) map[id] = Number(this.weightMap[id]) || 0
      this.weightMap = map
      this.selectorVisible = false
      this.emitValue()
    },
    removeSelected() {
      if (this.readOnly || !this.isEditing) return
      const removeIds = (this.mainSelection || []).map(r => r.id)
      if (!removeIds.length) return
      this.selectedIds = this.selectedIds.filter(id => !removeIds.includes(id))
      for (const id of removeIds) delete this.weightMap[id]
      this.emitValue()
      this.$message.success('已移除选中原材料')
      this.mainSelection = []
      const t = this.$refs.mainTable; if (t) t.clearSelection()
    },
    emitValue() {
      const out = []
      for (const id of this.selectedIds) {
        out.push({ materialId: id, weightGram: Number(this.weightMap[id]) || 0 })
      }
      this.$emit('input', out)
    },
    reset() {
      if (this.readOnly || !this.isEditing) return
      this.keyword = ''
      this.selectedIds = []
      this.weightMap = {}
      this.emitValue()
      this.selectorVisible = false
    },
    save() {
      if (this.readOnly) return
      this.isEditing = false
      this.$message.success('已保存购入数据')
    },
    edit() {
      if (this.readOnly) return
      this.isEditing = true
    },
    getGramPrice(row) {
      const price = Number(row.purchasePrice || row.price) || 0
      const wg = Number(row.weightGram) || 0
      if (wg <= 0) return 0
      return price / wg
    },
    getCategoryDisplay(row) {
      if (!row) return ''
      if (row.category) return String(row.category)
      const cid = Number(row.categoryId)
      return this.categoryNameMap[cid] || ''
    },
    displayWeight(row) {
      return Number(this.weightMap[row.id]) || 0
    },
    amountYuan(row) {
      const gramPrice = this.getGramPrice(row)
      const grams = Number(this.weightMap[row.id]) || 0
      return gramPrice * grams
    },
    exportExcel() {
        const headers = ['序号','品类','名称','克单价(元)','购入重量(g)','金额(元)']
        const rows = (this.selectedMaterials || []).map((row, idx) => {
          const gramPrice = this.getGramPrice(row)
          const grams = Number(this.weightMap[row.id]) || 0
          const amount = gramPrice * grams
          return [
            this.indexMethod(idx),
          String(this.getCategoryDisplay(row) || ''),
          String(row.name || ''),
          gramPrice.toFixed(4),
          grams,
          amount.toFixed(2)
          ]
        })
      const tableHtml = `<!DOCTYPE html><html><head><meta charset="UTF-8"></head><body><table border="1">${
        '<tr>' + headers.map(h => `<th>${h}</th>`).join('') + '</tr>' +
        rows.map(r => '<tr>' + r.map(c => `<td>${c}</td>`).join('') + '</tr>').join('')
      }</table></body></html>`
      const blob = new Blob([tableHtml], { type: 'application/vnd.ms-excel' })
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = `购入原材料_${new Date().toISOString().slice(0,10)}.xls`
      document.body.appendChild(a)
      a.click()
      document.body.removeChild(a)
      URL.revokeObjectURL(url)
    }
  }
}
</script>

<style scoped>
</style>