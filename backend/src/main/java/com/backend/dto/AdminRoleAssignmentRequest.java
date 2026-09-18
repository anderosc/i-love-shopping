package com.backend.dto;

import java.util.List;

public record AdminRoleAssignmentRequest(List<String> roles) {
}