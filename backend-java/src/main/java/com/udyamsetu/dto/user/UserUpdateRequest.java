package com.udyamsetu.dto.user;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.HashSet;
import java.util.Set;

@JsonIgnoreProperties(ignoreUnknown = false)
public class UserUpdateRequest {

    private final Set<String> fieldsSet = new HashSet<>();
    private String fullName;
    private String phoneNumber;
    private String preferredLanguage;

    public Set<String> getFieldsSet() {
        return fieldsSet;
    }

    public String getFullName() {
        return fullName;
    }

    @JsonProperty("full_name")
    public void setFullName(String fullName) {
        fieldsSet.add("full_name");
        this.fullName = fullName;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    @JsonProperty("phone_number")
    public void setPhoneNumber(String phoneNumber) {
        fieldsSet.add("phone_number");
        this.phoneNumber = phoneNumber;
    }

    public String getPreferredLanguage() {
        return preferredLanguage;
    }

    @JsonProperty("preferred_language")
    public void setPreferredLanguage(String preferredLanguage) {
        fieldsSet.add("preferred_language");
        this.preferredLanguage = preferredLanguage;
    }
}
