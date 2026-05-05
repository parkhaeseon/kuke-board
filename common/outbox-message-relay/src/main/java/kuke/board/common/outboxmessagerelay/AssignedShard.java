package kuke.board.common.outboxmessagerelay;

import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

// shard를 각 애플리케이션에 균등하게 할당하기 위한 class

@Getter
public class AssignedShard {
    private List<Long> shards; // 지금 애플리케이션이 할당된 shard를 list로 만들어서 반환. 즉, 애플리케이션에 할당된 shard 번호들.

    // parameter : 지금 실행된 application Id, 코디네이터에의해서 지금 실행되어 있는 application 목록, 샤드 개수
    public static AssignedShard of(String appId, List<String> appIds, long shardCount) {
        AssignedShard assignedShard = new AssignedShard();
        assignedShard.shards = assign(appId, appIds, shardCount);
        return assignedShard;
    }

    private static List<Long> assign(String appId, List<String> appIds, long shardCount) {

        // 지금 application의 index를 찾아줌.
        int appIndex = findAppIndex(appId, appIds);
        if(appIndex == -1) {
            // 만약 -1이라면, 할당할 shard가 없다는 의미.
            return List.of(); // 빈 list 반환
        }

        // 인덱스를 통해서 start와 end 사이에 있는 범위가 이 application이 할당된 shard가 됨.
        long start = appIndex * shardCount / appIds.size();
        long end = (appIndex + 1) * shardCount / appIds.size() - 1;

        return LongStream.rangeClosed(start, end).boxed().toList();
    }

    // application Id가 지금 실행된 application 목록을 이제 정렬된 상태로 가지고 있을 것이고,
    // 그 목록에서 현재 application Id가 몇번째 있는지 반환.
    private static int findAppIndex(String appId, List<String> appIds) {

        /**
         * 여기들어가있는 application id들은 각각 독립적인 인덱스를 반환해서
         * 그 인덱스를 통해서 범위를 만들어줄수있음.
         */

        for(int i = 0; i < appIds.size(); i++) {
            if(appId.equals(appIds.get(i))) {
                return i;
            }
        }
        return -1;
    }
}
