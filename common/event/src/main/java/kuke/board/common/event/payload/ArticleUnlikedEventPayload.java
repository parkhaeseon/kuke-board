package kuke.board.common.event.payload;

import kuke.board.common.event.EventPayload;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArticleUnlikedEventPayload  implements EventPayload {
    private Long articleLikeId; // 2025-05-03 [Event&직렬화 모듈 구현] 강의 중 : 이건 뭐지?????????????????? 생각해봐야함.
    private Long articleId;
    private Long userId;
    private LocalDateTime createdAt;
    private Long articleLiekCount; // 게시글에 생긴 좋아요 수
}
