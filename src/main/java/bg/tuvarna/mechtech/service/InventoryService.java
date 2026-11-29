package bg.tuvarna.mechtech.service;

import bg.tuvarna.mechtech.exception.BusinessException;
import bg.tuvarna.mechtech.exception.NotFoundException;
import bg.tuvarna.mechtech.model.Part;
import bg.tuvarna.mechtech.model.PartDelivery;
import bg.tuvarna.mechtech.model.Supplier;
import bg.tuvarna.mechtech.repository.PartDeliveryRepository;
import bg.tuvarna.mechtech.repository.PartRepository;
import bg.tuvarna.mechtech.repository.SupplierRepository;
import bg.tuvarna.mechtech.security.CurrentUserService;
import bg.tuvarna.mechtech.service.event.LowStockEvent;
import bg.tuvarna.mechtech.web.form.DeliveryForm;
import bg.tuvarna.mechtech.web.form.PartForm;
import bg.tuvarna.mechtech.web.form.SupplierForm;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** Склад - резервни части, доставчици и приемане на доставки. */
@Service
public class InventoryService {

    private final PartRepository partRepository;
    private final SupplierRepository supplierRepository;
    private final PartDeliveryRepository deliveryRepository;
    private final CurrentUserService currentUser;
    private final ApplicationEventPublisher events;
    private final EventLogService eventLog;

    public InventoryService(PartRepository partRepository,
                            SupplierRepository supplierRepository,
                            PartDeliveryRepository deliveryRepository,
                            CurrentUserService currentUser,
                            ApplicationEventPublisher events,
                            EventLogService eventLog) {
        this.partRepository = partRepository;
        this.supplierRepository = supplierRepository;
        this.deliveryRepository = deliveryRepository;
        this.currentUser = currentUser;
        this.events = events;
        this.eventLog = eventLog;
    }

    // ---------------------------------------------------------------- части

    @Transactional(readOnly = true)
    public List<Part> searchParts(String query) {
        return query == null || query.isBlank()
                ? partRepository.findAllByOrderByNameAsc()
                : partRepository.search(query.trim());
    }

    @Transactional(readOnly = true)
    public List<Part> lowStockParts() {
        return partRepository.findLowStock();
    }

    @Transactional(readOnly = true)
    public Part findPart(Long id) {
        return partRepository.findById(id).orElseThrow(() -> new NotFoundException("Част", id));
    }

    @Transactional
    public Part createPart(PartForm form) {
        if (partRepository.existsByPartNumberIgnoreCase(form.getPartNumber().trim())) {
            throw new BusinessException("Вече има част с каталожен номер " + form.getPartNumber());
        }
        Part part = new Part();
        applyPart(part, form);
        part.setQuantityInStock(0);
        partRepository.save(part);
        eventLog.log("PART_CREATED", part.getPartNumber() + " " + part.getName());
        return part;
    }

    @Transactional
    public Part updatePart(Long id, PartForm form) {
        Part part = findPart(id);
        partRepository.findByPartNumberIgnoreCase(form.getPartNumber().trim())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new BusinessException("Вече има част с каталожен номер " + form.getPartNumber());
                });
        applyPart(part, form);
        eventLog.log("PART_UPDATED", part.getPartNumber());
        if (part.isLowStock()) {
            events.publishEvent(new LowStockEvent(part.getId()));
        }
        return part;
    }

    public PartForm toForm(Part part) {
        PartForm form = new PartForm();
        form.setPartNumber(part.getPartNumber());
        form.setName(part.getName());
        form.setManufacturer(part.getManufacturer());
        form.setUnitPrice(part.getUnitPrice());
        form.setMinQuantity(part.getMinQuantity());
        return form;
    }

    private void applyPart(Part part, PartForm form) {
        part.setPartNumber(form.getPartNumber().trim().toUpperCase());
        part.setName(form.getName().trim());
        part.setManufacturer(form.getManufacturer() == null || form.getManufacturer().isBlank() ? null : form.getManufacturer().trim());
        part.setUnitPrice(form.getUnitPrice());
        part.setMinQuantity(form.getMinQuantity());
    }

    // ---------------------------------------------------------------- доставчици

    @Transactional(readOnly = true)
    public List<Supplier> suppliers() {
        return supplierRepository.findAllByOrderByNameAsc();
    }

    @Transactional
    public Supplier createSupplier(SupplierForm form) {
        if (supplierRepository.existsByNameIgnoreCase(form.getName().trim())) {
            throw new BusinessException("Вече има доставчик с име " + form.getName());
        }
        Supplier supplier = new Supplier();
        supplier.setName(form.getName().trim());
        supplier.setPhone(form.getPhone());
        supplier.setEmail(form.getEmail() == null || form.getEmail().isBlank() ? null : form.getEmail().trim());
        supplierRepository.save(supplier);
        eventLog.log("SUPPLIER_CREATED", supplier.getName());
        return supplier;
    }

    // ---------------------------------------------------------------- доставки

    /** Приемане на части от доставчик - увеличава наличността в склада. */
    @Transactional
    public PartDelivery receiveDelivery(DeliveryForm form) {
        Supplier supplier = supplierRepository.findById(form.getSupplierId())
                .orElseThrow(() -> new NotFoundException("Доставчик", form.getSupplierId()));
        Part part = findPart(form.getPartId());

        PartDelivery delivery = new PartDelivery();
        delivery.setSupplier(supplier);
        delivery.setPart(part);
        delivery.setQuantity(form.getQuantity());
        delivery.setUnitCost(form.getUnitCost());
        delivery.setReceivedBy(currentUser.find().orElse(null));
        deliveryRepository.save(delivery);

        part.setQuantityInStock(part.getQuantityInStock() + form.getQuantity());
        eventLog.log("PARTS_RECEIVED", form.getQuantity() + " бр. " + part.getPartNumber()
                + " от " + supplier.getName() + " -> наличност " + part.getQuantityInStock());
        return delivery;
    }

    @Transactional(readOnly = true)
    public List<PartDelivery> deliveries(LocalDate from, LocalDate to) {
        LocalDate start = from != null ? from : LocalDate.now().minusMonths(1);
        LocalDate end = to != null ? to : LocalDate.now();
        return deliveryRepository.findInPeriod(start.atStartOfDay(), end.plusDays(1).atStartOfDay());
    }
}
