<template>
  <div class="p-4">
    <el-card shadow="never" class="horizontal-scroll-card">
      <div slot="header" class="flex items-center justify-between">
        <span class="font-medium">原材料管理</span>
      </div>

      <div class="mb-3 flex items-center justify-between">
        <div class="flex items-center space-x-2">
          <el-input v-model="query.keyword" size="small" placeholder="按名称/品牌查询" class="w-64" />
          <el-select v-model="query.categoryId" size="small" clearable placeholder="按品类筛选" class="w-48">
            <el-option v-for="c in materialCategoryOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
          <el-button size="small" icon="el-icon-search" @click="doSearch">查询</el-button>
        </div>
        <div>
          <el-button size="small" @click="downloadImportTemplate">下载模板</el-button>
          <el-button size="small" @click="batchImport">批量导入</el-button>
          <el-button size="small" @click="batchExport">批量导出</el-button>
          <el-button type="primary" size="small" icon="el-icon-plus" @click="addMaterial">新增原料</el-button>
        </div>
      </div>
      <el-table :data="pagedList" border stripe v-loading="loading" ref="materialTable" :row-class-name="rowClassName" height="560" style="min-width: 960px">
        <el-table-column label="序号" width="80">
          <template slot-scope="scope">{{ scope.$index + 1 }}</template>
        </el-table-column>
        <el-table-column label="品类" min-width="120">
          <template slot-scope="scope">
            <template v-if="scope.row.editing">
              <el-select v-model="scope.row.categoryId" placeholder="选择品类" class="w-32">
                <el-option v-for="c in materialCategoryOptions" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
            </template>
            <template v-else>
              {{ categoryName(scope.row.categoryId) || '-' }}
            </template>
          </template>
        </el-table-column>
        <el-table-column label="名称" min-width="160">
          <template slot-scope="scope">
            <template v-if="scope.row.editing">
              <el-input v-model="scope.row.name" :ref="'matName-'+scope.row.id" placeholder="输入名称" />
            </template>
            <template v-else>
              {{ scope.row.name || '-' }}
            </template>
          </template>
        </el-table-column>
        <el-table-column label="品牌型号" min-width="240">
          <template slot-scope="scope">
            <template v-if="scope.row.editing">
              <el-input v-model="scope.row.brandModel" placeholder="输入品牌/型号" />
            </template>
            <template v-else>
              {{ scope.row.brandModel || '-' }}
            </template>
          </template>
        </el-table-column>
        <el-table-column label="采购价(元)" width="140">
          <template slot-scope="scope">
            <template v-if="scope.row.editing">
              <el-input-number v-model="scope.row.purchasePrice" :min="0" :step="0.01" />
            </template>
            <template v-else>
              {{ (Number(scope.row.purchasePrice) || 0).toFixed(2) }}
            </template>
          </template>
        </el-table-column>
        <el-table-column label="重量(g)" width="140">
          <template slot-scope="scope">
            <template v-if="scope.row.editing">
              <el-input-number v-model="scope.row.weightGram" :min="1" :step="1" />
            </template>
            <template v-else>
              {{ Number(scope.row.weightGram) || 0 }}
            </template>
          </template>
        </el-table-column>
        <el-table-column label="克单价(元)" width="140">
          <template slot-scope="scope">
            {{ gramPrice(scope.row) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template slot-scope="scope">
            <el-button type="text" @click="toggleEdit(scope.row)">{{ scope.row.editing ? '完成' : '编辑' }}</el-button>
            <el-button type="text" class="text-red-500" @click="removeRow(scope.row)">删除</el-button>
            <el-button type="text" @click="moveUp(scope.row)" :disabled="isFirstInView(scope.row)">上移</el-button>
            <el-button type="text" @click="moveDown(scope.row)" :disabled="isLastInView(scope.row)">下移</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="!loading && !filteredList.length" class="py-8">
        <el-empty description="暂无数据" />
      </div>
      <div class="mt-3 flex justify-end">
        <el-pagination
          background
          :current-page="pageNum"
          :page-size="pageSize"
          :total="filteredList.length"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="onPageSizeChange"
          @current-change="onPageChange"
        />
      </div>
      <!-- 新增原料弹窗 -->
      <el-dialog
        title="新增原料"
        :visible.sync="dialogVisible"
        width="600px"
        :close-on-click-modal="false"
        @closed="onDialogClosed"
      >
        <el-form ref="addForm" :model="newMaterial" :rules="addRules" label-width="100px">
          <el-form-item label="品类" prop="categoryId">
            <el-select v-model="newMaterial.categoryId" placeholder="选择品类" class="w-64">
              <el-option v-for="c in materialCategoryOptions" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="名称" prop="name">
            <el-input v-model="newMaterial.name" ref="addNameInput" placeholder="输入名称" class="w-64" />
          </el-form-item>
          <el-form-item label="品牌型号">
            <el-input v-model="newMaterial.brandModel" placeholder="输入品牌/型号" class="w-64" />
          </el-form-item>
          <el-form-item label="采购价(元)" prop="purchasePrice">
            <el-input-number v-model="newMaterial.purchasePrice" :min="0" :step="0.01" />
          </el-form-item>
          <el-form-item label="重量(g)" prop="weightGram">
            <el-input-number v-model="newMaterial.weightGram" :min="1" :step="1" />
          </el-form-item>
        </el-form>
        <div slot="footer" class="dialog-footer">
          <el-button @click="dialogVisible=false">取消</el-button>
          <el-button type="primary" @click="submitAdd">保存</el-button>
        </div>
      </el-dialog>
      <el-dialog
        title="导入预览"
        :visible.sync="importPreviewVisible"
        width="800px"
        :close-on-click-modal="false"
      >
        <div class="mb-2 text-sm">识别到的列：{{ (importPreview.headerRaw || []).join('，') }}</div>
        <div style="max-height: 300px; overflow: auto;">
          <el-table :data="importPreview.rows || []" size="mini" border>
            <el-table-column prop="name" label="名称" min-width="140" />
            <el-table-column prop="brandModel" label="品牌型号" min-width="160" />
            <el-table-column prop="rawCategory" label="品类" min-width="120" />
            <el-table-column prop="categoryId" label="品类ID" width="100" />
            <el-table-column prop="purchasePrice" label="采购价(元)" width="120" />
            <el-table-column prop="weightGram" label="重量(g)" width="120" />
          </el-table>
        </div>
        <div v-if="importPreview.issues && importPreview.issues.length" class="mt-2 text-red-500 text-sm">
          发现问题：{{ importPreview.issues.slice(0,10).join('；') }}{{ importPreview.issues.length>10?'；…':'' }}
        </div>
        <div slot="footer" class="dialog-footer">
          <el-button @click="onPreviewCancel">取消</el-button>
          <el-button type="primary" @click="onPreviewProceed">继续导入</el-button>
        </div>
      </el-dialog>
    </el-card>
  </div>
</template>

<script>
import * as XLSX from 'xlsx'
import materialService from '@/services/materialService'
import categoryService from '@/services/categoryService'
export default {
  name: 'MaterialManagement',
  data() {
    return {
      list: [],
      loading: false,
      materialCategoryOptions: [],
      query: { keyword: '', categoryId: null },
      dragInstance: null,
      // 分页参数
      pageNum: 1,
      pageSize: 10,
      // 新增弹窗
      dialogVisible: false,
      newMaterial: {
        categoryId: null,
        name: '',
        brandModel: '',
        purchasePrice: 0,
        weightGram: 1000
      },
      addRules: {
        categoryId: [{ required: true, message: '请选择品类', trigger: 'change' }],
        name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
        purchasePrice: [{ validator: (rule, value, cb) => { const v = Number(value); if (!v || v <= 0) cb(new Error('请输入大于0的采购价')); else cb() }, trigger: 'change' }],
        weightGram: [{ validator: (rule, value, cb) => { const v = Number(value); if (!v || v <= 0) cb(new Error('请输入大于0的重量')); else cb() }, trigger: 'change' }]
      },
      importPreviewVisible: false,
      importPreview: { headerRaw: [], headerMapped: [], idx: {}, rows: [], issues: [] },
      importProceedResolver: null,
      animRowId: null,
      animDir: ''
    }
  },
  created() { this.init() },
  mounted() {},
  beforeRouteUpdate(to, from, next) { this.init(); next() },
  computed: {
    filteredList() {
      const kw = (this.query.keyword || '').trim().toLowerCase()
      const cat = this.query.categoryId
      const filtered = this.list.filter(row => {
        const matchKw = !kw || (row.name || '').toLowerCase().includes(kw) || (row.brandModel || '').toLowerCase().includes(kw)
        const matchCat = !cat || row.categoryId === cat
        return matchKw && matchCat
      })
      return filtered.slice().sort((a, b) => {
        const ao = this.categoryOrderIndex(a.categoryId)
        const bo = this.categoryOrderIndex(b.categoryId)
        if (ao !== bo) return ao - bo
        const ai = typeof a.orderIndex === 'number' ? a.orderIndex : Number.POSITIVE_INFINITY
        const bi = typeof b.orderIndex === 'number' ? b.orderIndex : Number.POSITIVE_INFINITY
        if (ai !== bi) return ai - bi
        return String(a.name || '').localeCompare(String(b.name || ''))
      })
    },
    // 分页后的数据视图
    pagedList() {
      const start = (this.pageNum - 1) * this.pageSize
      return this.filteredList.slice(start, start + this.pageSize)
    },
    // 从 localStorage 读取原料品类顺序映射（id/name -> index），用于跨页面一致排序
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
    }
  },
  watch: {
    $route() { this.init() }
  },
  methods: {
    async init() {
      await this.loadCategories()
      await this.loadMaterials()
    },
    async loadCategories() {
      try {
        const resp = await categoryService.list({ type: 'material', pageNum: 1, pageSize: 1000 })
        const rows = resp.rows || resp.data?.rows || []
        this.materialCategoryOptions = rows.map(c => ({ id: c.id, name: c.name }))
      } catch (e) {
        this.$message.error('加载品类失败')
      }
    },
    async loadMaterials() {
      this.loading = true
      try {
        const resp = await materialService.list({ pageNum: 1, pageSize: 1000 })
        const raw = resp.rows || resp.data?.rows || []
        const hasOrderField = (raw || []).some(r => r.orderIndex !== undefined || r.order !== undefined)
        const rows = hasOrderField ? raw.slice().sort((a, b) => (Number(a.orderIndex != null ? a.orderIndex : (a.order != null ? a.order : 0)) - Number(b.orderIndex != null ? b.orderIndex : (b.order != null ? b.order : 0)))) : raw
        this.list = rows.map((item, i) => ({
          id: item.id,
          categoryId: item.categoryId || null,
          name: item.name,
          brandModel: item.brandModel || '',
          purchasePrice: Number(item.purchasePrice) || 0,
          weightGram: Number(item.weightGram) || 1000,
          orderIndex: typeof item.orderIndex === 'number' ? item.orderIndex : i,
          editing: false
        }))
        
      } catch (e) {
        this.$message.error('加载原材料失败')
      } finally {
        this.loading = false
      }
    },
    rowClassName({ row }) {
      if (row.id === this.animRowId) return this.animDir === 'up' ? 'row-move-up' : (this.animDir === 'down' ? 'row-move-down' : '')
      return ''
    },
    flatten(list) {
      const out = []
      const walk = (nodes) => {
        (nodes || []).forEach(n => {
          out.push({ id: n.id, name: n.name, type: n.type })
          if (n.children && n.children.length) walk(n.children)
        })
      }
      walk(list)
      return out
    },
    categoryName(id) {
      const found = this.materialCategoryOptions.find(c => c.id === id)
      return found ? found.name : ''
    },
    gramPrice(row) {
      const w = Number(row.weightGram) || 0
      const p = Number(row.purchasePrice) || 0
      if (!w) return '0.0000'
      return (p / w).toFixed(4)
    },
    async toggleEdit(row) {
      if (row.editing) {
        if (!row.categoryId) { this.$message.warning('请选择品类'); return }
        if (!row.name || !row.name.trim()) { this.$message.warning('请输入名称'); return }
        const p = Number(row.purchasePrice)
        const w = Number(row.weightGram)
        if (!p || p <= 0) { this.$message.warning('请输入大于0的采购价'); return }
        if (!w || w <= 0) { this.$message.warning('请输入大于0的重量'); return }
        try {
          await materialService.update(row.id, { categoryId: row.categoryId, name: row.name.trim(), brandModel: row.brandModel || '', purchasePrice: p, weightGram: w, orderIndex: row.orderIndex })
          this.$message.success('保存成功')
        } catch (e) {
          this.$message.error(e.message || '保存失败')
          return
        }
        row.editing = false
        
      } else {
        row.editing = true
        this.$nextTick(() => {
          const ref = this.$refs['matName-' + row.id]
          if (ref && ref.focus) ref.focus()
        })
      }
    },
    // 打开新增原料弹窗
    addMaterial() {
      // 若存在未完成编辑，提示用户先完成当前编辑以避免冲突
      if (this.list.some(r => r.editing)) {
        this.$message.warning('请先完成当前编辑行')
        return
      }
      this.resetAddForm()
      this.dialogVisible = true
      this.$nextTick(() => {
        const ref = this.$refs.addNameInput
        if (ref && ref.focus) ref.focus()
      })
    },
    // 分页变更
    onPageChange(page) {
      this.pageNum = page
    },
    onPageSizeChange(size) {
      this.pageSize = size
      this.pageNum = 1
    },
    // 提交新增原料
    async submitAdd() {
      if (!this.$refs.addForm) return
      this.$refs.addForm.validate(async valid => {
        if (!valid) return
        try {
          await materialService.create({ categoryId: this.newMaterial.categoryId, name: this.newMaterial.name.trim(), brandModel: this.newMaterial.brandModel || '', purchasePrice: Number(this.newMaterial.purchasePrice) || 0, weightGram: Number(this.newMaterial.weightGram) || 0 })
          this.$message.success('新增成功')
          this.dialogVisible = false
          await this.loadMaterials()
        } catch (e) {
          this.$message.error(e.message || '新增失败')
        }
      })
    },
    // 重置新增表单
    resetAddForm() {
      this.newMaterial = { categoryId: null, name: '', brandModel: '', purchasePrice: 0, weightGram: 1000 }
      if (this.$refs.addForm) this.$refs.addForm.clearValidate()
    },
    // 弹窗关闭后的清理
    onDialogClosed() {
      this.resetAddForm()
    },
    doSearch() {
      // 计算属性已处理过滤，此处作为占位，可接入服务端查询
    },
    batchImport() {
      const input = document.createElement('input')
      input.type = 'file'
      input.accept = '.xlsx,.xls'
      input.onchange = async (e) => {
        const file = e.target.files && e.target.files[0]
        if (!file) return
        try {
          const buf = await file.arrayBuffer()
          const wb = XLSX.read(buf, { type: 'array' })
          const sheetName = wb.SheetNames[0]
          const ws = wb.Sheets[sheetName]
          const aoa = XLSX.utils.sheet_to_json(ws, { header: 1, blankrows: false })
          if (!aoa || !aoa.length) throw new Error('文件内容为空')
          // 自适应定位列头行：在前10行中寻找包含至少2个已知列名的行
          const tryRows = Math.min(50, aoa.length)
          let headerRowIdx = -1
          const knownSet = new Set(['序号','名称','原料名称','商品名称','name','品牌型号','brandmodel','品类id','分类id','categoryid','品类ID','分类ID','品类','类别','分类','category','采购价','采购价(元)','price','purchaseprice','重量','重量(g)','weight','weightgram','克单价','克单价(元)','gramprice'])
          for (let i = 0; i < tryRows; i++) {
            const row = aoa[i] || []
            const cnt = (row || []).reduce((s, h) => s + (knownSet.has(String(h || '').trim()) ? 1 : 0), 0)
            if (cnt >= 2) { headerRowIdx = i; break }
          }
          if (headerRowIdx < 0) throw new Error('未识别列头，请检查文件第一行是否为列名')
          const headerRaw = (aoa[headerRowIdx] || []).map(h => String(h || '').trim())
          console.log('[导入] 原始列名:', headerRaw)
          const norm = (s) => {
            const k = String(s || '').trim().toLowerCase()
            switch (k) {
              case '名称': case '原料名称': case '商品名称': case 'name': 
              case '材料名称': case '配料名称': case '原料': case '材料': return 'name'
              case '品牌型号': case 'brandmodel': case '品牌': case '型号': return 'brandModel'
              case '品类id': case '分类id': case 'categoryid': case '品类ID': case '分类ID': return 'categoryId'
              case '品类': case '类别': case '分类': case 'category': case '种类': return 'category'
              case '采购价': case '采购价(元)': case 'price': case 'purchaseprice': 
              case '单价': case '进价': case '成本价': case '价格': return 'purchasePrice'
              case '重量': case '重量(g)': case 'weight': case 'weightgram': 
              case '克重': case '净重': case '规格': return 'weightGram'
              case '序号': case 'serial': return 'serial'
              case '克单价': case '克单价(元)': case 'gramprice': return 'gramPrice'
              default: return k
            }
          }
          const header = headerRaw.map(norm)
          console.log('[导入] 映射后列名:', header)
          const idx = {}
          header.forEach((h, i) => { if (h) idx[h] = i })
          console.log('[导入] 列索引映射:', idx)
          const need = ['name', 'purchasePrice', 'weightGram']
          need.forEach(k => { if (!(k in idx)) throw new Error(`缺少列: ${k}`) })
          const outRows = []
          const previewRows = []
          const issues = []
          for (let r = headerRowIdx + 1; r < aoa.length; r++) {
            const row = aoa[r] || []
            const displayRow = r - headerRowIdx
            console.log(`[导入] 处理第${displayRow}行原始数据:`, row)
            const name = row[idx['name']]
            console.log(`[导入] 第${displayRow}行名称值:`, name, '处理后:', String(name || '').trim())
            if (!name || !String(name).trim()) { issues.push(`第${displayRow}行：名称为空`); continue }
            const brandModel = idx['brandModel'] != null ? row[idx['brandModel']] : ''
            const rawPrice = row[idx['purchasePrice']]
            let purchasePrice = Number(rawPrice || 0)
            if (!Number.isFinite(purchasePrice) || purchasePrice <= 0) {
              const s = String(rawPrice || '').trim()
              const m = s.match(/([0-9]+(?:\.[0-9]+)?)/)
              purchasePrice = m ? Number(m[1]) : 0
            }
            const rawWeight = row[idx['weightGram']]
            let weightGram = Number(rawWeight || 0)
            if (!Number.isFinite(weightGram) || weightGram <= 0) {
              const s = String(rawWeight || '').trim()
              const m = s.match(/([0-9]+(?:\.[0-9]+)?)/)
              weightGram = m ? Number(m[1]) : 0
            }
            if (!purchasePrice || purchasePrice <= 0) issues.push(`第${displayRow}行：采购价无效`)
            if (!weightGram || weightGram <= 0) issues.push(`第${displayRow}行：重量无效`)
            let categoryId = null
            let rawCategory = ''
            if (idx['categoryId'] != null) {
              const v = row[idx['categoryId']]
              categoryId = (v == null || v === '') ? null : Number(v)
              rawCategory = String(v == null ? '' : v)
            } else if (idx['category'] != null) {
              const raw = row[idx['category']]
              const val = String(raw || '').trim()
              rawCategory = val
              if (val !== '') {
                const num = Number(val)
                if (!Number.isNaN(num) && Number.isFinite(num)) {
                  const byId = (this.materialCategoryOptions || []).find(c => c.id === num)
                  if (byId) categoryId = byId.id
                }
                if (categoryId == null) {
                  const byName = (this.materialCategoryOptions || []).find(c => String(c.name) === val)
                  categoryId = byName ? byName.id : null
                }
              }
            } else {
              // 兼容：若“品类”列为空，尝试从品牌型号列中解析ID或名称
              const bm = String(brandModel || '').trim()
              if (bm) {
                rawCategory = bm
                const num = Number(bm)
                if (!Number.isNaN(num) && Number.isFinite(num)) {
                  const byId = (this.materialCategoryOptions || []).find(c => c.id === num)
                  if (byId) categoryId = byId.id
                }
                if (categoryId == null) {
                  const byName = (this.materialCategoryOptions || []).find(c => c.name === bm)
                  categoryId = byName ? byName.id : null
                }
              }
            }
            if (categoryId == null) {
              issues.push(`第${displayRow}行：品类未匹配（请在品类管理中创建或名称完全一致）`)
            } else {
              const opt = (this.materialCategoryOptions || []).find(c => c.id === categoryId)
              const expectedName = String(opt?.name || '')
              const rawName = String(rawCategory || '')
              if (rawName && expectedName && rawName !== expectedName) {
                issues.push(`第${displayRow}行：品类名称与系统不一致（ID=${categoryId} 系统=${expectedName}，导入=${rawName}）`)
              }
            }
            outRows.push({ name: String(name).trim(), brandModel: String(brandModel || ''), purchasePrice, weightGram, categoryId })
            previewRows.push({ name: String(name).trim(), brandModel: String(brandModel || ''), rawCategory, categoryId, purchasePrice, weightGram })
          }
          console.log('[导入] 有效行数:', outRows.length, '问题数:', issues.length)
          const proceed = await this.showImportPreview({ headerRaw, headerMapped: header, idx, rows: previewRows, issues })
          if (!proceed) return
          if (!outRows.length) { this.$alert((issues.slice(0,10).join('\n')) || '未检测到有效数据行', '导入预检失败', { type: 'error' }); return }
          if (issues.length) { await this.$confirm(`检测到潜在问题（不影响有效行导入）：\n${issues.slice(0,10).join('\n')}${issues.length>10?'\n...':''}\n是否继续导入有效行？`, '提示', { type: 'warning' }) }
          try {
            const missingNames = Array.from(new Set(previewRows.filter(r => r.rawCategory && !r.categoryId).map(r => String(r.rawCategory).trim()).filter(Boolean)))
            if (missingNames.length) {
              for (const n of missingNames) {
                try {
                  const resp = await categoryService.create({ name: n, type: 'material' })
                  const created = resp?.data || resp || {}
                  const id = created.id != null ? created.id : (created.data?.id)
                  if (id != null) {
                    const exists = (this.materialCategoryOptions || []).some(c => c.id === id)
                    if (!exists) this.materialCategoryOptions.push({ id, name: n })
                  }
                } catch (e) {}
              }
              try { await this.loadCategories() } catch (_) {}
              outRows.forEach((r, i) => {
                if (!r.categoryId) {
                  const raw = String(previewRows[i]?.rawCategory || '').trim()
                  const norm = (s) => String(s || '').trim().toLowerCase()
                  if (raw) {
                    const byName = (this.materialCategoryOptions || []).find(c => norm(c.name) === norm(raw))
                    if (byName) r.categoryId = byName.id
                }
                }
              })
            }
          } catch (e) {}
          const makeBlob = (variant) => {
            let header = []
            let rows = []
            if (variant === 'user_order') {
              header = ['序号','品类','名称','品牌型号','采购价(元)','重量(g)','克单价(元)']
              rows = outRows.map((r, i) => [i + 1, r.categoryId, r.name, r.brandModel, r.purchasePrice, r.weightGram, ''])
            } else if (variant === 'user_order_en_catid') {
              header = ['序号','categoryId','名称','品牌型号','采购价(元)','重量(g)','克单价(元)']
              rows = outRows.map((r, i) => [i + 1, r.categoryId, r.name, r.brandModel, r.purchasePrice, r.weightGram, ''])
            } else if (variant === 'full_en_user_order') {
              header = ['serial','categoryId','name','brandModel','purchasePrice','weightGram','gramPrice']
              rows = outRows.map((r, i) => [i + 1, r.categoryId, r.name, r.brandModel, r.purchasePrice, r.weightGram, null])
            } else if (variant === 'eng_cat_last') {
              header = ['name','brandModel','purchasePrice','weightGram','categoryId']
              rows = outRows.map(r => [r.name, r.brandModel, r.purchasePrice, r.weightGram, r.categoryId])
            } else if (variant === 'eng_cat_third') {
              header = ['name','brandModel','categoryId','purchasePrice','weightGram']
              rows = outRows.map(r => [r.name, r.brandModel, r.categoryId, r.purchasePrice, r.weightGram])
            } else if (variant === 'eng_cat_last_original') {
              header = ['name','brandModel','categoryId','purchasePrice','weightGram']
              rows = outRows.map(r => [r.name, r.brandModel, r.categoryId, r.purchasePrice, r.weightGram])
            } else if (variant === 'full_en_third') {
              header = ['name','brandModel','categoryId','purchasePrice','weightGram']
              rows = outRows.map(r => [r.name, r.brandModel, r.categoryId, r.purchasePrice, r.weightGram])
            } else if (variant === 'chi_with_catid') {
              header = ['名称','品牌型号','采购价(元)','重量(g)','categoryId']
              rows = outRows.map(r => [r.name, r.brandModel, r.purchasePrice, r.weightGram, r.categoryId])
            } else {
              header = ['名称','品牌型号','品类ID','采购价(元)','重量(g)']
              rows = outRows.map(r => [r.name, r.brandModel, r.categoryId, r.purchasePrice, r.weightGram])
            }
            const wb = XLSX.utils.book_new()
            const ws = XLSX.utils.aoa_to_sheet([header, ...rows])
            XLSX.utils.book_append_sheet(wb, ws, '原材料导入')
            const buf = XLSX.write(wb, { bookType: 'xlsx', type: 'array' })
            return new Blob([buf], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
          }
          // 优先尝试直接上传原始文件，若后端不再提示 name 为空则直接采用
          try {
            const directResp = await materialService.import(file, 'skip')
            const directData = directResp.data || directResp
            const fails = (directData.failures || []).map(f => String(f.reason || ''))
            const hasCatIdEmpty = fails.some(s => s.includes('categoryId为空'))
            const hasNameEmpty = fails.some(s => s.includes('name为空') || s.includes('名称为空'))
            const successCount = Number(directData.success || 0)
            const failedCount = Number(directData.failed || 0)
            const acceptDirect = !hasCatIdEmpty && !hasNameEmpty && (successCount > 0 || failedCount === 0)
            if (acceptDirect) {
              const data = directData
              this.$message.success(`导入完成，成功${data.success || 0}，失败${data.failed || 0}`)
              if ((data.failures || []).length) {
                const msg = (data.failures || []).slice(0, 5).map(f => `第${f.row}行：${f.reason}`).join('\n')
                this.$alert(msg, '部分失败', { type: 'warning' })
              }
              await this.loadMaterials()
              return
            }
            // 回退：使用不含克单价列的英语规范模板（避免后端列解析冲突）
            const blob = makeBlob('full_en_third')
            const wrappedFile = new File([blob], '原材料导入-规范模板.xlsx', { type: blob.type })
            const resp2 = await materialService.import(wrappedFile)
            const data2 = resp2.data || resp2
            this.$message.success(`导入完成，成功${data2.success || 0}，失败${data2.failed || 0}`)
            if ((data2.failures || []).length) {
              const msg = (data2.failures || []).slice(0, 8).map(f => `第${f.row}行：${f.reason}`).join('\n')
              this.$alert(msg, '部分失败', { type: 'warning' })
            }
            await this.loadMaterials()
            return
          } catch (ignore) {}
          const tryVariants = ['user_order_en_catid','full_en_user_order','eng_cat_last_original','full_en_third','user_order','eng_cat_last','eng_cat_third','chi_with_catid','chi_full']
          let uploadData = null
          for (let v of tryVariants) {
            const fileBlob = makeBlob(v)
            const r = await materialService.import(fileBlob, 'skip')
            const d = r.data || r
            uploadData = d
            // 成功则退出；否则继续尝试下一个变体
            if ((d.success || 0) > 0 || ((d.failed || 0) === 0)) { break }
            const fails = (d.failures || []).map(f => String(f.reason || ''))
            const hasCatIdEmpty = fails.some(s => s.includes('categoryId为空'))
            const allNameEmpty = fails.length && fails.every(s => s.includes('name为空'))
            // 若存在 categoryId 为空或全部为 name 为空，继续尝试后续变体；其他情况也继续
            // 不再提前中断，以穷尽所有兼容模板
            continue
          }
          const data = uploadData || {}
          this.$message.success(`导入完成，成功${data.success || 0}，失败${data.failed || 0}`)
          if ((data.failures || []).length) {
            const msg = (data.failures || []).slice(0, 5).map(f => `第${f.row}行：${f.reason}`).join('\n')
            this.$alert(msg, '部分失败', { type: 'warning' })
          }
          // 强力兜底：若全部失败原因为“name为空/名称为空”，直接调用创建接口逐条写入
          try {
            const fails = (data.failures || []).map(f => String(f.reason || ''))
            const allNameEmpty = fails.length && fails.every(s => s.includes('name为空') || s.includes('名称为空'))
            if (allNameEmpty && (outRows || []).length) {
              let ok = 0, bad = 0
              for (const r of outRows) {
                try {
                  if (r.name && r.categoryId && r.purchasePrice > 0 && r.weightGram > 0) {
                    await materialService.create({ categoryId: r.categoryId, name: String(r.name).trim(), brandModel: r.brandModel || '', purchasePrice: Number(r.purchasePrice) || 0, weightGram: Number(r.weightGram) || 0 })
                    ok++
                  } else { bad++ }
                } catch (_) { bad++ }
              }
              this.$message.success(`已自动改用直传接口创建，成功${ok}条，失败${bad}条`)
            }
          } catch (_) {}
          await this.loadMaterials()
        } catch (e2) {
          this.$message.error(e2.message || '导入失败')
        }
      }
      input.click()
    },
    showImportPreview(preview) {
      this.importPreview = preview || { headerRaw: [], headerMapped: [], idx: {}, rows: [], issues: [] }
      this.importPreviewVisible = true
      return new Promise(resolve => { this.importProceedResolver = resolve })
    },
    onPreviewProceed() {
      const r = this.importProceedResolver
      this.importPreviewVisible = false
      this.importProceedResolver = null
      if (r) r(true)
    },
    onPreviewCancel() {
      const r = this.importProceedResolver
      this.importPreviewVisible = false
      this.importProceedResolver = null
      if (r) r(false)
    },
    downloadImportTemplate() {
      const header = ['序号','品类','名称','品牌型号','采购价(元)','重量(g)','克单价(元)']
      const rows = [
        [1,'油蛋奶','黄油','MAT-BUTTE',38.50,200,null],
        [2,'油蛋奶','鸡蛋','MAT-EGG-C',9.50,1000,null],
        [3,'糖盐','白砂糖','MAT-SUGAR',6.00,1000,null],
        [4,'糖盐','食用盐','MAT-SALT',5.00,1000,null]
      ]
      const wb = XLSX.utils.book_new()
      const ws = XLSX.utils.aoa_to_sheet([header, ...rows])
      ws['G2'] = { t: 'n', f: 'E2/F2' }
      ws['G3'] = { t: 'n', f: 'E3/F3' }
      ws['G4'] = { t: 'n', f: 'E4/F4' }
      ws['G5'] = { t: 'n', f: 'E5/F5' }
      ws['!cols'] = [
        { wch: 8 },
        { wch: 10 },
        { wch: 14 },
        { wch: 16 },
        { wch: 12 },
        { wch: 12 },
        { wch: 12 }
      ]
      XLSX.utils.book_append_sheet(wb, ws, '原材料导入模板')
      const catHeader = ['品类ID','品类名称']
      const catRows = (this.materialCategoryOptions || []).map((c, i) => [c.id, c.name])
      const catSheet = XLSX.utils.aoa_to_sheet([catHeader, ...catRows])
      XLSX.utils.book_append_sheet(wb, catSheet, '品类参考')
      const wbout = XLSX.write(wb, { bookType: 'xlsx', type: 'array' })
      const blob = new Blob([wbout], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = '原材料导入模板.xlsx'
      document.body.appendChild(a)
      a.click()
      document.body.removeChild(a)
      URL.revokeObjectURL(url)
      this.$message.success('模板已下载')
    },
    // 批量导出：导出全部筛选结果（忽略分页）的Excel
    async batchExport() {
      try {
        const header = ['序号','品类','名称','品牌型号','采购价(元)','重量(g)','克单价(元)']
        const rows = (this.filteredList || []).map((row, idx) => [
          idx + 1,
          this.categoryName(row.categoryId) || '-',
          String(row.name || ''),
          String(row.brandModel || ''),
          (Number(row.purchasePrice) || 0),
          (Number(row.weightGram) || 0),
          Number(this.gramPrice(row))
        ])
        const wb = XLSX.utils.book_new()
        const ws = XLSX.utils.aoa_to_sheet([header, ...rows])
        XLSX.utils.book_append_sheet(wb, ws, '原材料列表')
        const wbout = XLSX.write(wb, { bookType: 'xlsx', type: 'array' })
        const blob = new Blob([wbout], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
        const url = URL.createObjectURL(blob)
        const a = document.createElement('a')
        a.href = url
        const d = new Date(); const ds = `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`
        a.download = `原材料列表-${ds}.xlsx`
        document.body.appendChild(a)
        a.click()
        document.body.removeChild(a)
        URL.revokeObjectURL(url)
        this.$message.success('导出成功')
      } catch (e) {
        this.$message.error(e.message || '导出失败')
      }
    },
    async removeRow(row) {
      try {
        await this.$confirm(`确认删除原材料【${row.name}】?`, '提示', { type: 'warning' })
        await materialService.remove(row.id)
        const index = this.list.indexOf(row)
        if (index >= 0) this.list.splice(index, 1)
        this.$message.success('已删除')
      } catch (e) {
        if (e && e.message) this.$message.error(e.message)
      }
    },
    async moveUp(row) {
      const view = this.filteredList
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
      try {
        const items = this.list.map((r, idx) => ({ id: r.id, orderIndex: idx }))
        await materialService.reorder(items)
        this.list.forEach((r, idx) => { r.orderIndex = idx })
        this.animRowId = row.id; this.animDir = 'up'; setTimeout(() => { this.animRowId = null; this.animDir = '' }, 350)
      } catch (e) {}
    },
    async moveDown(row) {
      const view = this.filteredList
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
      try {
        const items = this.list.map((r, idx) => ({ id: r.id, orderIndex: idx }))
        await materialService.reorder(items)
        this.list.forEach((r, idx) => { r.orderIndex = idx })
        this.animRowId = row.id; this.animDir = 'down'; setTimeout(() => { this.animRowId = null; this.animDir = '' }, 350)
      } catch (e) {}
    },
    isFirstInView(row) {
      const view = this.filteredList
      const idx = view.findIndex(i => i.id === row.id)
      if (idx <= 0) return true
      const prev = view[idx - 1]
      return Number(prev.categoryId) !== Number(row.categoryId)
    },
    isLastInView(row) {
      const view = this.filteredList
      const idx = view.findIndex(i => i.id === row.id)
      if (idx < 0 || idx >= view.length - 1) return true
      const next = view[idx + 1]
      return Number(next.categoryId) !== Number(row.categoryId)
    },
    // 获取品类排序索引：按树平铺后的顺序排序，未选品类的排在最后
    categoryOrderIndex(id) {
      if (id === null || id === undefined) return Number.POSITIVE_INFINITY
      const orderMap = this.materialCategoryOrderMap || {}
      // 优先使用本地持久化的顺序（id），其次使用名称映射
      let idx = orderMap['id:' + id]
      if (typeof idx !== 'number') {
        const name = this.categoryName(id)
        if (name) idx = orderMap['name:' + name]
      }
      if (typeof idx === 'number') return idx
      // 回退：使用当前加载的品类选项顺序（id 或名称）
      const byId = this.materialCategoryOptions.findIndex(c => c.id === id)
      if (byId >= 0) return byId
      const name = this.categoryName(id)
      const byName = name ? this.materialCategoryOptions.findIndex(c => c.name === name) : -1
      return byName >= 0 ? byName : Number.POSITIVE_INFINITY
    }
  }
}
</script>

<style scoped>
.horizontal-scroll-card { overflow-x: auto; }
::v-deep .el-table__header th { background-color: #f7f7f7; }
::v-deep .el-table__header th .cell { font-weight: 600; text-align: center; }
</style>

<style scoped>
@keyframes slideUpSmooth { 0% { transform: translateY(0); } 50% { transform: translateY(-6px); background-color: rgba(59,130,246,0.10); } 100% { transform: translateY(0); background-color: transparent; } }
@keyframes slideDownSmooth { 0% { transform: translateY(0); } 50% { transform: translateY(6px); background-color: rgba(59,130,246,0.10); } 100% { transform: translateY(0); background-color: transparent; } }
.el-table__row.row-move-up { animation: slideUpSmooth 300ms ease; }
.el-table__row.row-move-down { animation: slideDownSmooth 300ms ease; }
</style>
