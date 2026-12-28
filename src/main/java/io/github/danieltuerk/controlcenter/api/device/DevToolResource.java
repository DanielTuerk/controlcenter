package io.github.danieltuerk.controlcenter.api.device;


import io.github.danieltuerk.controlcenter.EventBroadcaster;
import io.github.danieltuerk.controlcenter.Workspace;
import io.github.danieltuerk.controlcenter.service.bus.BusService;
import io.github.danieltuerk.controlcenter.shared.EventCache;
import io.github.danieltuerk.selectrix4java.device.DeviceAccessException;
import io.smallrye.common.annotation.Blocking;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;
import org.jboss.resteasy.reactive.RestResponse;

import java.util.List;

@Slf4j
@Path("/api/devtool")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
public class DevToolResource {

    private final BusService busService;
    private final Workspace workspace;
    private final EventCache eventCache;
    private final EventBroadcaster eventBroadcaster;

    public DevToolResource(BusService busService, Workspace workspace, EventCache eventCache,
                           EventBroadcaster eventBroadcaster) {
        this.busService = busService;
        this.workspace = workspace;
        this.eventCache = eventCache;
        this.eventBroadcaster = eventBroadcaster;
    }

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    @Path("/bus-dump")
    public RestResponse<String> createBusDump() {
        try {
            return RestResponse.ok(busService.dumpBusData());
        } catch (DeviceAccessException e) {
            log.error("can't create bus dump", e);
            return RestResponse.status(Response.Status.INTERNAL_SERVER_ERROR);
        }
    }

    @GET
    @Path("/bus-dump/list")
    public RestResponse<List<String>> listBusDumps() {
        return RestResponse.ok(workspace.listBusDumps());
    }

    @POST
    @Path("/bus-dump/load/{fileName}")
    public Response loadBusDataDump(@PathParam("fileName") String fileName) {
        try {
            busService.importBusDump(workspace.loadBusDump(fileName));
            return Response.ok().build();
        } catch (DeviceAccessException e) {
            log.error("can't load bus dump: {}", fileName, e);
            return Response.serverError().build();
        }
    }

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    @Path("/event-dump")
    public RestResponse<String> createEventDump() {
        return RestResponse.ok(workspace.createEventDump(eventCache.getCachedEvents()));
    }

    @GET
    @Path("/event-dump/list")
    public RestResponse<List<String>> listEventDumps() {
        return RestResponse.ok(workspace.listEventDumps());
    }

    @POST
    @Path("/event-dump/load/{fileName}")
    public Response loadEventDump(@PathParam("fileName") String fileName) {
        workspace.loadEventDump(fileName).entries()
                .forEach(entry ->
                        entry.events().values().forEach(eventBroadcaster::fireEvent));
        return Response.ok().build();
    }

}

