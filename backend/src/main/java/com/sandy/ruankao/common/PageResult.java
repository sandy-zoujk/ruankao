package com.sandy.ruankao.common;

import java.util.List;

/**
 * 按实际生效的页码和页长返回列表。
 *
 * @author zoujunke
 */
public final class PageResult<T> {
  public final List<T> items;
  public final long total;
  public final int page;
  public final int size;

  public PageResult(List<T> items, long total, PageRequest request) {
    this.items = items;
    this.total = total;
    this.page = request.page;
    this.size = request.size;
  }
}
