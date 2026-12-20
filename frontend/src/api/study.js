/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：study.js 功能：学习计划、章节与错题 */
import http from "./http";

export const dashboardApi = { get: () => http.get("/dashboard") };
export const planApi = {
  list: () => http.get("/plans"),
  create: (data) => http.post("/plans", data),
  update: (id, data) => http.put(`/plans/${id}`, data),
  toggle: (id) => http.patch(`/plans/${id}/toggle`),
  remove: (id) => http.delete(`/plans/${id}`),
};
export const chapterApi = {
  list: (params) => http.get("/chapters", { params }),
  options: () => http.get("/chapters/options"),
  update: (id, data) => http.put(`/chapters/${id}`, data),
};
export const wrongQuestionApi = {
  list: () => http.get("/wrong-questions"),
  create: (data, chapterId) => http.post("/wrong-questions", data, { params: { chapterId } }),
  review: (id, mastered) => http.patch(`/wrong-questions/${id}/review`, { mastered }),
  remove: (id) => http.delete(`/wrong-questions/${id}`),
};
export const calculatorApi = {
  earnedValue: (data) => http.post("/calculators/earned-value", data),
};
