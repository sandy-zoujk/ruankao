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
