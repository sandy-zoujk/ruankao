<script setup>
import { ref, watch } from "vue";

const props = defineProps({ modelValue: Boolean });
const emit = defineEmits(["update:modelValue"]);
const progress = ref(0);
const dragging = ref(false);
let pointerId = null;
let startX;
let travel;

function start(event) {
  if (props.modelValue || pointerId !== null || !event.isPrimary || event.button !== 0) return;
  const handle = event.currentTarget;
  travel = handle.parentElement.clientWidth - handle.offsetWidth;
  if (travel <= 0) return;
  startX = event.clientX - progress.value * travel;
  pointerId = event.pointerId;
  handle.setPointerCapture(pointerId);
  dragging.value = true;
}

function move(event) {
  if (event.pointerId !== pointerId) return;
  progress.value = Math.min(1, Math.max(0, (event.clientX - startX) / travel));
}

function finish(event) {
  if (event.pointerId !== pointerId) return;
  move(event);
  pointerId = null;
  dragging.value = false;
  if (progress.value * travel >= travel - 4) {
    progress.value = 1;
    emit("update:modelValue", true);
  } else {
    progress.value = 0;
  }
}

function reset() {
  pointerId = null;
  dragging.value = false;
  progress.value = 0;
}

function step(event) {
  if (dragging.value || props.modelValue) return;
  const direction = { ArrowRight: 1, ArrowUp: 1, ArrowLeft: -1, ArrowDown: -1 }[event.key];
  if (!direction) return;
  event.preventDefault();
  progress.value = Math.max(0, Math.round(progress.value * 10) + direction) / 10;
  if (progress.value === 1) emit("update:modelValue", true);
}

watch(() => props.modelValue, (passed) => {
  if (!passed) reset();
});
</script>

<template>
  <div class="verify-track" :class="{ dragging, passed: modelValue }"
    :style="{ '--progress': modelValue ? 1 : progress }">
    <div class="verify-rail">
      <div class="verify-fill"></div>
      <span class="verify-label" aria-live="polite">{{ modelValue ? "验证通过" : "按住滑块，向右拖到底" }}</span>
      <span class="verify-target" aria-hidden="true"></span>
      <button class="verify-handle" type="button" role="slider"
        aria-label="向右滑动验证，可按右方向键" aria-valuemin="0" aria-valuemax="100"
        :aria-valuenow="modelValue ? 100 : Math.round(progress * 100)"
        @pointerdown="start" @pointermove="move" @pointerup="finish"
        @lostpointercapture="dragging && reset()" @pointercancel="reset"
        @keydown="step" @blur="!dragging && !modelValue && reset()">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path v-if="modelValue" class="check" pathLength="1" d="M5 12l4.5 4.5L19 7" />
          <path v-else d="M4 12h15m-6-6 6 6-6 6" />
        </svg>
      </button>
    </div>
  </div>
</template>

<style scoped>
.verify-track {
  --diameter: 44px;
  --motion: 360ms cubic-bezier(.2,.8,.25,1);
  background: #f0f5f3;
  border: 1px solid #dce8e3;
  border-radius: 40px;
  padding: 5px;
  user-select: none;
}
.verify-rail { position: relative; height: var(--diameter); }
.verify-fill, .verify-handle, .verify-target {
  position: absolute;
  inset-block: 0;
  border-radius: 40px;
}
.verify-fill {
  left: 0;
  width: calc(var(--diameter) + (100% - var(--diameter)) * var(--progress));
  background: linear-gradient(90deg, #d7f2e7, #abe0d1);
  transition: width var(--motion);
}
.verify-label {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  color: #46655e;
  font-size: 14px;
  opacity: clamp(0, 1 - var(--progress) * 5, 1);
  transition: opacity 160ms;
  pointer-events: none;
}
.verify-target {
  right: 0;
  width: var(--diameter);
  border: 1.5px dashed #9bbdb4;
}
.verify-handle {
  left: calc((100% - var(--diameter)) * var(--progress));
  display: grid;
  place-items: center;
  width: var(--diameter);
  border: none;
  cursor: grab;
  touch-action: none;
  color: white;
  background: linear-gradient(140deg, #228b7d, #105c54);
  box-shadow: 0 3px 9px #114c4433, inset 0 1px 1px #ffffff40;
  transition: left var(--motion), box-shadow .2s;
}
.verify-handle:focus-visible { outline: 3px solid #90cabc; outline-offset: 2px; }
.verify-handle svg {
  width: 23px;
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
  transition: transform .18s;
  pointer-events: none;
}
.verify-track:not(.passed,.dragging) .verify-handle:hover svg { transform: translateX(2px); }
.dragging { --motion: 0s; border-color: #96cbbd; }
.dragging .verify-handle { cursor: grabbing; box-shadow: 0 4px 14px #105c5450; }
.passed { background: #daf3e9; border-color: #a5d9c9; }
.passed .verify-fill { background: transparent; }
.passed .verify-label { opacity: 1; font-weight: 600; color: #136355; }
.passed .verify-handle { cursor: default; }
.check { stroke-dasharray: 1; animation: draw .24s ease-out; }
@keyframes draw { from { stroke-dashoffset: 1; } }
@media (prefers-reduced-motion: reduce) {
  .verify-track, .verify-track * { transition: none; animation: none; }
}
</style>
