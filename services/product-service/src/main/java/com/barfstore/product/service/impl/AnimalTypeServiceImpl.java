package com.barfstore.product.service.impl;

import com.barfstore.product.dto.response.AnimalTypeResponse;
import com.barfstore.product.repository.AnimalTypeRepository;
import com.barfstore.product.service.AnimalTypeService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnimalTypeServiceImpl implements AnimalTypeService {

  private final AnimalTypeRepository animalTypeRepository;

  public AnimalTypeServiceImpl(AnimalTypeRepository animalTypeRepository) {
    this.animalTypeRepository = animalTypeRepository;
  }

  @Override
  @Transactional(readOnly = true)
  public List<AnimalTypeResponse> findAll() {
    return animalTypeRepository.findByActiveTrue().stream().map(ProductMapper::toResponse).toList();
  }
}
