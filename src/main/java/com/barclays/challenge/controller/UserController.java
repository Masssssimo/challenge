package com.barclays.challenge.controller;

import com.barclays.challenge.model.UserRequest;
import com.barclays.challenge.model.UserResponse;
import com.barclays.challenge.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/v1/users")
@RequiredArgsConstructor
@Slf4j
public class UserController {
    private final UserService userService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@Valid @RequestBody UserRequest request) {
        return userService.createUser(
                request.name(), request.email(), request.phoneNumber(), request.address(), request.password());
    }

    @GetMapping("/{userId}")
    public UserResponse getUser(@PathVariable String userId, Principal principal) {
        return userService.getUser(userId, principal.getName());
    }

    @PatchMapping("/{userId}")
    public UserResponse updateUser(@PathVariable String userId,
                                   @Valid @RequestBody UserRequest request,
                                   Principal principal) {
        return userService.updateUser(
                userId,
                request.name(),
                request.phoneNumber(),
                request.address(),
                principal.getName());
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable String userId, Principal principal) {
        userService.deleteUser(userId, principal.getName());
    }
}
