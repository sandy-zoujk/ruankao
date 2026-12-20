/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：usePagedList.js 功能：分页查询 */
import { useLatestQuery } from "./useLatestQuery";
import { onMounted, ref, watch } from "vue";
import { pageAfterResize, pageWithinTotal } from "../utils/pagination";
import { useScreenRows } from "./useScreenRows";

export function usePagedList(fetchPage, reservedHeight) {
  const pageSize = useScreenRows(reservedHeight);
  const currentPage = ref(1);
  const items = ref([]);
  const total = ref(0);
  const { loading, run: reload } = useLatestQuery(
    async () => {
      const page = currentPage.value;
      const size = pageSize.value;
      const { data } = await fetchPage({ page, size });
      return { data, page, size };
    },
    ({ data, page, size }) => {
      // 删除末页最后一条后，由页码监听器重新加载新的末页。
      const lastPage = pageWithinTotal(page, data.total, size);
      if (page > lastPage) {
        currentPage.value = lastPage;
        return;
      }
      items.value = data.items;
      total.value = data.total;
    },
  );

  function search() {
    if (currentPage.value === 1) return reload();
    currentPage.value = 1;
  }

  watch(pageSize, (size, previous) => {
    currentPage.value = pageAfterResize(currentPage.value, previous, size);
  });
  watch([currentPage, pageSize], reload);
  onMounted(reload);

  return { currentPage, pageSize, items, total, loading, reload, search };
}
