package com.barfstore.product.service;

import com.barfstore.product.dto.response.AnimalTypeResponse;
import java.util.List;

public interface AnimalTypeService {

  List<AnimalTypeResponse> findAll();
}
