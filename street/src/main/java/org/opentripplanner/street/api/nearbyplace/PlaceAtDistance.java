package org.opentripplanner.street.api.nearbyplace;

/// A place which a [NearbyPlaceSearch] has found, with the walking distance to it.
public record PlaceAtDistance<T>(T place, double distanceMeters) {}
