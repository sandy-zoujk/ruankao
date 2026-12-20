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
    <div class="user-box">
      <strong>{{ username }}</strong
      ><span :title="permissions">{{ role }}</span>
      <button type="button" @click="$emit('password')">修改密码</button>
      <button type="button" @click="$emit('logout')">退出</button>
    </div>
  </header>
</template>
