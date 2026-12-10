package lt.kompiuteriai.backend.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.Map;
import lt.kompiuteriai.backend.model.ComputerCase;
import lt.kompiuteriai.backend.model.ComputerComponent;
import lt.kompiuteriai.backend.model.Cooler;
import lt.kompiuteriai.backend.model.Memory;
import lt.kompiuteriai.backend.model.Motherboard;
import lt.kompiuteriai.backend.model.PowerSupply;
import lt.kompiuteriai.backend.model.Processor;
import lt.kompiuteriai.backend.model.Storage;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SupplierCatalogService {

    private static final Map<String, Class<? extends ComputerComponent>> COMPONENT_TYPES =
            Map.of(
                    "processors", Processor.class,
                    "motherboards", Motherboard.class,
                    "memories", Memory.class,
                    "storages", Storage.class,
                    "power-supplies", PowerSupply.class,
                    "coolers", Cooler.class,
                    "cases", ComputerCase.class);

    private final EntityManager entityManager;

    public SupplierCatalogService(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Transactional
    public void deleteProduct(Long companyId, String category, Long productId) {
        Class<? extends ComputerComponent> componentType = COMPONENT_TYPES.get(category);
        if (componentType == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Prekių kategorija nerasta.");
        }

        ComputerComponent product =
                entityManager
                        .createQuery(
                                "select product from "
                                        + componentType.getSimpleName()
                                        + " product where product.id = :id and product.company.id = :companyId",
                                componentType)
                        .setParameter("id", productId)
                        .setParameter("companyId", companyId)
                        .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                        .getResultList()
                        .stream()
                        .findFirst()
                        .orElseThrow(
                                () ->
                                        new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Šios įmonės prekė nerasta."));

        entityManager.remove(product);
    }
}
