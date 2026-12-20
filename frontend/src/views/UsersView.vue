<!-- 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：UsersView.vue 功能：用户管理页面 -->
<script setup>
import PageSkeleton from "../components/PageSkeleton.vue";
import EmptyState from "../components/EmptyState.vue";
import StudyHint from "../components/StudyHint.vue";
import { usePagedList } from "../composables/usePagedList";
import { ref } from "vue";
import { ElMessage } from "element-plus";
import { confirmAction } from "../utils/confirmAction";
import { adminUserApi } from "../api";

const keyword = ref("");
const enabled = ref(null);
const role = ref(null);

const {
  items: users,
  total,
  loading,
  currentPage,
  pageSize,
  reload,
  search,
} = usePagedList(
  ({ page, size }) =>
    adminUserApi.list({
      page,
      size,
      keyword: keyword.value.trim() || undefined,
      enabled: enabled.value ?? undefined,
      role: role.value || undefined,
    }),
  344,
);

function resetFilters() {
  keyword.value = "";
  enabled.value = null;
  role.value = null;
  search();
}

async function updateStatus(row) {
  const nextEnabled = !row.enabled;
  const action = nextEnabled ? "启用" : "停用";
  const confirmed = await confirmAction(
    `确定${action}账号“${row.username}”吗？${nextEnabled ? "" : "停用后该用户现有登录将立即失效。"}`,
    `${action}账号`,
    nextEnabled ? "info" : "warning",
  );
  if (!confirmed) return;
  await adminUserApi.updateStatus(row.id, nextEnabled);
  ElMessage.success(`账号已${action}`);
  await reload();
}

async function updateRole(row) {
  const nextRole = row.role === "ADMIN" ? "USER" : "ADMIN";
  const label = nextRole === "ADMIN" ? "管理员" : "普通用户";
  const confirmed = await confirmAction(
    `确定将“${row.username}”设置为${label}吗？该账号需要重新登录。`,
    "修改用户角色",
  );
  if (!confirmed) return;
  await adminUserApi.updateRole(row.id, nextRole);
  ElMessage.success(`已设置为${label}`);
  await reload();
}
</script>

<template>
  <div>
    <div class="page-actions">
      <div>
        <StudyHint as="strong" text="管理员可分配角色和管理账号状态，变更后该账号需要重新登录。"
          >用户权限管理</StudyHint
        >
      </div>
    </div>

    <div class="panel user-filter">
      <el-input
        v-model="keyword"
        clearable
        placeholder="搜索用户名或昵称"
        style="width: 260px"
        @keyup.enter="search"
      />
      <el-select
        v-model="enabled"
        placeholder="全部状态"
        clearable
        style="width: 150px"
        @change="search"
      >
        <el-option label="已启用" :value="true" />
        <el-option label="已停用" :value="false" />
      </el-select>
      <el-select
        v-model="role"
        placeholder="全部角色"
        clearable
        style="width: 150px"
        @change="search"
      >
        <el-option label="管理员" value="ADMIN" />
        <el-option label="普通用户" value="USER" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
    </div>

    <PageSkeleton v-if="loading" label="正在读取账号列表" /><el-table
      v-show="!loading"
      :data="users"
      class="panel user-table"
      ><template #empty
        ><EmptyState
          message="没有符合条件的账号，请调整筛选条件"
          action="重置筛选"
          @proceed="resetFilters"
      /></template>
      <el-table-column prop="username" label="用户名" min-width="160" />
      <el-table-column prop="nickname" label="昵称" min-width="150" />
      <el-table-column label="角色" width="145">
        <template #default="{ row }">
          <el-tag :type="row.role === 'ADMIN' ? 'primary' : 'info'" effect="plain">
            {{ row.role === "ADMIN" ? "管理员" : "普通用户" }}
          </el-tag>
          <el-tag v-if="row.defaultAdmin" type="info" effect="plain" style="margin-left: 8px"
            >默认</el-tag
          >
        </template>
      </el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <span :class="['status-dot', row.enabled ? 'enabled' : 'disabled']"></span>
          {{ row.enabled ? "已启用" : "已停用" }}
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="注册时间" min-width="180"
        ><template #default="{ row }">{{
          String(row.createdAt || "—")
            .replace("T", " ")
            .slice(0, 19)
        }}</template></el-table-column
      >
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" :disabled="row.defaultAdmin" @click="updateRole(row)">{{
            row.role === "ADMIN" ? "设为普通用户" : "设为管理员"
          }}</el-button>
          <el-button
            link
            :type="row.enabled ? 'danger' : 'primary'"
            :disabled="row.defaultAdmin"
            @click="updateStatus(row)"
            >{{ row.enabled ? "停用" : "启用" }}</el-button
          >
        </template>
      </el-table-column>
    </el-table>
    <el-pagination
      v-model:current-page="currentPage"
      :page-size="pageSize"
      :total="total"
      layout="total, prev, pager, next"
    />
  </div>
</template>
