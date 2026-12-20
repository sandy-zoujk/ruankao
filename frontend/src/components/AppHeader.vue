<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：AppHeader.vue 功能：页面标题和账号操作 -->
<script setup>
defineProps({
  title: String,
  username: String,
  role: String,
  permissions: String,
});
defineEmits(["password", "logout"]);
</script>
<template>
  <header class="topbar">
    <h1>{{ title }}</h1>
    <el-dropdown trigger="click" placement="bottom-end">
      <button type="button" class="user-box" aria-label="账号菜单">
        <span class="avatar">{{ username.slice(0, 1).toUpperCase() }}</span
        >{{ username }}
        <svg width="16" height="16" viewBox="0 0 16 16" aria-hidden="true">
          <path
            d="m4 6 4 4 4-4"
            fill="none"
            stroke="currentColor"
            stroke-width="1.6"
          />
        </svg>
      </button>
      <template #dropdown
        ><el-dropdown-menu>
          <el-dropdown-item disabled :title="permissions">{{
            role
          }}</el-dropdown-item>
          <el-dropdown-item divided @click="$emit('password')"
            >修改密码</el-dropdown-item
          >
          <el-dropdown-item @click="$emit('logout')">退出登录</el-dropdown-item>
        </el-dropdown-menu></template
      >
    </el-dropdown>
  </header>
</template>
