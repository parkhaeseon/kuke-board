package kuke.board.common.event;

import kuke.board.common.dataserializer.DataSerializer;
import lombok.Getter;

// 이벤트 통신에 활용되는 그런 통신을 위한 클래스
@Getter
public class Event<T extends EventPayload> {
    private Long eventId; // 이벤트 고유의 아이디
    private EventType type; // 이벤트가 어떤 타입인지
    private T payload; // 이벤트가 어떤 데이터를 가지고 있는지

    // 팩토리 메소드
    public static Event<EventPayload> of(Long eventId, EventType type, EventPayload payload) {
        Event<EventPayload> event = new Event<>();
        event.eventId = eventId;
        event.type = type;
        event.payload = payload;
        return event;
    }

    /**
     * 이벤트를 카프카로 전달할 때, json으로 변환(직렬화)하고 다시 역직렬화하고 그런 식으로 활용
     */

    // 이벤트 클래스를 Json으로 변환
    public String toJson() {
        return DataSerializer.serialize(this);
    }

    // Json 데이터를 받아서, 이벤트 객체로 다시 변환해주는 메소드
    public static Event<EventPayload> fromJson(String json) {
        // json을 EventRaw로 변경
        EventRaw eventRaw = DataSerializer.deserialize(json, EventRaw.class);

        if(eventRaw == null) {
            return null;
        }

        Event<EventPayload> event = new Event<>();
        event.eventId = eventRaw.getEventId();
        event.type = EventType.from(eventRaw.getType()); // String 데이터를 전달해서 enum으로 바꿈
        event.payload = DataSerializer.deserialize(eventRaw.getPayload(), event.type.getPayloadClass());

        return event;
    }

    // 타입에 따라서, payload가 어떤 class 타입인지 달라지게 되는데,
    // 그걸 알기 위해서, 처음에는 일단 String이랑 Object 타입으로 받아서 처리.
    @Getter
    private static class EventRaw {
        private Long eventId;
        private String type;
        private Object payload;
    }
}
