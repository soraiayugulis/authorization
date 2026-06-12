package com.authorizer;

import com.authorizer.application.repository.CardRepository;
import com.authorizer.application.repository.MerchantRepository;
import com.authorizer.application.repository.TransactionRepository;
import com.authorizer.domain.authorization.*;
import com.authorizer.domain.fraud.FraudDetectionService;
import com.authorizer.domain.validation.TransactionAmountValidator;
import com.authorizer.infrastructure.fraud.BasicFraudDetectionService;
import com.authorizer.infrastructure.repository.InMemoryCardRepository;
import com.authorizer.infrastructure.repository.InMemoryMerchantRepository;
import com.authorizer.infrastructure.repository.InMemoryTransactionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    @Bean
    public CardRepository cardRepository() {
        return new InMemoryCardRepository();
    }

    @Bean
    public MerchantRepository merchantRepository() {
        return new InMemoryMerchantRepository();
    }

    @Bean
    public TransactionRepository transactionRepository() {
        return new InMemoryTransactionRepository();
    }

    @Bean
    public TransactionAmountValidator transactionAmountValidator() {
        return new TransactionAmountValidator();
    }

    @Bean
    public CategoryBalanceChecker categoryBalanceChecker() {
        return new CategoryBalanceChecker();
    }

    @Bean
    public DailyTransactionLimitChecker dailyTransactionLimitChecker() {
        return new DailyTransactionLimitChecker();
    }

    @Bean
    public AuthorizationCodeGenerator authorizationCodeGenerator() {
        return new AuthorizationCodeGenerator();
    }

    @Bean
    public FraudDetectionService fraudDetectionService() {
        return new BasicFraudDetectionService();
    }

    @Bean
    public AuthorizationService authorizationService() {
        return new AuthorizationService(
                transactionAmountValidator(),
                categoryBalanceChecker(),
                dailyTransactionLimitChecker(),
                authorizationCodeGenerator(),
                fraudDetectionService()
        );
    }
}
