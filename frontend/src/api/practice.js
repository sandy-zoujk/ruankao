/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：practice.js 功能：章节练习和题库管理 */
import http from "./http";

export const practiceApi = {
  chapters: () => http.get("/practice/chapters"),
  create: (data) => http.post("/practice/attempts", data),
  submit: (id, answers) => http.post(`/practice/attempts/${id}/submit`, { answers }),
  detail: (id) => http.get(`/practice/attempts/${id}`),
  history: () => http.get("/practice/history"),
  stats: () => http.get("/practice/stats"),
};
export const questionBankApi = {
  list: (params) => http.get("/admin/questions", { params }),
  create: (data) => http.post("/admin/questions", data),
  update: (id, data) => http.put(`/admin/questions/${id}`, data),
  setEnabled: (id, enabled) => http.patch(`/admin/questions/${id}/status`, { enabled }),
  remove: (id) => http.delete(`/admin/questions/${id}`),
  template: () => http.get("/admin/questions/template", { responseType: "blob" }),
  importExcel: (file) => {
    const data = new FormData();
    data.append("file", file);
    return http.post("/admin/questions/import", data);
  },
};
