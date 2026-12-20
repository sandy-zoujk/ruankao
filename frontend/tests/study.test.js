import test from "node:test";
import assert from "node:assert/strict";
import { availableQuestions, submissionFor } from "../src/utils/practice.js";
import { localPlanDate } from "../src/utils/plans.js";
import {
  startSession,
  readProfile,
  getToken,
  clearSession,
} from "../src/utils/session.js";

test("选择章节、清空筛选和题库更新后的可用题量", () => {
  const chapters = [
    { chapter: "进度", questionCount: 8 },
    { chapter: "成本", questionCount: 11 },
  ];
  assert.equal(availableQuestions(chapters, "成本"), 11);
  assert.equal(availableQuestions(chapters, ""), 19);
  assert.equal(availableQuestions(chapters, "风险"), 0);
});

test("按卷面顺序交卷，保留漏答，排除其他试卷的答案", () => {
  const paper = [{ id: 6 }, { id: 2 }, { id: 5 }];
  assert.deepEqual(submissionFor(paper, { 5: "D", 6: "B", 8: "A" }), [
    { questionId: 6, selectedOption: "B" },
    { questionId: 2, selectedOption: null },
    { questionId: 5, selectedOption: "D" },
  ]);
});

test("元旦凌晨新建计划仍使用本地日期", () => {
  assert.equal(localPlanDate(new Date(2027, 0, 1, 0, 5)), "2027-01-01");
});

test("登录凭据与资料分开保存，退出后两者都清空", (t) => {
  const values = new Map();
  const original = Object.getOwnPropertyDescriptor(globalThis, "localStorage");
  Object.defineProperty(globalThis, "localStorage", {
    configurable: true,
    value: {
      getItem: (key) => values.get(key) ?? null,
      setItem: (key, value) => values.set(key, value),
      removeItem: (key) => values.delete(key),
    },
  });
  t.after(() => {
    if (original) Object.defineProperty(globalThis, "localStorage", original);
    else delete globalThis.localStorage;
  });
  startSession({ token: "sample", role: "ADMIN" });
  assert.equal(getToken(), "sample");
  assert.deepEqual(readProfile(), { role: "ADMIN" });
  clearSession();
  assert.equal(getToken(), null);
  assert.deepEqual(readProfile(), {});
});
