/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：sync-owner.mjs 功能：同步自写源码的著作权人 */
import { execFileSync } from "node:child_process";
import { readFileSync, writeFileSync } from "node:fs";
import { fileURLToPath } from "node:url";

process.chdir(fileURLToPath(new URL("../", import.meta.url)));
const software = JSON.parse(readFileSync("frontend/software.json", "utf8"));
const owner = software.owner.trim() || "[配置项]";
if (/[*]\/|--|[<>\r\n]/.test(owner)) {
  throw new Error("著作权人名称不能包含换行或注释分隔符");
}
// 只替换带本项目文件标记的头部，保留依赖声明和正文中的署名。
const prefix = software.name + " " + software.version + "  著作权人：";
const files = execFileSync("git", ["ls-files", "-z"], { encoding: "utf8" });
for (const file of files.split("\0")) {
  if (!/\.(java|vue|js|mjs|css|html|sql|xml|yml)$/.test(file)) continue;
  const source = readFileSync(file, "utf8");
  const start = source.indexOf(prefix);
  if (start < 0 || start > 100) continue;
  const end = source.indexOf("  文件：", start);
  if (end < 0 || end > source.indexOf("\n", start)) continue;
  const updated = source.slice(0, start) + prefix + owner + source.slice(end);
  if (updated !== source) writeFileSync(file, updated);
}
