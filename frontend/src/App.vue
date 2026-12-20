<script setup>
import {
  clearSession,
  getToken,
  readProfile,
  saveProfile,
} from "./utils/session";
import { computed, onMounted, reactive, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import AppSidebar from "./components/AppSidebar.vue";
import AppHeader from "./components/AppHeader.vue";
import PasswordDialog from "./components/PasswordDialog.vue";
import software from "../software.json";
import "./styles/layout.css";
import { authApi, softwareApi } from "./api";
const route = useRoute();
const router = useRouter();
const pageTitle = computed(() => route.meta.title || "软考进阶台");
const currentUser = ref(readProfile());
const username = computed(() => currentUser.value.username || "备考用户");
const isAdmin = computed(() => currentUser.value.role === "ADMIN");
const roleLabel = computed(
  () => currentUser.value.roleLabel || (isAdmin.value ? "管理员" : "普通用户"),
);
const permissionSummary = computed(
  () =>
    currentUser.value.permissionSummary ||
    (isAdmin.value ? "全部权限" : "学习权限"),
);
const softwareInfo = reactive({ ...software });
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

async function refreshSoftwareInfo() {
  const response = await softwareApi.info();
  Object.assign(softwareInfo, response.data);
}

async function logout() {
  try {
    await authApi.logout();
  } catch (_) {
    /* 本地仍需退出 */
  }
  returnToLogin();
}
onMounted(() => {
  refreshSoftwareInfo().catch(() => {});
});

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
    <el-dialog
      v-model="aboutVisible"
      title="关于系统"
      width="520px"
      append-to-body
    >
      <div class="about-software">
        <div class="about-mark">软</div>
        <div>
          <h2>{{ softwareInfo.name }}</h2>
          <el-tag effect="plain">{{ softwareInfo.version }}</el-tag>
        </div>
      </div>
      <el-descriptions :column="1" border>
        <el-descriptions-item label="主要用途">{{
          softwareInfo.purpose
        }}</el-descriptions-item>
        <el-descriptions-item label="开发者">{{
          softwareInfo.developer
        }}</el-descriptions-item>
        <el-descriptions-item label="版权声明">{{
          softwareInfo.copyright
        }}</el-descriptions-item>
      </el-descriptions>
      <template #footer
        ><el-button type="primary" @click="aboutVisible = false"
          >关闭</el-button
        ></template
      >
    </el-dialog>
  </div>
</template>
