package kuke.board.article.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class PageLimitCalculatorTest {

    // page : 현재 페이지
    // pageSize : 페이지당 게시글 개수, 30
    // movablePageCount : 이동 가능한 페이지 개수, 10

    @Test
    void calculatePageLimitTest() {
        calculatePageLimitTest(1L, 30L, 10L, 301L);
        calculatePageLimitTest(7L, 30L, 10L, 301L);
        calculatePageLimitTest(10L, 30L, 10L, 301L);
        calculatePageLimitTest(11L, 30L, 10L, 601L);
        calculatePageLimitTest(12L, 30L, 10L, 601L);
    }

    void calculatePageLimitTest(Long page, Long pageSize, Long movablePageCount, Long expected) {
        Long result = PageLimitCalculator.calculatePageLimit(page, pageSize, movablePageCount);
        assertThat(result).isEqualTo(expected);
    }
}