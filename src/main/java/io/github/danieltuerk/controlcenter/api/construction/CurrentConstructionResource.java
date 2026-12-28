package io.github.danieltuerk.controlcenter.api.construction;


import io.github.danieltuerk.controlcenter.service.constrution.ConstructionManager;
import io.github.danieltuerk.controlcenter.service.constrution.ConstructionService;
import io.github.danieltuerk.controlcenter.shared.constrution.Construction;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.jboss.resteasy.reactive.RestResponse;

@Path("/api/current-construction")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.TEXT_PLAIN)
@Blocking
public class CurrentConstructionResource {

    @Inject
    ConstructionManager constructionManager;
    @Inject
    ConstructionService constructionService;

    @POST
    public RestResponse<Construction> setCurrent(Long id) {
        var byId = constructionManager.getById(id);
        if (byId.isEmpty()) {
            return RestResponse.notFound();
        }
        constructionService.setCurrentConstruction(byId.get());
        return RestResponse.ok(byId.get());
    }

    @GET
    public RestResponse<Construction> getCurrent() {
        var currentConstruction = constructionService.getCurrentConstruction();
        if (currentConstruction.isEmpty()) {
            return RestResponse.notFound();
        }
        return RestResponse.ok(currentConstruction.get());
    }
}

