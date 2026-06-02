package com.salk.aris_backend.datamanagement.internal;

import com.salk.aris_backend.datamanagement.internal.entity.EventType;
import com.salk.aris_backend.datamanagement.internal.repository.EventtypeRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Order(3)
@Component
public class EventTypeDataInserter implements CommandLineRunner {

    private final EventtypeRepository eventtypeRepository;

    public EventTypeDataInserter(EventtypeRepository eventtypeRepository) {
        this.eventtypeRepository = eventtypeRepository;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        saveIfMissing(1L, "Prophylaxe", "Fixed ID 1");
        saveIfMissing(2L, "Therapie", "Fixed ID 2");
    }

    private void saveIfMissing(Long id, String name, String comment) {
        if (!eventtypeRepository.existsById(id)) {
            EventType eventType = new EventType();
            eventType.setId(id);
            eventType.setName(name);
            eventType.setComment(comment);
            eventtypeRepository.save(eventType);
        }
    }
}

