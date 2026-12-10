package lt.kompiuteriai.backend.controller;

import lt.kompiuteriai.backend.service.SupplierCatalogService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/companies/{companyId}/management")
public class SupplierCatalogController {

    private final SupplierCatalogService catalogService;

    public SupplierCatalogController(SupplierCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @DeleteMapping("/{category}/{productId:[0-9]+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProduct(
            @PathVariable("companyId") Long companyId,
            @PathVariable("category") String category,
            @PathVariable("productId") Long productId) {
        catalogService.deleteProduct(companyId, category, productId);
    }
}
