package listingservice.listingservice.repositories;


import listingservice.listingservice.entities.Listing;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ListingRepository extends JpaRepository<Listing, Long> {

    // 按标题模糊 + 城市模糊 + 状态（ACTIVE）分页
    Page<Listing> findByStatusAndTitleContainingIgnoreCaseAndCityContainingIgnoreCase(
            String status, String titlePart, String cityPart, Pageable pageable
    );

    // 只按城市模糊 + 状态
    Page<Listing> findByStatusAndCityContainingIgnoreCase(
            String status, String cityPart, Pageable pageable
    );

    // 只按标题模糊 + 状态
    Page<Listing> findByStatusAndTitleContainingIgnoreCase(
            String status, String titlePart, Pageable pageable
    );

    // 只按状态
    Page<Listing> findByStatus(String status, Pageable pageable);
}
