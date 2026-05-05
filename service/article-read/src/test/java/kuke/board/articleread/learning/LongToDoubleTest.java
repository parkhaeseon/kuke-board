package kuke.board.articleread.learning;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

// [게시글 목록 최적화 전략 구현 - Long&Double 학습 테스트] 강의
public class LongToDoubleTest {
    @Test
    void longToDoubleTest() {
        
        // long은 64비트로 정수값을 표현
        // double은 64비트로 부동소수점을 표현

        // long은 큰 수에 대해 정밀하게 표현 가능
        // double은 수를 표현하는 방식이 다르기 때문에 엄청 큰 수에 대해서는 정밀하게 표현이 불가능
        
        long longValue = 111_111_111_111_111_111L;
        System.out.println("longValue = " + longValue);

        double doubleValue = longValue;
        System.out.println("doubleValue = " + new BigDecimal(doubleValue).toString());

        long longValue2 = (long) doubleValue;
        System.out.println("longValue2 = " + longValue2);

        /** log 출력
         * longValue = 111111111111111111
         * doubleValue = 111111111111111104
         * longValue2 = 111111111111111104
         */
    }
}
