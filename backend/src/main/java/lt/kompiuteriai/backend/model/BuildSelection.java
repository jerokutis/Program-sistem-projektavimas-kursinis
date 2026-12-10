package lt.kompiuteriai.backend.model;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record BuildSelection(
        @NotNull @Positive Long processorId,
        @NotNull @Positive Long motherboardId,
        @NotNull @Positive Long memoryId,
        @NotNull @Positive Long graphicsCardId,
        @NotNull @Positive Long storageId,
        @NotNull @Positive Long powerSupplyId,
        @NotNull @Positive Long coolerId,
        @NotNull @Positive Long caseId,
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal budget) {}
