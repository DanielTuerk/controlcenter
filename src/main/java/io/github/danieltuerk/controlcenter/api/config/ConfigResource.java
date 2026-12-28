package io.github.danieltuerk.controlcenter.api.config;

import io.github.danieltuerk.controlcenter.service.config.ConfigService;
import io.github.danieltuerk.controlcenter.shared.config.ConfigNotAvailableException;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.reactive.RestResponse;

import java.util.Set;

/**
 * @author Daniel Tuerk
 */
@Path("/api/config")
@Consumes(MediaType.TEXT_PLAIN)
@Blocking
public class ConfigResource {

    @Inject
    ConfigService configService;

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Set<ConfigItem> listAll() {
        return configService.findAll();
    }

    @GET
    @Path("/{key}")
    @Produces(MediaType.TEXT_PLAIN)
    public RestResponse<String> loadValue(@PathParam("key") String key) {
        try {
            return RestResponse.ok(configService.loadValue(key));
        } catch (ConfigNotAvailableException e) {
            return RestResponse.notFound();
        }
    }

    @PUT
    @Path("/{key}")
    public Response update(@PathParam("key") String key, String updated) {
        configService.saveValue(key, updated);
        return Response.ok().build();
    }
}
