<script setup>
import StudyHint from "../components/StudyHint.vue";
import ScreenPages from "../components/ScreenPages.vue";
import { useScreenRows } from "../composables/useScreenRows";
import { computed, onMounted, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { chapterApi, wrongQuestionApi } from "../api";

const selected = ref(null);
const detailOpen = ref(false);
const tableRows = useScreenRows(254);

const questions = ref([]);
const chapters = ref([]);
const loading = ref(false);
const visible = ref(false);
const filter = ref("all");
const formRef = ref();
const blankWrongQuestion = () => ({
  title: "",
  content: "",
  correctAnswer: "",
  myAnswer: "",
  errorReason: "知识点不熟",
  chapterId: null,
});
const form = ref(blankWrongQuestion());
const shown = computed(() => {
  if (filter.value === "all") return questions.value;
  const mastered = filter.value === "mastered";
  return questions.value.filter(
    (question) => Boolean(question.mastered) === mastered,
  );
});

async function load() {
  loading.value = true;
  try {
    const [reviews, options] = await Promise.all([
      wrongQuestionApi.list(),
      chapterApi.options(),
    ]);
    questions.value = reviews.data;
    chapters.value = options.data;
  } finally {
    loading.value = false;
  }
}

function openCreate() {
  form.value = blankWrongQuestion();
  visible.value = true;
}

async function save() {
  await formRef.value.validate();
  const { chapterId, ...payload } = form.value;
  await wrongQuestionApi.create(payload, chapterId);
  ElMessage.success("错题已加入复盘清单");
  visible.value = false;
  load();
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
</script>

<template>
  <div>
    <div class="page-actions">
      <div>
        <StudyHint
          as="strong"
          text="重点记录判断路径、遗漏条件以及下次如何避免。"
          >错题复盘记录</StudyHint
        >
      </div>
      <div>
        <el-radio-group v-model="filter" style="margin-right: 12px"
          ><el-radio-button value="all">全部</el-radio-button
          ><el-radio-button value="pending">待掌握</el-radio-button
          ><el-radio-button value="mastered"
            >已掌握</el-radio-button
          ></el-radio-group
        ><el-button type="primary" @click="openCreate">录入错题</el-button>
      </div>
    </div>
    <ScreenPages
      :key="filter"
      :items="shown"
      :size="tableRows"
      v-slot="{ rows }"
    >
      <el-table empty-text="当前分类下没有错题，可切换分类或录入错题" v-loading="loading" element-loading-text="正在读取错题记录" :data="rows" class="panel" stripe>
        <el-table-column label="题目" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">
            <el-link
              type="primary"
              @click="
                selected = row;
                detailOpen = true;
              "
              >{{ row.title }}</el-link
            >
          </template>
        </el-table-column>
        <el-table-column label="章节" width="160"
          ><template #default="{ row }">{{
            row.chapter?.name || "未分类"
          }}</template></el-table-column
        >
        <el-table-column prop="errorReason" label="错误原因" width="130"
          ><template #default="{ row }"
            ><el-tag type="info" effect="plain">{{
              row.errorReason
            }}</el-tag></template
          ></el-table-column
        >
        <el-table-column prop="reviewCount" label="复习次数" width="100" />
        <el-table-column prop="nextReviewDate" label="下次复习" width="120"
          ><template #default="{ row }">{{
            row.nextReviewDate || "—"
          }}</template></el-table-column
        >
        <el-table-column label="状态" width="95"
          ><template #default="{ row }"
            ><el-tag :type="row.mastered ? 'success' : 'warning'">{{
              row.mastered ? "已掌握" : "待掌握"
            }}</el-tag></template
          ></el-table-column
        >
        <el-table-column label="操作" width="210" fixed="right"
          ><template #default="{ row }"
            ><el-button link type="success" @click="review(row, true)"
              >已掌握</el-button
            ><el-button link type="primary" @click="review(row, false)"
              >再复习</el-button
            ><el-button link type="danger" @click="remove(row)"
              >删除</el-button
            ></template
          ></el-table-column
        >
      </el-table>
    </ScreenPages>

    <el-dialog v-model="detailOpen" title="错题详情" width="640px"
      ><div v-if="selected" style="padding: 8px 28px">
        <p class="question-body">
          <strong>题目：</strong>{{ selected.content }}
        </p>
        <p class="question-body">
          <strong>我的答案：</strong>{{ selected.myAnswer || "未记录" }}
        </p>
        <p class="question-body">
          <strong>正确答案：</strong>{{ selected.correctAnswer || "未记录" }}
        </p>
      </div></el-dialog
    >
    <el-dialog v-model="visible" title="录入错题" width="620px">
      <el-form
        ref="formRef"
        :model="form"
        :rules="{
          title: [{ required: true, message: '请输入标题' }],
          content: [{ required: true, message: '请输入题目内容' }],
          errorReason: [{ required: true, message: '请选择错误原因' }],
        }"
        label-position="top"
      >
        <el-form-item label="简短标题" prop="title"
          ><el-input
            v-model="form.title"
            placeholder="例如：关键路径总时差计算错误"
        /></el-form-item>
        <el-row :gutter="16"
          ><el-col :span="12"
            ><el-form-item label="所属章节"
              ><el-select
                v-model="form.chapterId"
                filterable
                clearable
                style="width: 100%"
                ><el-option
                  v-for="c in chapters"
                  :key="c.id"
                  :label="c.name"
                  :value="c.id" /></el-select></el-form-item></el-col
          ><el-col :span="12"
            ><el-form-item label="错误原因" prop="errorReason"
              ><el-select v-model="form.errorReason" style="width: 100%"
                ><el-option
                  v-for="x in [
                    '知识点不熟',
                    '审题错误',
                    '计算错误',
                    '记忆混淆',
                    '时间不足',
                  ]"
                  :key="x"
                  :label="x"
                  :value="x" /></el-select></el-form-item></el-col
        ></el-row>
        <el-form-item label="题目内容" prop="content"
          ><el-input v-model="form.content" type="textarea" :rows="3"
        /></el-form-item>
        <el-form-item label="我的答案"
          ><el-input v-model="form.myAnswer" type="textarea" :rows="2"
        /></el-form-item>
        <el-form-item label="正确答案与解析"
          ><el-input v-model="form.correctAnswer" type="textarea" :rows="3"
        /></el-form-item>
      </el-form>
      <template #footer
        ><el-button @click="visible = false">取消</el-button
        ><el-button type="primary" @click="save">保存</el-button></template
      >
    </el-dialog>
  </div>
</template>
