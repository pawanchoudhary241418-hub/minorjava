package com.udyamsetu.controller;

import com.udyamsetu.dto.common.ApiResponse;
import com.udyamsetu.dto.user.LanguagePreferenceRequest;
import com.udyamsetu.dto.user.UserPublic;
import com.udyamsetu.dto.user.UserUpdateRequest;
import com.udyamsetu.entity.UserEntity;
import com.udyamsetu.repository.UserRepository;
import com.udyamsetu.security.UserPrincipal;
import com.udyamsetu.service.auth.AuthService;
import com.udyamsetu.service.auth.ValidationHelper;
import com.udyamsetu.web.exception.ApiException;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/me")
    public ApiResponse<UserPublic> getMyProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(UserPublic.from(principal.user()));
    }

    @PutMapping("/me")
    @Transactional
    public ApiResponse<UserPublic> updateMyProfile(
            @RequestBody UserUpdateRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Set<String> fields = request.getFieldsSet();
        if (fields.isEmpty()) {
            throw validationError("At least one profile field must be provided");
        }
        if ((fields.contains("full_name") && request.getFullName() == null)
                || (fields.contains("phone_number") && request.getPhoneNumber() == null)
                || (fields.contains("preferred_language") && request.getPreferredLanguage() == null)) {
            throw validationError("Profile fields cannot be null");
        }

        UserEntity user = principal.user();
        if (fields.contains("full_name")) {
            user.setFullName(AuthService.validateField("full_name", () -> ValidationHelper.cleanFullName(request.getFullName())));
        }
        if (fields.contains("phone_number")) {
            user.setPhoneNumber(AuthService.validateField("phone_number", () -> ValidationHelper.normalizeIndianPhone(request.getPhoneNumber())));
        }
        if (fields.contains("preferred_language")) {
            user.setPreferredLanguage(AuthService.validateField("preferred_language", () -> ValidationHelper.validateLanguage(request.getPreferredLanguage())));
        }
        UserEntity saved = userRepository.save(user);
        return ApiResponse.ok(UserPublic.from(saved));
    }

    @PatchMapping("/me/language")
    @Transactional
    public ApiResponse<UserPublic> updateMyLanguage(
            @Valid @RequestBody LanguagePreferenceRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        String lang = AuthService.validateField(
                "preferred_language",
                () -> ValidationHelper.validateLanguage(request.preferredLanguage())
        );
        UserEntity user = principal.user();
        user.setPreferredLanguage(lang);
        UserEntity saved = userRepository.save(user);
        return ApiResponse.ok(UserPublic.from(saved));
    }

    private ApiException validationError(String message) {
        return new ApiException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "VALIDATION_ERROR",
                "Request validation failed",
                List.of(Map.of("type", "value_error", "loc", List.of("body"), "msg", message)),
                null
        );
    }
}
