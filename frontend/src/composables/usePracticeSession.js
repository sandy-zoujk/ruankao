/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：usePracticeSession.js 功能：组卷、提交答案及成绩回看 */
import { availableQuestions, submissionFor } from "../utils/practice";
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { confirmAction } from "../utils/confirmAction";
import { practiceApi } from "../api";

export function usePracticeSession() {
  const chapters = ref([]);
  const history = ref([]);
  const stats = ref({ attemptCount: 0, questionCount: 0, accuracy: 0 });
  const setup = reactive({ chapter: "", questionCount: 10 });
  const tab = ref("practice");
  const loading = ref(false);
  const attempt = ref(null);
  const answers = ref({});
  const result = ref(null);
  const available = computed(() => availableQuestions(chapters.value, setup.chapter));

  async function loadSummary() {
    const [catalog, attempts, statistics] = await Promise.all([
      practiceApi.chapters(),
      practiceApi.history(),
      practiceApi.stats(),
    ]);
    chapters.value = catalog.data;
    history.value = attempts.data;
    stats.value = statistics.data;
  }

  async function start() {
    if (loading.value) return;
    loading.value = true;
    try {
      const { data } = await practiceApi.create(setup);
      attempt.value = data;
      result.value = null;
      answers.value = {};
    } finally {
      loading.value = false;
    }
  }

  function showResult(report) {
    result.value = report;
    attempt.value = null;
  }

  async function submit() {
    const paper = attempt.value;
    if (!paper || loading.value) return;
    const confirmed = await confirmAction(
      `已作答 ${Object.keys(answers.value).length}/${paper.questionCount} 题，确定交卷吗？`,
      "确认交卷",
    );
    if (!confirmed || loading.value || attempt.value !== paper) return;
    loading.value = true;
    try {
      const { data } = await practiceApi.submit(
        paper.id,
        submissionFor(paper.questions, answers.value),
      );
      showResult(data);
      ElMessage.success("交卷成功，错题已自动加入复盘");
      await loadSummary();
    } finally {
      loading.value = false;
    }
  }

  async function review(row) {
    const { data } = await practiceApi.detail(row.id);
    showResult(data);
    tab.value = "practice";
  }

  function reset() {
    attempt.value = null;
    result.value = null;
  }

  onMounted(loadSummary);

  return {
    chapters,
    history,
    stats,
    setup,
    tab,
    loading,
    attempt,
    answers,
    result,
    available,
    start,
    submit,
    review,
    reset,
  };
}
