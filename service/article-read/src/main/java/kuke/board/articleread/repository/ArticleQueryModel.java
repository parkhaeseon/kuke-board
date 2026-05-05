package kuke.board.articleread.repository;

import kuke.board.articleread.client.ArticleClient;
import kuke.board.common.event.payload.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class ArticleQueryModel {
    // 게시글 데이터
    private Long articleId;
    private String title;
    private String content;
    private Long boardId;
    private Long writerId;
    private LocalDateTime createdAt;
    private LocalDateTime modifiedAt;
    // 댓글수
    private Long articleCommentCount;
    // 좋아요수
    private Long articleLikeCount;

    // 이 메소드가 실행된거는 Article Query Model이 최초로 생성되는 상황
    // 팩토리 메소드
    public static ArticleQueryModel create(ArticleCreatedEventPayload payload) {
        ArticleQueryModel model = new ArticleQueryModel();
        model.articleId = payload.getArticleId();
        model.title = payload.getTitle();
        model.content = payload.getContent();
        model.boardId = payload.getBoardId();
        model.writerId = payload.getWriterId();
        model.createdAt = payload.getCreatedAt();
        model.modifiedAt = payload.getModifiedAt();
        model.articleCommentCount = 0L;
        model.articleLikeCount = 0L;
        return model;
    }

    // Redis에 데이터가 없으면 Client Class들로 Command 서버에 데이터를 요청할건데
    // 그 서버로부터 받아올 ArticleQueryModel 팩티로 메소드
    public static ArticleQueryModel create(ArticleClient.ArticleResponse article, Long commentCount, Long likeCount) {
        ArticleQueryModel model = new ArticleQueryModel();
        model.articleId = article.getArticleId();
        model.title = article.getTitle();
        model.content = article.getContent();
        model.boardId = article.getBoardId();
        model.writerId = article.getWriterId();
        model.createdAt = article.getCreatedAt();
        model.modifiedAt = article.getModifiedAt();
        model.articleCommentCount = commentCount;
        model.articleLikeCount = likeCount;
        return model;
    }

    // 게시글 생성 이외에도 댓글생성삭제 좋아요생성삭제 등등 하면 아티클 쿼리 모델도 데이터 업데이트해줘야함.
    public void updateBy(CommentCreatedEventPayload payload) {
        this.articleCommentCount = payload.getArticleCommentCount();
    }

    public void updateBy(CommentDeletedEventPayload payload) {
        this.articleCommentCount = payload.getArticleCommentCount();
    }

    public void updateBy(ArticleLikedEventPayload payload) {
        this.articleLikeCount = payload.getArticleLiekCount();
    }

    public void updateBy(ArticleUnlikedEventPayload payload) {
        this.articleLikeCount = payload.getArticleLiekCount();
    }

    public void updatedBy(ArticleUpdatedEventPayload payload) {
        this.title = payload.getTitle();
        this.content = payload.getContent();
        this.boardId = payload.getBoardId();
        this.writerId = payload.getWriterId();
        this.createdAt = payload.getCreatedAt();
        this.modifiedAt = payload.getModifiedAt();
    }
}
