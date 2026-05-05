package kuke.board.article.service.response;

import lombok.Data;

import java.util.List;

@Data
public class ArticlePageResponse {
    private List<ArticleResponse> articles;
    private Long articleCount;

    // 팩토리 메소드
    public static ArticlePageResponse of(List<ArticleResponse> articles, Long articleCount) {
        ArticlePageResponse response = new ArticlePageResponse();
        response.articles = articles;
        response.articleCount = articleCount;
        return response;
    }
}
