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
public class ArticleUpdatedEventPayload  implements EventPayload {
    private Long articleId;
    private String title;
    private String content;
    private Long boardId; // 게시판 ID
    private Long writerId;
    private LocalDateTime createdAt;
    private LocalDateTime modifiedAt;
    //private Long boardArticleCount; // 게시판에 있는 게시글 총 개수이지만 여기에선 필요 없음
}
