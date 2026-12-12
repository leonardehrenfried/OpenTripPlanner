package org.opentripplanner.street.search;

import java.util.ArrayList;
import java.util.List;
import org.opentripplanner.street.api.request.StreetSearchRequest;
import org.opentripplanner.street.model.edge.Edge;
import org.opentripplanner.street.model.vertex.Vertex;
import org.opentripplanner.street.search.state.State;

/// Finds the vertices which a single traversal of an outgoing edge of a vertex reaches, for code
/// which only needs to know how the graph is connected, like the island pruning of the graph
/// build.
///
/// The traversal follows the rules of the edges for the given request, so it also works for edges
/// which don't behave like a plain street, like the edges of escalators, pathways, vehicle rental
/// or parking. The state the edges are traversed from is created on the first call only.
public final class NeighbourTraversal {

  private final Vertex from;
  private final StreetSearchRequest request;
  private State start;

  public NeighbourTraversal(Vertex from, StreetSearchRequest request) {
    this.from = from;
    this.request = request;
  }

  /// The vertices reached by traversing `edge`, an outgoing edge of the vertex of this traversal.
  /// Empty if the request doesn't allow traversing the edge.
  public List<Vertex> traverse(Edge edge) {
    if (start == null) {
      start = new State(from, request);
    }
    var states = edge.traverse(start);
    var vertices = new ArrayList<Vertex>(states.length);
    for (State state : states) {
      vertices.add(state.getVertex());
    }
    return vertices;
  }
}
