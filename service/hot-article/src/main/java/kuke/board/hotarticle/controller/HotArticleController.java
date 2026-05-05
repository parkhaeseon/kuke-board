package kuke.board.hotarticle.controller;

import kuke.board.hotarticle.service.HotArticleService;
import kuke.board.hotarticle.service.response.HotArticleResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// [인기글 Consumer 구현 - 컨트롤러&컨슈머 작성]

@RestController
@RequiredArgsConstructor
public class HotArticleController {
    private final HotArticleService hotArticleService;

    @GetMapping("/v1/hot-articles/articles/date/{dateStr}")
    public List<HotArticleResponse> readAll(
            @PathVariable("dateStr") String dateStr
    ) {
        // client는 조회하고자 하는 날짜에 대해서 그냥 호출하면되고,
        // 날짜에 따라서 변경된 인기글 정보를 조회할 수 있음.
        return hotArticleService.readAll(dateStr);
    }

}
