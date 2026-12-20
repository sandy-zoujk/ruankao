/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：dashboard.js 功能：概览数据与排版 */
import { localPlanDate } from "./plans.js";

export function weakestChapters(chapters, limit = 10) {
  return [...chapters].sort((a, b) => a.mastery - b.mastery).slice(0, limit);
}

export function examCountdown(examDate, today) {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(examDate)) return "";
  const days = (Date.parse(examDate) - Date.parse(today)) / 86400000;
  if (days === 0) return "今天考试";
  return days > 0 ? `距考试还有 ${days} 天` : "";
}

export function upcomingPlans(plans, today) {
  const end = new Date(today + "T12:00:00");
  end.setDate(end.getDate() + 7);
  const limit = localPlanDate(end);
  return plans
    .filter(({ planDate }) => planDate >= today && planDate < limit)
    .sort((a, b) => a.planDate.localeCompare(b.planDate));
}

export function groupPlans(plans) {
  const groups = new Map();
  for (const plan of plans) {
    if (!groups.has(plan.planDate)) groups.set(plan.planDate, []);
    groups.get(plan.planDate).push(plan);
  }
  return Array.from(groups, ([date, items]) => ({ date, items }));
}
