package org.opentripplanner.street.search;

import org.opentripplanner.street.model.vertex.Vertex;

/// A [SearchLabel] with the given elapsed time, for testing strategies.
record TestSearchLabel(long getElapsedTimeSeconds) implements SearchLabel {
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
}
