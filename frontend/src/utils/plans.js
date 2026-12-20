/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：plans.js 功能：计划日期 */
// 计划日期按用户所在地计算，避免凌晨新建时选到前一天。
export function localPlanDate(date = new Date()) {
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${date.getFullYear()}-${month}-${day}`;
}
