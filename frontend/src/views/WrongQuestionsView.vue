<!-- 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：WrongQuestionsView.vue 功能：错题复盘页面 -->
<script setup>
import StudyTextField from "../components/StudyTextField.vue";
import { useDraftDialog } from "../composables/useDraftDialog";
import PageSkeleton from "../components/PageSkeleton.vue";
import EmptyState from "../components/EmptyState.vue";
import { useWrongQuestionReview } from "../composables/useWrongQuestionReview";
import StudyHint from "../components/StudyHint.vue";
import ScreenPages from "../components/ScreenPages.vue";
import { useScreenRows } from "../composables/useScreenRows";
import { ref } from "vue";
import { ElMessage } from "element-plus";
import { wrongQuestionApi } from "../api";
import { reviewAnswerText } from "../utils/practice";

const { chapters, loading, filter, shown, load, review, remove } = useWrongQuestionReview();
const selected = ref(null);
const detailOpen = ref(false);
const tableRows = useScreenRows(254);

const errorReasons = ["知识点不熟", "审题错误", "计算错误", "记忆混淆", "时间不足"];
const blankWrongQuestion = () => ({
  title: "",
  content: "",
  correctAnswer: "",
  myAnswer: "",
  errorReason: errorReasons[0],
  chapterId: null,
});
const { visible, formRef, form, open, submit } = useDraftDialog(blankWrongQuestion);

const openCreate = () => open();

async function save() {
  const saved = await submit(async (question) => {
    const { chapterId, ...payload } = question;
    await wrongQuestionApi.create(payload, chapterId);
    ElMessage.success("错题已加入复盘清单");
  });
  if (saved) await load();
}
</script>

<template>
  <div>
    <div class="page-actions">
      <div>
        <StudyHint as="strong" text="重点记录判断路径、遗漏条件以及下次如何避免。"
          >错题复盘记录</StudyHint
        >
      </div>
      <div>
        <el-radio-group v-model="filter" style="margin-right: 12px"
          ><el-radio-button value="all">全部</el-radio-button
          ><el-radio-button value="pending">待掌握</el-radio-button
          ><el-radio-button value="mastered">已掌握</el-radio-button></el-radio-group
        ><el-button type="primary" @click="openCreate">录入错题</el-button>
      </div>
    </div>
    <ScreenPages :key="filter" :items="shown" :size="tableRows" v-slot="{ rows }">
      <PageSkeleton v-if="loading" label="正在读取错题记录" /><el-table
        v-show="!loading"
        :data="rows"
        class="panel"
        ><template #empty
          ><EmptyState
            message="当前分类下没有错题，可切换分类或录入错题"
            action="录入错题"
            @proceed="openCreate"
        /></template>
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
            ><el-tag type="info" effect="plain">{{ row.errorReason }}</el-tag></template
          ></el-table-column
        >
        <el-table-column prop="reviewCount" label="复习次数" width="100" />
        <el-table-column prop="nextReviewDate" label="下次复习" width="120"
          ><template #default="{ row }">{{ row.nextReviewDate || "—" }}</template></el-table-column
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
            ><el-button link type="success" @click="review(row, true)">标记掌握</el-button
            ><el-button link type="primary" @click="review(row, false)">再复习</el-button
            ><el-button link type="danger" @click="remove(row)">删除</el-button></template
          ></el-table-column
        >
      </el-table>
    </ScreenPages>

    <el-dialog v-model="detailOpen" title="错题详情" width="640px"
      ><div v-if="selected" style="padding: 8px 16px">
        <p class="question-body"><strong>题目：</strong>{{ selected.content }}</p>
        <p class="question-body"><strong>我的答案：</strong>{{ selected.myAnswer || "未记录" }}</p>
        <p class="question-body">
          <strong>正确答案：</strong>{{ reviewAnswerText(selected.correctAnswer) }}
        </p>
      </div></el-dialog
    >
    <el-dialog destroy-on-close v-model="visible" title="录入错题" width="620px">
      <form ref="formRef" novalidate @submit.prevent>
        <StudyTextField v-model="form.title" label="简短标题" required-message="请输入标题"
          placeholder="例如：关键路径总时差计算错误" />
        <div class="study-pair">
          <div class="study-field">
            <span class="field-caption">所属章节</span>
            <el-select v-model="form.chapterId" aria-label="所属章节" filterable clearable>
              <el-option v-for="chapter in chapters" :key="chapter.id" :label="chapter.name" :value="chapter.id" />
            </el-select>
          </div>
          <div class="study-field">
            <span class="field-caption mandatory">错误原因</span>
            <el-select v-model="form.errorReason" aria-label="错误原因">
              <el-option v-for="reason in errorReasons" :key="reason" :label="reason" :value="reason" />
            </el-select>
          </div>
        </div>
        <StudyTextField v-model="form.content" label="题目内容" :rows="3" required-message="请输入题目内容" />
        <StudyTextField v-model="form.myAnswer" label="我的答案" :rows="2" />
        <StudyTextField v-model="form.correctAnswer" label="正确答案与解析" :rows="3" />
      </form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
