/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：pages.js 功能：笔记分页阅读 */
const article = document.querySelector("article");
const sections = Array.from(article.querySelectorAll("h2"), (heading) => {
  const section = document.createElement("section");
  heading.before(section);
  while (
    section.nextElementSibling &&
    (section.nextElementSibling === heading ||
      section.nextElementSibling.tagName !== "H2")
  ) {
    section.append(section.nextElementSibling);
  }
  return section;
});
const nav = document.createElement("nav");
nav.innerHTML = "<button>上一节</button><span></span><button>下一节</button>";
const [back, counter, next] = nav.children;
function show(index) {
  sections.forEach((section, i) => {
    section.hidden = i !== index;
  });
  counter.textContent = index + 1 + " / " + sections.length;
  back.disabled = index === 0;
  next.disabled = index === sections.length - 1;
  back.onclick = () => show(index - 1);
  next.onclick = () => show(index + 1);
}
article.append(nav);
show(0);
