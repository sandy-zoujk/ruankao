/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：useWrongQuestionReview.js 功能：筛选错题与安排复习 */
import { computed, onMounted, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { chapterApi, wrongQuestionApi } from "../api";

export function useWrongQuestionReview() {
  const questions = ref([]);
  const chapters = ref([]);
  const loading = ref(false);
  const filter = ref("all");
  const shown = computed(() => {
    if (filter.value === "all") return questions.value;
    const mastered = filter.value === "mastered";
    return questions.value.filter((question) => Boolean(question.mastered) === mastered);
  });

  async function load() {
    loading.value = true;
    try {
      const [reviews, options] = await Promise.all([wrongQuestionApi.list(), chapterApi.options()]);
      questions.value = reviews.data;
      chapters.value = options.data;
    } finally {
      loading.value = false;
    }
  }

  async function review(row, mastered) {
    await wrongQuestionApi.review(row.id, mastered);
    ElMessage.success(mastered ? "已标记掌握" : "已安排 3 天后再复习");
    load();
  }

  async function remove(row) {
    await ElMessageBox.confirm(`确定删除“${row.title}”吗？`, "删除错题", {
      type: "warning",
    });
    await wrongQuestionApi.remove(row.id);
    ElMessage.success("已删除");
    load();
  }

  onMounted(load);

  return { chapters, loading, filter, shown, load, review, remove };
}
