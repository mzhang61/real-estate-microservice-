package listingservice.listingservice.controller;


import listingservice.listingservice.listing.ListingService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/listings")
@RequiredArgsConstructor
public class ListingController {

    private final ListingService service;

    // public
    @GetMapping("/{id}")
    public Map<String, Object> get(@PathVariable Long id) {
        return service.getById(id);
    }

    // public
    @GetMapping("/search")
    public Page<Map<String, Object>> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String city,
            @RequestParam(defaultValue = "price_desc") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        var req = new ListingService.SearchReq();
        req.setQ(q); req.setCity(city); req.setSort(sort); req.setPage(page); req.setSize(size);
        return service.search(req);
    }

    // agent only
    @PostMapping
    public Map<String, Object> create(@RequestBody ListingService.CreateReq req,
                                      Authentication auth) {
        Long agentId = Long.valueOf(auth.getName()); // sub in JWT
        Long id = service.create(req, agentId);
        return Map.of("id", id, "message", "created");
    }

    // agent only
    @PutMapping("/{id}")
    public Map<String, Object> update(@PathVariable Long id,
                                      @RequestBody ListingService.UpdateReq req,
                                      Authentication auth) {
        Long agentId = Long.valueOf(auth.getName());
        service.update(id, req, agentId);
        return Map.of("id", id, "message", "updated");
    }

    // agent only
    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id,
                                      Authentication auth) {
        Long agentId = Long.valueOf(auth.getName());
        service.delete(id, agentId);
        return Map.of("id", id, "message", "deleted");
    }
}