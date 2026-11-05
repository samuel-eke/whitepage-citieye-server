package com.goldbyte.citieye_server.citizen_profile.internal.controller;

import com.goldbyte.citieye_server.citizen_profile.internal.dto.ChildVocationalTradeDto;
import com.goldbyte.citieye_server.citizen_profile.internal.dto.ChildVocationalTradeRequest;
import com.goldbyte.citieye_server.citizen_profile.internal.service.ChildVocationalService;
import com.goldbyte.citieye_server.userauth.UserAuthPublicService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Controller exposing endpoints for minor citizen vocational trade and apprenticeship tracking.
 */
@RestController
@RequestMapping("/api/child/vocational")
public class ChildVocationalController {

    private final ChildVocationalService childVocationalService;
    private final UserAuthPublicService userAuthPublicService;

    public ChildVocationalController(
            ChildVocationalService childVocationalService,
            UserAuthPublicService userAuthPublicService) {
        this.childVocationalService = childVocationalService;
        this.userAuthPublicService = userAuthPublicService;
    }

    private String getCallerCitizenCode(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equalsIgnoreCase(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized. Authentication required.");
        }
        return auth.getName();
    }

    private String resolveAndAuthorizeTarget(String childCode, Authentication auth) {
        String callerCode = getCallerCitizenCode(auth);
        String targetCode = (childCode != null && !childCode.isBlank()) ? childCode.trim() : callerCode;

        if (!userAuthPublicService.isAuthorizedForChild(callerCode, targetCode, auth)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Not authorized to access or modify vocational trade records for this minor citizen.");
        }
        return targetCode;
    }

    @PostMapping("/trade")
    public ResponseEntity<ChildVocationalTradeDto> saveTrade(
            @Valid @RequestBody ChildVocationalTradeRequest request,
            @RequestParam(required = false) String childCode) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String targetCode = resolveAndAuthorizeTarget(childCode, auth);
        ChildVocationalTradeDto result = childVocationalService.saveOrUpdateTrade(targetCode, request);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/trade")
    public ResponseEntity<ChildVocationalTradeDto> getTrade(
            @RequestParam(required = false) String childCode) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String targetCode = resolveAndAuthorizeTarget(childCode, auth);
        return childVocationalService.getTrade(targetCode)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No vocational trade record found for citizen: " + targetCode));
    }
}

