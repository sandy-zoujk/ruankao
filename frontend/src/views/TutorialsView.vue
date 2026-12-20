<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：TutorialsView.vue 功能：在线教程页面 -->
<script setup>
import PageSkeleton from "../components/PageSkeleton.vue";
import EmptyState from "../components/EmptyState.vue";
import { useTutorialReading } from "../composables/useTutorialReading";
import StudyHint from "../components/StudyHint.vue";
import ScreenPages from "../components/ScreenPages.vue";
import { useScreenRows } from "../composables/useScreenRows";
import { sanitizeHtml } from "../utils/sanitizeHtml";

const {
  sectionIndex,
  tutorials,
  detail,
  summary,
  chapter,
  loading,
  currentSection,
  chapters,
  load,
  openTutorial,
  complete,
} = useTutorialReading();
const displaySource = (tutorial) =>
  tutorial.sourceUrl?.startsWith("/notes/") ? "知行软考自编" : tutorial.sourceName;
const cardRows = useScreenRows(273, 168);
</script>
<template>
  <PageSkeleton v-if="loading" label="正在读取教程内容" />
  <div v-show="!loading">
    <template v-if="detail">
      <div class="page-actions">
        <div>
          <el-button link type="primary" @click="detail = null">← 返回教程列表</el-button>
          <StudyHint as="h2" :text="detail.summary">{{ detail.title }}</StudyHint>
        </div>
        <a :href="detail.source.sourceUrl" target="_blank" rel="noopener noreferrer"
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
            <div class="tutorial-content" v-html="sanitizeHtml(currentSection.contentHtml)"></div>
          </article>
          <div class="section-nav">
            <el-button :disabled="!sectionIndex" @click="sectionIndex--">上一节</el-button>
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
          <StudyHint as="strong" text="完成小节后自动累计进度，教程内容均保留原始来源。"
            >按章节阅读</StudyHint
          >
        </div>
        <el-select v-model="chapter" clearable placeholder="全部章节" @change="load"
          ><el-option v-for="c in chapters" :key="c" :label="c" :value="c"
        /></el-select>
      </div>
      <section class="panel tutorial-progress">
        <div>
          <span>整体学习进度</span
          ><strong>{{ summary.completedCount }}/{{ summary.sectionCount }} 小节</strong>
        </div>
        <el-progress :percentage="summary.progress" />
      </section>
      <EmptyState
        v-if="!tutorials.length"
        message="暂无已发布教程，请联系管理员添加并发布来源"
        action="重新加载"
        @proceed="load"
      />
      <ScreenPages v-else :key="chapter" :items="tutorials" :size="cardRows * 3" v-slot="{ rows }">
        <div class="tutorial-grid">
          <article v-for="tutorial in rows" :key="tutorial.sourceId" class="panel tutorial-card">
            <el-tag effect="plain">{{ tutorial.chapter }}</el-tag>
            <StudyHint as="h3" :text="tutorial.summary">{{ tutorial.title }}</StudyHint>
            <el-progress :percentage="tutorial.progress" />
            <div>
              <small>来源：{{ displaySource(tutorial) }}</small
              ><el-button link type="primary" @click="openTutorial(tutorial)">继续学习</el-button>
            </div>
          </article>
        </div>
      </ScreenPages>
    </template>
  </div>
</template>
