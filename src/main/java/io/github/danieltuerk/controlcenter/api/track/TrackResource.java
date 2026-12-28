package io.github.danieltuerk.controlcenter.api.track;


import io.github.danieltuerk.controlcenter.service.track.TrackPartManager;
import io.github.danieltuerk.controlcenter.service.track.TrackProvider;
import io.github.danieltuerk.controlcenter.service.track.TrackViewerService;
import io.github.danieltuerk.controlcenter.shared.track.model.AbstractTrackPart;
import io.github.danieltuerk.controlcenter.shared.track.model.Signal;
import io.github.danieltuerk.controlcenter.shared.track.model.Signal.FUNCTION;
import io.github.danieltuerk.selectrix4java.device.DeviceAccessException;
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
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.RestResponse;

import java.util.Collection;

@Slf4j
@Tag(ref = "track")
@Path("/api/track")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
public class TrackResource {

    @Inject
    TrackProvider trackProvider;
    @Inject
    TrackViewerService trackViewerService;

    @Inject
    TrackPartManager trackPartManager;

    @GET
    public Collection<? extends AbstractTrackPart> listAll() {
        return trackProvider.getTrack();
    }

    @GET
    @Path("/{id}")
    public RestResponse<AbstractTrackPart> loadTrackPart(@PathParam("id") Long trackPartId) {
        var $trackPart = trackProvider.getTrackPart(trackPartId);
        if ($trackPart.isEmpty()) {
            return RestResponse.notFound();
        }
        return RestResponse.ok($trackPart.get());
    }

    @POST
    @Path("/{id}/toggle")
    public Response toggleTrackPart(@PathParam("id") Long trackPartId) {
        var $trackPart = trackProvider.getTrackPart(trackPartId);
        if ($trackPart.isEmpty()) {
            return Response.status(Status.NOT_FOUND).build();
        }
        try {
            trackViewerService.toggleTrackPart($trackPart.get());
            return Response.ok().build();
        } catch (DeviceAccessException e) {
            log.error("Failed to toggle track part {}", trackPartId, e);
            return Response.status(Status.INTERNAL_SERVER_ERROR).build();
        }
    }

    @POST
    @Path("/{id}/switch-signal")
    @Consumes(MediaType.TEXT_PLAIN)
    public Response switchSignal(@PathParam("id") Long trackPartId, FUNCTION signalFunction) {
        var $trackPart = trackProvider.getTrackPart(trackPartId);
        if ($trackPart.isEmpty()) {
            return Response.status(Status.NOT_FOUND).build();
        }
        if (!($trackPart.get() instanceof Signal)) {
            return Response.notModified().build();
        }
        trackViewerService.switchSignal((Signal) $trackPart.get(), signalFunction);
        return Response.ok().build();
    }

    @PUT
    @Path("/{id}")
    public Response update(@PathParam("id") Long id, AbstractTrackPart dto) {
        try {
            trackPartManager.update(id, dto);
            return Response.ok().build();
        } catch (Exception e) {
            log.error("Failed to update track part: {}", id, e);
            return Response.status(Status.INTERNAL_SERVER_ERROR).entity(e.getMessage()).build();
        }
    }

    @PUT
    public Response change(ChangeTrackDto dto) {
        try {
            trackPartManager.change(dto);
            return Response.ok().build();
        } catch (IllegalStateException e) {
            log.error("Failed to update track part: {}", dto, e);
            return Response.status(Status.CONFLICT).build();
        }
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        if (trackPartManager.deleteById(id)) {
            return Response.noContent().build();
        } else {
            return Response.status(Status.NOT_FOUND).build();
        }
    }

}

