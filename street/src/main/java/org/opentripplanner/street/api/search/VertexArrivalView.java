package org.opentripplanner.street.api.search;

import org.locationtech.jts.geom.Coordinate;
import org.opentripplanner.street.model.vertex.Vertex;

/// What a callback of a running street search may read about the search's progress at a vertex.
///
/// In the A* literature this is called a label or node. See [[org.opentripplanner.street.api.path.VertexArrival]]
///
/// This is the part of it which is cheap to read: the search [StreetSkipEdgeStrategy] once for
/// every edge it relaxes, so reading it must not allocate.
///
/// Use [StreetSearchTree#pathAt(Vertex)] to get the path to a vertex once the search has run.
public interface VertexArrivalView {
  /// The vertex the search has reached.
  /// Please do not add new dependencies on this method.
  @Deprecated
  Vertex getVertex();

  /// The time since the start of the search, in seconds. It counts backwards from the start in an
  /// arriveBy search.
  long getElapsedTimeSeconds();

  /// The distance traversed since the start of the search.
  double getTraversalDistanceMeters();

  /// Whether a path can end here, for example because no rented vehicle still has to be returned.
  boolean isFinal();

  Coordinate coordinate();
}
