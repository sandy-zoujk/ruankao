<!-- 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：PlansView.vue 功能：学习计划页面 -->
<script setup>
import PageSkeleton from "../components/PageSkeleton.vue";
import EmptyState from "../components/EmptyState.vue";
import { useLatestQuery } from "../composables/useLatestQuery";
import { localPlanDate, sortPlansByDate } from "../utils/plans";
import StudyHint from "../components/StudyHint.vue";
import ScreenPages from "../components/ScreenPages.vue";
import { useScreenRows } from "../composables/useScreenRows";
import { computed, onMounted, ref } from "vue";
import { ElMessage } from "element-plus";
import { confirmAction } from "../utils/confirmAction";
import { planApi } from "../api";

const sortOrder = ref(null);
const plans = ref([]);
const sortedPlans = computed(() => sortPlansByDate(plans.value, sortOrder.value));
const tableRows = useScreenRows(254);
const { loading, run: load } = useLatestQuery(planApi.list, ({ data }) => {
  plans.value = data;
});

const visible = ref(false);
const editingId = ref(null);
const formRef = ref();
const emptyForm = () => ({
  title: "",
  category: "项目管理",
  planDate: localPlanDate(),
  durationMinutes: 60,
  completed: false,
  notes: "",
});
const form = ref(emptyForm());
const rules = {
  title: [{ required: true, message: "请输入学习内容", trigger: "blur" }],
  category: [{ required: true, message: "请选择分类", trigger: "change" }],
  planDate: [{ required: true, message: "请选择日期", trigger: "change" }],
};

function openCreate() {
  editingId.value = null;
  form.value = emptyForm();
  visible.value = true;
}

function openEdit(row) {
  editingId.value = row.id;
  form.value = { ...row };
  visible.value = true;
}

async function save() {
  await formRef.value.validate();
  if (editingId.value) {
    await planApi.update(editingId.value, form.value);
  } else {
    await planApi.create(form.value);
  }
  ElMessage.success(editingId.value ? "计划已更新" : "计划已创建");
  visible.value = false;
  await load();
}

async function toggle(row) {
  await planApi.toggle(row.id);
  await load();
}

async function remove(row) {
  const confirmed = await confirmAction(`确定删除“${row.title}”吗？`, "删除计划");
  if (!confirmed) return;
  await planApi.remove(row.id);
  ElMessage.success("已删除");
  await load();
}

onMounted(load);
</script>

<template>
  <div>
    <div class="page-actions">
      <div>
        <StudyHint as="strong" text="建议工作日 60–90 分钟，周末安排成套练习与论文。"
          >学习计划安排</StudyHint
        >
      </div>
      <el-button type="primary" @click="openCreate">添加学习计划</el-button>
    </div>
    <ScreenPages :items="sortedPlans" :size="tableRows" v-slot="{ rows }">
      <PageSkeleton v-if="loading" label="正在读取学习计划" /><el-table
        v-show="!loading"
        :data="rows"
        @sort-change="sortOrder = $event.order"
        class="panel"
        ><template #empty
          ><EmptyState
            message="还没有学习计划，点击“添加学习计划”安排第一项任务"
            action="添加学习计划"
            @proceed="openCreate"
        /></template>
        <el-table-column label="状态" width="78"
          ><template #default="{ row }"
            ><el-checkbox :model-value="row.completed" @change="toggle(row)" /></template
        ></el-table-column>
        <el-table-column prop="planDate" label="日期" width="120" sortable="custom" />
        <el-table-column prop="title" label="学习内容" show-overflow-tooltip min-width="220"
          ><template #default="{ row }"
            ><span :class="{ finished: row.completed }">{{ row.title }}</span></template
          ></el-table-column
        >
        <el-table-column prop="category" label="分类" width="130"
          ><template #default="{ row }"
            ><el-tag effect="plain">{{ row.category }}</el-tag></template
          ></el-table-column
        >
        <el-table-column prop="durationMinutes" label="时长" width="100"
          ><template #default="{ row }">{{ row.durationMinutes }} 分钟</template></el-table-column
        >
        <el-table-column prop="notes" label="备注" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作" width="150" fixed="right"
          ><template #default="{ row }"
            ><el-button link type="primary" @click="openEdit(row)">编辑</el-button
            ><el-button link type="danger" @click="remove(row)">删除</el-button></template
          ></el-table-column
        >
      </el-table>
    </ScreenPages>

    <el-dialog v-model="visible" :title="editingId ? '编辑学习计划' : '新增学习计划'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="dialog-form">
        <el-form-item label="学习内容" prop="title"
          ><el-input v-model="form.title" placeholder="例如：复习挣值管理并完成 20 道题"
        /></el-form-item>
        <el-row :gutter="16"
          ><el-col :span="12"
            ><el-form-item label="分类" prop="category"
              ><el-select v-model="form.category" style="width: 100%"
                ><el-option
                  v-for="x in ['综合知识', '项目管理', '案例分析', '论文', '刷题']"
                  :key="x"
                  :label="x"
                  :value="x" /></el-select></el-form-item></el-col
          ><el-col :span="12"
            ><el-form-item label="日期" prop="planDate"
              ><el-date-picker
                v-model="form.planDate"
                type="date"
                value-format="YYYY-MM-DD"
                style="width: 100%" /></el-form-item></el-col
        ></el-row>
        <el-form-item label="预计时长（分钟）"
          ><el-input-number v-model="form.durationMinutes" :min="15" :max="480" :step="15"
        /></el-form-item>
        <el-form-item label="备注"
          ><el-input v-model="form.notes" type="textarea" :rows="3" maxlength="500" show-word-limit
        /></el-form-item>
      </el-form>
      <template #footer
        ><el-button @click="visible = false">取消</el-button
        ><el-button type="primary" @click="save">保存</el-button></template
      >
    </el-dialog>
  </div>
</template>
