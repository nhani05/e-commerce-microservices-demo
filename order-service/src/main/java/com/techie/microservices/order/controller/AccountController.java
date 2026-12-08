package com.techie.microservices.order.controller;

import com.techie.microservices.order.dto.AccountDtos.AccountProfileResponse;
import com.techie.microservices.order.dto.AccountDtos.LoginRequest;
import com.techie.microservices.order.dto.AccountDtos.ProfileUpdateRequest;
import com.techie.microservices.order.dto.AccountDtos.RegisterRequest;
import com.techie.microservices.order.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/account")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @GetMapping("/profiles")
    @ResponseStatus(HttpStatus.OK)
    public List<AccountProfileResponse> getProfiles() {
        return accountService.getAllProfiles();
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountProfileResponse register(@RequestBody RegisterRequest request) {
        return accountService.register(request);
    }

    @PostMapping("/login")
    @ResponseStatus(HttpStatus.OK)
    public AccountProfileResponse login(@RequestBody LoginRequest request) {
        return accountService.login(request);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public AccountProfileResponse updateProfile(@PathVariable Long id, @RequestBody ProfileUpdateRequest request) {
        return accountService.updateProfile(id, request);
    }
}
