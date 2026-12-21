/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：study.test.js 功能：学习流程回归测试 */
import test from "node:test";
import assert from "node:assert/strict";
import { availableQuestions, submissionFor, reviewAnswerText } from "../src/utils/practice.js";
import { localPlanDate } from "../src/utils/plans.js";
import { startSession, readProfile, getToken, clearSession } from "../src/utils/session.js";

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
  const original = Object.getOwnPropertyDescriptor(globalThis, "sessionStorage");
  Object.defineProperty(globalThis, "sessionStorage", {
    configurable: true,
    value: {
      getItem: (key) => values.get(key) ?? null,
      setItem: (key, value) => values.set(key, value),
      removeItem: (key) => values.delete(key),
    },
  });
  t.after(() => {
    if (original) Object.defineProperty(globalThis, "sessionStorage", original);
    else delete globalThis.sessionStorage;
  });
  startSession({ token: "sample", role: "ADMIN" });
  assert.equal(getToken(), "sample");
  assert.deepEqual(readProfile(), { role: "ADMIN" });
  clearSession();
  assert.equal(getToken(), null);
  assert.deepEqual(readProfile(), {});
});

import {
  weakestChapters,
  upcomingPlans,
  examCountdown,
  groupPlans,
} from "../src/utils/dashboard.js";
test("优先显示最弱的十章，保留原章节顺序", () => {
  const chapters = Array.from({ length: 12 }, (_, i) => ({ mastery: 90 - i }));
  const visible = weakestChapters(chapters);
  assert.equal(visible.length, 10);
  const all = weakestChapters(chapters, chapters.length);
  assert.equal(all.length, 12);
  assert.deepEqual(all.slice(0, 10), visible);
  assert.equal(all[11].mastery, 90);
  assert.equal(visible[0].mastery, 79);
  assert.equal(chapters[0].mastery, 90);
});
test("计划按本地自然日跨年分组，包含今天和其后六天", () => {
  const dates = ["2027-01-05", "2026-12-30", "2027-01-06", "2026-12-30", "2026-12-29"];
  const week = upcomingPlans(
    dates.map((planDate) => ({ planDate })),
    "2026-12-30",
  );
  assert.deepEqual(
    groupPlans(week).map((g) => g.items.length),
    [2, 1],
  );
  assert.equal(examCountdown("", "2026-12-30"), "");
  assert.equal(examCountdown("2027-01-01", "2026-12-30"), "距考试还有 2 天");
});

import { validatePassword } from "../src/utils/password.js";

test("注册和改密执行一致的长度、字符类别及字节限制", () => {
  const check = value => {
    let error;
    validatePassword({}, value, reason => { error = reason; });
    return error;
  };
  assert.ok(check("OnlyLetters"));
  assert.ok(check("Abc123!"));
  assert.ok(check("Aa1!" + "学".repeat(24)));
  assert.ok(check("Aa1 23456789"));
  assert.equal(check("Aa1!23456789"), undefined);
});

test("错题详情只显示一次答案标签，保留解析和手工填写的内容", () => {
  assert.equal(reviewAnswerText("正确答案：B\n解析：正确答案：B"), "B\n解析：正确答案：B");
  assert.equal(reviewAnswerText(" 正确答案: 42 "), "42");
  assert.equal(reviewAnswerText("按正确答案：B 复核"), "按正确答案：B 复核");
  assert.equal(reviewAnswerText("正确答案：正确答案：B"), "B");
  for (const value of [null, undefined, " ", "正确答案："]) {
    assert.equal(reviewAnswerText(value), "未记录");
  }
});
