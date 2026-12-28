package io.github.danieltuerk.controlcenter.api.train;

import io.github.danieltuerk.controlcenter.service.train.TrainManager;
import io.github.danieltuerk.controlcenter.service.train.TrainService;
import io.github.danieltuerk.controlcenter.shared.train.Train;
import io.github.danieltuerk.controlcenter.shared.train.Train.DRIVING_DIRECTION;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponseSchema;
import org.jboss.resteasy.reactive.RestResponse;

import java.util.List;

@Path("/api/trains")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
public class TrainResource {

    @Inject
    TrainManager trainManager;
    @Inject
    TrainService trainService;

    @GET
    public List<Train> listAll() {
        return trainManager.load();
    }

    @GET
    @Path("/{id}")
    public RestResponse<Train> getById(@PathParam("id") Long id) {
        var byId = trainManager.getById(id);
        if (byId.isEmpty()) {
            return RestResponse.notFound();
        }
        return RestResponse.ok(byId.get());
    }

    @POST
    @APIResponseSchema(value = Train.class, responseCode = "201")
    public RestResponse<Train> create(TrainDto dto) {
        if (trainManager.getByAddress(dto.address()).isPresent()) {
            throw new WebApplicationException(Response.status(Response.Status.CONFLICT)
                .entity("train with address %d already exists!".formatted(dto.address()))
                    .build());
        }
        return RestResponse.status(RestResponse.Status.CREATED, trainManager.create(dto));
    }

    @PUT
    @Path("/{id}")
    public RestResponse<Train> update(@PathParam("id") Long id, TrainDto dto) {
        if (!trainManager.existsById(id)) {
            return RestResponse.notFound();
        }
        final var byAddress$ = trainManager.getByAddress(dto.address());
        if (byAddress$.isPresent() && !byAddress$.get().getId().equals(id)) {
            throw new WebApplicationException(Response.status(Response.Status.CONFLICT)
                .entity("train with address %d already exists!".formatted(dto.address()))
                    .build());
        }
        return RestResponse.ok(trainManager.update(id, dto));
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        boolean deleted = trainManager.deleteById(id);
        if (deleted) {
            return Response.noContent().build();
        } else {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
    }

    @POST
    @Path("/{id}/direction")
    @Consumes(MediaType.TEXT_PLAIN)
    public Response updateDrivingDirection(@PathParam("id") Long id, DRIVING_DIRECTION drivingDirection) {
        try {
            trainService.toggleDrivingDirection(id, DRIVING_DIRECTION.FORWARD == drivingDirection);
            return Response.ok().build();
        } catch (NotFoundException e) {
            return Response.status(Response.Status.NOT_FOUND.getStatusCode(), e.getMessage()).build();
        }
    }

    @POST
    @Path("/{id}/level")
    @Consumes(MediaType.TEXT_PLAIN)
    public Response updateDrivingDirection(@PathParam("id") Long id, int level) {
        try {
            trainService.updateDrivingLevel(id, level);
            return Response.ok().build();
        } catch (NotFoundException e) {
            return Response.status(Response.Status.NOT_FOUND.getStatusCode(), e.getMessage()).build();
        }
    }

    @POST
    @Path("/{id}/light")
    @Consumes(MediaType.TEXT_PLAIN)
    public Response toggleLight(@PathParam("id") Long id, boolean state) {
        try {
            trainService.toggleLight(id, state);
            return Response.ok().build();
        } catch (NotFoundException e) {
            return Response.status(Response.Status.NOT_FOUND.getStatusCode(), e.getMessage()).build();
        }
    }

    @POST
    @Path("/{id}/horn")
    @Consumes(MediaType.TEXT_PLAIN)
    public Response toggleHorn(@PathParam("id") Long id, boolean state) {
        try {
            trainService.toggleHorn(id, state);
            return Response.ok().build();
        } catch (NotFoundException e) {
            return Response.status(Response.Status.NOT_FOUND.getStatusCode(), e.getMessage()).build();
        }
    }

    @POST
    @Path("/{id}/functions/{functionId}")
    @Consumes(MediaType.TEXT_PLAIN)
    public Response toggleFunctionState(@PathParam("id") Long trainId, @PathParam("functionId") Long functionId, boolean state) {
        try {
            trainService.toggleFunctionState(trainId, functionId, state);
            return Response.ok().build();
        } catch (NotFoundException e) {
            return Response.status(Response.Status.NOT_FOUND.getStatusCode()).entity(e.getMessage()).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST.getStatusCode()).entity(e.getMessage()).build();
        }
    }

}
