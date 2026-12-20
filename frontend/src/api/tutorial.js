/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：tutorial.js 功能：教程阅读和版本管理 */
import http from "./http";

export const tutorialApi = {
  list: (chapter) => http.get("/tutorials", { params: { chapter: chapter || undefined } }),
  progress: () => http.get("/tutorials/progress"),
  detail: (id) => http.get(`/tutorials/${id}`),
  setCompleted: (id, sectionKey, completed) =>
    http.put(`/tutorials/${id}/sections/${sectionKey}/progress`, { completed }),
};
export const adminTutorialApi = {
  sources: () => http.get("/admin/tutorials/sources"),
  create: (data) => http.post("/admin/tutorials/sources", data),
  update: (id, data) => http.put(`/admin/tutorials/sources/${id}`, data),
  sync: (id) => http.post(`/admin/tutorials/sources/${id}/sync`),
  versions: (id) => http.get(`/admin/tutorials/sources/${id}/versions`),
  preview: (id, versionId) => http.get(`/admin/tutorials/sources/${id}/versions/${versionId}`),
  publish: (id, versionId) =>
    http.post(`/admin/tutorials/sources/${id}/versions/${versionId}/publish`),
  unpublish: (id) => http.post(`/admin/tutorials/sources/${id}/unpublish`),
};
