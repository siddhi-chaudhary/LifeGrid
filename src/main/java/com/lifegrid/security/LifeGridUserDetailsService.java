package com.lifegrid.security;

import com.lifegrid.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class LifeGridUserDetailsService implements UserDetailsService {

    private final UserRepository users;

    public LifeGridUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return users.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .map(LifeGridUserDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }
}
