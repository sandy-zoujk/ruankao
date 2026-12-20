/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：http.js 功能：连接配置、登录凭据与请求异常 */
import { clearSession, getToken } from "../utils/session";
import axios from "axios";
import { ElMessage } from "element-plus";

const baseURL = import.meta.env.VITE_API_BASE_URL || "/api";
if (baseURL !== "/api" && new URL(baseURL).protocol !== "https:") {
  throw new Error("独立部署的接口地址必须使用 HTTPS");
}
const http = axios.create({ baseURL, timeout: 10000 });

http.interceptors.request.use((config) => {
  const token = getToken();
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

http.interceptors.response.use(
  (response) => response.data,
  (error) => {
    if (error.response?.status === 401) {
      clearSession();
      if (window.location.pathname !== "/login") window.location.href = "/login";
    }
    ElMessage.error(
      error.response?.data?.message ||
        (error.response?.status === 401
          ? "登录已过期，请重新登录"
          : "未能连接到服务，请检查网络后重试"),
    );
    return Promise.reject(error);
  },
);

export default http;
