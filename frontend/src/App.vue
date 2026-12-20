<!-- 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：App.vue 功能：应用布局与会话 -->
<script setup>
import { clearSession, getToken, readProfile, saveProfile } from "./utils/session";
import { computed, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import software from "../software.json";
import AppSidebar from "./components/AppSidebar.vue";
import AppHeader from "./components/AppHeader.vue";
import PasswordDialog from "./components/PasswordDialog.vue";
import AboutSystem from "./components/AboutSystem.vue";
import "./styles/layout.css";
import { authApi } from "./api";
const route = useRoute();
const router = useRouter();
const pageTitle = computed(() => route.meta.title || software.shortName);
const currentUser = ref(readProfile());
const username = computed(() => currentUser.value.username || "备考用户");
const isAdmin = computed(() => currentUser.value.role === "ADMIN");
const roleLabel = computed(
  () => currentUser.value.roleLabel || (isAdmin.value ? "管理员" : "普通用户"),
);
const permissionSummary = computed(
  () => currentUser.value.permissionSummary || (isAdmin.value ? "全部权限" : "学习权限"),
);
const aboutVisible = ref(false);
const passwordVisible = ref(false);
function returnToLogin() {
  clearSession();
  router.replace("/login");
}
async function refreshProfile() {
  const token = getToken();
  if (!token) return;
  const { data } = await authApi.me();
  if (token !== getToken()) return;
  currentUser.value = data;
  saveProfile(data);
}

async function logout() {
  try {
    await authApi.logout();
  } catch (_) {
    /* 本地仍需退出 */
  }
  returnToLogin();
}

watch(
  () => route.path,
  () => {
    if (!route.meta.public) refreshProfile().catch(() => {});
  },
  { immediate: true },
);
</script>
<template>
  <router-view v-if="route.meta.public" />
  <div v-else class="app-shell">
    <AppSidebar :admin="isAdmin" @about="aboutVisible = true" />
    <div class="workspace">
      <AppHeader
        :title="pageTitle"
        :username="username"
        :role="roleLabel"
        :permissions="permissionSummary"
        @password="passwordVisible = true"
        @logout="logout"
      />
      <main class="main-content"><router-view /></main>
    </div>
    <PasswordDialog v-model="passwordVisible" @changed="returnToLogin" />
    <el-dialog v-model="aboutVisible" title="关于系统" width="680px" append-to-body>
      <AboutSystem />
      <template #footer>
        <el-button
          @click="
            aboutVisible = false;
            router.push('/about');
          "
          >独立查看</el-button
        >
        <el-button type="primary" @click="aboutVisible = false">关闭</el-button>
      </template></el-dialog
    >
  </div>
</template>
