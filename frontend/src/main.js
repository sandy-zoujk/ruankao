/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：main.js 功能：应用初始化 */
import zhCn from "element-plus/es/locale/lang/zh-cn";
import { createApp } from "vue";
import { createPinia } from "pinia";
import ElementPlus from "element-plus";
import "element-plus/dist/index.css";
import App from "./App.vue";
import router from "./router";
import "./styles/tokens.css";
import "./styles/main.css";
import "./styles/element.css";
import "./styles/forms.css";
import "./styles/table.css";

createApp(App).use(createPinia()).use(router).use(ElementPlus, { locale: zhCn }).mount("#app");
