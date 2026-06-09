package com.barfstore.pet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PetServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(PetServiceApplication.class, args);
  }

}
