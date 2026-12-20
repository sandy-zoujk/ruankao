/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：confirmAction.js 功能：确认操作与取消处理 */
import { ElMessageBox } from "element-plus";

export async function confirmAction(message, title, type = "warning") {
  try {
    await ElMessageBox.confirm(message, title, { type });
    return true;
  } catch (reason) {
    // 取消和关闭是正常操作，弹窗自身的异常仍交给调用方处理。
    if (reason === "cancel" || reason === "close") return false;
    throw reason;
  }
}
