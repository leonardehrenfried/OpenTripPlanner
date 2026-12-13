package org.opentripplanner.street.search;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.opentripplanner.street.api.search.StreetTerminationStrategy;
import org.opentripplanner.street.api.search.VertexArrivalView;

class StreetTerminationStrategyTest {

  private static final VertexArrivalView LABEL = new TestVertexArrivalView(0);

  @Test
  void maxDuration() {
    var strategy = StreetTerminationStrategy.maxDuration(Duration.ofMinutes(10));

    assertFalse(strategy.shouldTerminate(new TestVertexArrivalView(0)));
    assertFalse(strategy.shouldTerminate(new TestVertexArrivalView(600)));
    assertTrue(strategy.shouldTerminate(new TestVertexArrivalView(601)));
  }

  @Test
  void maxCountTerminatesAfterCountedLabels() {
    var strategy = StreetTerminationStrategy.maxCount(3, _ -> true);

    assertFalse(strategy.shouldTerminate(LABEL));
    assertFalse(strategy.shouldTerminate(LABEL));
    assertTrue(strategy.shouldTerminate(LABEL));
    assertTrue(strategy.shouldTerminate(LABEL));
  }

  @Test
  void maxCountDoesNotTerminateWithoutCountedLabels() {
    var strategy = StreetTerminationStrategy.maxCount(1, _ -> false);

    assertFalse(strategy.shouldTerminate(LABEL));
    assertFalse(strategy.shouldTerminate(LABEL));
  }
}
