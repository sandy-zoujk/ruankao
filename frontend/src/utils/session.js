/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：session.js 功能：登录会话 */
const tokenKey = "ruankao_token";
const profileKey = "ruankao_user";

// 清除旧版持久保存的登录信息，升级后需要重新登录。
if (typeof window !== "undefined") {
  localStorage.removeItem(tokenKey);
  localStorage.removeItem(profileKey);
}

export function getToken() {
  return sessionStorage.getItem(tokenKey);
}

export function readProfile() {
  try {
    return JSON.parse(sessionStorage.getItem(profileKey)) || {};
  } catch {
    return {};
  }
}

export function saveProfile({ token, ...profile }) {
  sessionStorage.setItem(profileKey, JSON.stringify(profile));
}

export function startSession(data) {
  sessionStorage.setItem(tokenKey, data.token);
  saveProfile(data);
}

export function clearSession() {
  sessionStorage.removeItem(tokenKey);
  sessionStorage.removeItem(profileKey);
}
