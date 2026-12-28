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
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.reactive.RestResponse;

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
    public RestResponse<TrainProgrammerDto> getById(@PathParam("format") ProgrammerFormat format) {
        return execute(() -> RestResponse.ok(trainProgrammerService.load(format)));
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
    public RestResponse<FirmwareVersionDto> readFirmwareVersion() {
        return execute(() -> RestResponse.ok(trainProgrammerService.readFirmwareVersion()));
    }

    @GET
    @Path("/sx2/{parameter}")
    public RestResponse<Sx2ParameterDto> readSx2Parameter(@PathParam("parameter") int parameter) {
        return execute(() -> RestResponse.ok(
                new Sx2ParameterDto(parameter, trainProgrammerService.readSx2(parameter))));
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
    private interface ProgrammerAction<T> {
        T run() throws DeviceAccessException;
    }

    private <T> T execute(ProgrammerAction<T> action) {
        try {
            return action.run();
        } catch (IllegalArgumentException e) {
            throw new WebApplicationException(error(Response.Status.BAD_REQUEST, e));
        } catch (IllegalStateException e) {
            throw new WebApplicationException(error(Response.Status.CONFLICT, e));
        } catch (UnsupportedOperationException e) {
            throw new WebApplicationException(error(Response.Status.NOT_IMPLEMENTED, e));
        } catch (DeviceAccessException e) {
            throw new WebApplicationException(error(Response.Status.BAD_GATEWAY, e));
        }
    }

    private Response error(Response.Status status, Exception e) {
        return Response.status(status).type(MediaType.TEXT_PLAIN).entity(e.getMessage()).build();
    }

}
