<template>
  <ErrorBoundary>
    <AppLayout>
      <router-view />
    </AppLayout>
  </ErrorBoundary>
</template>

<script>
import AppLayout from '@/components/layout/AppLayout.vue'
import ErrorBoundary from '@/components/layout/ErrorBoundary.vue'

export default {
  name: 'App',
  components: { AppLayout, ErrorBoundary }
}
</script>

<style>
/* 全局根组件样式 */
</style>