/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：MdcTaskDecorator.java 功能：异步追踪上下文 */
package com.sandy.ruankao.logging;

import org.springframework.core.task.TaskDecorator;

public class MdcTaskDecorator implements TaskDecorator {
  @Override public Runnable decorate(Runnable runnable) {
    return TraceContext.wrap(runnable);
  }
}
