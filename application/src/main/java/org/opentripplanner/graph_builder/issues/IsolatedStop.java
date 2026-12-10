package org.opentripplanner.graph_builder.issues;

import java.util.Objects;
import org.locationtech.jts.geom.Geometry;
import org.opentripplanner.graph_builder.issue.api.DataImportIssue;
import org.opentripplanner.graph_builder.issue.api.OsmUrlGenerator;
import org.opentripplanner.street.geometry.GeometryUtils;
import org.opentripplanner.street.model.vertex.TransitStopVertex;

public record IsolatedStop(TransitStopVertex vertex) implements DataImportIssue {
  public IsolatedStop {
    Objects.requireNonNull(vertex);
  }

  private static final String FMT = "Stop %s is isolated.";

  @Override
  public String getMessage() {
    return String.format(FMT, vertex.getId());
  }

  @Override
  public Geometry getGeometry() {
    return GeometryUtils.getGeometryFactory().createPoint(vertex.getCoordinate());
  }

  @Override
  public String getHTMLMessage() {
    return "<a href='%s'>Stop %s</a> is isolated.".formatted(
      OsmUrlGenerator.fromCoordinate(vertex.getCoordinate()),
      vertex.getId()
    );
  }
}
