package ro.mycode.onlineshop.orders.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OrderStatusTest {

    @ParameterizedTest
    @CsvSource({"NEW,PAID", "NEW,CANCELLED", "PAID,SHIPPED", "PAID,CANCELLED"})
    void allowsDocumentedTransitions(OrderStatus from, OrderStatus to) {
        // Act + Assert
        assertThat(from.canTransitionTo(to)).isTrue();
    }

    @ParameterizedTest
    @CsvSource({"NEW,SHIPPED", "NEW,NEW", "PAID,NEW", "PAID,PAID", "SHIPPED,CANCELLED", "SHIPPED,PAID",
            "CANCELLED,NEW", "CANCELLED,PAID"})
    void rejectsEveryOtherTransition(OrderStatus from, OrderStatus to) {
        // Act + Assert
        assertThat(from.canTransitionTo(to)).isFalse();
    }
}
