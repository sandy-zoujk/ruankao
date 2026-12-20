/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：pagination.js 功能：按屏分页定位 */
// 窗口缩放后，原来的第一行仍应出现在当前页。
export function pageAfterResize(page, previousSize, nextSize) {
  const firstRow = (page - 1) * previousSize;
  return Math.floor(firstRow / nextSize) + 1;
}

export function pageWithinTotal(page, total, size) {
  return Math.max(1, Math.min(page, Math.ceil(total / size)));
}
