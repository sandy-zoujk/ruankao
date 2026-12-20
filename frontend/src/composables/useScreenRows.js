/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：useScreenRows.js 功能：计算可见行数 */
import { computed, onBeforeUnmount, onMounted, ref } from "vue";

// reserved 包括顶栏、筛选区、表头和分页栏，行高与 tokens.css 保持一致。
export function useScreenRows(reserved, rowHeight = 48) {
  const height = ref(window.innerHeight);
  let timer;
  function resize() {
    clearTimeout(timer);
    timer = setTimeout(() => {
      height.value = window.innerHeight;
    }, 100);
  }
  onMounted(() => window.addEventListener("resize", resize));
  onBeforeUnmount(() => {
    clearTimeout(timer);
    window.removeEventListener("resize", resize);
  });
  return computed(() => Math.max(1, Math.floor((height.value - reserved) / rowHeight)));
}
