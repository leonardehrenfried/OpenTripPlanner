package org.opentripplanner.street.nearbyplace;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.opentripplanner.street.api.nearbyplace.PlaceAtDistance;
import org.opentripplanner.street.model.vertex.Vertex;
import org.opentripplanner.street.search.state.State;
import org.opentripplanner.street.search.state.TestStateBuilder;

class PlaceCollectorTest {

  private final Map<Vertex, List<String>> places = new HashMap<>();

  @Test
  void collectsPlacesNearestFirst() {
    var far = arrival(300, "far");
    var near = arrival(100, "near-1", "near-2");
    var collector = collector(500, 10);

    collector.visitVertex(far);
    collector.visitVertex(near);

    assertEquals(
      List.of("near-1 at 100", "near-2 at 100", "far at 300"),
      summaries(collector.nearestPlaces())
    );
  }

  @Test
  void returnsAtMostMaxResults() {
    var collector = collector(500, 1);

    collector.visitVertex(arrival(300, "far"));
    collector.visitVertex(arrival(100, "near"));

    assertEquals(List.of("near at 100"), summaries(collector.nearestPlaces()));
  }

  @Test
  void skipsEdgesBeyondTheRadius() {
    var collector = collector(200, 10);
    var skip = collector.skipEdgeStrategy();

    assertFalse(skip.shouldSkip(arrival(150), null));
    assertTrue(skip.shouldSkip(arrival(250), null));
  }

  /// Once there are enough places, the search only continues to the furthest of them, since a
  /// nearer place may still be found along another path.
  @Test
  void skipsEdgesBeyondTheFurthestPlaceOnceThereAreEnough() {
    var collector = collector(500, 1);
    var skip = collector.skipEdgeStrategy();

    collector.visitVertex(arrival(200, "place"));

    assertFalse(skip.shouldSkip(arrival(150), null));
    assertTrue(skip.shouldSkip(arrival(250), null));
  }

  private StreetNearbyPlaceSearch.PlaceCollector<String> collector(
    double radiusMeters,
    int maxResults
  ) {
    return new StreetNearbyPlaceSearch.PlaceCollector<>(
      vertex -> places.getOrDefault(vertex, List.of()),
      radiusMeters,
      maxResults
    );
  }

  /// A walk of the given distance to a vertex with the given places.
  private State arrival(int distanceMeters, String... placesAtVertex) {
    var state = TestStateBuilder.ofWalking().streetEdge(distanceMeters).build();
    places.put(state.getVertex(), List.of(placesAtVertex));
    return state;
  }

  private static List<String> summaries(List<PlaceAtDistance<String>> places) {
    return places
      .stream()
      .map(it -> it.place() + " at " + Math.round(it.distanceMeters()))
      .toList();
  }
}
