package org.opentripplanner.street.nearbystop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.opentripplanner.core.model.id.FeedScopedId;
import org.opentripplanner.street.api.nearbystop.NearbyStop;
import org.opentripplanner.street.api.request.StreetSearchRequest;
import org.opentripplanner.street.model.StreetModelFactory;
import org.opentripplanner.street.model.StreetTraversalPermission;
import org.opentripplanner.street.search.state.State;
import org.opentripplanner.street.search.state.TestStateBuilder;

class NearbyStopFinderVisitorTest {

  static final FeedScopedId STOP = new FeedScopedId("F", "stop-1");
  static final FeedScopedId AREA_STOP_ID = new FeedScopedId("A", "area-1");

  @Test
  void collectsTransitStops() {
    var visitor = new NearbyStopFinderVisitor(Set.of(), Set.of(), false, false);

    var state = TestStateBuilder.ofWalking().streetEdge().stop(STOP).build();
    visitor.visitVertex(state);

    var expected = NearbyStop.nearbyStopForState(state, STOP);
    var found = visitor.transitStopsFound();
    assertEquals(1, found.size());
    assertEquals(expected.stopId(), found.getFirst().stopId());
    assertEquals(expected.distance(), found.getFirst().distance());
  }

  @Test
  void skipsOriginVertices() {
    var state = TestStateBuilder.ofWalking().streetEdge().stop(STOP).build();
    var originVertices = Set.of(state.getVertex());
    var visitor = new NearbyStopFinderVisitor(originVertices, Set.of(), false, false);

    visitor.visitVertex(state);

    assertTrue(visitor.transitStopsFound().isEmpty());
  }

  @Test
  void skipsIgnoreStops() {
    var state = TestStateBuilder.ofWalking().streetEdge().stop(STOP).build();
    var ignoreStops = Set.of(STOP);
    var visitor = new NearbyStopFinderVisitor(Set.of(), ignoreStops, false, false);

    visitor.visitVertex(state);

    assertTrue(visitor.transitStopsFound().isEmpty());
  }

  @Test
  void skipsNonTransitVertices() {
    var visitor = new NearbyStopFinderVisitor(Set.of(), Set.of(), false, false);

    // State at a regular intersection, not a transit stop
    var state = TestStateBuilder.ofWalking().streetEdge().build();
    visitor.visitVertex(state);

    assertTrue(visitor.transitStopsFound().isEmpty());
  }

  @Test
  void collectsAreaStopsWhenFlexEnabled() {
    var vertex = StreetModelFactory.intersectionVertex(10, 10);
    var other = StreetModelFactory.intersectionVertex(10.1, 10.1);
    StreetModelFactory.streetEdge(vertex, other, StreetTraversalPermission.CAR);
    vertex.addAreaStops(Set.of(AREA_STOP_ID));

    var state = new State(vertex, StreetSearchRequest.of().withStartTime(Instant.EPOCH).build());
    var visitor = new NearbyStopFinderVisitor(Set.of(), Set.of(), false, true);
    visitor.visitVertex(state);

    assertEquals(1, visitor.statesForAreaStopIds().size());
    assertEquals(
      "[A:area-1=State{time: 1970-01-01T00:00:00Z, weight: 0.0, vertex: {10.0_10.0 lat,lng=10.0,10.0}}]",
      visitor.statesForAreaStopIds().toString()
    );
  }

  @Test
  void doesNotCollectAreaStopsWithoutCarPermission() {
    var vertex = StreetModelFactory.intersectionVertex(20, 20);
    var other = StreetModelFactory.intersectionVertex(20.1, 20.1);
    StreetModelFactory.streetEdge(vertex, other, StreetTraversalPermission.PEDESTRIAN);
    vertex.addAreaStops(Set.of(AREA_STOP_ID));

    var state = new State(vertex, StreetSearchRequest.of().withStartTime(Instant.EPOCH).build());
    var visitor = new NearbyStopFinderVisitor(Set.of(), Set.of(), false, true);
    visitor.visitVertex(state);

    assertTrue(visitor.statesForAreaStopIds().isEmpty());
  }

  @Test
  void collectsAreaStopsInReverseDirection() {
    var vertex = StreetModelFactory.intersectionVertex(30, 30);
    var other = StreetModelFactory.intersectionVertex(30.1, 30.1);
    // Create incoming CAR edge: other -> vertex
    StreetModelFactory.streetEdge(other, vertex, StreetTraversalPermission.CAR);
    vertex.addAreaStops(Set.of(AREA_STOP_ID));

    var state = new State(vertex, StreetSearchRequest.of().withStartTime(Instant.EPOCH).build());
    var visitor = new NearbyStopFinderVisitor(Set.of(), Set.of(), true, true);
    visitor.visitVertex(state);

    assertEquals(1, visitor.statesForAreaStopIds().size());
    assertEquals(
      "[A:area-1=State{time: 1970-01-01T00:00:00Z, weight: 0.0, vertex: {30.0_30.0 lat,lng=30.0,30.0}}]",
      visitor.statesForAreaStopIds().toString()
    );
  }
}
