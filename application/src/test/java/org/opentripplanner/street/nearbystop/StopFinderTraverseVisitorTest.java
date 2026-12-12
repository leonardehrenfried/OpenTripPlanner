package org.opentripplanner.street.nearbystop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.opentripplanner.street.api.nearbystop.NearbyStop;
import org.opentripplanner.street.search.state.TestStateBuilder;
import org.opentripplanner.transit.model._data.TransitRepositoryForTest;
import org.opentripplanner.transit.model.site.RegularStop;

class StopFinderTraverseVisitorTest {

  static final RegularStop STOP = TransitRepositoryForTest.of().stop("a-stop", 1, 1).build();

  @Test
  void deduplicateStops() {
    var visitor = new StopFinderTraverseVisitor(1000);

    assertEquals(List.of(), visitor.stopsFound());
    var state1 = TestStateBuilder.ofWalking().streetEdge().stop(STOP).build();

    visitor.visitVertex(state1);

    var expected = List.of(summary(NearbyStop.nearbyStopForState(state1, STOP.getId())));

    assertEquals(expected, summaries(visitor.stopsFound()));

    visitor.visitVertex(state1);

    assertEquals(expected, summaries(visitor.stopsFound()));

    // taking a different path to the same stop
    var state2 = TestStateBuilder.ofWalking().streetEdge().streetEdge().stop(STOP).build();

    visitor.visitVertex(state2);

    assertEquals(expected, summaries(visitor.stopsFound()));
  }

  /// The stop and distance of each nearby stop, which identify it within a search.
  private static List<String> summaries(List<NearbyStop> stops) {
    return stops.stream().map(StopFinderTraverseVisitorTest::summary).toList();
  }

  private static String summary(NearbyStop stop) {
    return stop.stopId() + " at " + stop.distance();
  }
}
