package kuke.board.hotarticle.utils;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.*;

class TimeCalculatorUtilsTest {

    @Test
    void test() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm");

        Duration duration = TimeCalculatorUtils.calculateDurationToMidnight();
        System.out.println("LocalDateTime.now(): " + LocalDateTime.now().format(formatter));
        System.out.println("duration.getSeconds() / 60: " + duration.getSeconds() / 60); // 분
        System.out.println("duration.getSeconds() / 3600: " + duration.getSeconds() / 3600); // 시간
    }
}