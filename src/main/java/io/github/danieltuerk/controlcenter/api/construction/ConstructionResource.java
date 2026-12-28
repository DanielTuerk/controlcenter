package io.github.danieltuerk.controlcenter.api.construction;


import io.github.danieltuerk.controlcenter.service.constrution.ConstructionManager;
import io.github.danieltuerk.controlcenter.service.constrution.ConstructionService;
import io.github.danieltuerk.controlcenter.shared.constrution.Construction;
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
import java.util.Objects;

@Path("/api/constructions")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
public class ConstructionResource {

    @Inject
    ConstructionManager constructionManager;
    @Inject
    ConstructionService constructionService;

    @GET
    public List<Construction> listAll() {
        return constructionManager.load();
    }

    @GET
    @Path("/{id}")
    public RestResponse<Construction> getById(@PathParam("id") Long id) {
        var byId = constructionManager.getById(id);
        if(byId.isEmpty()) {
            return RestResponse.notFound();
        }
        return RestResponse.ok(byId.get());
    }

    @POST
    @APIResponseSchema(value = Construction.class, responseCode = "201")
    public RestResponse<Construction> create(ConstructionDto created) {
        var construction = constructionManager.create(created);
        return RestResponse.status(RestResponse.Status.CREATED, construction);
    }

    @PUT
    @Path("/{id}")
    public RestResponse<Construction> update(@PathParam("id") Long id, ConstructionDto updated) {
        if (!constructionManager.existsById(id)) {
            return RestResponse.notFound();
        }
        return RestResponse.ok(constructionManager.update(id, updated));
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        if (constructionService.getCurrentConstruction()
            .map(construction -> Objects.equals(construction.getId(), id))
            .orElse(false)) {
            return Response.status(Response.Status.FORBIDDEN.getStatusCode(),
                    "can't delete current construction")
                .build();
        }
        boolean deleted = constructionManager.deleteById(id);
        if (deleted) {
            return Response.noContent().build();
        } else {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
    }

}

