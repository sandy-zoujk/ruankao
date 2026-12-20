/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：TraceIdHttpInterceptor.java 功能：传播请求标识 */
package com.sandy.ruankao.logging;

import java.io.IOException;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

public class TraceIdHttpInterceptor implements ClientHttpRequestInterceptor {
  @Override public ClientHttpResponse intercept(HttpRequest request, byte[] body,
      ClientHttpRequestExecution execution) throws IOException {
    String id = TraceContext.current();
    if (id != null) {
      request.getHeaders().set(TraceContext.HEADER, id);
      return execution.execute(request, body);
    }
    try (TraceContext.Scope ignored = TraceContext.open(null)) {
      request.getHeaders().set(TraceContext.HEADER, TraceContext.current());
      return execution.execute(request, body);
    }
  }
}
