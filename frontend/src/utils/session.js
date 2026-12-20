/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：session.js 功能：登录会话 */
const tokenKey = "ruankao_token";
const profileKey = "ruankao_user";

export function getToken() {
  return localStorage.getItem(tokenKey);
}

export function readProfile() {
  try {
    return JSON.parse(localStorage.getItem(profileKey)) || {};
  } catch {
    return {};
  }
}

export function saveProfile({ token, ...profile }) {
  localStorage.setItem(profileKey, JSON.stringify(profile));
}

export function startSession(data) {
  localStorage.setItem(tokenKey, data.token);
  saveProfile(data);
}

export function clearSession() {
  localStorage.removeItem(tokenKey);
  localStorage.removeItem(profileKey);
}
