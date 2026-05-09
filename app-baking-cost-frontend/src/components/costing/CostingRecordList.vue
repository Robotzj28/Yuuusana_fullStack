<template>
  <div>
    <div class="mb-4 flex items-center justify-between">
      <div class="text-lg font-semibold">核算记录</div>
      <el-button type="primary" icon="el-icon-plus" @click="$emit('createNew')">新增核算</el-button>
    </div>
    <el-card shadow="never">
      <el-tabs v-model="activeType">
        <el-tab-pane label="周期核算" name="cycle">
          <div class="grid grid-cols-3 gap-4">
            <el-card
              v-for="r in cycleList"
              :key="r.id"
              class="cursor-pointer hover:shadow"
              shadow="hover"
              @click="$emit('viewRecord', r.id)"
            >
              <div slot="header" class="flex items-center justify-between">
                <span class="font-medium">{{ renderTitle(r) }}</span>
                <div class="flex items-center space-x-2">
                  <el-tag size="small" :type="tagType(r.periodType)">{{ renderType(r.periodType) }}</el-tag>
                  <el-button type="text" size="small" @click.stop="$emit('viewRecord', r.id)">查看详情</el-button>
                  <el-button type="text" size="small" @click.stop="$emit('deleteRecord', r.id)">删除</el-button>
                </div>
              </div>
              <div class="space-y-2 text-sm">
                <div class="text-gray-700">周期：{{ renderPeriodValue(r) }}</div>
                <div class="text-gray-700">购入项：{{ r.purchasesCount != null ? r.purchasesCount : (r.purchases || []).length }}，产出项：{{ r.productionsCount != null ? r.productionsCount : (r.productions || []).length }}</div>
                <div class="text-gray-500">创建时间：{{ formatDate(r.createdAt) }}</div>
              </div>
            </el-card>
          </div>
          <div v-if="!cycleList.length" class="py-10 text-center text-gray-500">暂无记录</div>
        </el-tab-pane>
        <el-tab-pane label="日核算" name="day">
          <div class="grid grid-cols-3 gap-4">
            <el-card
              v-for="r in dayList"
              :key="r.id"
              class="cursor-pointer hover:shadow"
              shadow="hover"
              @click="$emit('viewRecord', r.id)"
            >
              <div slot="header" class="flex items-center justify-between">
                <span class="font-medium">{{ renderTitle(r) }}</span>
                <div class="flex items-center space-x-2">
                  <el-tag size="small" :type="tagType(r.periodType)">{{ renderType(r.periodType) }}</el-tag>
                  <el-button type="text" size="small" @click.stop="$emit('viewRecord', r.id)">查看详情</el-button>
                </div>
              </div>
              <div class="space-y-2 text-sm">
                <div class="text-gray-700">周期：{{ renderPeriodValue(r) }}</div>
                <div class="text-gray-700">购入项：{{ r.purchasesCount != null ? r.purchasesCount : (r.purchases || []).length }}，产出项：{{ r.productionsCount != null ? r.productionsCount : (r.productions || []).length }}</div>
                <div class="text-gray-500">创建时间：{{ formatDate(r.createdAt) }}</div>
              </div>
            </el-card>
          </div>
          <div v-if="!dayList.length" class="py-10 text-center text-gray-500">暂无记录</div>
        </el-tab-pane>

        <el-tab-pane label="周核算" name="week">
          <div class="grid grid-cols-3 gap-4">
            <el-card
              v-for="r in weekList"
              :key="r.id"
              class="cursor-pointer hover:shadow"
              shadow="hover"
              @click="$emit('viewRecord', r.id)"
            >
              <div slot="header" class="flex items-center justify-between">
                <span class="font-medium">{{ renderTitle(r) }}</span>
                <div class="flex items-center space-x-2">
                  <el-tag size="small" :type="tagType(r.periodType)">{{ renderType(r.periodType) }}</el-tag>
                  <el-button type="text" size="small" @click.stop="$emit('viewRecord', r.id)">查看详情</el-button>
                </div>
              </div>
              <div class="space-y-2 text-sm">
                <div class="text-gray-700">周期：{{ renderPeriodValue(r) }}</div>
                <div class="text-gray-700">购入项：{{ r.purchasesCount != null ? r.purchasesCount : (r.purchases || []).length }}，产出项：{{ r.productionsCount != null ? r.productionsCount : (r.productions || []).length }}</div>
                <div class="text-gray-500">创建时间：{{ formatDate(r.createdAt) }}</div>
              </div>
            </el-card>
          </div>
          <div v-if="!weekList.length" class="py-10 text-center text-gray-500">暂无记录</div>
        </el-tab-pane>

        <el-tab-pane label="月核算" name="month">
          <div class="grid grid-cols-3 gap-4">
            <el-card
              v-for="r in monthList"
              :key="r.id"
              class="cursor-pointer hover:shadow"
              shadow="hover"
              @click="$emit('viewRecord', r.id)"
            >
              <div slot="header" class="flex items-center justify-between">
                <span class="font-medium">{{ renderTitle(r) }}</span>
                <div class="flex items-center space-x-2">
                  <el-tag size="small" :type="tagType(r.periodType)">{{ renderType(r.periodType) }}</el-tag>
                  <el-button type="text" size="small" @click.stop="$emit('viewRecord', r.id)">查看详情</el-button>
                </div>
              </div>
              <div class="space-y-2 text-sm">
                <div class="text-gray-700">周期：{{ renderPeriodValue(r) }}</div>
                <div class="text-gray-700">购入项：{{ (r.purchases || []).length }}，产出项：{{ (r.productions || []).length }}</div>
                <div class="text-gray-500">创建时间：{{ formatDate(r.createdAt) }}</div>
              </div>
            </el-card>
          </div>
          <div v-if="!monthList.length" class="py-10 text-center text-gray-500">暂无记录</div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
  </template>

<script>
export default {
  name: 'CostingRecordList',
  props: {
    // 列表数据：[{ id, periodType, periodValue, purchases, productions, createdAt }]
    records: { type: Array, default: () => [] }
  },
  data() {
    return { activeType: 'cycle' }
  },
  computed: {
    // 按类型分组后的列表
    cycleList() { return (this.records || []).filter(r => r.periodType === 'cycle') },
    dayList() { return (this.records || []).filter(r => r.periodType === 'day') },
    weekList() { return (this.records || []).filter(r => r.periodType === 'week') },
    monthList() { return (this.records || []).filter(r => r.periodType === 'month') }
  },
  methods: {
    renderType(t) {
      if (t === 'cycle') return '周期核算'
      if (t === 'day') return '日核算'
      if (t === 'week') return '周核算'
      if (t === 'month') return '月核算'
      return '核算'
    },
    tagType(t) {
      if (t === 'cycle') return 'danger'
      if (t === 'day') return 'success'
      if (t === 'week') return 'warning'
      if (t === 'month') return 'info'
      return 'default'
    },
    renderTitle(r) {
      return `${this.renderType(r.periodType)} #${r.id}`
    },
    renderPeriodValue(r) {
      // 周期核算值：可能为 [Date, Date] 或 "YYYY-MM-DD ~ YYYY-MM-DD"
      if (r.periodType === 'cycle') {
        const pv = r.periodValue
        if (Array.isArray(pv)) {
          const fmt = (d) => {
            try {
              const date = d instanceof Date ? d : new Date(d)
              const y = date.getFullYear()
              const m = String(date.getMonth()+1).padStart(2,'0')
              const dd = String(date.getDate()).padStart(2,'0')
              return `${y}-${m}-${dd}`
            } catch (_) { return String(d) }
          }
          const [s, e] = pv
          return `${fmt(s)} ~ ${fmt(e)}`
        }
        const s = String(pv || '-')
        return s
      }
      return String(r.periodValue || '-')
    },
    formatDate(s) {
      if (!s) return '-'
      try {
        const d = new Date(s)
        const y = d.getFullYear()
        const m = String(d.getMonth()+1).padStart(2,'0')
        const day = String(d.getDate()).padStart(2,'0')
        const hh = String(d.getHours()).padStart(2,'0')
        const mm = String(d.getMinutes()).padStart(2,'0')
        return `${y}-${m}-${day} ${hh}:${mm}`
      } catch (e) { return String(s) }
    }
  }
}
</script>

<style scoped>
</style>
