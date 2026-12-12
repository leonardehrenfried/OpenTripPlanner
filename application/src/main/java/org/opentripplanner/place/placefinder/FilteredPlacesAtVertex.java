package org.opentripplanner.place.placefinder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.opentripplanner.core.model.id.FeedScopedId;
import org.opentripplanner.place.api.PatternAtStop;
import org.opentripplanner.place.api.PlaceType;
import org.opentripplanner.service.vehicleparking.model.VehicleParking;
import org.opentripplanner.service.vehiclerental.model.VehicleRentalPlace;
import org.opentripplanner.service.vehiclerental.street.VehicleRentalPlaceVertex;
import org.opentripplanner.street.api.nearbyplace.PlacesAtVertex;
import org.opentripplanner.street.model.vertex.TransitStopVertex;
import org.opentripplanner.street.model.vertex.VehicleParkingEntranceVertex;
import org.opentripplanner.street.model.vertex.Vertex;
import org.opentripplanner.transit.model.basic.TransitMode;
import org.opentripplanner.transit.model.network.TripPattern;
import org.opentripplanner.transit.model.site.RegularStop;
import org.opentripplanner.transit.service.TransitService;

/// The places at a vertex which the [StreetNearbyPlaceFinder] returns: the stops, stations and
/// patterns of the transit service, the vehicle rental places and the vehicle parking lots,
/// filtered as requested. A place is only returned the first time it is found.
class FilteredPlacesAtVertex implements PlacesAtVertex<Object> {

  private final TransitService transitService;
  private final Set<TransitMode> filterByModes;
  private final Set<FeedScopedId> filterByStops;
  private final Set<FeedScopedId> filterByStations;
  private final Set<FeedScopedId> filterByRoutes;
  private final Set<String> filterByNetwork;
  private final Set<String> filterByVehicleRental;
  private final Set<String> seenPatternAtStops = new HashSet<>();
  private final Set<FeedScopedId> seenStops = new HashSet<>();
  private final Set<FeedScopedId> seenVehicleRentalPlaces = new HashSet<>();
  private final Set<FeedScopedId> seenParkingLots = new HashSet<>();
  private final boolean includeStops;
  private final boolean includePatternAtStops;
  private final boolean includeVehicleRentals;
  private final boolean includeCarParking;
  private final boolean includeBikeParking;
  private final boolean includeStations;

  /**
   * @param transitService             A TransitService used in finding information about the
   *                                   various places.
   * @param filterByModes              A list of TransitModes for which to find Stops and
   *                                   PatternAtStops. Use null to disable the filtering.
   * @param filterByPlaceTypes         A list of PlaceTypes to search for. Use null to disable the
   *                                   filtering, and search for all types.
   * @param filterByStops              A list of Stop ids for which to find Stops and
   *                                   PatternAtStops. Use null to disable the filtering.
   * @param filterByRoutes             A list of Route ids used for filtering Stops. Only the stops
   *                                   which are served by the route are returned. Use null to
   *                                   disable the filtering.
   * @param filterByBikeRentalStations A list of VehicleRentalStation ids to use in filtering. Use
   *                                   null to disable the filtering.
   */
  FilteredPlacesAtVertex(
    TransitService transitService,
    List<TransitMode> filterByModes,
    List<PlaceType> filterByPlaceTypes,
    List<FeedScopedId> filterByStops,
    List<FeedScopedId> filterByStations,
    List<FeedScopedId> filterByRoutes,
    List<String> filterByBikeRentalStations,
    List<String> filterByNetwork
  ) {
    if (filterByPlaceTypes == null || filterByPlaceTypes.isEmpty()) {
      throw new IllegalArgumentException("No place type filter was included in request");
    }
    this.transitService = transitService;

    this.filterByModes = toSet(filterByModes);
    this.filterByStops = toSet(filterByStops);
    this.filterByStations = toSet(filterByStations);
    this.filterByRoutes = toSet(filterByRoutes);
    this.filterByVehicleRental = toSet(filterByBikeRentalStations);
    this.filterByNetwork = toSet(filterByNetwork);
    includeStops = shouldInclude(filterByPlaceTypes, PlaceType.STOP);

    includePatternAtStops = shouldInclude(filterByPlaceTypes, PlaceType.PATTERN_AT_STOP);
    includeVehicleRentals = shouldInclude(filterByPlaceTypes, PlaceType.VEHICLE_RENT);
    includeCarParking = shouldInclude(filterByPlaceTypes, PlaceType.CAR_PARK);
    includeBikeParking = shouldInclude(filterByPlaceTypes, PlaceType.BIKE_PARK);
    includeStations = shouldInclude(filterByPlaceTypes, PlaceType.STATION);
  }

  @Override
  public List<Object> placesAt(Vertex vertex) {
    var places = new ArrayList<>();
    if (vertex instanceof TransitStopVertex transitVertex) {
      var stop = Objects.requireNonNull(transitService.getRegularStop(transitVertex.getId()));
      handleStop(stop, places);
      handlePatternsAtStop(stop, places);
    } else if (vertex instanceof VehicleRentalPlaceVertex rentalVertex) {
      handleVehicleRental(rentalVertex.getStation(), places);
    } else if (vertex instanceof VehicleParkingEntranceVertex parkingVertex) {
      handleParking(parkingVertex.getVehicleParking(), places);
    }
    return places;
  }

  private static <T> Set<T> toSet(List<T> list) {
    if (list == null) {
      return Set.of();
    }
    return Set.copyOf(list);
  }

  private void handleParking(VehicleParking parking, List<Object> places) {
    if (!seenParkingLots.contains(parking.getId())) {
      if (includeBikeParking && parking.hasBicyclePlaces()) {
        places.add(parking);
        seenParkingLots.add(parking.getId());
      }
      // make sure that we don't add the same place twice if it has bike and car parking spaces
      if (
        includeCarParking && parking.hasAnyCarPlaces() && !seenParkingLots.contains(parking.getId())
      ) {
        places.add(parking);
        seenParkingLots.add(parking.getId());
      }
    }
  }

  private boolean shouldInclude(List<PlaceType> filterByPlaceTypes, PlaceType type) {
    return filterByPlaceTypes.contains(type);
  }

  private boolean stopHasPatternsWithMode(RegularStop stop, Set<TransitMode> modes) {
    return transitService
      .findPatterns(stop)
      .stream()
      .map(TripPattern::getMode)
      .anyMatch(modes::contains);
  }

  private boolean stopIsIncludedByStopFilter(RegularStop stop) {
    return filterByStops.isEmpty() || filterByStops.contains(stop.getId());
  }

  private boolean stopIsIncludedByStationFilter(RegularStop stop) {
    return filterByStations.isEmpty() || filterByStations.contains(stop.getParentStation().getId());
  }

  private boolean stopIsIncludedByModeFilter(RegularStop stop) {
    return filterByModes.isEmpty() || stopHasPatternsWithMode(stop, filterByModes);
  }

  /* Checks whether the stop is included in the stop filter and whether the stop should be considered
   * a stop or a station in the search.*/
  private boolean stopShouldNotBeIncludedAsStop(RegularStop stop) {
    return (
      (includeStations && !stop.isPartOfStation() && !stopIsIncludedByStopFilter(stop)) ||
      (!includeStations && !stopIsIncludedByStopFilter(stop))
    );
  }

  /* Checks if the stop is a part of a station and whether that station is
   * included in the station filter */
  private boolean stopShouldNotBeIncludedAsStation(RegularStop stop) {
    return stop.isPartOfStation() && !stopIsIncludedByStationFilter(stop);
  }

  private void handleStop(RegularStop stop, List<Object> places) {
    // Do not consider stop if it is not included in the stop or mode filter
    // or if it or its parent station has already been seen.
    if (
      stopShouldNotBeIncludedAsStop(stop) ||
      stopShouldNotBeIncludedAsStation(stop) ||
      seenStops.contains(stop.getId()) ||
      seenStops.contains(stop.getStationOrStopId()) ||
      !stopIsIncludedByModeFilter(stop)
    ) {
      return;
    }

    if (includeStations && stop.getParentStation() != null) {
      seenStops.add(stop.getParentStation().getId());
      places.add(stop.getParentStation());
    } else if (includeStops) {
      seenStops.add(stop.getId());
      places.add(stop);
    }
  }

  private void handlePatternsAtStop(RegularStop stop, List<Object> places) {
    if (includePatternAtStops) {
      List<TripPattern> patterns = transitService
        .findPatterns(stop)
        .stream()
        .filter(pattern -> filterByModes.isEmpty() || filterByModes.contains(pattern.getMode()))
        .filter(
          pattern -> filterByRoutes.isEmpty() || filterByRoutes.contains(pattern.getRoute().getId())
        )
        .filter(pattern -> pattern.boardingExist(stop))
        .toList();

      for (TripPattern pattern : patterns) {
        String seenKey = pattern.getRoute().getId().toString() + ":" + pattern.getId().toString();
        if (!seenPatternAtStops.contains(seenKey)) {
          places.add(new PatternAtStop(stop, pattern));
          seenPatternAtStops.add(seenKey);
        }
      }
    }
  }

  private void handleVehicleRental(VehicleRentalPlace station, List<Object> places) {
    if (!includeVehicleRentals) {
      return;
    }
    if (!filterByVehicleRental.isEmpty() && !filterByVehicleRental.contains(station.stationId())) {
      return;
    }
    if (seenVehicleRentalPlaces.contains(station.id())) {
      return;
    }
    if (!filterByNetwork.isEmpty() && !filterByNetwork.contains(station.network())) {
      return;
    }
    seenVehicleRentalPlaces.add(station.id());
    places.add(station);
  }
}
