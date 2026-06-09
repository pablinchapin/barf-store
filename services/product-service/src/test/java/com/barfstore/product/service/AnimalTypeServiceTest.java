package com.barfstore.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.barfstore.product.dto.response.AnimalTypeResponse;
import com.barfstore.product.model.AnimalType;
import com.barfstore.product.repository.AnimalTypeRepository;
import com.barfstore.product.service.impl.AnimalTypeServiceImpl;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("AnimalTypeService — Unit Tests")
class AnimalTypeServiceTest {

  @Mock private AnimalTypeRepository animalTypeRepository;

  @InjectMocks private AnimalTypeServiceImpl animalTypeService;

  @Test
  @DisplayName("findAll → returns only active animal types")
  void findAll_returnsActiveAnimalTypes() {
    AnimalType dog = AnimalType.builder().name("Dog").slug("dog").active(true).build();
    AnimalType cat = AnimalType.builder().name("Cat").slug("cat").active(true).build();
    ReflectionTestUtils.setField(dog, "id", 1L);
    ReflectionTestUtils.setField(cat, "id", 2L);

    when(animalTypeRepository.findByActiveTrue()).thenReturn(List.of(dog, cat));

    List<AnimalTypeResponse> result = animalTypeService.findAll();

    assertThat(result).hasSize(2);
    assertThat(result.get(0).slug()).isEqualTo("dog");
    assertThat(result.get(1).slug()).isEqualTo("cat");
    verify(animalTypeRepository).findByActiveTrue();
  }

  @Test
  @DisplayName("findAll → returns empty list when no active animal types exist")
  void findAll_returnsEmptyList_whenNoneActive() {
    when(animalTypeRepository.findByActiveTrue()).thenReturn(List.of());

    List<AnimalTypeResponse> result = animalTypeService.findAll();

    assertThat(result).isEmpty();
  }
}
