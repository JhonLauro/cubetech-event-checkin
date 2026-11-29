package com.eventcheckin.features.events;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public event endpoints for attendees. */
@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventQueryService queries;

    public EventController(EventQueryService queries) {
        this.queries = queries;
    }

    @GetMapping
    public List<EventView> list() {
        return queries.listForAttendees();
    }

    @GetMapping("/{id}")
    public EventView get(@PathVariable Long id) {
        return queries.getForAttendee(id);
    }
}
