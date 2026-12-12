package org.opentripplanner.street.api.nearbyplace;

import java.util.List;
import org.locationtech.jts.geom.Coordinate;

/// Finds the places nearest to a coordinate by walking distance in the street graph. What a place
/// is, is up to the caller, which tells the search which places there are at a vertex.
public interface NearbyPlaceSearch {
  /// The places nearest to `coordinate`, at most `maxResults` of them and none further away than
  /// `radiusMeters`, nearest first.
  <T> List<PlaceAtDistance<T>> findNearestPlaces(
    Coordinate coordinate,
    double radiusMeters,
    int maxResults,
    PlacesAtVertex<T> placesAtVertex
  );
}
