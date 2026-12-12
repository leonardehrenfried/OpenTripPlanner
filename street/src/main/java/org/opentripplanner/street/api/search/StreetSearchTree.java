package org.opentripplanner.street.api.search;

import java.time.Duration;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.opentripplanner.street.api.path.StreetPath;
import org.opentripplanner.street.api.path.VertexArrival;
import org.opentripplanner.street.model.edge.Edge;
import org.opentripplanner.street.model.vertex.Vertex;

/// The cheapest arrivals of a street search at all the vertices it has reached.
public interface StreetSearchTree {
  /// Whether the [StreetTerminationStrategy] of the search stopped it before it had explored
  /// everything it could reach. If so, a vertex which isn't in the tree may still be reachable.
  boolean isTerminated();

  /// The duration of the cheapest path to `vertex`, or null if the search didn't reach it. This is
  /// cheap, unlike [#pathAt(Vertex)].
  @Nullable
  Duration durationAt(Vertex vertex);

  /// The cheapest path to `vertex`, in chronological order also for an arriveBy search, or null if
  /// the search didn't reach it.
  @Nullable
  StreetPath pathAt(Vertex vertex);

  /// The cheapest arrival at `vertex`, or null if the search didn't reach it. Reading its duration,
  /// cost and distance is cheap, building its path is not, see [VertexArrival].
  @Nullable
  VertexArrival arrivalAt(Vertex vertex);

  /// The edges of the cheapest path to `vertex` in chronological order, empty if the search didn't
  /// reach it or it is where the search started. Unlike [#pathAt(Vertex)] this doesn't compute the
  /// times and costs along the path.
  List<Edge> edgesTo(Vertex vertex);
}
