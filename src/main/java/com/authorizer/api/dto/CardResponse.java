package com.authorizer.api.dto;

import com.authorizer.domain.Card;
import com.authorizer.domain.CardStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.stream.Collectors;

public record CardResponse(
        String id,
        String number,
        String holderName,
        CardStatus status,
        Map<String, BigDecimal> balances,
        LocalDateTime createdAt
) {
    public static CardResponse from(Card card) {
        Map<String, BigDecimal> balances = java.util.Arrays.stream(com.authorizer.domain.Category.values())
                .collect(Collectors.toMap(
                        Enum::name,
                        c -> card.getBalance(c)
                                .map(b -> b.getAmount())
                                .orElse(BigDecimal.ZERO)
                ));
        return new CardResponse(
                card.getId(),
                card.getNumber(),
                card.getHolderName(),
                card.getStatus(),
                balances,
                card.getCreatedAt()
        );
    }
}
