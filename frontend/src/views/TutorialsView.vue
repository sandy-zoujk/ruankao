<script setup>
import StudyHint from "../components/StudyHint.vue";
import ScreenPages from "../components/ScreenPages.vue";
import { useScreenRows } from "../composables/useScreenRows";
import { computed, onMounted, ref } from "vue";
import { ElMessage } from "element-plus";
import { tutorialApi } from "../api";
import { sanitizeHtml } from "../utils/sanitizeHtml";

const displaySource = (tutorial) => tutorial.sourceUrl?.startsWith('/notes/') ? '软考进阶台自编' : tutorial.sourceName;
const sectionIndex = ref(0);
const cardRows = useScreenRows(273, 168);
const tutorials = ref([]);
const detail = ref(null);
const summary = ref({
  sectionCount: 0,
  completedCount: 0,
  progress: 0,
  chapters: [],
});
const chapter = ref("");
const loading = ref(false);
const currentSection = computed(
  () => detail.value?.sections[sectionIndex.value],
);
const chapters = computed(() => [
  ...new Set(summary.value.chapters.map(({ chapter }) => chapter)),
]);
async function load() {
  loading.value = true;
  try {
    const [list, progress] = await Promise.all([
      tutorialApi.list(chapter.value),
      tutorialApi.progress(),
    ]);
    tutorials.value = list.data;
    summary.value = progress.data;
  } finally {
    loading.value = false;
  }
}

async function openTutorial({ sourceId }) {
  loading.value = true;
  try {
    detail.value = (await tutorialApi.detail(sourceId)).data;
    resumeReading(detail.value.sections);
  } finally {
    loading.value = false;
  }
}

function resumeReading(sections) {
  const firstUnread = sections.findIndex((section) => !section.completed);
  sectionIndex.value = Math.max(0, firstUnread);
}

async function complete(section, value) {
  await tutorialApi.setCompleted(
    detail.value.source.id,
    section.sectionKey,
    value,
  );
  section.completed = value;
  ElMessage.success(value ? "小节已完成" : "已取消完成");
  await load();
}

onMounted(load);
</script>
<template>
  <div v-loading="loading" element-loading-text="正在读取教程内容">
    <template v-if="detail">
      <div class="page-actions">
        <div>
          <el-button link type="primary" @click="detail = null"
            >← 返回教程列表</el-button
          >
          <StudyHint as="h2" :text="detail.summary">{{
            detail.title
          }}</StudyHint>
        </div>
        <a
          :href="detail.source.sourceUrl"
          target="_blank"
          rel="noopener noreferrer"
          ><el-button>查看原文</el-button></a
        >
      </div>
      <div class="tutorial-layout">
        <aside class="panel tutorial-toc">
          <strong>小节目录</strong
          ><a
            v-for="(section, i) in detail.sections"
            :key="section.sectionKey"
            :class="{ active: sectionIndex === i }"
            href="#"
            @click.prevent="sectionIndex = i"
            >{{ i + 1 }}. {{ section.title }}</a
          >
        </aside>
        <main>
          <article
            v-if="currentSection"
            :key="currentSection.sectionKey"
            class="panel tutorial-section"
          >
            <div class="tutorial-section-head">
              <h3>{{ currentSection.title }}</h3>
              <el-checkbox
                :model-value="!!currentSection.completed"
                @change="complete(currentSection, $event)"
                >已完成</el-checkbox
              >
            </div>
            <div
              class="tutorial-content"
              v-html="sanitizeHtml(currentSection.contentHtml)"
            ></div>
          </article>
          <div class="section-nav">
            <el-button :disabled="!sectionIndex" @click="sectionIndex--"
              >上一节</el-button
            >
            <span>{{ sectionIndex + 1 }} / {{ detail.sections.length }}</span>
            <el-button
              :disabled="sectionIndex >= detail.sections.length - 1"
              @click="sectionIndex++"
              >下一节</el-button
            >
          </div>
        </main>
      </div>
    </template>
    <template v-else>
      <div class="page-actions">
        <div>
          <StudyHint
            as="strong"
            text="完成小节后自动累计进度，教程内容均保留原始来源。"
            >按章节阅读</StudyHint
          >
        </div>
        <el-select
          v-model="chapter"
          clearable
          placeholder="全部章节"
          @change="load"
          ><el-option v-for="c in chapters" :key="c" :label="c" :value="c"
        /></el-select>
      </div>
      <section class="panel tutorial-progress">
        <div>
          <span>整体学习进度</span
          ><strong
            >{{ summary.completedCount }}/{{
              summary.sectionCount
            }}
            小节</strong
          >
        </div>
        <el-progress :percentage="summary.progress" />
      </section>
      <el-empty
        v-if="!tutorials.length"
        description="暂无已发布教程，请联系管理员添加并发布来源"
      />
      <ScreenPages
        v-else
        :key="chapter"
        :items="tutorials"
        :size="cardRows * 3"
        v-slot="{ rows }"
      >
        <div class="tutorial-grid">
          <article
            v-for="tutorial in rows"
            :key="tutorial.sourceId"
            class="panel tutorial-card"
          >
            <el-tag effect="plain">{{ tutorial.chapter }}</el-tag>
            <StudyHint as="h3" :text="tutorial.summary">{{
              tutorial.title
            }}</StudyHint>
            <el-progress :percentage="tutorial.progress" />
            <div>
              <small>来源：{{ displaySource(tutorial) }}</small
              ><el-button link type="primary" @click="openTutorial(tutorial)"
                >继续学习</el-button
              >
            </div>
          </article>
        </div>
      </ScreenPages>
    </template>
  </div>
</template>
