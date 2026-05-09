<template>
  <div>
    <slot v-if="!error" />
    <div v-else class="p-6">
      <el-alert title="页面渲染出现问题" type="error" description="请刷新页面或联系管理员。" show-icon></el-alert>
      <pre class="mt-3 text-xs bg-gray-100 p-3 rounded">{{ errorInfo }}</pre>
    </div>
  </div>
</template>

<script>
export default {
  name: 'ErrorBoundary',
  data() {
    return { error: null, errorInfo: '' }
  },
  errorCaptured(err, vm, info) {
    this.error = err
    this.errorInfo = info
    return false
  }
}
</script>

<style scoped>
</style>