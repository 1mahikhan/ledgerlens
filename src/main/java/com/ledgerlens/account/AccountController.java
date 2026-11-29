package com.ledgerlens.account;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ledgerlens.common.NotFoundException;
import com.ledgerlens.user.UserRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountRepository accounts;
    private final UserRepository users;

    public AccountController(AccountRepository accounts, UserRepository users) {
        this.accounts = accounts;
        this.users = users;
    }

    @GetMapping
    public List<Account> list(@AuthenticationPrincipal Jwt jwt) {
        return accounts.findByOwnerIdOrderByIdAsc(userId(jwt));
    }

    @GetMapping("/{id}")
    public Account get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return findAccount(userId(jwt), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Account create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AccountRequest request) {
        Account account = new Account(users.getReferenceById(userId(jwt)), request.name(), request.type());
        return accounts.save(account);
    }

    @PutMapping("/{id}")
    public Account update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody AccountRequest request) {
        Account account = findAccount(userId(jwt), id);
        account.setName(request.name());
        account.setType(request.type());
        return accounts.save(account);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        accounts.delete(findAccount(userId(jwt), id));
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    // another user's account gives the same 404 as one that doesn't exist
    private Account findAccount(Long userId, Long id) {
        return accounts.findByIdAndOwnerId(id, userId)
                .orElseThrow(() -> new NotFoundException("Account " + id + " not found"));
    }
}
