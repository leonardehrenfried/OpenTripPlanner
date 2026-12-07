package org.opentripplanner.street.api.nearbystop;

import java.util.List;
import org.locationtech.jts.geom.Coordinate;

/// Finds the stops around a coordinate, like for the "stops by radius" queries of the APIs.
@FunctionalInterface
public interface CoordinateNearbyStopFinder {
  /// Search closest stops from a given coordinate, extending up to a specified max radius.
  ///
  /// @param coordinate   Origin
  /// @param radiusMeters Search radius from the origin in meters
  List<NearbyStop> findNearbyStops(Coordinate coordinate, double radiusMeters);
}
