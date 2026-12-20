package com.sandy.ruankao;

import com.sandy.ruankao.common.PageRequest;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class PageRequestTest {
  @Test
  void offsetDoesNotOverflowForLargePageNumbers() {
    PageRequest last = new PageRequest(Integer.MAX_VALUE, 500);
    assertEquals(100, last.size);
    assertEquals(214748364600L, last.offset());
  }

  @Test
  void invalidBoundsStartAtTheFirstItem() {
    PageRequest first = new PageRequest(-1, 0);
    assertEquals(1, first.page);
    assertEquals(1, first.size);
    assertEquals(0L, first.offset());
  }
}
