package com.gdgguadalajara.mail.model.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ResendBatchResponse(List<ResendResponse> data) {
}
