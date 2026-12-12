package org.opentripplanner.place.placefinder;

import java.util.List;
import org.locationtech.jts.geom.Coordinate;
import org.opentripplanner.core.model.id.FeedScopedId;
import org.opentripplanner.framework.application.OTPRequestTimeoutException;
import org.opentripplanner.place.NearbyPlaceFinder;
import org.opentripplanner.place.api.PlaceAtDistance;
import org.opentripplanner.place.api.PlaceType;
import org.opentripplanner.street.api.nearbyplace.NearbyPlaceSearch;
import org.opentripplanner.street.api.nearbystop.CoordinateLinker;
import org.opentripplanner.street.nearbyplace.StreetNearbyPlaceSearch;
import org.opentripplanner.transit.model.basic.TransitMode;
import org.opentripplanner.transit.service.TransitService;

/**
 * A nearby place finder which uses the street network to traverse the graph in order to find the
 * nearest places from the origin. The street search is done by the street module, this only fills
 * in the places at the vertices it reaches.
 */
public class StreetNearbyPlaceFinder implements NearbyPlaceFinder {

  private final NearbyPlaceSearch search;

  public StreetNearbyPlaceFinder(CoordinateLinker coordinateLinker) {
    this.search = new StreetNearbyPlaceSearch(
      coordinateLinker,
      OTPRequestTimeoutException::checkForTimeout
    );
  }

  @Override
  public List<PlaceAtDistance> findClosestPlaces(
    double lat,
    double lon,
    double radiusMeters,
    int maxResults,
    List<TransitMode> filterByModes,
    List<PlaceType> filterByPlaceTypes,
    List<FeedScopedId> filterByStops,
    List<FeedScopedId> filterByStations,
    List<FeedScopedId> filterByRoutes,
    List<String> filterByBikeRentalStations,
    List<String> filterByNetwork,
    TransitService transitService
  ) {
    var placesAtVertex = new FilteredPlacesAtVertex(
      transitService,
      filterByModes,
      filterByPlaceTypes,
      filterByStops,
      filterByStations,
      filterByRoutes,
      filterByBikeRentalStations,
      filterByNetwork
    );
    return search
      .findNearestPlaces(new Coordinate(lon, lat), radiusMeters, maxResults, placesAtVertex)
      .stream()
      .map(it -> new PlaceAtDistance(it.place(), it.distanceMeters()))
      .toList();
  }
}
