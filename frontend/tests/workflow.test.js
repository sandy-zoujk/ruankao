/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：workflow.test.js 功能：查询顺序、分页和操作确认回归 */
import test from "node:test";
import assert from "node:assert/strict";
import { ElMessageBox } from "element-plus";
import { confirmAction } from "../src/utils/confirmAction.js";
import { useLatestQuery } from "../src/composables/useLatestQuery.js";
import { pageAfterResize, pageWithinTotal } from "../src/utils/pagination.js";
import { sortPlansByDate } from "../src/utils/plans.js";

test("切换教程来源后，旧版本列表晚到也不能覆盖当前来源", async () => {
  const responses = new Map();
  const shown = [];
  const { run, loading } = useLatestQuery(
    (source) => new Promise((resolve) => responses.set(source, resolve)),
    (version, source) => shown.push([source, version]),
  );
  const first = run(12);
  const second = run(24);
  responses.get(24)(3);
  await second;
  assert.equal(loading.value, false);
  responses.get(12)(5);
  await first;
  assert.deepEqual(shown, [[24, 3]]);
});

test("旧请求失败不会提前结束新请求的加载状态", async () => {
  const pending = [];
  const { run, loading } = useLatestQuery(
    () => new Promise((resolve, reject) => pending.push({ resolve, reject })),
    () => assert.fail("失败时不得更新页面"),
  );
  const first = run();
  const second = run();
  pending[0].reject(new Error("读取失败"));
  await assert.rejects(first, /读取失败/);
  assert.equal(loading.value, true);
  pending[1].reject(new Error("超时"));
  await assert.rejects(second, /超时/);
  assert.equal(loading.value, false);
});

test("缩放时保留原首行，删除末页最后一条后退回有效页", () => {
  assert.equal(pageAfterResize(3, 10, 8), 3);
  assert.equal(pageAfterResize(3, 10, 20), 2);
  assert.equal(pageWithinTotal(3, 20, 10), 2);
  assert.equal(pageWithinTotal(1, 0, 10), 1);
});

test("日期排序不改变原列表，取消排序恢复接口顺序", () => {
  const plans = [{ planDate: "2026-10-23" }, { planDate: "2026-10-18" }];
  assert.deepEqual(sortPlansByDate(plans, "ascending"), [plans[1], plans[0]]);
  assert.deepEqual(sortPlansByDate(plans, "descending"), plans);
  assert.equal(sortPlansByDate(plans, null), plans);
  assert.equal(plans[0].planDate, "2026-10-23");
});

test("确认、取消、关闭和弹窗异常分别处理", async (t) => {
  const confirm = t.mock.method(ElMessageBox, "confirm", async () => "confirm");
  assert.equal(await confirmAction("是否删除？", "删除计划"), true);
  for (const reason of ["cancel", "close"]) {
    confirm.mock.mockImplementation(() => Promise.reject(reason));
    assert.equal(await confirmAction("是否删除？", "删除计划"), false);
  }
  confirm.mock.mockImplementation(() => Promise.reject(new Error("弹窗异常")));
  await assert.rejects(confirmAction("是否删除？", "删除计划"), /弹窗异常/);
});
