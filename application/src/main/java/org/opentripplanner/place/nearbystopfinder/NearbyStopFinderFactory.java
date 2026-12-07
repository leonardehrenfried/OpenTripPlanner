package org.opentripplanner.place.nearbystopfinder;

import java.util.Collection;
import java.util.function.Function;
import org.locationtech.jts.geom.Envelope;
import org.opentripplanner.framework.application.OTPFeature;
import org.opentripplanner.framework.application.OTPRequestTimeoutException;
import org.opentripplanner.street.api.nearbystop.CoordinateLinker;
import org.opentripplanner.street.api.nearbystop.CoordinateNearbyStopFinder;
import org.opentripplanner.street.nearbystop.StraightLineNearbyStopFinder;
import org.opentripplanner.street.nearbystop.StreetCoordinateNearbyStopFinder;
import org.opentripplanner.street.nearbystop.StreetNearbyStopFinder;
import org.opentripplanner.transit.model.site.RegularStop;

/// Creates the nearby stop finders of the street module, configured for the application: the
/// street search aborts when the request times out, and finds the area stops of flex trips when
/// flex routing is on.
public final class NearbyStopFinderFactory {

  private NearbyStopFinderFactory() {}

  /// A finder searching the street graph from vertices.
  public static StreetNearbyStopFinder.Builder street() {
    return StreetNearbyStopFinder.of()
      .withAreaStops(OTPFeature.FlexRouting.isOn())
      .withTimeoutCheck(OTPRequestTimeoutException::checkForTimeout);
  }

  /// A finder searching the street graph from a coordinate, which `coordinateLinker` links to the
  /// graph.
  public static CoordinateNearbyStopFinder streetFromCoordinate(CoordinateLinker coordinateLinker) {
    return new StreetCoordinateNearbyStopFinder(
      coordinateLinker,
      OTPRequestTimeoutException::checkForTimeout
    );
  }

  /// A finder using the straight-line distance to the regular stops returned by `queryNearbyStops`.
  public static StraightLineNearbyStopFinder straightLine(
    Function<Envelope, Collection<RegularStop>> queryNearbyStops
  ) {
    return StraightLineNearbyStopFinder.of(
      queryNearbyStops,
      RegularStop::getId,
      RegularStop::getCoordinate
    );
  }
}
