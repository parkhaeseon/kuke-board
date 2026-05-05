package kuke.board.hotarticle.utils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class TimeCalculatorUtils {

    // 자정까지 얼마나 남았는지 반환
    public static Duration calculateDurationToMidnight() {
        LocalDateTime now = LocalDateTime.now(); // 현재 시간
        LocalDateTime midnight = now.plusDays(1).with(LocalTime.MIDNIGHT); // 하루를 더해서 00시로 바꿔줌
        return Duration.between(now, midnight); // 현재 시간에서 자정까지 얼마나 남았는지
    }
}