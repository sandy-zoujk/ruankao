/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：index.js 功能：页面路由和访问权限 */
import { getToken, readProfile } from "../utils/session";
import { createRouter, createWebHistory } from "vue-router";
import DashboardView from "../views/DashboardView.vue";

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: "/about",
      component: () => import("../components/AboutSystem.vue"),
      meta: { title: "关于系统" },
    },
    {
      path: "/login",
      component: () => import("../views/LoginView.vue"),
      meta: { title: "登录", public: true },
    },
    { path: "/", component: DashboardView, meta: { title: "学习总览" } },
    {
      path: "/plans",
      component: () => import("../views/PlansView.vue"),
      meta: { title: "学习计划" },
    },
    {
      path: "/chapters",
      component: () => import("../views/ChaptersView.vue"),
      meta: { title: "章节掌握" },
    },
    {
      path: "/wrong-questions",
      component: () => import("../views/WrongQuestionsView.vue"),
      meta: { title: "错题复盘" },
    },
    {
      path: "/practice",
      component: () => import("../views/PracticeView.vue"),
      meta: { title: "选择题练习" },
    },
    {
      path: "/tutorials",
      component: () => import("../views/TutorialsView.vue"),
      meta: { title: "在线教程" },
    },
    {
      path: "/calculator",
      component: () => import("../views/CalculatorView.vue"),
      meta: { title: "挣值计算器" },
    },
    {
      path: "/users",
      component: () => import("../views/UsersView.vue"),
      meta: { title: "用户管理", requiresAdmin: true },
    },
    {
      path: "/question-bank",
      component: () => import("../views/QuestionBankView.vue"),
      meta: { title: "题库管理", requiresAdmin: true },
    },
    {
      path: "/tutorial-sources",
      component: () => import("../views/TutorialSourcesView.vue"),
      meta: { title: "教程来源", requiresAdmin: true },
    },
  ],
});

router.beforeEach((to) => {
  const token = getToken();
  if (!to.meta.public && !token) return "/login";
  if (to.path === "/login" && token) return "/";
  if (to.meta.requiresAdmin && readProfile().role !== "ADMIN") return "/";
});

export default router;
