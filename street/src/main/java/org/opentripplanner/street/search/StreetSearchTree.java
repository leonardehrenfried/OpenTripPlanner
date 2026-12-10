package org.opentripplanner.street.search;

import java.time.Duration;
import org.jspecify.annotations.Nullable;
import org.opentripplanner.astar.model.ShortestPathTree;
import org.opentripplanner.street.api.path.StreetPath;
import org.opentripplanner.street.model.edge.Edge;
import org.opentripplanner.street.model.vertex.Vertex;
import org.opentripplanner.street.path.DefaultStreetPath;
import org.opentripplanner.street.search.state.State;

/// The cheapest arrivals of a street search at all the vertices it has reached, see
/// [StreetSearchBuilder#getSearchTree()].
public final class StreetSearchTree {

  private final ShortestPathTree<State, Edge, Vertex> tree;

  StreetSearchTree(ShortestPathTree<State, Edge, Vertex> tree) {
    this.tree = tree;
  }

  /// Whether the [StreetTerminationStrategy] of the search stopped it before it had explored
  /// everything it could reach. If so, a vertex which isn't in the tree may still be reachable.
  public boolean isTerminated() {
    return tree.isTerminated();
  }

  /// The duration of the cheapest path to `vertex`, or null if the search didn't reach it. This is
  /// cheap, unlike [#pathAt(Vertex)].
  @Nullable
  public Duration durationAt(Vertex vertex) {
    var state = tree.getState(vertex);
    return state == null ? null : Duration.ofSeconds(state.getElapsedTimeSeconds());
  }

  /// The cheapest path to `vertex`, in chronological order also for an arriveBy search, or null if
  /// the search didn't reach it.
  @Nullable
  public StreetPath pathAt(Vertex vertex) {
    var state = tree.getState(vertex);
    return state == null ? null : new DefaultStreetPath(state);
  }
}
