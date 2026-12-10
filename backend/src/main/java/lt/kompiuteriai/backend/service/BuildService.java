package lt.kompiuteriai.backend.service;

import lt.kompiuteriai.backend.model.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BuildService {

    private final ProcessorService processorService;
    private final MotherboardService motherboardService;
    private final MemoryService memoryService;
    private final GraphicsCardService graphicsCardService;
    private final StorageService storageService;
    private final PowerSupplyService powerSupplyService;
    private final CoolerService coolerService;
    private final ComputerCaseService computerCaseService;

    public BuildService(
            ProcessorService processorService,
            MotherboardService motherboardService,
            MemoryService memoryService,
            GraphicsCardService graphicsCardService,
            StorageService storageService,
            PowerSupplyService powerSupplyService,
            CoolerService coolerService,
            ComputerCaseService computerCaseService) {
        this.processorService = processorService;
        this.motherboardService = motherboardService;
        this.memoryService = memoryService;
        this.graphicsCardService = graphicsCardService;
        this.storageService = storageService;
        this.powerSupplyService = powerSupplyService;
        this.coolerService = coolerService;
        this.computerCaseService = computerCaseService;
    }

    @Transactional(readOnly = true)
    public ComputerBuild getBuild(Long companyId, BuildSelection selection) {
        Processor processor = processorService.getProcessor(companyId, selection.processorId());
        Motherboard motherboard =
                motherboardService.getMotherboard(companyId, selection.motherboardId());
        Memory memory = memoryService.getMemory(companyId, selection.memoryId());
        GraphicsCard graphicsCard =
                graphicsCardService.getGraphicsCard(companyId, selection.graphicsCardId());
        Storage storage = storageService.getStorage(companyId, selection.storageId());
        PowerSupply powerSupply =
                powerSupplyService.getPowerSupply(companyId, selection.powerSupplyId());
        Cooler cooler = coolerService.getCooler(companyId, selection.coolerId());
        ComputerCase computerCase =
                computerCaseService.getComputerCase(companyId, selection.caseId());

        return new ComputerBuild(
                processor,
                motherboard,
                memory,
                graphicsCard,
                storage,
                powerSupply,
                cooler,
                computerCase);
    }
}
