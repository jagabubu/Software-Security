package com.northbridge.casevault.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ActionForm {

    @NotBlank
    @Size(max = 500)
    private String description;

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}