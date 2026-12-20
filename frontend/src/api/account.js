/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：account.js 功能：账号与系统信息 */
import http from "./http";

export const authApi = {
  login: (data) => http.post("/auth/login", data),
  register: (data) => http.post("/auth/register", data),
  logout: () => http.post("/auth/logout"),
  me: () => http.get("/auth/me"),
  changePassword: (data) => http.put("/auth/password", data),
};

export const softwareApi = {
  info: () => http.get("/software/info"),
};

export const adminUserApi = {
  list: (params) => http.get("/admin/users", { params }),
  updateStatus: (id, enabled) => http.patch(`/admin/users/${id}/status`, { enabled }),
  updateRole: (id, role) => http.patch(`/admin/users/${id}/role`, { role }),
};
