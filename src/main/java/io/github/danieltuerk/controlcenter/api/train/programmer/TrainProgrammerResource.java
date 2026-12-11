package io.github.danieltuerk.controlcenter.api.train.programmer;

import io.github.danieltuerk.controlcenter.service.train.TrainProgrammerService;
import io.github.danieltuerk.selectrix4java.device.DeviceAccessException;
import io.smallrye.common.annotation.Blocking;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponseSchema;

@Path("/api/train-programmer")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
public class TrainProgrammerResource {

    private final TrainProgrammerService trainProgrammerService;

    public TrainProgrammerResource(TrainProgrammerService trainProgrammerService) {
        this.trainProgrammerService = trainProgrammerService;
    }

    @GET
    @Path("/{format}")
    @APIResponseSchema(TrainProgrammerDto.class)
    public Response getById(@PathParam("format") ProgrammerFormat format) {
        return execute(() -> Response.ok(trainProgrammerService.load(format)).build());
    }

    @PUT
    @Path("/{format}")
    public Response update(@PathParam("format") ProgrammerFormat format, TrainProgrammerDto dto) {
        return execute(() -> {
            trainProgrammerService.write(format, dto);
            return Response.ok().build();
        });
    }

    @GET
    @Path("/firmware-version")
    @APIResponseSchema(FirmwareVersionDto.class)
    public Response readFirmwareVersion() {
        return execute(() -> Response.ok(trainProgrammerService.readFirmwareVersion()).build());
    }

    @GET
    @Path("/sx2/{parameter}")
    @APIResponseSchema(Sx2ParameterDto.class)
    public Response readSx2Parameter(@PathParam("parameter") int parameter) {
        return execute(() -> Response.ok(
                new Sx2ParameterDto(parameter, trainProgrammerService.readSx2(parameter))).build());
    }

    @PUT
    @Path("/sx2/{parameter}")
    public Response writeSx2Parameter(@PathParam("parameter") int parameter, Sx2ValueDto dto) {
        return execute(() -> {
            if (dto == null || dto.value() == null) {
                throw new IllegalArgumentException("value is missing");
            }
            trainProgrammerService.writeSx2(parameter, dto.value());
            return Response.ok().build();
        });
    }

    @DELETE
    @Path("/mode")
    public Response leaveMode() {
        return execute(() -> {
            trainProgrammerService.leave();
            return Response.ok().build();
        });
    }

    @FunctionalInterface
    private interface ProgrammerAction {
        Response run() throws DeviceAccessException;
    }

    private Response execute(ProgrammerAction action) {
        try {
            return action.run();
        } catch (IllegalArgumentException e) {
            return error(Response.Status.BAD_REQUEST, e);
        } catch (IllegalStateException e) {
            return error(Response.Status.CONFLICT, e);
        } catch (UnsupportedOperationException e) {
            return error(Response.Status.NOT_IMPLEMENTED, e);
        } catch (DeviceAccessException e) {
            return error(Response.Status.BAD_GATEWAY, e);
        }
    }

    private Response error(Response.Status status, Exception e) {
        return Response.status(status).type(MediaType.TEXT_PLAIN).entity(e.getMessage()).build();
    }

}
