package com.barfstore.pet.repository;

import com.barfstore.pet.model.WeightHistory;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeightHistoryRepository extends JpaRepository<WeightHistory, Long> {

  Page<WeightHistory> findByPetIdOrderByMeasuredAtDesc(Long petId, Pageable pageable);
  List<WeightHistory> findByPetIdAndMeasuredAtBetweenOrderByMeasuredAtAsc(Long petId, LocalDate from, LocalDate to);

}
