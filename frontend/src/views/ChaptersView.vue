<!-- 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：ChaptersView.vue 功能：章节掌握页面 -->
<script setup>
import PageSkeleton from "../components/PageSkeleton.vue";
import EmptyState from "../components/EmptyState.vue";
import StudyHint from "../components/StudyHint.vue";
import { usePagedList } from "../composables/usePagedList";
import { reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { chapterApi } from "../api";

const {
  items: chapters,
  total,
  loading,
  currentPage,
  pageSize,
  reload,
} = usePagedList(chapterApi.list, 254);
const visible = ref(false);
const current = reactive({});

function edit(row) {
  Object.assign(current, row);
  visible.value = true;
}

async function save() {
  await chapterApi.update(current.id, current);
  ElMessage.success("掌握度已更新");
  visible.value = false;
  reload();
}
const priorityText = (value) => ["", "低", "较低", "中", "高", "核心"][value];
</script>

<template>
  <div>
    <div class="page-actions">
      <div>
        <StudyHint as="strong" text="掌握度结合看书、刷题正确率和能否独立复述综合判断。"
          >章节掌握情况</StudyHint
        >
      </div>
    </div>
    <PageSkeleton v-if="loading" label="正在读取章节记录" /><el-table
      v-show="!loading"
      :data="chapters"
      class="panel"
      ><template #empty
        ><EmptyState
          message="暂无章节，请核对当前账号的章节记录"
          action="重新加载"
          @proceed="reload"
      /></template>
      <el-table-column prop="name" label="章节" min-width="210" />
      <el-table-column prop="category" label="科目" width="120"
        ><template #default="{ row }"
          ><el-tag effect="plain">{{ row.category }}</el-tag></template
        ></el-table-column
      >
      <el-table-column prop="priority" label="重要度" width="120"
        ><template #default="{ row }">{{ priorityText(row.priority) }}</template></el-table-column
      >
      <el-table-column label="掌握度" min-width="220"
        ><template #default="{ row }"
          ><el-progress
            :percentage="row.mastery"
            :color="row.mastery < 60 ? 'var(--action)' : 'var(--bar)'" /></template
      ></el-table-column>
      <el-table-column label="刷题正确率" width="130"
        ><template #default="{ row }"
          >{{
            row.questionCount ? Math.round((row.correctCount * 100) / row.questionCount) : 0
          }}%（{{ row.correctCount }}/{{ row.questionCount }}）</template
        ></el-table-column
      >
      <el-table-column prop="lastReviewDate" label="最近复习" width="120"
        ><template #default="{ row }">{{
          row.lastReviewDate || "尚未复习"
        }}</template></el-table-column
      >
      <el-table-column label="操作" width="100"
        ><template #default="{ row }"
          ><el-button link type="primary" @click="edit(row)">更新进度</el-button></template
        ></el-table-column
      >
    </el-table>
    <el-pagination
      v-model:current-page="currentPage"
      :page-size="pageSize"
      :total="total"
      layout="total, prev, pager, next"
    />
    <el-dialog v-model="visible" title="更新章节进度" width="500px">
      <section class="dialog-form" aria-label="章节学习记录">
        <div class="study-field">
          <label for="chapter-name">章节</label>
          <input id="chapter-name" :value="current.name" disabled />
        </div>
        <div class="study-field">
          <label for="chapter-priority">重要度：{{ priorityText(current.priority) }}</label>
          <el-select id="chapter-priority" v-model="current.priority">
            <el-option v-for="level in 5" :key="level" :value="level" :label="priorityText(level)" />
          </el-select>
        </div>
        <div class="study-field">
          <span class="field-caption">掌握度：{{ current.mastery }}%</span>
          <el-slider v-model="current.mastery" aria-label="掌握度" show-input />
        </div>
        <div class="study-pair">
          <div class="study-field">
            <label for="chapter-total">累计做题</label>
            <el-input-number id="chapter-total" v-model="current.questionCount" :min="0" />
          </div>
          <div class="study-field">
            <label for="chapter-correct">答对题数</label>
            <el-input-number id="chapter-correct" v-model="current.correctCount" :min="0" :max="current.questionCount" />
          </div>
        </div>
      </section>
      <template #footer
        ><el-button @click="visible = false">取消</el-button
        ><el-button type="primary" @click="save">保存</el-button></template
      >
    </el-dialog>
  </div>
</template>
