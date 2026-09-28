package com.backend.dto;

public record ReviewCreateRequest(Integer rating, String body, String reviewerName) {
}