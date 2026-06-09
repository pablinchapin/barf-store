package com.barfstore.pet.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "pets", schema = "pet")
@SQLRestriction("active = true")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Pet {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "customer_id", nullable = false)
  private Long customerId;

  @Column(nullable = false, length = 100)
  private String name;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(columnDefinition = "pet.species", nullable = false)
  private Species species;

  @Column(length = 100)
  private String breed;

  private LocalDate birthdate;

  @Column(name = "current_weight_kg", nullable = false, precision = 6, scale = 3)
  private BigDecimal currentWeightKg;

  @Column(name = "target_weight_kg", precision = 6, scale = 3)
  private BigDecimal targetWeightKg;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "activity_level", columnDefinition = "pet.activity_level", nullable = false)
  @Builder.Default
  private ActivityLevel activityLevel = ActivityLevel.MODERATE;

  @Column(nullable = false)
  @Builder.Default
  private Boolean sterilized = false;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "life_stage", columnDefinition = "pet.life_stage", nullable = false)
  private LifeStage lifeStage;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "breed_size", columnDefinition = "pet.breed_size", nullable = false)
  @Builder.Default
  private BreedSize breedSize = BreedSize.NOT_APPLICABLE;

  @Column(columnDefinition = "TEXT")
  private String notes;

  @Column(nullable = false)
  @Builder.Default
  private Boolean active = true;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  @OneToMany(mappedBy = "pet", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("measuredAt DESC")
  @Builder.Default
  private List<WeightHistory> weightHistory = new ArrayList<>();

  @PrePersist
  protected void onCreate() {
    createdAt = LocalDateTime.now();
    updatedAt = LocalDateTime.now();
  }

  @PreUpdate
  protected void onUpdate() {
    updatedAt = LocalDateTime.now();
  }

  public void addWeightRecord(WeightHistory record) {
    record.setPet(this);
    weightHistory.add(record);
    this.currentWeightKg = record.getWeightKg();
    this.updatedAt = LocalDateTime.now();
  }

  public void softDelete() {
    this.active = false;
    this.updatedAt = LocalDateTime.now();
  }

}
