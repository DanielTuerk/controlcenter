package io.github.danieltuerk.controlcenter.api.scenario;

import io.github.danieltuerk.controlcenter.service.scenario.TrackBuilder;
import io.github.danieltuerk.controlcenter.service.scenario.route.RouteManager;
import io.github.danieltuerk.controlcenter.shared.scenario.Route;
import io.github.danieltuerk.controlcenter.shared.scenario.Track;
import io.github.danieltuerk.controlcenter.shared.scenario.TrackNotFoundException;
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
import jakarta.ws.rs.core.Response.Status;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponseSchema;
import org.jboss.resteasy.reactive.RestResponse;

import java.util.List;

/**
 * @author Daniel Tuerk
 */
@Slf4j
@Path("/api/routes")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
public class RouteResource {

    @Inject
    RouteManager routeManager;
    @Inject
    TrackBuilder trackBuilder;

    @GET
    public List<Route> listAll() {
        return routeManager.getRoutes();
    }

    @GET
    @Path("/{id}")
    public RestResponse<Route> getById(@PathParam("id") Long id) {
        var byId = routeManager.getRouteById(id);
        if (byId.isEmpty()) {
            return RestResponse.notFound();
        }
        return RestResponse.ok(byId.get());
    }

    @POST
    @Path("/build-track")
    public RestResponse<Track> buildTrack(Route route) {
        try {
            return RestResponse.ok(trackBuilder.build(route));
        } catch (TrackNotFoundException e) {
            log.info("failed to build track: {}", e.getMessage());
            return RestResponse.status(Status.NOT_ACCEPTABLE);
        }
    }

    @POST
    @APIResponseSchema(value = Route.class, responseCode = "201")
    public RestResponse<Route> create(Route route) {
        return RestResponse.status(RestResponse.Status.CREATED, routeManager.createRoute(route));
    }

    @PUT
    @Path("/{id}")
    public RestResponse<Route> update(@PathParam("id") Long id, Route updated) {
        if (routeManager.notExistsById(id)) {
            return RestResponse.notFound();
        }
        return RestResponse.ok(routeManager.updateRoute(id, updated));
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        if (routeManager.notExistsById(id)) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        boolean deleted = routeManager.deleteRoute(id);
        if (deleted) {
            return Response.noContent().build();
        } else {
            return Response.status(Status.NOT_ACCEPTABLE).build();
        }
    }
}
