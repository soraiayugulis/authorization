package com.authorizer.domain.validation;

public class CardNumberValidator {

    public boolean validate(String cardNumber) {
        if (cardNumber == null) {
            return false;
        }
        return cardNumber.matches("\\d{16}");
    }
}
