package io.github.danieltuerk.controlcenter.api.station;

import io.github.danieltuerk.controlcenter.service.station.StationManager;
import io.github.danieltuerk.controlcenter.shared.station.Station;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponseSchema;
import org.jboss.resteasy.reactive.RestResponse;

import java.util.List;

@Path("/api/stations")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
public class StationResource {

    @Inject
    StationManager stationManager;

    @GET
    public List<Station> listAll() {
        return stationManager.load();
    }

    @GET
    @Path("/{id}")
    public RestResponse<Station> getById(@PathParam("id") Long id) {
        var byId = stationManager.getById(id);
        if (byId.isEmpty()) {
            return RestResponse.notFound();
        }
        return RestResponse.ok(byId.get());
    }

    @POST
    @APIResponseSchema(value = Station.class, responseCode = "201")
    public RestResponse<Station> create(StationDto created) {
        var station = stationManager.create(created);
        return RestResponse.status(RestResponse.Status.CREATED, station);
    }

    @PUT
    @Path("/{id}")
    public RestResponse<Station> update(@PathParam("id") Long id, StationDto updated) {
        if (!stationManager.existsById(id)) {
            return RestResponse.notFound();
        }
        return RestResponse.ok(stationManager.update(id, updated));
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        boolean deleted = stationManager.deleteById(id);
        if (deleted) {
            return Response.noContent().build();
        } else {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
    }

}
