package kuke.board.common.dataserializer;

// 유틸성 클래스로 사용

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class DataSerializer {
    private static final ObjectMapper objectMapper = initialize();

    private static ObjectMapper initialize() {
        return new ObjectMapper()
                // 시간 관련해서 직렬화 처리하려면 JavaTimeModule 필요
                .registerModule(new JavaTimeModule())
                // 역직렬화할때 없는 필드있으면 에러가 날수있는 설정인데, false로하면 에러가 안남.
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    // String 타입으로 데이터를 받아서, Class 타입으로 역직렬화 해주는 메소드
    public static <T> T deserialize(String data, Class<T> clazz) {
        try {
            return objectMapper.readValue(data, clazz);
        } catch (JsonProcessingException e) {
            log.error("[Failed to deserialize data] data = {}, clazz = {}", data, clazz, e);
            return null;
        }
    }

    // Object 타입으로 데이터를 받아서, Class 타입으로 역직렬화 해주는 메소드
    public static <T> T deserialize(Object data, Class<T> clazz) {
        return objectMapper.convertValue(data, clazz);
    }

    // object 받아서, json으로 변환
    public static String serialize(Object object) {
        try {
            return objectMapper.writeValueAsString(object);
        } catch (JsonProcessingException e) {
            log.error("[Failed to serialize data] object = {}", object, e);
            return null;
        }
    }
}
