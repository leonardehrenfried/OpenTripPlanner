package org.opentripplanner.street.search;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.opentripplanner.street.api.search.StreetSkipEdgeStrategy;

class StreetSkipEdgeStrategyTest {

  private static final StreetSkipEdgeStrategy NEVER = (_, _) -> false;
  private static final StreetSkipEdgeStrategy ALWAYS = (_, _) -> true;

  @Test
  void maxDuration() {
    var strategy = StreetSkipEdgeStrategy.maxDuration(Duration.ofMinutes(10));

    assertFalse(strategy.shouldSkip(new TestVertexArrivalView(0), null));
    assertFalse(strategy.shouldSkip(new TestVertexArrivalView(600), null));
    assertTrue(strategy.shouldSkip(new TestVertexArrivalView(601), null));
  }

  @Test
  void orSkipsIfEitherSkips() {
    var label = new TestVertexArrivalView(0);

    assertFalse(NEVER.or(NEVER).shouldSkip(label, null));
    assertTrue(NEVER.or(ALWAYS).shouldSkip(label, null));
    assertTrue(ALWAYS.or(NEVER).shouldSkip(label, null));
  }
}
