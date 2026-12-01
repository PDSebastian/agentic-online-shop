package ro.mycode.onlineshop.ai.system;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.observation.Observation;
import org.junit.jupiter.api.Test;
import org.springframework.http.server.observation.ServerRequestObservationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class ActuatorObservationPredicateTest {

    private final ActuatorObservationPredicate predicate = new ActuatorObservationPredicate();

    @Test
    void skipsActuatorRequests() {
        // Arrange
        Observation.Context context = serverContext("/actuator/prometheus");

        // Act
        boolean observed = predicate.test("http.server.requests", context);

        // Assert
        assertThat(observed).isFalse();
    }

    @Test
    void keepsApiRequests() {
        // Arrange
        Observation.Context context = serverContext("/api/products");

        // Act
        boolean observed = predicate.test("http.server.requests", context);

        // Assert
        assertThat(observed).isTrue();
    }

    @Test
    void keepsObservationsThatAreNotServerRequests() {
        // Arrange
        Observation.Context context = new Observation.Context();

        // Act
        boolean observed = predicate.test("http.client.requests", context);

        // Assert
        assertThat(observed).isTrue();
    }

    private ServerRequestObservationContext serverContext(String path) {
        return new ServerRequestObservationContext(
                new MockHttpServletRequest("GET", path), new MockHttpServletResponse());
    }
}
