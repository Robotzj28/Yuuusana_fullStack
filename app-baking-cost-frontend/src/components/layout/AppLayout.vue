<template>
  <div class="h-screen flex flex-col">
    <el-container class="h-screen app-container">
      <el-aside width="220px" class="text-white">
        <div class="px-4 py-3 brand-gradient">
          <!-- 左上角图标，放在中文与英文标题前（相对路径） -->
          <div class="flex items-center space-x-2">
            <img src="../../图标.jpg" alt="logo" class="w-7 h-7 rounded-sm" />
            <div>
              <div class="text-xl font-semibold">烘焙成本核算</div>
              <div class="text-xs opacity-90">Baking Cost System</div>
            </div>
          </div>
        </div>
        <el-menu :default-active="active" router class="el-menu-vertical-demo" @select="onSelect" background-color="#0f172a" text-color="#cbd5e1" active-text-color="#ffffff">
          <el-menu-item index="/home"><i class="el-icon-s-home"></i><span>首页</span></el-menu-item>
          <el-menu-item index="/category"><i class="el-icon-menu"></i><span>品类管理</span></el-menu-item>
          <el-menu-item index="/material"><i class="el-icon-s-order"></i><span>原材料管理</span></el-menu-item>
          <el-menu-item index="/semi"><i class="el-icon-s-claim"></i><span>半成品管理</span></el-menu-item>
          <el-menu-item index="/finished"><i class="el-icon-s-goods"></i><span>成品管理</span></el-menu-item>
        </el-menu>
      </el-aside>
      <el-container>
        <el-header class="flex items-center justify-start px-4">
          <div class="flex items-center space-x-2">
            <el-breadcrumb separator="/">
              <el-breadcrumb-item>首页</el-breadcrumb-item>
              <el-breadcrumb-item>{{ breadcrumb }}</el-breadcrumb-item>
            </el-breadcrumb>
          </div>
        </el-header>
        <el-main class="bg-gray-50">
          <slot />
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<script>
export default {
  name: 'AppLayout',
  data() {
    return {
      search: ''
    }
  },
  computed: {
    active() {
      return this.$route.path
    },
    breadcrumb() {
      const map = {
        '/home': '首页',
        '/category': '品类管理',
        '/material': '原材料管理',
        '/semi': '半成品管理',
        '/finished': '成品管理'
      }
      return map[this.$route.path] || '概览'
    }
  },
  methods: {
    onSelect(path) {
      if (path === this.$route.path) {
        this.$router.replace({ path, query: { _r: Date.now() } })
        return
      }
      this.$router.push(path)
    }
  }
}
</script>

<style scoped>
.el-dropdown-link {
  cursor: pointer;
}
.app-container { height: 100vh; }
</style>
