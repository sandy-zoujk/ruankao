<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：TutorialSourcesView.vue 功能：教程来源页面 -->
<script setup>
import StudyHint from "../components/StudyHint.vue";
import ScreenPages from "../components/ScreenPages.vue";
import { useScreenRows } from "../composables/useScreenRows";
import { onMounted, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { adminTutorialApi } from "../api";
import { sanitizeHtml } from "../utils/sanitizeHtml";

const syncLabels = { NEVER: "未同步", SUCCESS: "已同步", FAILED: "同步失败" };
const versionLabels = { DRAFT: "草稿", PUBLISHED: "已发布", ARCHIVED: "已归档" };
const tableRows = useScreenRows(254);
const sources = ref([]);
const loading = ref(false);
const formVisible = ref(false);
const versionVisible = ref(false);
const previewVisible = ref(false);
const formRef = ref();
const versions = ref([]);
const preview = ref(null);
const selected = ref(null);
const blankSource = () => ({
  id: null,
  sourceName: "",
  sourceUrl: "",
  chapter: "",
  enabled: true,
});
const form = ref(blankSource());
async function load() {
  loading.value = true;
  try {
    sources.value = (await adminTutorialApi.sources()).data;
  } finally {
    loading.value = false;
  }
}

function edit(row) {
  form.value = row ? { ...row } : blankSource();
  formVisible.value = true;
}

async function save() {
  await formRef.value.validate();
  if (form.value.id) await adminTutorialApi.update(form.value.id, form.value);
  else await adminTutorialApi.create(form.value);
  ElMessage.success("来源已保存");
  formVisible.value = false;
  load();
}

async function sync(row) {
  await ElMessageBox.confirm(
    "系统将下载并清洗该公开网页，结果保存为待审核草稿。确认来源允许使用吗？",
    "同步教程",
    { type: "warning" },
  );
  loading.value = true;
  try {
    const { data } = await adminTutorialApi.sync(row.id);
    ElMessage.success(
      data.changed ? `已生成草稿，共 ${data.sectionCount} 个小节` : "网页内容没有变化",
    );
    await load();
    await showVersions(row);
  } finally {
    loading.value = false;
  }
}

async function refreshVersions() {
  versions.value = (await adminTutorialApi.versions(selected.value.id)).data;
}

async function showVersions(row) {
  selected.value = row;
  await refreshVersions();
  versionVisible.value = true;
}

async function showPreview(version) {
  preview.value = (await adminTutorialApi.preview(selected.value.id, version.id)).data;
  previewVisible.value = true;
}

async function publish(version) {
  await adminTutorialApi.publish(selected.value.id, version.id);
  ElMessage.success("教程已发布");
  await refreshVersions();
  load();
}

async function unpublish(row) {
  await ElMessageBox.confirm("下架后普通用户将无法继续查看该教程。", "确认下架", {
    type: "warning",
  });
  await adminTutorialApi.unpublish(row.id);
  ElMessage.success("教程已下架");
  load();
}

onMounted(load);
</script>
<template>
  <div class="page-actions">
    <div>
      <StudyHint as="strong" text="站内笔记可直接查看原文。外部来源须取得使用许可，审核后再发布。"
        >教程来源管理</StudyHint
      >
    </div>
    <el-button type="primary" @click="edit()">添加来源</el-button>
  </div>
  <section class="panel">
    <ScreenPages :items="sources" :size="tableRows" v-slot="{ rows }">
      <el-table
        empty-text="暂无教程来源，点击“添加来源”登记网址"
        v-loading="loading"
        element-loading-text="正在读取教程来源"
        :data="rows"
        ><el-table-column prop="sourceName" label="来源" width="150"
          ><template #default="{ row }">{{
            row.sourceUrl?.startsWith("/notes/") ? "知行软考自编" : row.sourceName
          }}</template></el-table-column
        ><el-table-column prop="chapter" label="章节" width="170" /><el-table-column
          prop="sourceUrl"
          label="网址"
          min-width="196"
          show-overflow-tooltip
          ><template #default="{ row }">
            <a
              v-if="/^(https?:\/\/|\/notes\/)/i.test(row.sourceUrl)"
              :href="row.sourceUrl"
              target="_blank"
              rel="noopener noreferrer"
              >{{ row.sourceUrl }}</a
            >
            <span v-else>{{ row.sourceUrl }}</span>
          </template></el-table-column
        ><el-table-column label="同步状态" width="110"
          ><template #default="{ row }"
            ><el-tag
              :type="
                row.syncStatus === 'SUCCESS'
                  ? 'success'
                  : row.syncStatus === 'FAILED'
                    ? 'danger'
                    : 'info'
              "
              >{{
                row.sourceUrl?.startsWith("/notes/")
                  ? "站内原文"
                  : syncLabels[row.syncStatus] || "待核对"
              }}</el-tag
            ></template
          ></el-table-column
        ><el-table-column label="版本" width="160"
          ><template #default="{ row }"
            >草稿 {{ row.draftCount }} / 已发布 {{ row.publishedCount }}</template
          ></el-table-column
        ><el-table-column label="操作" width="280"
          ><template #default="{ row }"
            ><el-button link type="primary" @click="sync(row)">同步</el-button
            ><el-button link @click="showVersions(row)">审核版本</el-button
            ><el-button link @click="edit(row)">编辑</el-button
            ><el-button v-if="row.publishedCount" link type="danger" @click="unpublish(row)"
              >下架</el-button
            ></template
          ></el-table-column
        ><el-table-column width="62" label="详情">
          <template #default="{ row }">
            <el-popover trigger="click" width="290">
              <template #reference><el-button link type="primary">查看</el-button></template>
              <p>最后同步：{{ row.lastSyncedAt || "尚未同步" }}</p>
              <p v-if="row.lastError" class="error-text">{{ row.lastError }}</p>
            </el-popover>
          </template>
        </el-table-column></el-table
      >
    </ScreenPages>
  </section>
  <el-dialog v-model="formVisible" :title="form.id ? '编辑教程来源' : '添加教程来源'" width="620px"
    ><el-form
      ref="formRef"
      :model="form"
      :rules="{
        sourceName: [{ required: true, message: '请输入来源名称' }],
        sourceUrl: [
          { required: true, message: '请输入 HTTPS 网址' },
          { pattern: /^https:\/\//i, message: '必须使用 HTTPS' },
        ],
        chapter: [{ required: true, message: '请输入归属章节' }],
      }"
      label-position="top"
      ><el-form-item label="来源名称" prop="sourceName"
        ><el-input v-model="form.sourceName" /></el-form-item
      ><el-form-item label="公开网页地址" prop="sourceUrl"
        ><el-input v-model="form.sourceUrl" placeholder="https://..." /></el-form-item
      ><el-form-item label="归属章节" prop="chapter"
        ><el-input v-model="form.chapter" placeholder="例如：项目风险管理" /></el-form-item
      ><el-form-item label="启用"><el-switch v-model="form.enabled" /></el-form-item></el-form
    ><template #footer
      ><el-button @click="formVisible = false">取消</el-button
      ><el-button type="primary" @click="save">保存</el-button></template
    ></el-dialog
  >
  <el-dialog v-model="versionVisible" title="教程版本审核" width="860px"
    ><ScreenPages :key="selected?.id" :items="versions" :size="tableRows" v-slot="{ rows }">
      <el-table empty-text="该来源暂无版本" :data="rows"
        ><el-table-column prop="title" label="标题" min-width="196" /><el-table-column
          prop="status"
          label="状态"
          width="110"
          ><template #default="{ row }">{{
            versionLabels[row.status] || "待核对"
          }}</template></el-table-column
        ><el-table-column prop="sectionCount" label="小节" width="80" /><el-table-column
          prop="fetchedAt"
          label="抓取时间"
          width="180"
        /><el-table-column label="操作" width="150"
          ><template #default="{ row }"
            ><el-button link @click="showPreview(row)">预览</el-button
            ><el-button v-if="row.status === 'DRAFT'" link type="primary" @click="publish(row)"
              >发布</el-button
            ></template
          ></el-table-column
        ></el-table
      ></ScreenPages
    ></el-dialog
  >
  <el-dialog v-model="previewVisible" :title="preview?.title || '教程预览'" width="860px">
    <template #header="{ titleId, titleClass }">
      <StudyHint as="span" :id="titleId" :class="titleClass" :text="preview?.summary">
        {{ preview?.title || "教程预览" }}
      </StudyHint>
    </template>
    <div v-if="preview">
      <ScreenPages :key="preview.id" :items="preview.sections" :size="1" v-slot="{ rows }">
        <article v-for="s in rows" :key="s.sectionKey" class="tutorial-preview">
          <h3>{{ s.title }}</h3>
          <div v-html="sanitizeHtml(s.contentHtml)"></div></article
      ></ScreenPages></div
  ></el-dialog>
</template>
