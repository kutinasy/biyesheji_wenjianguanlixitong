package com.tenghui.dms.security;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

public record JwtUserPrincipal(Long userId, String username, List<String> roles, List<String> permissions) {

    public Collection<? extends GrantedAuthority> authorities() {
        List<SimpleGrantedAuthority> roleAuthorities = roles.stream()
            .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
            .collect(Collectors.toList());
        List<SimpleGrantedAuthority> permissionAuthorities = permissions.stream()
            .map(SimpleGrantedAuthority::new)
            .toList();
        roleAuthorities.addAll(permissionAuthorities);
        return roleAuthorities;
    }

    public UsernamePasswordAuthenticationToken toAuthentication() {
        return new UsernamePasswordAuthenticationToken(this, null, authorities());
    }
}
