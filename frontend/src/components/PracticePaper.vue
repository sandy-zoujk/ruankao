<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：PracticePaper.vue 功能：试卷答题 -->
<script setup>
import { optionKeys } from "../utils/practice";
import ScreenPages from "./ScreenPages.vue";

defineProps({
  paper: { type: Object, required: true },
  reviewing: Boolean,
});
const selections = defineModel("selections", { type: Object });
</script>

<template>
  <ScreenPages :items="paper.questions" :size="1" v-slot="{ rows: [question], start }">
    <article
      v-if="question"
      class="panel practice-question"
      :class="{
        'answer-correct': reviewing && question.correct,
        'answer-wrong': reviewing && !question.correct,
      }"
    >
      <h3>{{ start + 1 }}. {{ question.content }}</h3>
      <template v-if="reviewing">
        <p>
          你的答案：{{ question.selectedOption || "未作答" }}　正确答案：{{
            question.correctOption
          }}
        </p>
        <p class="explanation"><strong>解析：</strong>{{ question.explanation || "暂无解析" }}</p>
      </template>
      <el-radio-group
        v-else
        :model-value="selections[question.id]"
        @change="selections = { ...selections, [question.id]: $event }"
        class="option-list"
      >
        <el-radio v-for="key in optionKeys" :key="key" :value="key">
          <b>{{ key }}.</b> {{ question["option" + key] }}
        </el-radio>
      </el-radio-group>
    </article>
  </ScreenPages>
</template>
