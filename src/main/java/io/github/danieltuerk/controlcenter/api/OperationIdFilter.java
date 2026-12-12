package io.github.danieltuerk.controlcenter.api;

import org.eclipse.microprofile.openapi.OASFilter;
import org.eclipse.microprofile.openapi.models.OpenAPI;

/**
 * Gives every operation without an explicit operationId one derived from its path and HTTP method, e.g.
 * {@code GET /api/track-block/{id}} becomes {@code apiTrackBlockIdGet}. These are the names of the methods in the
 * generated frontend client, so the client generator does not have to invent (and warn about) them.
 */
public class OperationIdFilter implements OASFilter {

    @Override
    public void filterOpenAPI(OpenAPI openAPI) {
        openAPI.getPaths().getPathItems().forEach((path, pathItem) -> pathItem.getOperations().forEach((method, operation) -> {
            if (operation.getOperationId() == null) {
                operation.setOperationId(toOperationId(path, method.name()));
            }
        }));
    }

    private static String toOperationId(String path, String method) {
        StringBuilder operationId = new StringBuilder();
        for (String word : (path + "/" + method.toLowerCase()).split("[^A-Za-z0-9]+")) {
            if (!word.isEmpty()) {
                operationId.append(operationId.isEmpty() ? word.charAt(0) : Character.toUpperCase(word.charAt(0)))
                        .append(word, 1, word.length());
            }
        }
        return operationId.toString();
    }
}
