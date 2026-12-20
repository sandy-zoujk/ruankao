/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：tutorialSource.js 功能：教程来源署名 */
import software from "../../software.json";

export function displaySource({ sourceUrl, sourceName }) {
  return sourceUrl?.startsWith("/notes/") ? software.shortName + "自编" : sourceName;
}
