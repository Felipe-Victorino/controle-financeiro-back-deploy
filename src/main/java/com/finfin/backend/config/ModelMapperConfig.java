package com.finfin.backend.config;

import com.finfin.backend.dto.app.category.CategoryDTOResponse;
import com.finfin.backend.dto.app.category.CategoryDTORequest;
import com.finfin.backend.dto.app.transaction.TransactionDTORequest;
import com.finfin.backend.dto.app.transaction.TransactionDTOResponse;
import com.finfin.backend.dto.app.transaction.TransactionSummaryDTOResponse;
import com.finfin.backend.dto.app.user.UserDTOResponse;
import com.finfin.backend.dto.app.wallet.WalletDTORequest;
import com.finfin.backend.dto.app.wallet.WalletDTOResponse;
import com.finfin.backend.dto.app.walletmember.WalletMemberDTOResponse;
import com.finfin.backend.dto.auth.register.RegisterDTORequest;
import com.finfin.backend.entity.Category;
import com.finfin.backend.entity.Transaction;
import com.finfin.backend.entity.User;
import com.finfin.backend.entity.Wallet;
import com.finfin.backend.entity.WalletMember;
import com.finfin.backend.service.ConverterService;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ModelMapperConfig {

    @Autowired
    ConverterService converter;

    @Bean
    public ModelMapper createModelMapper() {
        ModelMapper modelMapper = new ModelMapper();
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        mapCategoryDTO(modelMapper);
        mapRegisterDTO(modelMapper);
        mapUserDTO(modelMapper);
        mapWalletDto(modelMapper);
        mapWalletMemberDto(modelMapper);
        mapTransactionDTO(modelMapper);
        modelMapper.validate();
        return modelMapper;
    }

    private void mapUserDTO(ModelMapper modelMapper) {
        modelMapper.createTypeMap(User.class, UserDTOResponse.class)
                .addMappings(m ->
                        m.using(converter.authoritiesToStrings).map(User::getAuthorities, UserDTOResponse::setAuthorities));

        //No need for the other way around, email should be in JWT and the user can be found through that
    }

    private void mapWalletDto(ModelMapper modelMapper) {
        modelMapper.createTypeMap(WalletDTORequest.class, Wallet.class)
                .addMappings(m -> {
                    m.skip(Wallet::setId);
                    m.skip(Wallet::setOwner);
                    m.skip(Wallet::setMembers);
                    m.skip(Wallet::setTransactions);
                    m.skip(Wallet::setCreatedIn);
                });
        modelMapper.createTypeMap(Wallet.class, WalletDTOResponse.class)
                .addMappings(m -> {
                    m.using(converter.userToEmailConverter)
                            .map(Wallet::getOwner, WalletDTOResponse::setOwnerEmail);
                    m.using(converter.membersToEmailsConverter)
                            .map(Wallet::getMembers, WalletDTOResponse::setMemberEmails);
                });
    }

    private void mapWalletMemberDto(ModelMapper modelMapper) {
        modelMapper.createTypeMap(WalletMember.class, WalletMemberDTOResponse.class)
                .addMappings(m -> {
                    m.map(wm -> wm.getWallet().getId(), WalletMemberDTOResponse::setWalletId);
                    m.map(wm -> wm.getUser().getEmail(), WalletMemberDTOResponse::setUserEmail);
                });
    }

    private void mapCategoryDTO(ModelMapper modelMapper) {

        modelMapper.createTypeMap(CategoryDTORequest.class, Category.class)
                .addMappings(m -> {
                    m.skip(Category::setId);
                    m.skip(Category::setOwner);
                    m.skip(Category::setActive);
                });

        //Categoria com DTO de resposta
        modelMapper.createTypeMap(Category.class, CategoryDTOResponse.class);
    }

    private void mapTransactionDTO(ModelMapper modelMapper) {
        modelMapper.createTypeMap(TransactionDTORequest.class, Transaction.class)
                .addMappings(m -> {
                    m.skip(Transaction::setId);
                    m.skip(Transaction::setWallet);
                    m.skip(Transaction::setCategory);
                    m.skip(Transaction::setCreatedBy);
                    m.skip(Transaction::setCreatedIn);
                });

        modelMapper.createTypeMap(Transaction.class, TransactionDTOResponse.class)
                .addMappings(m -> {
                    m.map(t -> t.getWallet().getId(), TransactionDTOResponse::setWalletId);
                    m.map(t -> t.getCategory().getId(), TransactionDTOResponse::setCategoryId);
                    m.map(t -> t.getWallet().getName(), TransactionDTOResponse::setWalletName);
                    m.map(t -> t.getCategory().getName(), TransactionDTOResponse::setCategoryName);
                    m.using(converter.userToEmailConverter)
                            .map(Transaction::getCreatedBy, TransactionDTOResponse::setCreatedBy);
                });

        modelMapper.createTypeMap(Transaction.class, TransactionSummaryDTOResponse.class).addMappings(m -> {
            m.map(t -> t.getWallet().getName(), TransactionSummaryDTOResponse::setWalletName);
            m.map(t -> t.getCategory().getName(), TransactionSummaryDTOResponse::setCategoryName);
            m.using(converter.userToEmailConverter)
                    .map(Transaction::getCreatedBy, TransactionSummaryDTOResponse::setCreatedBy);
        });
    }


    private void mapRegisterDTO(ModelMapper modelMapper) {
        modelMapper.createTypeMap(RegisterDTORequest.class, User.class)
                .addMapping(RegisterDTORequest::getPasswd, User::setHashedPassword)
                .addMappings(m -> {
                    m.skip(User::setId);
                    m.skip(User::setAddress);
                    m.skip(User::setUserProfiles);
                    m.skip(User::setCreatedIn);
                    m.skip(User::setUpdatedIn);
                });
    }
}
