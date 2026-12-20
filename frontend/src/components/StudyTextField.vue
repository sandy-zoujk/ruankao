<!-- 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：StudyTextField.vue 功能：学习记录文本录入及字段提示 -->
<script setup>
import { ref, useId } from "vue";

const value = defineModel({ type: String });
const props = defineProps({
  label: { type: String, required: true },
  rows: Number,
  placeholder: String,
  requiredMessage: String,
  pattern: String,
  patternMessage: String,
});

const id = useId();
const error = ref("");

function check(event) {
  const { validity } = event.target;
  if (validity.valueMissing) error.value = props.requiredMessage;
  else if (validity.patternMismatch) error.value = props.patternMessage;
  else error.value = "";
}
</script>

<template>
  <div class="study-field" @focusout="check" @input="check">
    <label :for="id" :class="{ mandatory: requiredMessage }">{{ label }}</label>
    <textarea
      v-if="rows"
      :id="id"
      v-model="value"
      :rows="rows"
      :required="!!requiredMessage"
      :placeholder="placeholder"
      :aria-invalid="!!error"
      :aria-describedby="error ? id + '-error' : undefined"
      @invalid.prevent="check"
    ></textarea>
    <input
      v-else
      :id="id"
      v-model="value"
      :pattern="pattern"
      :required="!!requiredMessage"
      :placeholder="placeholder"
      :aria-invalid="!!error"
      :aria-describedby="error ? id + '-error' : undefined"
      @invalid.prevent="check"
    />
    <small v-if="error" :id="id + '-error'" role="alert">{{ error }}</small>
  </div>
</template>
