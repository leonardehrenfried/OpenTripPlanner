package org.opentripplanner.street.search;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.opentripplanner.astar.model.ShortestPathTree;
import org.opentripplanner.street.api.path.StreetPath;
import org.opentripplanner.street.api.path.VertexArrival;
import org.opentripplanner.street.api.search.StreetSearchTree;
import org.opentripplanner.street.model.edge.Edge;
import org.opentripplanner.street.model.vertex.Vertex;
import org.opentripplanner.street.path.DefaultVertexArrival;
import org.opentripplanner.street.search.state.State;

/// A [StreetSearchTree] backed by the shortest-path tree of the A* search, see
/// [StreetSearchBuilder#getSearchTree()].
final class DefaultStreetSearchTree implements StreetSearchTree {

  private final ShortestPathTree<State, Edge, Vertex> tree;

  DefaultStreetSearchTree(ShortestPathTree<State, Edge, Vertex> tree) {
    this.tree = tree;
  }

  @Override
  public boolean isTerminated() {
    return tree.isTerminated();
  }

  @Override
  @Nullable
  public Duration durationAt(Vertex vertex) {
    var state = tree.getState(vertex);
    return state == null ? null : Duration.ofSeconds(state.getElapsedTimeSeconds());
  }

  @Override
  @Nullable
  public StreetPath pathAt(Vertex vertex) {
    var state = tree.getState(vertex);
    return state == null ? null : DefaultVertexArrival.of(state).toPath();
  }

  @Override
  @Nullable
  public VertexArrival arrivalAt(Vertex vertex) {
    var state = tree.getState(vertex);
    return state == null ? null : DefaultVertexArrival.of(state);
  }

  @Override
  public List<Edge> edgesTo(Vertex vertex) {
    var state = tree.getState(vertex);
    if (state == null) {
      return List.of();
    }
    var edges = new ArrayList<Edge>();
    for (Edge edge : state.listBackEdges()) {
      edges.add(edge);
    }
    // An arriveBy search walks backward in time, so its back edges are already chronological
    return state.getRequest().arriveBy() ? edges : edges.reversed();
  }
}
