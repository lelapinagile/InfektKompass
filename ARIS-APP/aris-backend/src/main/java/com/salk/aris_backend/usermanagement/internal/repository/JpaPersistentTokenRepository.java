package com.salk.aris_backend.usermanagement.internal.repository;

import com.salk.aris_backend.usermanagement.internal.entity.RememberMeToken;
import org.springframework.security.web.authentication.rememberme.PersistentRememberMeToken;
import org.springframework.security.web.authentication.rememberme.PersistentTokenRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

@Component
public class JpaPersistentTokenRepository implements PersistentTokenRepository {

    private final RememberMeTokenRepository repository;

    public JpaPersistentTokenRepository(RememberMeTokenRepository repository) {
        this.repository = repository;
    }

    @Override
    public void createNewToken(PersistentRememberMeToken token) {
        RememberMeToken newToken = new RememberMeToken();
        newToken.setSeries(token.getSeries());
        newToken.setUsername(token.getUsername());
        newToken.setToken(token.getTokenValue());
        newToken.setLastUsed(LocalDateTime.ofInstant(token.getDate().toInstant(), ZoneId.systemDefault()));
        repository.save(newToken);
    }

    @Override
    public void updateToken(String series, String tokenValue, Date lastUsed) {
        repository.findById(series).ifPresent(token -> {
            token.setToken(tokenValue);
            token.setLastUsed(LocalDateTime.ofInstant(lastUsed.toInstant(), ZoneId.systemDefault()));
            repository.save(token);
        });
    }

    @Override
    public PersistentRememberMeToken getTokenForSeries(String seriesId) {
        return repository.findById(seriesId)
                .map(t -> new PersistentRememberMeToken(t.getUsername(), t.getSeries(), t.getToken(),
                        Date.from(t.getLastUsed().atZone(ZoneId.systemDefault()).toInstant())))
                .orElse(null);
    }

    @Override
    public void removeUserTokens(String username) {
        repository.deleteByUsername(username);
    }
}

