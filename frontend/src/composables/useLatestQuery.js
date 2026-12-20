/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：useLatestQuery.js 功能：控制同一列表或详情的请求顺序 */
import { ref } from "vue";

// 仅用于可被下一次查询替代的读取，写入操作必须逐次处理结果。
export function useLatestQuery(fetchData, applyResult) {
  const loading = ref(false);
  let sequence = 0;

  async function run(...args) {
    const request = ++sequence;
    loading.value = true;
    try {
      const response = await fetchData(...args);
      if (request === sequence) applyResult(response, ...args);
    } finally {
      if (request === sequence) loading.value = false;
    }
  }

  return { loading, run };
}
