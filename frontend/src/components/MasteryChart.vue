<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：MasteryChart.vue 功能：章节掌握度图 -->
<script setup>
import { onMounted, onBeforeUnmount, ref, watch } from "vue";
import { init, use } from "echarts/core";
import { BarChart } from "echarts/charts";
import { GridComponent, TooltipComponent } from "echarts/components";
import { SVGRenderer } from "echarts/renderers";
import { weakestChapters } from "../utils/dashboard";

use([BarChart, GridComponent, TooltipComponent, SVGRenderer]);
const props = defineProps({ chapters: Array });
const canvas = ref(null);
let chart, observer;
function draw() {
  if (!chart) return;
  const rows = weakestChapters(props.chapters);
  const theme = getComputedStyle(canvas.value);
  const color = (name) => theme.getPropertyValue("--" + name).trim();
  chart.setOption({
    animation: false,
    grid: { left: 0, top: 4, right: 52, bottom: 4, containLabel: true },
    tooltip: {
      trigger: "item",
      renderMode: "richText",
      formatter: "{b}  {c}%",
      backgroundColor: color("white"),
      shadowBlur: 0,
      borderColor: color("line"),
    },
    textStyle: { fontFamily: color("sans"), color: color("ink") },
    xAxis: { type: "value", max: 100, show: false },
    yAxis: {
      type: "category",
      inverse: true,
      data: rows.map((row) => row.name),
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: {
        interval: 0,
        fontSize: 14,
        margin: 16,
        color: color("ink"),
        width: 160,
        overflow: "breakAll",
      },
    },
    series: [
      {
        type: "bar",
        barWidth: "48%",
        barMaxWidth: 28,
        label: {
          show: true,
          position: "right",
          distance: 8,
          formatter: "{c}%",
          fontSize: 14,
          fontFamily: color("serif"),
          color: color("ink"),
        },
        data: rows.map(({ mastery }) => ({
          value: mastery,
          itemStyle: { color: color(mastery < 60 ? "action" : "sage") },
        })),
      },
    ],
  });
}
onMounted(() => {
  chart = init(canvas.value, null, { renderer: "svg" });
  observer = new ResizeObserver(() => chart.resize());
  observer.observe(canvas.value);
  draw();
});
watch(() => props.chapters, draw);
onBeforeUnmount(() => {
  observer?.disconnect();
  chart?.dispose();
});
</script>
<template>
  <div
    ref="canvas"
    class="mastery-chart"
    role="img"
    aria-label="章节掌握度，按百分比从低到高排列"
  ></div>
</template>
