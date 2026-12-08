package com.techie.microservices.order.service;

import com.techie.microservices.order.dto.AccountDtos.AccountProfileResponse;
import com.techie.microservices.order.dto.AccountDtos.LoginRequest;
import com.techie.microservices.order.dto.AccountDtos.ProfileUpdateRequest;
import com.techie.microservices.order.dto.AccountDtos.RegisterRequest;
import com.techie.microservices.order.model.CustomerAccount;
import com.techie.microservices.order.repository.CustomerAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final CustomerAccountRepository accountRepository;

    public List<AccountProfileResponse> getAllProfiles() {
        return accountRepository.findAll()
                .stream()
                .map(this::toProfile)
                .toList();
    }

    @Transactional
    public AccountProfileResponse register(RegisterRequest request) {
        if (request.email() == null || request.email().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email không được để trống");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (accountRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email Smember này đã được đăng ký");
        }
        String firstName = request.firstName() == null || request.firstName().isBlank() ? "Thành viên" : request.firstName().trim();
        String lastName = request.lastName() == null || request.lastName().isBlank() ? "Smember" : request.lastName().trim();
        String password = request.password() == null || request.password().isBlank() ? "123456" : request.password();
        String tier = request.memberTier() == null || request.memberTier().isBlank() ? "S-NEW" : request.memberTier().trim().toUpperCase(Locale.ROOT);

        CustomerAccount account = CustomerAccount.builder()
                .email(email)
                .firstName(firstName)
                .lastName(lastName)
                .phone(request.phone() != null ? request.phone().trim() : "")
                .address(request.address() != null ? request.address().trim() : "")
                .passwordHash(password)
                .role("CUSTOMER")
                .memberTier(tier)
                .build();

        return toProfile(accountRepository.save(account));
    }

    public AccountProfileResponse login(LoginRequest request) {
        if (request.email() == null || request.email().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng nhập email Smember");
        }
        CustomerAccount account = accountRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email hoặc mật khẩu không đúng"));

        if (request.password() != null && !request.password().isBlank()
                && !account.getPasswordHash().equals(request.password())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email hoặc mật khẩu không đúng");
        }
        return toProfile(account);
    }

    @Transactional
    public AccountProfileResponse updateProfile(Long id, ProfileUpdateRequest request) {
        CustomerAccount account = accountRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản Smember"));
        if (request.firstName() != null && !request.firstName().isBlank()) {
            account.setFirstName(request.firstName().trim());
        }
        if (request.lastName() != null && !request.lastName().isBlank()) {
            account.setLastName(request.lastName().trim());
        }
        if (request.phone() != null) {
            account.setPhone(request.phone().trim());
        }
        if (request.address() != null) {
            account.setAddress(request.address().trim());
        }
        if (request.memberTier() != null && !request.memberTier().isBlank()) {
            account.setMemberTier(request.memberTier().trim().toUpperCase(Locale.ROOT));
        }
        return toProfile(accountRepository.save(account));
    }

    private AccountProfileResponse toProfile(CustomerAccount acc) {
        return new AccountProfileResponse(
                acc.getId(),
                acc.getEmail(),
                acc.getFirstName(),
                acc.getLastName(),
                acc.getPhone(),
                acc.getAddress(),
                acc.getRole(),
                acc.getMemberTier() != null ? acc.getMemberTier() : "S-MEM",
                acc.getCreatedAt()
        );
    }
}
