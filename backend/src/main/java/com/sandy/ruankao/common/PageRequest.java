package com.sandy.ruankao.common;

/**
 * 统一章节、用户与题库的分页边界。
 *
 * @author zoujunke
 */
public final class PageRequest {
  private static final int MAX_PAGE_SIZE = 100;
  public final int page;
  public final int size;

  public PageRequest(int page, int size) {
    this.page = Math.max(1, page);
    this.size = Math.max(1, Math.min(MAX_PAGE_SIZE, size));
  }

  public long offset() {
    return (long) (page - 1) * size;
  }
}
