package org.opentripplanner.street.path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.opentripplanner.core.model.basic.Cost;
import org.opentripplanner.street.api.request.StreetSearchRequest;
import org.opentripplanner.street.model.StreetMode;
import org.opentripplanner.street.model.StreetModelFactory;
import org.opentripplanner.street.model.edge.Edge;
import org.opentripplanner.street.model.edge.TestEdge;
import org.opentripplanner.street.search.state.State;
import org.opentripplanner.street.search.state.TestStateBuilder;

class DefaultVertexArrivalTest {

  private static final Instant START_TIME = Instant.parse("2007-12-03T10:15:30.00Z");

  @ParameterizedTest
  @ValueSource(booleans = { false, true })
  void cheapAccessorsReadTheFinalState(boolean arriveBy) {
    var state = search(arriveBy);
    var subject = DefaultVertexArrival.of(state);

    assertEquals(arriveBy, subject.isArriveBy());
    assertEquals(Cost.costOfSeconds(state.getWeight()), subject.generalizedCost());
    assertEquals(Duration.ofSeconds(state.getElapsedTimeSeconds()), subject.duration());
    assertSame(state.getVertex(), subject.finalVertex());
    var path = StreetPathForTest.path(state);
    assertEquals(path.startTime(), subject.startTime());
    assertEquals(path.endTime(), subject.endTime());
  }

  @ParameterizedTest
  @ValueSource(booleans = { false, true })
  void toPathIsChronological(boolean arriveBy) {
    var edgesInSearchOrder = new ArrayList<Edge>();
    var state = search(arriveBy, edgesInSearchOrder);

    var path = (DefaultStreetPath) DefaultVertexArrival.of(state).toPath();

    // An arriveBy search traverses the edges backward in time
    var chronologicalEdges = arriveBy ? edgesInSearchOrder.reversed() : edgesInSearchOrder;
    assertEquals(chronologicalEdges, path.edges());
    assertEquals(chronologicalEdges.getFirst().getFromVertex(), path.fromVertex());
    assertEquals(chronologicalEdges.getLast().getToVertex(), path.toVertex());
    var start = arriveBy ? START_TIME.minusSeconds(25) : START_TIME;
    assertEquals(start, path.startTime());
    assertEquals(start.plusSeconds(25), path.endTime());
    assertEquals(Duration.ofSeconds(25), path.duration());
    assertEquals(Cost.costOfSeconds(25), path.generalizedCost());
  }

  @Test
  void continueSearchAfter() {
    var arrival = DefaultVertexArrival.of(
      TestStateBuilder.of(request(false))
        .testEdge(b -> b.withDurationSeconds(10).withWeight(10))
        .build()
    );
    var other = StreetPathForTest.path(
      TestStateBuilder.of(request(false))
        .testEdge(b -> b.withDurationSeconds(5).withWeight(5))
        .testEdge(b -> b.withDurationSeconds(5).withWeight(5))
        .build()
    );

    var continued = arrival.continueSearchAfter(Duration.ofSeconds(60), other).orElseThrow();

    var path = continued.toPath();
    assertEquals(other.fromVertex(), path.fromVertex());
    assertEquals(other.toVertex(), path.toVertex());
    assertEquals(START_TIME.plusSeconds(70), continued.startTime());
    assertEquals(START_TIME.plusSeconds(80), continued.endTime());
    assertEquals(Duration.ofSeconds(10), continued.duration());
    assertEquals(Cost.costOfSeconds(10), continued.generalizedCost());
  }

  @ParameterizedTest
  @ValueSource(booleans = { false, true })
  void continueSearchAfterAlongAnArrival(boolean arriveBy) {
    var arrival = DefaultVertexArrival.of(search(arriveBy));
    var otherState = search(arriveBy);

    var alongArrival = arrival.continueSearchAfter(
      Duration.ofSeconds(60),
      DefaultVertexArrival.of(otherState)
    );
    var alongPath = arrival.continueSearchAfter(
      Duration.ofSeconds(60),
      StreetPathForTest.path(otherState)
    );

    assertEquals(
      ((DefaultStreetPath) alongPath.orElseThrow().toPath()).edges(),
      ((DefaultStreetPath) alongArrival.orElseThrow().toPath()).edges()
    );
  }

  @ParameterizedTest
  @ValueSource(booleans = { false, true })
  void withoutStatesIsChronological(boolean arriveBy) {
    var state = search(arriveBy);
    var expected = (DefaultStreetPath) DefaultVertexArrival.of(state).toPath();

    var path = (DefaultStreetPath) DefaultVertexArrival.of(state).withoutStates();

    assertEquals(expected.edges(), path.edges());
    assertEquals(expected.fromVertex(), path.fromVertex());
    assertEquals(expected.toVertex(), path.toVertex());
    assertEquals(expected.startTime(), path.startTime());
    assertEquals(expected.endTime(), path.endTime());
  }

  @Test
  void aPathIsItsOwnArrival() {
    var path = DefaultVertexArrival.of(search(false)).toPath();
    assertSame(path, path.toPath());
  }

  @Test
  void generalizedCostOfAHugeWeightIsCapped() {
    var start = new State(StreetModelFactory.intersectionVertex(0, 0), request(false));
    var edge = TestEdge.of(start.getVertex(), StreetModelFactory.intersectionVertex(1, 1))
      .withWeight(1e12)
      .build();

    var subject = DefaultVertexArrival.of(edge.traverse(start)[0]);

    assertEquals(Integer.MAX_VALUE, subject.generalizedCost().toCentiSeconds());
  }

  /// The values read from the final state are the same for a reversed and an unreversed state
  /// chain. This allows keeping the state of an arriveBy search in search order, and reversing it
  /// only when the path is built for an arrival which is actually used.
  @Test
  void valuesAreIdenticalForReversedAndUnreversedState() {
    var state = TestStateBuilder.ofWalking().streetEdge().streetEdge().streetEdge().build();

    var unreversed = DefaultVertexArrival.of(state);
    var reversed = DefaultVertexArrival.of(state.reverse());

    assertEquals(unreversed.duration(), reversed.duration());
    assertEquals(unreversed.generalizedCost(), reversed.generalizedCost());
    assertEquals(unreversed.containsOnlyWalkMode(), reversed.containsOnlyWalkMode());
  }

  @Test
  void equalityIsTheIdentityOfTheFinalState() {
    var state = search(false);

    assertEquals(DefaultVertexArrival.of(state), DefaultVertexArrival.of(state));
    assertNotEquals(DefaultVertexArrival.of(state), DefaultVertexArrival.of(search(false)));
  }

  /// A search over three edges. An arriveBy search traverses the edges backward in time, so each
  /// edge leads to the vertex the search is at.
  private static State search(boolean arriveBy) {
    return search(arriveBy, new ArrayList<>());
  }

  /// @param edgesInSearchOrder collects the traversed edges in the order of the search
  private static State search(boolean arriveBy, List<Edge> edgesInSearchOrder) {
    var state = new State(StreetModelFactory.intersectionVertex(0, 0), request(arriveBy));
    int[][] steps = { { 10, 10 }, { 5, 5 }, { 10, 10 } };
    for (int i = 0; i < steps.length; i++) {
      var current = state.getVertex();
      var next = StreetModelFactory.intersectionVertex(i + 1, i + 1);
      var step = steps[i];
      var edge = (arriveBy ? TestEdge.of(next, current) : TestEdge.of(current, next))
        .withDurationSeconds(step[0])
        .withWeight(step[0])
        .withDistanceMeters(step[1])
        .build();
      edgesInSearchOrder.add(edge);
      state = edge.traverse(state)[0];
    }
    return state;
  }

  private static StreetSearchRequest request(boolean arriveBy) {
    return StreetSearchRequest.of()
      .withStartTime(START_TIME)
      .withMode(StreetMode.WALK)
      .withArriveBy(arriveBy)
      .build();
  }
}
