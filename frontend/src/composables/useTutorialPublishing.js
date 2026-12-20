/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：useTutorialPublishing.js 功能：教程同步、版本预览及发布 */
import { ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { adminTutorialApi } from "../api";

export function useTutorialPublishing(loading, load) {
  const versionVisible = ref(false);
  const previewVisible = ref(false);
  const versions = ref([]);
  const preview = ref(null);
  const selected = ref(null);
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

  return {
    versionVisible,
    previewVisible,
    versions,
    preview,
    selected,
    sync,
    showVersions,
    showPreview,
    publish,
    unpublish,
  };
}
