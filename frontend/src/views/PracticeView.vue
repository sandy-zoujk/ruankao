<script setup>
import PracticePaper from "../components/PracticePaper.vue";
import { availableQuestions, submissionFor } from "../utils/practice";
import StudyHint from "../components/StudyHint.vue";
import ScreenPages from "../components/ScreenPages.vue";
import { useScreenRows } from "../composables/useScreenRows";
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { practiceApi } from "../api";

const historyRows = useScreenRows(368);

const chapters = ref([]);
const history = ref([]);
const stats = ref({ attemptCount: 0, questionCount: 0, accuracy: 0 });
const setup = reactive({ chapter: "", questionCount: 10 });
const tab = ref("practice");
const loading = ref(false);
const attempt = ref(null);
const answers = ref({});
const result = ref(null);
const available = computed(() =>
  availableQuestions(chapters.value, setup.chapter),
);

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
  if (loading.value) return;
  const confirmed = await ElMessageBox.confirm(
    `已作答 ${Object.keys(answers.value).length}/${attempt.value.questionCount} 题，确定交卷吗？`,
    "确认交卷",
    { type: "warning" },
  ).catch(() => false);
  if (!confirmed) return;
  loading.value = true;
  try {
    const { data } = await practiceApi.submit(
      attempt.value.id,
      submissionFor(attempt.value.questions, answers.value),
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
</script>

<template>
  <el-tabs v-model="tab">
    <el-tab-pane label="开始练习" name="practice">
      <section v-if="!attempt && !result" class="panel practice-setup">
        <StudyHint as="h2" text="选择章节与题量，交卷后统一查看得分和解析。"
          >选择练习章节</StudyHint
        >
        <el-form label-position="top" style="max-width: 520px">
          <el-form-item label="章节"
            ><el-select
              v-model="setup.chapter"
              clearable
              placeholder="全部章节"
              style="width: 100%"
              ><el-option
                v-for="{ chapter, questionCount } in chapters"
                :key="chapter"
                :label="`${chapter}（${questionCount}题）`"
                :value="chapter" /></el-select
          ></el-form-item>
          <el-form-item label="题量"
            ><el-input-number
              v-model="setup.questionCount"
              :min="1"
              :max="100"
            /><span class="form-tip"
              >当前可用 {{ available }} 题</span
            ></el-form-item
          >
          <el-button
            type="primary"
            :loading="loading"
            :disabled="available < setup.questionCount"
            @click="start"
            >{{ setup.chapter ? '开始本章练习' : '开始综合练习' }}</el-button
          >
        </el-form>
      </section>
      <div v-else-if="attempt" v-loading="loading" element-loading-text="正在读取练习结果">
        <div class="page-actions">
          <div>
            <StudyHint as="strong" text="完成后统一交卷，未作答按错误处理。"
              >本次共 {{ attempt.questionCount }} 题</StudyHint
            >
          </div>
          <el-button type="primary" @click="submit">交卷</el-button>
        </div>
        <PracticePaper
          :key="attempt.id"
          :paper="attempt"
          v-model:selections="answers"
        />
      </div>
      <div v-else-if="result">
        <section class="panel result-summary">
          <strong>{{ result.score }} 分</strong
          ><span
            >答对 {{ result.correctCount }}/{{ result.questionCount }} 题</span
          ><el-button @click="reset">再练一次</el-button>
        </section>
        <PracticePaper :key="result.id" :paper="result" reviewing />
      </div>
    </el-tab-pane>
    <el-tab-pane label="成绩记录" name="history">
      <div class="stats-grid">
        <article class="panel stat-card">
          <span>练习次数</span><strong>{{ stats.attemptCount }}</strong>
        </article>
        <article class="panel stat-card">
          <span>累计答题</span><strong>{{ stats.questionCount }}</strong>
        </article>
        <article class="panel stat-card">
          <span>累计正确率</span><strong>{{ stats.accuracy }}%</strong>
        </article>
      </div>
      <section class="panel">
        <ScreenPages :items="history" :size="historyRows" v-slot="{ rows }">
          <el-table empty-text="尚未交卷，完成一次练习后可查看成绩" :data="rows"
            ><el-table-column
              prop="submittedAt"
              label="交卷时间"
              min-width="180"
            /><el-table-column prop="chapter" label="章节"
              ><template #default="{ row }">{{
                row.chapter || "全部章节"
              }}</template></el-table-column
            ><el-table-column label="成绩"
              ><template #default="{ row }"
                >{{ row.score }} 分（{{ row.correctCount }}/{{
                  row.questionCount
                }}）</template
              ></el-table-column
            ><el-table-column width="100"
              ><template #default="{ row }"
                ><el-button link type="primary" @click="review(row)"
                  >查看答题解析</el-button
                ></template
              ></el-table-column
            ></el-table
          >
        </ScreenPages>
      </section>
    </el-tab-pane>
  </el-tabs>
</template>
