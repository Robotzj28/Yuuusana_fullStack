<template>
  <div class="mb-4">
    <el-card shadow="always" class="overflow-hidden">
      <div class="relative h-40 md:h-52">
        <el-image :src="imgUrl" fit="cover" class="w-full h-full"></el-image>
        <div class="absolute inset-0 bg-black bg-opacity-30"></div>
        <div class="absolute left-0 bottom-0 p-4 text-white">
          <div class="text-xl font-semibold">{{ title }}</div>
          <div class="text-sm opacity-90">{{ subtitle }}</div>
        </div>
      </div>
    </el-card>
  </div>
  </template>

<script>
export default {
  name: 'ResourceBanner',
  props: {
    title: { type: String, default: '' },
    subtitle: { type: String, default: '' },
    imgUrl: { type: String, default: '' }
  }
}
</script>

<style scoped>
</style>