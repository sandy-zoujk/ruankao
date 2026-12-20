<script setup>
import { startSession } from "../utils/session";
import software from "../../software.json";
import "../styles/login.css";
import { reactive, ref } from "vue";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { Lock, User } from "@element-plus/icons-vue";
import SliderVerify from "../components/SliderVerify.vue";
import { authApi } from "../api";

const router = useRouter();
const mode = ref("login");
const loading = ref(false);
const loginFormRef = ref();
const registerFormRef = ref();
const verifyVisible = ref(false);
const verifyPassed = ref(false);
const pendingAction = ref("");
const loginForm = reactive({
  username: "",
  password: "",
  sliderVerified: false,
});
const registerForm = reactive({
  username: "",
  nickname: "",
  password: "",
  confirmPassword: "",
  sliderVerified: false,
});
const usernameRule = {
  pattern: /^[A-Za-z0-9_]{4,30}$/,
  message: "请输入4-30位字母、数字或下划线",
  trigger: "blur",
};
const loginRules = {
  username: [{ required: true, message: "请输入用户名", trigger: "blur" }],
  password: [{ required: true, message: "请输入密码", trigger: "blur" }],
};
const registerRules = {
  username: [
    { required: true, message: "请输入用户名", trigger: "blur" },
    usernameRule,
  ],
  nickname: [{ required: true, message: "请输入昵称", trigger: "blur" }],
  password: [
    { required: true, message: "请输入密码", trigger: "blur" },
    { min: 6, max: 50, message: "密码长度为6-50位", trigger: "blur" },
  ],
  confirmPassword: [
    { required: true, message: "请再次输入密码", trigger: "blur" },
    {
      validator: (_, value, callback) =>
        value === registerForm.password
          ? callback()
          : callback(new Error("两次密码不一致")),
      trigger: "blur",
    },
  ],
};

async function login() {
  await loginFormRef.value.validate();
  if (!loginForm.sliderVerified) return openVerify("login");
  await submitLogin();
}

async function submitLogin() {
  loading.value = true;
  try {
    const response = await authApi.login(loginForm);
    startSession(response.data);
    ElMessage.success(`欢迎回来，${response.data.nickname}`);
    router.replace("/");
  } finally {
    loading.value = false;
  }
}

async function register() {
  await registerFormRef.value.validate();
  if (!registerForm.sliderVerified) return openVerify("register");
  await submitRegister();
}

async function submitRegister() {
  loading.value = true;
  try {
    await authApi.register({
      username: registerForm.username,
      nickname: registerForm.nickname,
      password: registerForm.password,
      sliderVerified: true,
    });
    ElMessage.success("注册成功，请使用新账号登录");
    loginForm.username = registerForm.username;
    loginForm.password = "";
    loginForm.sliderVerified = false;
    mode.value = "login";
  } finally {
    loading.value = false;
  }
}

function openVerify(action) {
  pendingAction.value = action;
  verifyPassed.value = false;
  verifyVisible.value = true;
}

function finishVerify(value) {
  verifyPassed.value = value;
  if (!value) return;

  // 留出短暂的成功状态展示时间，再关闭弹窗并执行原来的登录或注册动作。
  const action = pendingAction.value;
  window.setTimeout(() => {
    verifyVisible.value = false;
    pendingAction.value = "";
    if (action === "login") {
      loginForm.sliderVerified = true;
      submitLogin();
    } else if (action === "register") {
      registerForm.sliderVerified = true;
      submitRegister();
    }
  }, 350);
}

function resetVerifyDialog() {
  if (!verifyPassed.value) pendingAction.value = "";
  verifyPassed.value = false;
}

function switchMode(value) {
  mode.value = value;
  verifyVisible.value = false;
  pendingAction.value = "";
  verifyPassed.value = false;
  loginForm.sliderVerified = false;
  registerForm.sliderVerified = false;
}
</script>
<template>
  <main class="auth-page">
    <section class="auth-panel">
      <header>
        <svg viewBox="0 0 32 32" aria-hidden="true">
          <path d="M3 26h8v-8h8v-8h10M3 18h4v-8h8V3h14" />
        </svg>
        <h1>{{ software.name }}</h1>
        <span>{{ software.version }}</span>
      </header>
      <div class="auth-card">
        <div class="auth-tabs">
          <button
            :class="{ active: mode === 'login' }"
            @click="switchMode('login')"
          >
            账号登录</button
          ><button
            :class="{ active: mode === 'register' }"
            @click="switchMode('register')"
          >
            注册账号
          </button>
        </div>

        <el-form
          v-if="mode === 'login'"
          ref="loginFormRef"
          :model="loginForm"
          :rules="loginRules"
          size="large"
          @submit.prevent="login"
        >
          <el-form-item prop="username"
            ><el-input
              v-model="loginForm.username"
              :prefix-icon="User"
              placeholder="用户名"
              autocomplete="username"
          /></el-form-item>
          <el-form-item prop="password"
            ><el-input
              v-model="loginForm.password"
              :prefix-icon="Lock"
              type="password"
              show-password
              placeholder="密码"
              autocomplete="current-password"
              @keyup.enter="login"
          /></el-form-item>
          <el-button
            type="primary"
            size="large"
            native-type="submit"
            :loading="loading"
            class="submit-button"
            >登录</el-button
          >
        </el-form>

        <el-form
          v-else
          ref="registerFormRef"
          :model="registerForm"
          :rules="registerRules"
          size="large"
          @submit.prevent="register"
        >
          <el-form-item prop="username"
            ><el-input
              v-model="registerForm.username"
              :prefix-icon="User"
              placeholder="用户名（字母、数字或下划线）"
              autocomplete="username"
          /></el-form-item>
          <el-form-item prop="nickname"
            ><el-input v-model="registerForm.nickname" placeholder="昵称"
          /></el-form-item>
          <el-form-item prop="password"
            ><el-input
              v-model="registerForm.password"
              :prefix-icon="Lock"
              type="password"
              show-password
              placeholder="密码（至少6位）"
              autocomplete="new-password"
          /></el-form-item>
          <el-form-item prop="confirmPassword"
            ><el-input
              v-model="registerForm.confirmPassword"
              :prefix-icon="Lock"
              type="password"
              show-password
              placeholder="确认密码"
              autocomplete="new-password"
          /></el-form-item>
          <el-button
            type="primary"
            size="large"
            native-type="submit"
            :loading="loading"
            class="submit-button"
            >注册并开始学习</el-button
          >
        </el-form>
      </div>
    </section>
    <footer>版权所有 © 2026 {{ software.owner || "[著作权人名称]" }}</footer>
    <el-dialog
      v-model="verifyVisible"
      title="安全验证"
      class="verify-dialog"
      width="396px"
      destroy-on-close
      append-to-body
      align-center
      :close-on-click-modal="false"
      @closed="resetVerifyDialog"
    >
      <template #header="{ titleId }">
        <div class="verify-title">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M12 2 4 5v6c0 5 3 8 8 11 5-3 8-6 8-11V5Z" />
            <path d="m8.5 11.5 2.5 2.5 4.5-5" />
          </svg>
          <strong :id="titleId">安全验证</strong>
        </div>
      </template>
      <SliderVerify
        :model-value="verifyPassed"
        @update:model-value="finishVerify"
      />
    </el-dialog>
  </main>
</template>
