package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PageSearchDTO;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.models.AuditedEntity;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import java.util.function.Function;
import java.util.function.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

// Rules shared by all the reference data: unique values, controlled deletion and history
@Transactional(readOnly = true)
public abstract class AbstractReferenceService<E extends AuditedEntity, I, D> implements IReferenceService<I, D> {

    private final JpaRepository<E, Integer> repository;
    private final IHistoryService historyService;
    private final HistoryType historyType;
    private final Sort sort;
    private final Supplier<E> newEntity;
    private final Function<E, D> toDTO;

    protected AbstractReferenceService(
            JpaRepository<E, Integer> repository,
            IHistoryService historyService,
            HistoryType historyType,
            String sortProperty,
            Supplier<E> newEntity,
            Function<E, D> toDTO) {
        this.repository = repository;
        this.historyService = historyService;
        this.historyType = historyType;
        this.sort = Sort.by(sortProperty, "id");
        this.newEntity = newEntity;
        this.toDTO = toDTO;
    }

    @Override
    public PageDTO<D> search(PageSearchDTO search) {
        return PageDTO.of(find(search.search(), PageRequest.of(search.page(), search.size(), sort)), toDTO);
    }

    @Override
    public D getById(Integer id) {
        return toDTO.apply(findEntity(id));
    }

    @Override
    @Transactional
    public D create(I input) {
        checkUnique(input, null);

        E entity = newEntity.get();
        apply(input, entity, new ChangeTracker());
        E saved = repository.save(entity);
        afterCreation(saved);
        historyService.record(historyType, saved.getId(), HistoryAction.CREATED, describe(saved));

        return toDTO.apply(saved);
    }

    @Override
    @Transactional
    public D update(Integer id, I input) {
        E entity = findEntity(id);
        checkUnique(input, id);

        ChangeTracker changes = new ChangeTracker();
        apply(input, entity, changes);
        if (!changes.isEmpty()) {
            // Flushed now for the update date to be part of the answer
            repository.saveAndFlush(entity);
            historyService.record(historyType, id, HistoryAction.UPDATED, describe(entity) + ". " + changes.describe());
        }

        return toDTO.apply(entity);
    }

    @Override
    @Transactional
    public void delete(Integer id) {
        E entity = findEntity(id);
        beforeDeletion(entity);
        historyService.record(historyType, id, HistoryAction.DELETED, describe(entity));
        repository.delete(entity);
    }

    protected abstract Page<E> find(String search, Pageable pageable);

    // The id is null for a creation
    protected abstract void checkUnique(I input, Integer id);

    protected abstract void apply(I input, E entity, ChangeTracker changes);

    protected abstract String describe(E entity);

    protected abstract String notFoundMessage(Integer id);

    protected void afterCreation(E entity) {
        // Nothing to add by default
    }

    protected void beforeDeletion(E entity) {
        // Always possible by default, foreign keys being the last protection
    }

    private E findEntity(Integer id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException(notFoundMessage(id)));
    }
}
