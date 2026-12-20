/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：useQuestionImport.js 功能：下载题目模板和处理导入反馈 */
import { ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { questionBankApi } from "../api";

export function useQuestionImport(reload) {
  const uploadRef = ref();
  const importing = ref(false);
  async function download() {
    const template = await questionBankApi.template();
    const url = URL.createObjectURL(template);
    const link = document.createElement("a");
    link.href = url;
    link.download = "question-bank-template.xlsx";
    link.click();
    URL.revokeObjectURL(url);
  }

  async function showImportResult({ inserted, updated, failed, errors }) {
    ElMessage.success(`导入完成：新增 ${inserted}，更新 ${updated}，失败 ${failed}`);
    if (errors?.length)
      await ElMessageBox.alert(errors.slice(0, 20).join("\n"), "导入错误", {
        customClass: "import-errors",
      });
  }

  async function importFile(file) {
    importing.value = true;
    try {
      const { data } = await questionBankApi.importExcel(file.raw);
      await showImportResult(data);
      await reload();
    } finally {
      importing.value = false;
      uploadRef.value?.clearFiles();
    }
    return false;
  }

  return { uploadRef, importing, download, importFile };
}
