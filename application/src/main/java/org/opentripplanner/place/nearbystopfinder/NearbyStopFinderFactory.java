package org.opentripplanner.place.nearbystopfinder;

import java.util.Collection;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.locationtech.jts.geom.Envelope;
import org.opentripplanner.framework.application.OTPFeature;
import org.opentripplanner.framework.application.OTPRequestTimeoutException;
import org.opentripplanner.street.api.nearbystop.CoordinateLinker;
import org.opentripplanner.street.api.nearbystop.NearbyStopFinder;
import org.opentripplanner.street.nearbystop.StraightLineNearbyStopFinder;
import org.opentripplanner.street.nearbystop.StreetNearbyStopFinder;
import org.opentripplanner.transit.model.site.RegularStop;

/// Creates the nearby stop finders of the street module, configured for the application: the
/// street search aborts when the request times out, and finds the area stops of flex trips when
/// flex routing is on.
public final class NearbyStopFinderFactory {

  private NearbyStopFinderFactory() {}

  /// A finder searching the street graph. `coordinateLinker` may be `null` if stops are only
  /// searched from vertices.
  public static StreetNearbyStopFinder.Builder street(@Nullable CoordinateLinker coordinateLinker) {
    return StreetNearbyStopFinder.of(coordinateLinker)
      .withAreaStops(OTPFeature.FlexRouting.isOn())
      .withTimeoutCheck(OTPRequestTimeoutException::checkForTimeout);
  }

  /// A finder using the straight-line distance to the regular stops returned by `queryNearbyStops`.
  public static NearbyStopFinder straightLine(
    Function<Envelope, Collection<RegularStop>> queryNearbyStops
  ) {
    return StraightLineNearbyStopFinder.of(
      queryNearbyStops,
      RegularStop::getId,
      RegularStop::getCoordinate
    );
  }
}
