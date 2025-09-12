package listingservice.listingservice.listing;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import listingservice.listingservice.entities.Listing;
import listingservice.listingservice.lock.ListingLock;
import listingservice.listingservice.repositories.ListingRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class ListingService {

    private final ListingRepository repo;
    private final StringRedisTemplate redis;
    private final ListingLock listingLock;                 // <<< 注入锁
    private final ObjectMapper om = new ObjectMapper();

    private static final String CACHE_KEY = "listing:detail:";   // listing:detail:{id}
    private static final Duration CACHE_TTL = Duration.ofMinutes(10);

    // ---------- Create / Update / Delete ----------

    @Transactional
    public Long create(CreateReq req, Long agentAuthUserId) {
        Listing l = Listing.builder()
                .title(req.title)
                .description(req.description)
                .city(Objects.requireNonNullElse(req.city, "Unknown"))
                .state(req.state)
                .zipcode(req.zipcode)
                .price(Objects.requireNonNullElse(req.price, 0.0))
                .bedrooms(req.bedrooms)
                .bathrooms(req.bathrooms)
                .areaSqft(req.areaSqft)
                .status(Objects.requireNonNullElse(req.status, "ACTIVE"))
                .agentAuthUserId(agentAuthUserId)
                .build();
        var saved = repo.save(l);
        cachePut(saved.getId(), toDto(saved));
        return saved.getId();
    }

    /** 对同一 listing 做并发更新时串行化 */
    public void update(Long id, UpdateReq req, Long agentAuthUserId) {
        boolean ok = listingLock.withListingLock(id, () -> updateInternal(id, req, agentAuthUserId));
        if (!ok) {
            throw new IllegalStateException("Listing is busy, retry later");
        }
    }

    /** 对同一 listing 并发删除时串行化 */
    public void delete(Long id, Long agentAuthUserId) {
        boolean ok = listingLock.withListingLock(id, () -> deleteInternal(id, agentAuthUserId));
        if (!ok) {
            throw new IllegalStateException("Listing is busy, retry later");
        }
    }

    // 实际的“查 -> 改 -> 存 -> 更新缓存”逻辑移到内部方法，供加锁包装调用
    @Transactional
    protected void updateInternal(Long id, UpdateReq req, Long agentAuthUserId) {
        var l = repo.findById(id).orElseThrow(() -> new NoSuchElementException("Listing not found"));
        if (!Objects.equals(l.getAgentAuthUserId(), agentAuthUserId)) {
            throw new SecurityException("Forbidden");
        }
        if (req.title != null) l.setTitle(req.title);
        if (req.description != null) l.setDescription(req.description);
        if (req.city != null) l.setCity(req.city);
        if (req.state != null) l.setState(req.state);
        if (req.zipcode != null) l.setZipcode(req.zipcode);
        if (req.price != null) l.setPrice(req.price);
        if (req.bedrooms != null) l.setBedrooms(req.bedrooms);
        if (req.bathrooms != null) l.setBathrooms(req.bathrooms);
        if (req.areaSqft != null) l.setAreaSqft(req.areaSqft);
        if (req.status != null) l.setStatus(req.status);

        var saved = repo.save(l);
        cachePut(saved.getId(), toDto(saved));
    }

    @Transactional
    protected void deleteInternal(Long id, Long agentAuthUserId) {
        var l = repo.findById(id).orElseThrow(() -> new NoSuchElementException("Listing not found"));
        if (!Objects.equals(l.getAgentAuthUserId(), agentAuthUserId)) {
            throw new SecurityException("Forbidden");
        }
        repo.deleteById(id);
        cacheEvict(id);
    }

    // ---------- Read: detail with Redis cache ----------

    public Map<String, Object> getById(Long id) {
        String key = CACHE_KEY + id;
        String json = redis.opsForValue().get(key);
        if (json != null) {
            try {
                return om.readValue(json, new TypeReference<Map<String, Object>>() {});
            } catch (Exception ignore) { /* 降级读库 */ }
        }
        var l = repo.findById(id).orElseThrow(() -> new NoSuchElementException("Listing not found"));
        var dto = toDto(l);
        cachePut(id, dto);
        return dto;
    }

    // ---------- Search: 简化为标题/城市模糊 + 状态=ACTIVE + 排序/分页 ----------

    public Page<Map<String, Object>> search(SearchReq req) {
        int page = Math.max(req.page, 0);
        int size = Math.min(Math.max(req.size, 1), 50);

        Sort sort = switch (req.sort == null ? "price_desc" : req.sort) {
            case "price_asc" -> Sort.by(Sort.Direction.ASC, "price");
            case "created_desc" -> Sort.by(Sort.Direction.DESC, "id");
            case "created_asc" -> Sort.by(Sort.Direction.ASC, "id");
            default -> Sort.by(Sort.Direction.DESC, "price"); // price_desc
        };

        Pageable pageable = PageRequest.of(page, size, sort);

        String q = Optional.ofNullable(req.q).orElse("").trim();
        String city = Optional.ofNullable(req.city).orElse("").trim();

        Page<Listing> listings;
        if (!q.isEmpty() && !city.isEmpty()) {
            listings = repo.findByStatusAndTitleContainingIgnoreCaseAndCityContainingIgnoreCase(
                    "ACTIVE", q, city, pageable);
        } else if (!q.isEmpty()) {
            listings = repo.findByStatusAndTitleContainingIgnoreCase("ACTIVE", q, pageable);
        } else if (!city.isEmpty()) {
            listings = repo.findByStatusAndCityContainingIgnoreCase("ACTIVE", city, pageable);
        } else {
            listings = repo.findByStatus("ACTIVE", pageable);
        }

        return listings.map(this::toDto);
    }

    // ---------- Cache helpers ----------

    private void cachePut(Long id, Map<String, Object> dto) {
        try {
            String key = CACHE_KEY + id;
            String json = om.writeValueAsString(dto);
            redis.opsForValue().set(key, json, CACHE_TTL.toSeconds(), TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("Cache put failed for id={}", id, e);
        }
    }

    private void cacheEvict(Long id) {
        redis.delete(CACHE_KEY + id);
    }

    // ---------- DTO helpers & request models ----------

    private Map<String, Object> toDto(Listing l) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", l.getId());
        m.put("title", l.getTitle());
        m.put("description", l.getDescription());
        m.put("city", l.getCity());
        m.put("state", l.getState());
        m.put("zipcode", l.getZipcode());
        m.put("price", l.getPrice());
        m.put("bedrooms", l.getBedrooms());
        m.put("bathrooms", l.getBathrooms());
        m.put("areaSqft", l.getAreaSqft());
        m.put("status", l.getStatus());
        m.put("agentAuthUserId", l.getAgentAuthUserId());
        return m;
    }

    @Data
    public static class CreateReq {
        public String title;
        public String description;
        public String city;
        public String state;
        public String zipcode;
        public Double price;
        public Integer bedrooms;
        public Integer bathrooms;
        public Integer areaSqft;
        public String status; // 默认 ACTIVE
    }

    @Data
    public static class UpdateReq {
        public String title;
        public String description;
        public String city;
        public String state;
        public String zipcode;
        public Double price;
        public Integer bedrooms;
        public Integer bathrooms;
        public Integer areaSqft;
        public String status;
    }

    @Data
    public static class SearchReq {
        public String q;         // 标题关键字
        public String city;      // 城市（模糊）
        public String sort;      // price_desc / price_asc / created_desc / created_asc
        public int page = 0;
        public int size = 10;
    }
}