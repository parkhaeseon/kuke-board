package kuke.board.articleread.controller;

import kuke.board.articleread.client.ArticleClient;
import kuke.board.articleread.service.ArticleReadService;
import kuke.board.articleread.service.response.ArticleReadPageResonse;
import kuke.board.articleread.service.response.ArticleReadResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ArticleReadController {
    private final ArticleReadService articleReadService;

    @GetMapping("/v1/articles/{articleId}")
    public ArticleReadResponse read(@PathVariable("articleId") Long articleId) {
        return articleReadService.read(articleId);
    }

    // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 19분 20초 경
    // 페이지 번호 방식
    @GetMapping("/v1/articles")
    public ArticleReadPageResonse readAll(
            @RequestParam("boardId") Long boardId,
            @RequestParam("page") Long page,
            @RequestParam("pageSize") Long pageSize
    ) {
        return articleReadService.readAll(boardId, page, pageSize);
    }

    // [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 19분 50초 경
    // 무한스크롤 방식
    @GetMapping("/v1/articles/infinite-scroll")
    public List<ArticleReadResponse> readAllInfiniteScroll(
            @RequestParam("boardId") Long boardId,
            @RequestParam(value = "lastArticleId", required = false) Long lastArticleId, // 필수값 아님
            @RequestParam("pageSize") Long pageSize
    ) {
        return articleReadService.readAllInfiniteScroll(boardId, lastArticleId, pageSize);
    }
}
