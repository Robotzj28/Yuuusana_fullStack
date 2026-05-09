<template>
  <el-card shadow="never" class="mb-4">
    <div class="flex items-center justify-between">
      <div class="flex items-center space-x-4">
        <span class="font-medium">选择核算周期</span>
        <el-radio-group v-model="localType" @change="onTypeChange" :disabled="readOnly">
          <!-- 支持四种核算类型：周期(自定义范围)/日/周/月 -->
          <el-radio label="cycle">周期核算</el-radio>
          <el-radio label="day">按日</el-radio>
          <el-radio label="week">按周</el-radio>
          <el-radio label="month">按月</el-radio>
        </el-radio-group>
      </div>
      <div>
        <!-- 日期范围选择：周期核算 -->
        <el-date-picker
          v-if="localType==='cycle'"
          v-model="localValue"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          @change="onValueChange"
          :disabled="readOnly"
        />
        <!-- 单日选择：日核算 -->
        <el-date-picker v-else-if="localType==='day'" v-model="localValue" type="date" placeholder="选择日期" @change="onValueChange" :disabled="readOnly" />
        <!-- 周选择：周核算 -->
        <el-date-picker v-else-if="localType==='week'" v-model="localValue" type="week" format="yyyy 第 WW 周" placeholder="选择周" @change="onValueChange" :disabled="readOnly" />
        <!-- 月选择：月核算 -->
        <el-date-picker v-else v-model="localValue" type="month" placeholder="选择月份" @change="onValueChange" :disabled="readOnly" />
      </div>
    </div>
  </el-card>
</template>

<script>
export default {
  name: 'PeriodSelector',
  props: {
    // periodType: 'cycle' | 'day' | 'week' | 'month'
    periodType: { type: String, default: 'day' },
    // periodValue: cycle => [Date, Date]; day/week/month => Date/String
    periodValue: { type: [String, Date, Array], default: '' },
    readOnly: { type: Boolean, default: false }
  },
  data() {
    return {
      localType: this.periodType,
      localValue: this.periodValue
    }
  },
  watch: {
    periodType(v) { this.localType = v },
    periodValue(v) { this.localValue = v }
  },
  methods: {
    onTypeChange(val) {
      // 同步类型到父组件
      this.$emit('update:periodType', val)
      // 不同类型下，校正本地值的数据结构：
      // cycle 需要 [Date, Date]；day/week/month 需要单个 Date
      if (val === 'cycle') {
        if (!Array.isArray(this.localValue)) {
          const d = this.localValue instanceof Date ? this.localValue : new Date()
          this.localValue = [d, d]
        } else {
          const [s, e] = this.localValue
          const sd = s instanceof Date ? s : new Date(s || Date.now())
          const ed = e instanceof Date ? e : sd
          this.localValue = [sd, ed]
        }
      } else {
        if (Array.isArray(this.localValue)) {
          const [s] = this.localValue
          const d = s instanceof Date ? s : new Date(s || Date.now())
          this.localValue = d
        } else if (!(this.localValue instanceof Date)) {
          this.localValue = new Date(this.localValue || Date.now())
        }
      }
      // 同步值到父组件
      this.$emit('update:periodValue', this.localValue)
    },
    onValueChange(val) { this.$emit('update:periodValue', val) }
  }
}
</script>

<style scoped>
</style>