<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：PracticeView.vue 功能：章节练习页面 -->
<script setup>
import PageSkeleton from "../components/PageSkeleton.vue";
import EmptyState from "../components/EmptyState.vue";
import { usePracticeSession } from "../composables/usePracticeSession";
import PracticePaper from "../components/PracticePaper.vue";
import StudyHint from "../components/StudyHint.vue";
import ScreenPages from "../components/ScreenPages.vue";
import { useScreenRows } from "../composables/useScreenRows";

const {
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
} = usePracticeSession();
const historyRows = useScreenRows(368);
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
            ><el-select v-model="setup.chapter" clearable placeholder="全部章节" style="width: 100%"
              ><el-option
                v-for="{ chapter, questionCount } in chapters"
                :key="chapter"
                :label="`${chapter}（${questionCount}题）`"
                :value="chapter" /></el-select
          ></el-form-item>
          <el-form-item label="题量"
            ><el-input-number v-model="setup.questionCount" :min="1" :max="100" /><span
              class="form-tip"
              >当前可用 {{ available }} 题</span
            ></el-form-item
          >
          <el-button
            type="primary"
            :loading="loading"
            :disabled="available < setup.questionCount"
            @click="start"
            >{{ setup.chapter ? "开始本章练习" : "开始综合练习" }}</el-button
          >
        </el-form>
      </section>
      <div v-else-if="attempt">
        <PageSkeleton v-if="loading" label="正在读取练习结果" />
        <div v-show="!loading">
          <div class="page-actions">
            <div>
              <StudyHint as="strong" text="完成后统一交卷，未作答按错误处理。"
                >本次共 {{ attempt.questionCount }} 题</StudyHint
              >
            </div>
            <el-button type="primary" @click="submit">提交试卷</el-button>
          </div>
          <PracticePaper :key="attempt.id" :paper="attempt" v-model:selections="answers" />
        </div>
      </div>
      <div v-else-if="result">
        <section class="panel result-summary">
          <strong>{{ result.score }} 分</strong
          ><span>答对 {{ result.correctCount }}/{{ result.questionCount }} 题</span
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
          <el-table :data="rows"
            ><template #empty
              ><EmptyState
                message="尚未交卷，完成一次练习后可查看成绩"
                action="开始练习"
                @proceed="tab = 'practice'" /></template
            ><el-table-column prop="submittedAt" label="交卷时间" min-width="180" /><el-table-column
              prop="chapter"
              label="章节"
              ><template #default="{ row }">{{
                row.chapter || "全部章节"
              }}</template></el-table-column
            ><el-table-column label="成绩"
              ><template #default="{ row }"
                >{{ row.score }} 分（{{ row.correctCount }}/{{ row.questionCount }}）</template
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
