<!-- 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：QuestionBankView.vue 功能：题库管理页面 -->
<script setup>
import StudyTextField from "../components/StudyTextField.vue";
import { useDraftDialog } from "../composables/useDraftDialog";
import PageSkeleton from "../components/PageSkeleton.vue";
import EmptyState from "../components/EmptyState.vue";
import { useQuestionImport } from "../composables/useQuestionImport";
import { optionKeys } from "../utils/practice";
import StudyHint from "../components/StudyHint.vue";
import { usePagedList } from "../composables/usePagedList";
import { reactive } from "vue";
import { ElMessage } from "element-plus";
import { confirmAction } from "../utils/confirmAction";
import { questionBankApi } from "../api";

const query = reactive({ keyword: "", chapter: "", enabled: null });
const { items, total, loading, currentPage, pageSize, reload, search } = usePagedList(
  (page) => questionBankApi.list({ ...query, ...page }),
  316,
);

const blankQuestion = () => ({
  id: null,
  questionCode: "",
  chapter: "",
  content: "",
  ...Object.fromEntries(optionKeys.map((key) => [`option${key}`, ""])),
  correctOption: "A",
  explanation: "",
  enabled: true,
});
const { visible, formRef, form, open, submit } = useDraftDialog(blankQuestion);

async function save() {
  const saved = await submit(async (question) => {
    if (question.id) await questionBankApi.update(question.id, question);
    else await questionBankApi.create(question);
    ElMessage.success("题目已保存");
  });
  if (saved) await reload();
}

async function toggle(row) {
  await questionBankApi.setEnabled(row.id, !row.enabled);
  ElMessage.success("状态已更新");
  await reload();
}

async function remove(row) {
  const confirmed = await confirmAction(
    `确定删除“${row.questionCode}”吗？已有练习记录时将改为停用。`,
    "删除题目",
  );
  if (!confirmed) return;
  await questionBankApi.remove(row.id);
  ElMessage.success("操作成功");
  await reload();
}

const { uploadRef, importing, download, importFile } = useQuestionImport(reload);
</script>

<template>
  <div class="page-actions">
    <div>
      <StudyHint as="strong" text="按唯一题号维护，停用后的题目不会进入新练习。"
        >选择题管理</StudyHint
      >
    </div>
    <div class="question-actions">
      <el-button @click="download">下载模板</el-button
      ><el-upload
        ref="uploadRef"
        :auto-upload="false"
        :show-file-list="false"
        accept=".xlsx"
        :on-change="importFile"
        ><el-button>导入 Excel</el-button></el-upload
      ><el-button type="primary" @click="open()">添加题目</el-button>
    </div>
  </div>
  <section class="panel">
    <div class="filter-row">
      <el-input
        v-model="query.keyword"
        clearable
        placeholder="题号或题干"
        @keyup.enter="search"
      /><el-input
        v-model="query.chapter"
        clearable
        placeholder="章节"
        @keyup.enter="search"
      /><el-select v-model="query.enabled" clearable placeholder="全部状态"
        ><el-option label="启用" :value="true" /><el-option
          label="停用"
          :value="false" /></el-select
      ><el-button type="primary" @click="search">查询</el-button>
    </div>
    <PageSkeleton
      v-if="loading || importing"
      :label="importing ? '正在导入题库' : '正在读取题目'"
    /><el-table v-show="!(loading || importing)" :data="items"
      ><template #empty
        ><EmptyState
          message="未找到题目，请调整筛选条件或导入题库"
          action="添加题目"
          @proceed="open()" /></template
      ><el-table-column prop="questionCode" label="题号" width="120" /><el-table-column
        prop="chapter"
        label="章节"
        width="170"
      /><el-table-column
        prop="content"
        label="题干"
        min-width="260"
        show-overflow-tooltip
      /><el-table-column prop="correctOption" label="答案" width="70" /><el-table-column
        label="状态"
        width="80"
        ><template #default="{ row }"
          ><el-tag :type="row.enabled ? 'success' : 'info'">{{
            row.enabled ? "启用" : "停用"
          }}</el-tag></template
        ></el-table-column
      ><el-table-column label="操作" width="210"
        ><template #default="{ row }"
          ><el-button link type="primary" @click="open(row)">编辑</el-button
          ><el-button link :type="row.enabled ? 'danger' : 'primary'" @click="toggle(row)">{{
            row.enabled ? "停用" : "启用"
          }}</el-button
          ><el-button link type="danger" @click="remove(row)">删除</el-button></template
        ></el-table-column
      ></el-table
    >
    <el-pagination
      v-model:current-page="currentPage"
      :page-size="pageSize"
      :total="total"
      layout="total, prev, pager, next"
    />
  </section>
  <el-dialog destroy-on-close v-model="visible" :title="form.id ? '编辑题目' : '添加题目'" width="760px">
    <form ref="formRef" novalidate @submit.prevent>
      <div class="question-identity">
        <StudyTextField v-model="form.questionCode" label="题目编号" required-message="请输入题目编号" />
        <StudyTextField v-model="form.chapter" label="章节" required-message="请输入章节" />
        <div class="study-field">
          <span class="field-caption">启用</span>
          <el-switch v-model="form.enabled" aria-label="启用" />
        </div>
      </div>
      <StudyTextField v-model="form.content" label="题干" :rows="2" required-message="请输入题干" />
      <div class="study-pair">
        <StudyTextField
          v-for="key in optionKeys"
          :key="key"
          v-model="form['option' + key]"
          :label="'选项 ' + key"
          :required-message="'请输入选项' + key"
        />
      </div>
      <div class="study-field">
        <span class="field-caption">正确答案</span>
        <el-radio-group v-model="form.correctOption" aria-label="正确答案">
          <el-radio-button v-for="key in optionKeys" :key="key" :value="key">{{ key }}</el-radio-button>
        </el-radio-group>
      </div>
      <StudyTextField v-model="form.explanation" label="解析" :rows="2" />
    </form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="save">保存</el-button>
    </template>
  </el-dialog>
</template>
