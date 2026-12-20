package com.sandy.ruankao.logging;

import org.springframework.core.task.TaskDecorator;

/**
 * 任务结束后恢复线程原有的日志上下文，避免串入下一次请求。
 *
 * @author zoujunke
 */
public class MdcTaskDecorator implements TaskDecorator {
  @Override public Runnable decorate(Runnable runnable) {
    return TraceContext.wrap(runnable);
  }
}
