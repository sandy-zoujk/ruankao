/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：draftDialog.test.js 功能：编辑草稿与提交回归 */
import test from "node:test";
import assert from "node:assert/strict";
import { useDraftDialog } from "../src/composables/useDraftDialog.js";

function questionDialog() {
  const dialog = useDraftDialog(() => ({ questionCode: "", correctOption: "A" }));
  dialog.formRef.value = { validate: async () => true };
  return dialog;
}

test("修改答案不影响原题，重新新增时不沿用上次选择", () => {
  const dialog = questionDialog();
  const row = { questionCode: "C-12", correctOption: "B" };
  dialog.open(row);
  dialog.form.value.correctOption = "D";
  assert.equal(row.correctOption, "B");
  dialog.open();
  assert.equal(dialog.form.value.correctOption, "A");
  assert.equal(dialog.form.value.questionCode, "");
});

test("校验失败不保存，写入失败保留草稿以便重试", async () => {
  const dialog = questionDialog();
  dialog.open();
  dialog.formRef.value.validate = async () => false;
  assert.equal(await dialog.submit(() => assert.fail()), false);
  dialog.formRef.value.validate = async () => true;
  await assert.rejects(
    dialog.submit(async () => {
      throw new Error("保存失败");
    }),
    /保存失败/,
  );
  assert.equal(dialog.visible.value, true);
  assert.equal(await dialog.submit(async () => true), true);
  assert.equal(dialog.visible.value, false);
});

test("同一草稿不能重复提交，前一次请求完成时不关闭新弹窗", async () => {
  const dialog = questionDialog();
  dialog.open({ questionCode: "C-12" });
  let finish;
  const pending = dialog.submit(
    () =>
      new Promise((resolve) => {
        finish = resolve;
      }),
  );
  assert.equal(await dialog.submit(() => assert.fail()), false);
  dialog.open({ questionCode: "C-13" });
  finish();
  assert.equal(await pending, true);
  assert.equal(dialog.visible.value, true);
  assert.equal(dialog.form.value.questionCode, "C-13");
});

test("原生录入表单校验通过后才能保存，失败时保留当前题目", async () => {
  const dialog = questionDialog();
  dialog.open({ questionCode: "CB-1001", correctOption: "A" });
  dialog.formRef.value = { checkValidity: () => false };
  assert.equal(await dialog.submit(() => assert.fail()), false);
  assert.equal(dialog.visible.value, true);
  dialog.formRef.value.checkValidity = () => true;
  const saved = await dialog.submit((draft) => assert.equal(draft.questionCode, "CB-1001"));
  assert.equal(saved, true);
  assert.equal(dialog.visible.value, false);
});
