package ro.mycode.onlineshop.ai.system;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationPredicate;
import org.springframework.http.server.observation.ServerRequestObservationContext;
import org.springframework.stereotype.Component;

@Component
public class ActuatorObservationPredicate implements ObservationPredicate {

    private static final String ACTUATOR_PATH = "/actuator";

    @Override
    public boolean test(String name, Observation.Context context) {
        return !(context instanceof ServerRequestObservationContext server
                && server.getCarrier().getRequestURI().startsWith(ACTUATOR_PATH));
    }
}
