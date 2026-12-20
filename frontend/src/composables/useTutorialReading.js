/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：useTutorialReading.js 功能：定位未读小节与维护个人阅读进度 */
import { computed, onMounted, ref } from "vue";
import { ElMessage } from "element-plus";
import { tutorialApi } from "../api";

export function useTutorialReading() {
  const sectionIndex = ref(0);
  const tutorials = ref([]);
  const detail = ref(null);
  const summary = ref({
    sectionCount: 0,
    completedCount: 0,
    progress: 0,
    chapters: [],
  });
  const chapter = ref("");
  const loading = ref(false);
  const currentSection = computed(() => detail.value?.sections[sectionIndex.value]);
  const chapters = computed(() => [
    ...new Set(summary.value.chapters.map(({ chapter }) => chapter)),
  ]);
  async function load() {
    loading.value = true;
    try {
      const [list, progress] = await Promise.all([
        tutorialApi.list(chapter.value),
        tutorialApi.progress(),
      ]);
      tutorials.value = list.data;
      summary.value = progress.data;
    } finally {
      loading.value = false;
    }
  }

  async function openTutorial({ sourceId }) {
    loading.value = true;
    try {
      detail.value = (await tutorialApi.detail(sourceId)).data;
      resumeReading(detail.value.sections);
    } finally {
      loading.value = false;
    }
  }

  function resumeReading(sections) {
    const firstUnread = sections.findIndex((section) => !section.completed);
    sectionIndex.value = Math.max(0, firstUnread);
  }

  async function complete(section, value) {
    await tutorialApi.setCompleted(detail.value.source.id, section.sectionKey, value);
    section.completed = value;
    ElMessage.success(value ? "小节已完成" : "已取消完成");
    await load();
  }

  onMounted(load);

  return {
    sectionIndex,
    tutorials,
    detail,
    summary,
    chapter,
    loading,
    currentSection,
    chapters,
    load,
    openTutorial,
    complete,
  };
}
