package kuke.board.articleread.service.response;

// [게시글 목록 최적화 전략 구현 - 서비스 & 컨트롤러] 8분 40초 경

// 페이지 번호 방식의 응답 Class

import lombok.Getter;

import java.util.List;

@Getter
public class ArticleReadPageResonse {
    private List<ArticleReadResponse> articles;
    private Long articleCount;

    public static ArticleReadPageResonse of(List<ArticleReadResponse> articles, Long articleCount) {
        ArticleReadPageResonse resonse = new ArticleReadPageResonse();
        resonse.articles = articles;
        resonse.articleCount = articleCount;
        return resonse;
    }
}
