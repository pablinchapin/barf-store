package com.barfstore.pet.dto;

public record MealPlanItem(

    String component,
    double percentage,
    double dailyGrams,
    String description

) {}
