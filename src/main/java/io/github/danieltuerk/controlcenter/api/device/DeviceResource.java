package io.github.danieltuerk.controlcenter.api.device;


import io.github.danieltuerk.controlcenter.service.bus.DeviceManager;
import io.github.danieltuerk.controlcenter.service.bus.DeviceService;
import io.github.danieltuerk.controlcenter.shared.device.AvailableDevice;
import io.github.danieltuerk.controlcenter.shared.device.DeviceInfo;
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
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponseSchema;
import org.jboss.resteasy.reactive.RestResponse;

import java.util.List;

@Slf4j
@Path("/api/devices")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
public class DeviceResource {


    @Inject
    DeviceManager deviceManager;
    @Inject
    DeviceService deviceService;

    @GET
    public List<DeviceInfo> listAll() {
        return deviceManager.load();
    }

    @GET
    @Path("/available")
    public List<AvailableDevice> getAvailable() {
        return deviceManager.getAvailable();
    }

    @GET
    @Path("/{id}")
    public RestResponse<DeviceInfo> getById(@PathParam("id") Long id) {
        var byId = deviceManager.getById(id);
        if (byId.isEmpty()) {
            return RestResponse.notFound();
        }
        return RestResponse.ok(byId.get());
    }

    @POST
    @APIResponseSchema(value = DeviceInfo.class, responseCode = "201")
    public RestResponse<DeviceInfo> create(DeviceInfo created) {
        var deviceInfo = deviceManager.create(created);
        return RestResponse.status(RestResponse.Status.CREATED, deviceInfo);
    }

    @PUT
    @Path("/{id}")
    public RestResponse<DeviceInfo> update(@PathParam("id") Long id, DeviceInfo updated) {
        if (!deviceManager.existsById(id)) {
            return RestResponse.notFound();
        }
        return RestResponse.ok(deviceManager.update(id, updated));
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        boolean deleted = deviceManager.deleteById(id);
        if (deleted) {
            return Response.noContent().build();
        } else {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
    }

    @POST
    @Path("/{id}/connect")
    public Response connect(@PathParam("id") Long id) {
        var byId = deviceManager.getById(id);
        if (byId.isEmpty()) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        try {
            deviceService.changeDevice(byId.get());
            deviceService.connect();
            return Response.ok().build();
        } catch (DeviceAccessException e) {
            var message = "can't connect device: %d".formatted(id);
            log.error(message, e);
            return Response.status(500, message).build();
        }
    }

    @POST
    @Path("/disconnect")
    public Response disconnect() {
        try {
            deviceService.disconnect();
            return Response.ok().build();
        } catch (DeviceAccessException e) {
            var message = "can't disconnect active device";
            log.error(message, e);
            return Response.status(500, message).build();
        }
    }

}

