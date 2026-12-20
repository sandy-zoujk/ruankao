<!-- 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：PasswordDialog.vue 功能：密码修改 -->
<script setup>
import { validatePassword } from "../utils/password";
import { reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { authApi } from "../api";
const emit = defineEmits(["changed"]);
const passwordVisible = defineModel({ type: Boolean });
const passwordLoading = ref(false),
  passwordFormRef = ref();
const passwordForm = reactive({
  oldPassword: "",
  newPassword: "",
  confirmPassword: "",
});
const passwordRules = {
  oldPassword: [{ required: true, message: "请输入当前密码", trigger: "blur" }],
  newPassword: [
    { required: true, message: "请输入新密码", trigger: "blur" },
    { validator: validatePassword, trigger: "blur" },
  ],
  confirmPassword: [
    {
      validator: (_, value, callback) =>
        value === passwordForm.newPassword
          ? callback()
          : callback(new Error("两次输入的新密码不一致")),
      trigger: "blur",
    },
  ],
};
function openPasswordDialog() {
  Object.assign(passwordForm, {
    oldPassword: "",
    newPassword: "",
    confirmPassword: "",
  });
  passwordFormRef.value?.clearValidate();
}

async function changePassword() {
  await passwordFormRef.value.validate();
  passwordLoading.value = true;
  try {
    await authApi.changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword,
    });
    ElMessage.success("密码修改成功，请重新登录");
    passwordVisible.value = false;
    emit("changed");
  } finally {
    passwordLoading.value = false;
  }
}
</script>
<template>
  <el-dialog
    v-model="passwordVisible"
    title="修改密码"
    @open="openPasswordDialog"
    width="440px"
    append-to-body
  >
    <el-form
      ref="passwordFormRef"
      :model="passwordForm"
      :rules="passwordRules"
      label-position="top"
    >
      <el-form-item label="当前密码" prop="oldPassword">
        <el-input
          v-model="passwordForm.oldPassword"
          type="password"
          show-password
          autocomplete="current-password"
        />
      </el-form-item>
      <el-form-item label="新密码" prop="newPassword">
        <el-input
          v-model="passwordForm.newPassword"
          type="password"
          show-password
          autocomplete="new-password"
        />
      </el-form-item>
      <el-form-item label="确认新密码" prop="confirmPassword">
        <el-input
          v-model="passwordForm.confirmPassword"
          type="password"
          show-password
          autocomplete="new-password"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="passwordVisible = false">取消</el-button>
      <el-button type="primary" :loading="passwordLoading" @click="changePassword"
        >确认修改</el-button
      >
    </template>
  </el-dialog>
</template>
