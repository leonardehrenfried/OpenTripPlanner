package org.opentripplanner.place.placefinder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.opentripplanner.core.model.id.FeedScopedIdForTestFactory.id;
import static org.opentripplanner.model.plan.PlanTestConstants.T11_00;
import static org.opentripplanner.model.plan.PlanTestConstants.T11_05;
import static org.opentripplanner.model.plan.PlanTestConstants.T11_10;
import static org.opentripplanner.transit.model._data.TransitRepositoryForTest.route;
import static org.opentripplanner.transit.model._data.TransitRepositoryForTest.tripPattern;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.opentripplanner.core.model.i18n.NonLocalizedString;
import org.opentripplanner.model.StopTime;
import org.opentripplanner.place.api.PlaceType;
import org.opentripplanner.service.vehiclerental.model.TestVehicleRentalStationBuilder;
import org.opentripplanner.service.vehiclerental.street.VehicleRentalPlaceVertex;
import org.opentripplanner.street.geometry.WgsCoordinate;
import org.opentripplanner.street.model.vertex.TransitStopVertex;
import org.opentripplanner.transit.dataimport.TimetableDataImport;
import org.opentripplanner.transit.model._data.TransitRepositoryForTest;
import org.opentripplanner.transit.model.basic.TransitMode;
import org.opentripplanner.transit.model.network.Route;
import org.opentripplanner.transit.model.network.StopPattern;
import org.opentripplanner.transit.model.network.TripPatternBuilder;
import org.opentripplanner.transit.model.site.RegularStop;
import org.opentripplanner.transit.model.site.Station;
import org.opentripplanner.transit.repository.DefaultTimetableRepository;
import org.opentripplanner.transit.service.DefaultTransitService;
import org.opentripplanner.transit.service.TransitRepository;

class FilteredPlacesAtVertexTest {

  static TransitRepositoryForTest model = TransitRepositoryForTest.of();
  static final Station STATION1 = Station.of(id("S1"))
    .withName(new NonLocalizedString("Station 1"))
    .withCoordinate(1.1, 1.1)
    .build();

  static final Station STATION2 = Station.of(id("S2"))
    .withName(new NonLocalizedString("Station 2"))
    .withCoordinate(1.1, 1.1)
    .build();
  static final RegularStop STOP1 = model
    .stop("stop-1")
    .withCoordinate(new WgsCoordinate(1, 1))
    .withParentStation(STATION1)
    .build();
  static final RegularStop STOP2 = model
    .stop("stop-2")
    .withCoordinate(1.001, 1.001)
    .withParentStation(STATION2)
    .build();

  static final RegularStop STOP3 = model.stop("stop-3").withCoordinate(1.002, 1.002).build();
  static final RegularStop STOP4 = model.stop("stop-4").withCoordinate(1.003, 1.003).build();

  static final Route R = route("r").build();

  static final TransitRepository TIMETABLE_REPO = new TransitRepository(
    model
      .siteRepositoryBuilder()
      .withRegularStops(List.of(STOP1, STOP2, STOP3, STOP4))
      .build()
  );

  static final TimetableDataImport TIMETABLE_DATA_IMPORT = new TimetableDataImport();

  static {
    TripPatternBuilder t = tripPattern("trip", R);
    var st1 = new StopTime();
    st1.setStop(STOP1);
    st1.setArrivalTime(T11_00);

    var st2 = new StopTime();
    st2.setStop(STOP2);
    st2.setArrivalTime(T11_05);
    t.withStopPattern(new StopPattern(List.of(st1, st2)));
    TIMETABLE_DATA_IMPORT.addTripPattern(id("tp1"), t.build());

    var st3 = new StopTime();
    st3.setStop(STOP3);
    st3.setArrivalTime(T11_10);
    t.withStopPattern(new StopPattern(List.of(st3)));
    TIMETABLE_DATA_IMPORT.addTripPattern(id("tp2"), t.build());

    var st4 = new StopTime();
    st4.setStop(STOP4);
    st4.setArrivalTime(T11_10);
    t.withStopPattern(new StopPattern(List.of(st4)));
    TIMETABLE_DATA_IMPORT.addTripPattern(id("tp3"), t.build());

    TIMETABLE_REPO.index();
  }

  static DefaultTransitService transitService = new DefaultTransitService(
    TIMETABLE_REPO,
    DefaultTimetableRepository.scheduledOnly(TIMETABLE_DATA_IMPORT.toScheduledTimetableData())
  );

  @Test
  void stopsOnly() {
    var subject = new FilteredPlacesAtVertex(
      transitService,
      List.of(TransitMode.BUS),
      List.of(PlaceType.STOP),
      null,
      null,
      null,
      null,
      null
    );

    var found = new ArrayList<>();
    var vertex1 = stopVertex(STOP1);

    found.addAll(subject.placesAt(vertex1));

    var vertex2 = stopVertex(STOP2);
    found.addAll(subject.placesAt(vertex2));
    var res = found;

    assertEquals(List.of(STOP1, STOP2), res);

    found.addAll(subject.placesAt(vertex1));
  }

  @Test
  void stationsOnly() {
    var subject = new FilteredPlacesAtVertex(
      transitService,
      List.of(TransitMode.BUS),
      List.of(PlaceType.STATION),
      null,
      null,
      null,
      null,
      null
    );

    var found = new ArrayList<>();
    var vertex1 = stopVertex(STOP1);

    found.addAll(subject.placesAt(vertex1));

    var vertex2 = stopVertex(STOP2);
    found.addAll(subject.placesAt(vertex2));
    var res = found;

    assertEquals(List.of(STATION1, STATION2), res);

    found.addAll(subject.placesAt(vertex1));
  }

  @Test
  void stopsAndStations() {
    var subject = new FilteredPlacesAtVertex(
      transitService,
      List.of(TransitMode.BUS),
      List.of(PlaceType.STOP, PlaceType.STATION),
      null,
      null,
      null,
      null,
      null
    );

    var found = new ArrayList<>();
    var vertex1 = stopVertex(STOP1);

    found.addAll(subject.placesAt(vertex1));

    var vertex2 = stopVertex(STOP3);
    found.addAll(subject.placesAt(vertex2));

    // Revisited stop should not be added to found places
    found.addAll(subject.placesAt(vertex1));
    var res = found;

    assertEquals(List.of(STATION1, STOP3), res);

    found.addAll(subject.placesAt(vertex1));
  }

  @Test
  void stopsAndStationsWithStationFilter() {
    var subject = new FilteredPlacesAtVertex(
      transitService,
      List.of(TransitMode.BUS),
      List.of(PlaceType.STOP, PlaceType.STATION),
      List.of(STOP2.getId(), STOP3.getId()),
      List.of(STATION1.getId()),
      null,
      null,
      null
    );

    var found = new ArrayList<>();
    var vertex1 = stopVertex(STOP1);

    found.addAll(subject.placesAt(vertex1));

    var vertex2 = stopVertex(STOP2);
    found.addAll(subject.placesAt(vertex2));

    var vertex3 = stopVertex(STOP3);
    found.addAll(subject.placesAt(vertex3));

    var res = found;

    // Stop 3 should be included as it is not part of a station.
    // Stop 2 should not be included as its parent station is not included in the station filter.
    assertEquals(List.of(STATION1, STOP3), res);

    found.addAll(subject.placesAt(vertex1));
  }

  @Test
  void stopsAndStationsWithStopFilter() {
    var subject = new FilteredPlacesAtVertex(
      transitService,
      List.of(TransitMode.BUS),
      List.of(PlaceType.STOP, PlaceType.STATION),
      List.of(STOP2.getId()),
      null,
      null,
      null,
      null
    );

    var found = new ArrayList<>();
    var vertex1 = stopVertex(STOP1);

    found.addAll(subject.placesAt(vertex1));

    var vertex2 = stopVertex(STOP2);
    found.addAll(subject.placesAt(vertex2));

    var vertex3 = stopVertex(STOP3);
    found.addAll(subject.placesAt(vertex3));

    var res = found;

    // Stop 3 should not be included as it is included in the stop filter
    assertEquals(List.of(STATION1, STATION2), res);

    found.addAll(subject.placesAt(vertex1));
  }

  @Test
  void stopsAndStationsWithStopAndStationFilter() {
    var subject = new FilteredPlacesAtVertex(
      transitService,
      List.of(TransitMode.BUS),
      List.of(PlaceType.STOP, PlaceType.STATION),
      List.of(STOP4.getId()),
      List.of(STATION1.getId()),
      null,
      null,
      null
    );

    var found = new ArrayList<>();
    var vertex1 = stopVertex(STOP1);

    found.addAll(subject.placesAt(vertex1));

    var vertex2 = stopVertex(STOP2);
    found.addAll(subject.placesAt(vertex2));

    var vertex3 = stopVertex(STOP3);
    found.addAll(subject.placesAt(vertex3));

    var vertex4 = stopVertex(STOP4);
    found.addAll(subject.placesAt(vertex4));

    var res = found;

    assertEquals(List.of(STATION1, STOP4), res);

    found.addAll(subject.placesAt(vertex1));
  }

  @Test
  void rentalStation() {
    var subject = new FilteredPlacesAtVertex(
      transitService,
      null,
      List.of(PlaceType.VEHICLE_RENT),
      null,
      null,
      null,
      null,
      null
    );
    var station = new TestVehicleRentalStationBuilder().build();
    var found = new ArrayList<>();
    var vertex1 = new VehicleRentalPlaceVertex(station);
    found.addAll(subject.placesAt(vertex1));

    var res = found;

    assertEquals(List.of(station), res);
  }

  @Test
  void rentalStationWithNetworksFilter() {
    var subject = new FilteredPlacesAtVertex(
      transitService,
      null,
      List.of(PlaceType.VEHICLE_RENT),
      null,
      null,
      null,
      null,
      List.of("Network-1")
    );
    var station = new TestVehicleRentalStationBuilder().build();
    var found = new ArrayList<>();
    var vertex1 = new VehicleRentalPlaceVertex(station);
    found.addAll(subject.placesAt(vertex1));

    var res = found;

    assertEquals(List.of(station), res);

    subject = new FilteredPlacesAtVertex(
      transitService,
      null,
      List.of(PlaceType.VEHICLE_RENT),
      null,
      null,
      null,
      null,
      List.of("Network-2")
    );

    found.clear();
    vertex1 = new VehicleRentalPlaceVertex(station);
    found.addAll(subject.placesAt(vertex1));

    res = found;

    assertEquals(List.of(), res);
  }

  private static TransitStopVertex stopVertex(RegularStop stop) {
    return TransitStopVertex.of().withId(stop.getId()).withPoint(stop.getGeometry()).build();
  }
}
