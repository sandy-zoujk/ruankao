/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：useTutorialPublishing.js 功能：教程同步、版本预览及发布 */
import { useLatestQuery } from "./useLatestQuery";
import { ref } from "vue";
import { ElMessage } from "element-plus";
import { confirmAction } from "../utils/confirmAction";
import { adminTutorialApi } from "../api";

export function useTutorialPublishing(loading, load) {
  const versionVisible = ref(false);
  const previewVisible = ref(false);
  const versions = ref([]);
  const preview = ref(null);
  const selected = ref(null);
  async function sync(row) {
    const confirmed = await confirmAction(
      "系统将下载并清洗该公开网页，结果保存为待审核草稿。确认来源允许使用吗？",
      "同步教程",
    );
    if (!confirmed) return;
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

  const { run: refreshVersions } = useLatestQuery(
    (source) => adminTutorialApi.versions(source.id),
    ({ data }, source, openDialog) => {
      selected.value = source;
      versions.value = data;
      if (openDialog) versionVisible.value = true;
    },
  );

  function showVersions(source) {
    return refreshVersions(source, true);
  }

  const { run: loadPreview } = useLatestQuery(
    (source, version) => adminTutorialApi.preview(source.id, version.id),
    ({ data }, source) => {
      if (selected.value !== source || !versionVisible.value) return;
      preview.value = data;
      previewVisible.value = true;
    },
  );

  function showPreview(version) {
    return loadPreview(selected.value, version);
  }

  async function publish(version) {
    const source = selected.value;
    await adminTutorialApi.publish(source.id, version.id);
    ElMessage.success("教程已发布");
    if (source === selected.value && versionVisible.value) await refreshVersions(source, false);
    await load();
  }

  async function unpublish(row) {
    const confirmed = await confirmAction("下架后普通用户将无法继续查看该教程。", "确认下架");
    if (!confirmed) return;
    await adminTutorialApi.unpublish(row.id);
    ElMessage.success("教程已下架");
    await load();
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
