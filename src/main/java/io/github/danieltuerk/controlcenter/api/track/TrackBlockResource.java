package io.github.danieltuerk.controlcenter.api.track;


import io.github.danieltuerk.controlcenter.service.constrution.ConstructionService;
import io.github.danieltuerk.controlcenter.service.track.block.TrackBlockManager;
import io.github.danieltuerk.controlcenter.shared.constrution.Construction;
import io.github.danieltuerk.controlcenter.shared.track.model.TrackBlock;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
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
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.RestResponse;

import java.util.Collection;
import java.util.Objects;
import java.util.stream.Stream;

@Tag(ref = "track")
@Path("/api/track-block")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
public class TrackBlockResource {

    @Inject
    TrackBlockManager trackBlockManager;
    @Inject
    ConstructionService constructionService;

    @GET
    public Collection<TrackBlock> listAll() {
        return trackBlockManager.fetch(currentConstruction().getId());
    }

    @GET
    @Path("/{id}")
    public RestResponse<TrackBlock> getById(@PathParam("id") Long id) {
        var byId = trackBlockManager.getById(id);
        if (byId.isEmpty()) {
            return RestResponse.notFound();
        }
        return RestResponse.ok(byId.get());
    }

    @POST
    @APIResponseSchema(value = TrackBlock.class, responseCode = "201")
    public RestResponse<TrackBlock> create(TrackBlock dto) {
        validateDrivingLevelPercent(dto);
        return RestResponse.status(RestResponse.Status.CREATED, trackBlockManager.create(currentConstruction().getId(), dto));
    }

    @PUT
    @Path("/{id}")
    public Response update(@PathParam("id") Long id, TrackBlock dto) {
        if (!trackBlockManager.existsById(id)) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        validateDrivingLevelPercent(dto);
        trackBlockManager.update(id, dto);
        return Response.ok().build();
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        boolean deleted = trackBlockManager.deleteById(id);
        if (deleted) {
            return Response.noContent().build();
        } else {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
    }

    private static void validateDrivingLevelPercent(TrackBlock dto) {
        if (Stream.of(dto.getForwardDrivingLevelPercent(), dto.getBackwardDrivingLevelPercent())
                .filter(Objects::nonNull)
                .anyMatch(percent -> percent < TrackBlock.MIN_DRIVING_LEVEL_PERCENT
                        || percent > TrackBlock.MAX_DRIVING_LEVEL_PERCENT)) {
            throw new BadRequestException("driving level percent must be between %d and %d"
                    .formatted(TrackBlock.MIN_DRIVING_LEVEL_PERCENT, TrackBlock.MAX_DRIVING_LEVEL_PERCENT));
        }
    }

    private Construction currentConstruction() {
        return constructionService.getCurrentConstruction()
            .orElseThrow(() -> new IllegalStateException("No current construction found"));
    }
}

