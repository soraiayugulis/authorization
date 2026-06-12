package com.authorizer.api.dto;

import java.util.List;

public record TransactionHistoryResponse(List<TransactionResponse> transactions) {}
