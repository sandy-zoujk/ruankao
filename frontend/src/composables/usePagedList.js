/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：usePagedList.js 功能：分页查询 */
import { onMounted, ref, watch } from "vue";
import { useScreenRows } from "./useScreenRows";

export function usePagedList(fetchPage, reservedHeight) {
  const pageSize = useScreenRows(reservedHeight);
  const currentPage = ref(1);
  const items = ref([]);
  const total = ref(0);
  const loading = ref(false);
  let requestId = 0;

  async function reload() {
    const request = ++requestId;
    const page = currentPage.value;
    const size = pageSize.value;
    loading.value = true;
    try {
      const { data } = await fetchPage({ page, size });
      // 快速切页时，较早发出的请求可能最后才返回。
      if (request !== requestId) return;
      const lastPage = Math.max(1, Math.ceil(data.total / size));
      if (page > lastPage) {
        currentPage.value = lastPage;
        return;
      }
      items.value = data.items;
      total.value = data.total;
    } finally {
      if (request === requestId) loading.value = false;
    }
  }

  function search() {
    if (currentPage.value === 1) return reload();
    currentPage.value = 1;
  }

  watch(pageSize, (size, previous) => {
    const firstRow = (currentPage.value - 1) * previous;
    currentPage.value = Math.floor(firstRow / size) + 1;
  });
  watch([currentPage, pageSize], reload);
  onMounted(reload);

  return { currentPage, pageSize, items, total, loading, reload, search };
}
