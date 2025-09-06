package listingservice.listingservice.entities;


import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "listings")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Listing {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false) private String title;
    @Column(length = 2000) private String description;

    @Column(nullable = false) private String city;
    private String state;
    private String zipcode;

    @Column(nullable = false) private Double price;
    private Integer bedrooms;
    private Integer bathrooms;
    private Integer areaSqft;

    @Column(nullable = false) private String status;  // ACTIVE / INACTIVE
    @Column(nullable = false) private Long agentAuthUserId; // JWT sub
}