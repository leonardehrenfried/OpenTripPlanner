package org.opentripplanner.street.search;

import org.locationtech.jts.geom.Coordinate;
import org.opentripplanner.street.model.vertex.Vertex;

/// A [StateView] with the given elapsed time, for testing strategies.
record TestSearchLabel(long getElapsedTimeSeconds) implements StateView {
  @Override
  public Vertex getVertex() {
    throw new UnsupportedOperationException();
  }

  @Override
  public double getTraversalDistanceMeters() {
    return 0;
  }

  @Override
  public boolean isFinal() {
    return true;
  }

  @Override
  public Coordinate coordinate() {
    throw new UnsupportedOperationException();
  }
}
