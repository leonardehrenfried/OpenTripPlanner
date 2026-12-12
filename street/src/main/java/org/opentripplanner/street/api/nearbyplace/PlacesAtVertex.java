package org.opentripplanner.street.api.nearbyplace;

import java.util.Collection;
import org.opentripplanner.street.model.vertex.Vertex;

/// Tells a [NearbyPlaceSearch] which places it has found when it reaches a vertex.
@FunctionalInterface
public interface PlacesAtVertex<T> {
  /// The places at `vertex` which the search should return. The search reaches a vertex only once,
  /// but a place found at more than one vertex, like a station with several stops, should only be
  /// returned the first time, which is the nearest.
  Collection<T> placesAt(Vertex vertex);
}
