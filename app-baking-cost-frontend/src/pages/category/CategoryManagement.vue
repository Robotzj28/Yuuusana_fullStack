<template>
  <div class="p-4">
    <el-card shadow="never">
      <div slot="header" class="flex items-center justify-between">
        <span class="font-medium">品类管理</span>
      </div>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="产品品类" name="product">
          <div class="mb-2 flex items-center justify-between">
            <el-input v-model="productKeyword" size="small" placeholder="按名称查询" class="w-64" />
            <el-button type="primary" size="small" icon="el-icon-plus" @click="addCategory('product')">新增</el-button>
          </div>
          <el-table :data="filteredProductCategories" border size="small">
            <el-table-column label="序号" width="80">
              <template slot-scope="scope">{{ scope.$index + 1 }}</template>
            </el-table-column>
            <el-table-column label="品类名称">
              <template slot-scope="scope">
                <!-- 查看状态显示纯文本，编辑状态显示输入框 -->
                <template v-if="scope.row.editing">
                  <el-input v-model="scope.row.name" :ref="'catInput-'+scope.row.id" placeholder="输入品类名称" />
                </template>
                <span v-else class="text-gray-700">{{ scope.row.name || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="280">
              <template slot-scope="scope">
                <el-button type="text" @click="toggleEdit(scope.row)">{{ scope.row.editing ? '完成' : '编辑' }}</el-button>
                <el-button type="text" class="text-red-500" @click="removeRow('product', scope.row)">删除</el-button>
                <el-button type="text" @click="moveUp('product', scope.row)" :disabled="productCategories.indexOf(scope.row)===0">上移</el-button>
                <el-button type="text" @click="moveDown('product', scope.row)" :disabled="productCategories.indexOf(scope.row)===productCategories.length-1">下移</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="原料品类" name="material">
          <div class="mb-2 flex items-center justify-between">
            <el-input v-model="materialKeyword" size="small" placeholder="按名称查询" class="w-64" />
            <el-button type="primary" size="small" icon="el-icon-plus" @click="addCategory('material')">新增</el-button>
          </div>
          <el-table :data="filteredMaterialCategories" border size="small">
            <el-table-column label="序号" width="80">
              <template slot-scope="scope">{{ scope.$index + 1 }}</template>
            </el-table-column>
            <el-table-column label="品类名称">
              <template slot-scope="scope">
                <!-- 查看状态显示纯文本，编辑状态显示输入框 -->
                <template v-if="scope.row.editing">
                  <el-input v-model="scope.row.name" :ref="'catInput-'+scope.row.id" placeholder="输入品类名称" />
                </template>
                <span v-else class="text-gray-700">{{ scope.row.name || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="280">
              <template slot-scope="scope">
                <el-button type="text" @click="toggleEdit(scope.row)">{{ scope.row.editing ? '完成' : '编辑' }}</el-button>
                <el-button type="text" class="text-red-500" @click="removeRow('material', scope.row)">删除</el-button>
                <el-button type="text" @click="moveUp('material', scope.row)" :disabled="materialCategories.indexOf(scope.row)===0">上移</el-button>
                <el-button type="text" @click="moveDown('material', scope.row)" :disabled="materialCategories.indexOf(scope.row)===materialCategories.length-1">下移</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="半成品品类" name="semi">
          <div class="mb-2 flex items-center justify-between">
            <el-input v-model="semiKeyword" size="small" placeholder="按名称查询" class="w-64" />
            <el-button type="primary" size="small" icon="el-icon-plus" @click="addCategory('semi')">新增</el-button>
          </div>
          <el-table :data="filteredSemiCategories" border size="small">
            <el-table-column label="序号" width="80">
              <template slot-scope="scope">{{ scope.$index + 1 }}</template>
            </el-table-column>
            <el-table-column label="品类名称">
              <template slot-scope="scope">
                <!-- 查看状态显示纯文本，编辑状态显示输入框 -->
                <template v-if="scope.row.editing">
                  <el-input v-model="scope.row.name" :ref="'catInput-'+scope.row.id" placeholder="输入品类名称" />
                </template>
                <span v-else class="text-gray-700">{{ scope.row.name || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="280">
              <template slot-scope="scope">
                <el-button type="text" @click="toggleEdit(scope.row)">{{ scope.row.editing ? '完成' : '编辑' }}</el-button>
                <el-button type="text" class="text-red-500" @click="removeRow('semi', scope.row)">删除</el-button>
                <el-button type="text" @click="moveUp('semi', scope.row)" :disabled="semiCategories.indexOf(scope.row)===0">上移</el-button>
                <el-button type="text" @click="moveDown('semi', scope.row)" :disabled="semiCategories.indexOf(scope.row)===semiCategories.length-1">下移</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script>
import categoryService from '@/services/categoryService'
export default {
  name: 'CategoryManagement',
  data() {
    return {
      activeTab: 'product',
      productCategories: [],
      materialCategories: [],
      semiCategories: [],
      productKeyword: '',
      materialKeyword: '',
      semiKeyword: ''
    }
  },
  computed: {
    filteredProductCategories() {
      const kw = this.productKeyword.trim().toLowerCase()
      if (!kw) return this.productCategories
      return this.productCategories.filter(c => (c.name || '').toLowerCase().includes(kw))
    },
    filteredMaterialCategories() {
      const kw = this.materialKeyword.trim().toLowerCase()
      if (!kw) return this.materialCategories
      return this.materialCategories.filter(c => (c.name || '').toLowerCase().includes(kw))
    },
    filteredSemiCategories() {
      const kw = this.semiKeyword.trim().toLowerCase()
      if (!kw) return this.semiCategories
      return this.semiCategories.filter(c => (c.name || '').toLowerCase().includes(kw))
    }
  },
  created() {
    this.loadCategories()
  },
  methods: {
    async loadCategories() {
      try {
        const resp = await categoryService.list({ pageNum: 1, pageSize: 1000 })
        const rows = resp.rows || resp.data?.rows || []
        this.productCategories = rows.filter(c => c.type === 'product').map(c => ({ id: c.id, name: c.name, editing: false }))
        this.materialCategories = rows.filter(c => c.type === 'material').map(c => ({ id: c.id, name: c.name, editing: false }))
        this.semiCategories = rows.filter(c => c.type === 'semi').map(c => ({ id: c.id, name: c.name, editing: false }))
        this.persistMaterialOrder()
      } catch (e) {
        this.$message.error('加载品类失败')
      }
    },
    addCategory(group) {
      const list = group === 'product' ? this.productCategories : (group === 'material' ? this.materialCategories : this.semiCategories)
      // 如果存在未完成的编辑，阻止新增并提示
      if (list.some(r => r.editing)) {
        this.$message.warning('请先完成当前编辑行')
        return
      }
      const id = `new-${Date.now()}`
      list.push({ id, name: '', editing: true, type: group })
      // 清空查询，确保新行可见
      if (group === 'product') this.productKeyword = ''
      else if (group === 'material') this.materialKeyword = ''
      else this.semiKeyword = ''
      // 聚焦到名称输入框
      this.$nextTick(() => {
        const ref = this.$refs['catInput-' + id]
        if (ref && ref.focus) ref.focus()
      })
      // 等保存成功后再持久化顺序，避免临时ID导致后端400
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
    toggleEdit(row) {
      if (row.editing) {
        // 完成时校验必填
        if (!row.name || !row.name.trim()) {
          this.$message.warning('请填写品类名称')
          return
        }
        const inProduct = this.productCategories.indexOf(row) >= 0
        const inMaterial = this.materialCategories.indexOf(row) >= 0
        const inSemi = this.semiCategories.indexOf(row) >= 0
        const type = row.type || (inProduct ? 'product' : (inMaterial ? 'material' : 'semi'))
        if (String(row.id).startsWith('new-')) {
          const list = inProduct ? this.productCategories : (inMaterial ? this.materialCategories : this.semiCategories)
          const orderIndex = list.length - 1
          categoryService.create({ name: row.name.trim(), type, orderIndex })
            .then(() => { this.$message.success('创建成功'); this.loadCategories() })
            .catch(e => { this.$message.error(e.message || '创建失败') })
        } else {
          const list = inProduct ? this.productCategories : (inMaterial ? this.materialCategories : this.semiCategories)
          const orderIndex = list.indexOf(row)
          categoryService.update(row.id, { name: row.name.trim(), type, orderIndex })
            .then(() => { this.$message.success('保存成功'); this.loadCategories() })
            .catch(e => { this.$message.error(e.message || '保存失败') })
        }
        row.editing = false
        if (inMaterial) this.persistMaterialOrder()
      } else {
        row.editing = true
        this.$nextTick(() => {
          const ref = this.$refs['catInput-' + row.id]
          if (ref && ref.focus) ref.focus()
        })
      }
    },
    async removeRow(group, row) {
      const list = group === 'product' ? this.productCategories : (group === 'material' ? this.materialCategories : this.semiCategories)
      const index = list.indexOf(row)
      const isNew = String(row && row.id).startsWith('new-')
      if (isNew) {
        if (index >= 0) list.splice(index, 1)
        this.$message.success('已取消未保存的新增项')
        return
      }
      try {
        await this.$confirm(`确认删除品类【${row.name}】?`, '提示', { type: 'warning' })
        await categoryService.remove(row.id)
        if (index >= 0) list.splice(index, 1)
        this.$message.success('已删除')
        this.persistCategoryOrder(group)
      } catch (e) {
        if (e && e.message) this.$message.error(e.message)
      }
    },
    moveUp(group, row) {
      const list = group === 'product' ? this.productCategories : (group === 'material' ? this.materialCategories : this.semiCategories)
      const index = list.indexOf(row)
      if (index <= 0) return
      const tmp = list[index]
      this.$set(list, index, list[index - 1])
      this.$set(list, index - 1, tmp)
      this.persistCategoryOrder(group)
    },
    moveDown(group, row) {
      const list = group === 'product' ? this.productCategories : (group === 'material' ? this.materialCategories : this.semiCategories)
      const index = list.indexOf(row)
      if (index < 0 || index >= list.length - 1) return
      const tmp = list[index]
      this.$set(list, index, list[index + 1])
      this.$set(list, index + 1, tmp)
      this.persistCategoryOrder(group)
    }
    ,
    // 通用：持久化指定分组的顺序
    async persistCategoryOrder(group) {
      let ordered = []
      if (group === 'product') {
        ordered = (this.productCategories || []).map((c, idx) => ({ categoryId: c.id, orderIndex: idx }))
      } else if (group === 'material') {
        ordered = (this.materialCategories || []).map((c, idx) => ({ categoryId: c.id, orderIndex: idx }))
      } else {
        ordered = (this.semiCategories || []).map((c, idx) => ({ categoryId: c.id, orderIndex: idx }))
      }
      ordered = ordered.filter(i => Number.isFinite(i.categoryId))
      try {
        await categoryService.order(group, ordered)
        if (group === 'material') {
          localStorage.setItem('materialCategoryOrder', JSON.stringify((this.materialCategories || []).map(c => ({ id: c.id, name: c.name }))))
        }
      } catch (e) {
        this.$message.error(e.message || '保存品类顺序失败')
      }
    },
    // 持久化原料品类顺序到后端，并同步本地缓存用于排序映射
    async persistMaterialOrder() {
      const ordered = (this.materialCategories || []).map((c, idx) => ({ categoryId: c.id, orderIndex: idx })).filter(i => Number.isFinite(i.categoryId))
      try {
        await categoryService.order('material', ordered)
        localStorage.setItem('materialCategoryOrder', JSON.stringify((this.materialCategories || []).map(c => ({ id: c.id, name: c.name }))))
      } catch (e) {
        this.$message.error(e.message || '保存原料品类顺序失败')
      }
    }
  }
}
</script>

<style scoped>
</style>
