package org.opentripplanner.street.path;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.opentripplanner.core.model.basic.Cost;
import org.opentripplanner.street.api.path.SerializableStreetPath;
import org.opentripplanner.street.api.path.StreetPath;
import org.opentripplanner.street.api.path.VertexArrival;
import org.opentripplanner.street.api.request.StreetSearchRequest;
import org.opentripplanner.street.model.edge.Edge;
import org.opentripplanner.street.model.vertex.Vertex;
import org.opentripplanner.street.search.state.EdgeTraverser;
import org.opentripplanner.street.search.state.State;
import org.opentripplanner.street.search.state.StateEditor;

/// A [VertexArrival] backed by the state in which a street search arrived at the vertex, in search
/// order.
///
/// Everything except [#toPath()] is cheap, because it is read from the final state or found by
/// walking the back-state chain once. For arriveBy searches the back-state chain runs backward
/// along the path, so building the chronological path means reversing it, which re-traverses
/// every edge. [#toPath()] is the only place that does so.
///
/// It holds the search states and is deliberately not serializable.
public final class DefaultVertexArrival implements VertexArrival {

  /// The largest weight which fits into a [Cost]. Larger weights are far beyond any sensible cost
  /// and are capped to it.
  private static final double MAX_WEIGHT = Integer.MAX_VALUE / 100.0;

  private final State finalState;

  private DefaultVertexArrival(State finalState) {
    this.finalState = Objects.requireNonNull(finalState);
  }

  public static DefaultVertexArrival of(State finalState) {
    return new DefaultVertexArrival(finalState);
  }

  /// Whether the search ran backward in time, so the final state is where the path starts.
  public boolean isArriveBy() {
    return finalState.getRequest().arriveBy();
  }

  /// The generalized cost, capped so that it fits into a [Cost], see [#MAX_WEIGHT].
  @Override
  public Cost generalizedCost() {
    return Cost.costOfSeconds(Math.min(finalState.getWeight(), MAX_WEIGHT));
  }

  @Override
  public Duration duration() {
    return Duration.ofSeconds(finalState.getElapsedTimeSeconds());
  }

  /// The start of the path. For arriveBy searches this is the time of the final state, otherwise
  /// the start time of the search.
  @Override
  public Instant startTime() {
    return isArriveBy() ? timeOf(finalState) : searchStartTime();
  }

  /// The end of the path. For arriveBy searches this is the start time of the search, otherwise
  /// the time of the final state.
  @Override
  public Instant endTime() {
    return isArriveBy() ? searchStartTime() : timeOf(finalState);
  }

  @Override
  public double traversalDistance() {
    return finalState.getTraversalDistanceMeters();
  }

  /// The vertex where the search ended. In chronological order this is the end of the path for
  /// depart-after searches and the start for arriveBy searches.
  public Vertex finalVertex() {
    return finalState.getVertex();
  }

  @Override
  public boolean containsModeCar() {
    return finalState.containsModeCar();
  }

  @Override
  public boolean containsOnlyWalkMode() {
    return finalState.containsOnlyWalkMode();
  }

  /// Continue the street search along the edges of `other`, after a gap which is not part of the
  /// street network, like a ride on a flexible trip. The search is restarted with the same request
  /// at the start of `other`, `gap` after this arrival ends. For arriveBy searches it is restarted
  /// at the end of `other`, `gap` before this arrival starts. Since a search starts at a whole
  /// second, the time of the final state is rounded in the direction of the search first.
  ///
  /// The returned arrival contains only the edges of `other`. Use
  /// [StreetPath#concat(VertexArrival...)] to combine it with this arrival and the gap.
  ///
  /// @param other a [StreetPath] or another [DefaultVertexArrival]; its states are not
  ///              reversed, only its edges are used
  /// @return Empty if the edges can't be traversed
  public Optional<VertexArrival> continueSearchAfter(Duration gap, VertexArrival other) {
    return continueSearchAfter(gap, Segment.of(other));
  }

  /// Continue the street search along the edges of a stored path, like a transfer, see
  /// [#continueSearchAfter(Duration, VertexArrival)].
  ///
  /// @param other a path with at least one edge
  /// @return Empty if the edges can't be traversed
  public Optional<VertexArrival> continueSearchAfter(Duration gap, SerializableStreetPath other) {
    return continueSearchAfter(gap, Segment.of(other));
  }

  private Optional<VertexArrival> continueSearchAfter(Duration gap, Segment segment) {
    boolean arriveBy = isArriveBy();
    var restartTime = arriveBy ? finalState.getTime().minus(gap) : finalState.getTime().plus(gap);
    var request = StreetSearchRequest.copyOf(finalState.getRequest())
      .withStartTime(restartTime)
      .build();
    var startState = new StateEditor(arriveBy ? segment.to() : segment.from(), request).makeState();
    var edgesInSearchOrder = arriveBy ? segment.edges().reversed() : segment.edges();
    return EdgeTraverser.traverseEdges(startState, edgesInSearchOrder).map(
      DefaultVertexArrival::of
    );
  }

  /// Build the chronological path. For arriveBy searches this reverses the state chain, which is
  /// expensive, so only call it for arrivals which are actually used, like when mapping the legs
  /// of an itinerary. Every call builds a new path.
  @Override
  public StreetPath toPath() {
    var chronologicalFinalState = isArriveBy() ? finalState.reverse() : finalState;
    var states = new ArrayList<State>();
    for (State s : chronologicalFinalState.listBackStates()) {
      states.add(s);
    }
    Collections.reverse(states);
    var edges = new ArrayList<Edge>(states.size() - 1);
    for (int i = 1; i < states.size(); i++) {
      edges.add(states.get(i).getBackEdge());
    }
    return new DefaultStreetPath(states, edges);
  }

  /// The edges of the path, found by walking the back-state chain once without reversing it.
  @Override
  public SerializableStreetPath toSerializable() {
    return new DefaultSerializableStreetPath(segment().edges());
  }

  /// Two arrivals are equal if they wrap the same final state of a search.
  @Override
  public boolean equals(Object o) {
    return o instanceof DefaultVertexArrival other && finalState == other.finalState;
  }

  @Override
  public int hashCode() {
    return System.identityHashCode(finalState);
  }

  @Override
  public String toString() {
    return "DefaultVertexArrival{" + finalState + "}";
  }

  private Instant searchStartTime() {
    return Instant.ofEpochMilli(finalState.getRequest().startTime().toEpochMilli());
  }

  private static Instant timeOf(State state) {
    return Instant.ofEpochMilli(state.getTimeMilliseconds());
  }

  /// The edges of this arrival in chronological order, with the vertices where it starts and ends,
  /// found by walking the back-state chain once without reversing it.
  private Segment segment() {
    var edges = new ArrayList<Edge>();
    var origin = finalState;
    while (origin.getBackState() != null) {
      edges.add(origin.getBackEdge());
      origin = origin.getBackState();
    }
    if (isArriveBy()) {
      // The back-state chain of an arriveBy search already runs forward in time
      return new Segment(finalState.getVertex(), origin.getVertex(), edges);
    }
    Collections.reverse(edges);
    return new Segment(origin.getVertex(), finalState.getVertex(), edges);
  }

  /// The chronological edges of a path or arrival and the vertices where it starts and ends.
  private record Segment(Vertex from, Vertex to, List<Edge> edges) {
    static Segment of(VertexArrival arrival) {
      return switch (arrival) {
        case DefaultStreetPath path -> new Segment(
          path.fromVertex(),
          path.toVertex(),
          path.edges()
        );
        case DefaultVertexArrival other -> other.segment();
        default -> throw new IllegalArgumentException("A search can't continue along " + arrival);
      };
    }

    static Segment of(SerializableStreetPath path) {
      if (path instanceof DefaultSerializableStreetPath p && !p.isEmpty()) {
        return new Segment(p.fromVertex(), p.toVertex(), p.edges());
      }
      throw new IllegalArgumentException("A search can't continue along " + path);
    }
  }
}
