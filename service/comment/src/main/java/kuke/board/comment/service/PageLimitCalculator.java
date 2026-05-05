package kuke.board.comment.service;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class PageLimitCalculator {

    public static Long calculatePageLimit(Long page, Long pageSize, Long movablePageCount) {
        // page : 현재 페이지
        // pageSize : 페이지당 게시글 개수, 30
        // movablePageCount : 이동 가능한 페이지 개수, 10
        return (((page - 1) / movablePageCount) + 1) * pageSize * movablePageCount + 1;
    }
}
