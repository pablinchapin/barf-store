package com.barfstore.product.controller;

import com.barfstore.product.dto.response.AnimalTypeResponse;
import com.barfstore.product.service.AnimalTypeService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/animal-types")
public class AnimalTypeController {

  private final AnimalTypeService animalTypeService;

  public AnimalTypeController(AnimalTypeService animalTypeService) {
    this.animalTypeService = animalTypeService;
  }

  @GetMapping
  public ResponseEntity<List<AnimalTypeResponse>> findAll() {
    return ResponseEntity.ok(animalTypeService.findAll());
  }
}
