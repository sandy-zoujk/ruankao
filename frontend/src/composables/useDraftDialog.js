/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：useDraftDialog.js 功能：管理编辑弹窗中的独立草稿 */
import { ref } from "vue";

export function useDraftDialog(newDraft) {
  const visible = ref(false);
  const formRef = ref();
  const form = ref(newDraft());
  let saving = null;

  function open(row) {
    // 这些表单仅编辑平铺字段，取消编辑时不应改变表格中的原记录。
    form.value = row ? { ...row } : newDraft();
    visible.value = true;
  }

  async function submit(persist) {
    const draft = form.value;
    if (saving === draft) return false;
    saving = draft;
    try {
      // 提供回调时 Element Plus 以 false 返回校验失败，字段提示仍由表单展示。
      const editor = formRef.value;
      const valid = editor.checkValidity ? editor.checkValidity() : await editor.validate(() => {});
      if (!valid || !visible.value || form.value !== draft) return false;
      await persist(draft);
      // 请求期间可能已关闭弹窗并开始编辑另一条记录。
      if (form.value === draft) visible.value = false;
      return true;
    } finally {
      if (saving === draft) saving = null;
    }
  }

  return { visible, formRef, form, open, submit };
}
