/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：identity.test.js 功能：核对软件名称和版本 */
import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync, readdirSync } from "node:fs";

const read = path => readFileSync(new URL("../" + path, import.meta.url), "utf8");
const software = JSON.parse(read("software.json"));
const title = software.name + " " + software.version;

test("包信息、浏览器标题和后端默认名称与登记信息一致", () => {
  const pkg = JSON.parse(read("package.json"));
  assert.equal(pkg.displayName, software.name);
  assert.equal(pkg.displayVersion, software.version);
  assert.equal(pkg.description, title);
  assert.ok(read("index.html").includes("<title>" + title + "</title>"));
  const settings = read("../backend/src/main/resources/application.yml");
  assert.ok(settings.includes("APP_SOFTWARE_NAME:" + software.name + "}"));
  assert.ok(settings.includes("APP_SOFTWARE_VERSION:" + software.version + "}"));
});

test("侧栏和站内笔记使用同一简称，标题保留全称和版本", () => {
  const sidebar = read("src/components/AppSidebar.vue");
  assert.ok(sidebar.includes("{{ software.shortName }}"));
  assert.ok(sidebar.includes("{{ software.name }} {{ software.version }}"));
  const files = readdirSync(new URL("../public/notes/", import.meta.url));
  for (const file of files.filter(name => name.endsWith(".html"))) {
    const html = read("public/notes/" + file);
    assert.ok(html.includes(title + "</title>"), file);
    assert.ok(html.includes("<header>" + software.shortName + "　/"), file);
  }
});
