/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：useWrongQuestionReview.js 功能：筛选错题与安排复习 */
import { useLatestQuery } from "./useLatestQuery";
import { computed, onMounted, ref } from "vue";
import { ElMessage } from "element-plus";
import { confirmAction } from "../utils/confirmAction";
import { chapterApi, wrongQuestionApi } from "../api";

export function useWrongQuestionReview() {
  const questions = ref([]);
  const chapters = ref([]);
  const filter = ref("all");
  const shown = computed(() => {
    if (filter.value === "all") return questions.value;
    const mastered = filter.value === "mastered";
    return questions.value.filter((question) => Boolean(question.mastered) === mastered);
  });

  const { loading, run: load } = useLatestQuery(
    () => Promise.all([wrongQuestionApi.list(), chapterApi.options()]),
    ([reviews, options]) => {
      questions.value = reviews.data;
      chapters.value = options.data;
    },
  );

  async function review(row, mastered) {
    await wrongQuestionApi.review(row.id, mastered);
    ElMessage.success(mastered ? "已标记掌握" : "已安排 3 天后再复习");
    await load();
  }

  async function remove(row) {
    const confirmed = await confirmAction(`确定删除“${row.title}”吗？`, "删除错题");
    if (!confirmed) return;
    await wrongQuestionApi.remove(row.id);
    ElMessage.success("已删除");
    await load();
  }

  onMounted(load);

  return { chapters, loading, filter, shown, load, review, remove };
}
