package kuke.board.common.event;

import kuke.board.common.event.payload.*;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Getter
@RequiredArgsConstructor
public enum EventType {
    // 이벤트 타입 정의
    ARTICLE_CREATED(ArticleCreatedEventPayload.class, Topic.KUKE_BOARD_ARTICLE), // 게시글 생성
    ARTICLE_UPDATED(ArticleUpdatedEventPayload.class, Topic.KUKE_BOARD_ARTICLE), // 게시글 수정
    ARTICLE_DELETED(ArticleDeletedEventPayload.class, Topic.KUKE_BOARD_ARTICLE), // 게시글 삭제
    COMMENT_CREATED(CommentCreatedEventPayload.class, Topic.KUKE_BOARD_COMMENT), // 댓글 생성
    COMMENT_DELETED(CommentDeletedEventPayload.class, Topic.KUKE_BOARD_COMMENT), // 댓글 삭제
    ARTICLE_LIKED(ArticleLikedEventPayload.class, Topic.KUKE_BOARD_LIKE), // 게시글 좋아요
    ARTICLE_UNLIKED(ArticleUnlikedEventPayload.class, Topic.KUKE_BOARD_LIKE), // 게시글 좋아요 취소
    ARTICLE_VIEWED(ArticleViewedEventPayload.class, Topic.KUKE_BOARD_VIEW); // 게시글 조회(100개마다 Backup)

    /**
     * EventType에서 각 타입에 대응하는 payload 클래스랑 topic을 대응시켜주면됨.
     */

    // 이 이벤트들이 어떤 payload를 가지는지 어떤 payload 타입인지
    private final Class<? extends EventPayload> payloadClass;
    // 이 이벤트들이 어떤 토픽으로 전달될 수 있는지
    private final String topic; // kafka에 대한 topic

    // 이벤트 타입을 문자열로 받아서 enum 타입으로 변환해주는 메소드
    public static EventType from(String type) {
        try {
            return valueOf(type);
        } catch (Exception e) {
            log.error("[EventType] Invalid event type: {}", type, e);
            return null;
        }
    }

    // 토픽 4개 정리
    public static class Topic {
        public static final String KUKE_BOARD_ARTICLE = "kuke-board-article";
        public static final String KUKE_BOARD_COMMENT = "kuke-board-comment";
        public static final String KUKE_BOARD_LIKE = "kuke-board-like";
        public static final String KUKE_BOARD_VIEW = "kuke-board-view";
    }
}
