package com.tomato.tomato_backend.service;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
@Component
public class JwtUtil {
    @Value("${app.jwt-secret}") private String secret;
    private SecretKey key(){ return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)); }
    public String create(String id, String role){
        return Jwts.builder().subject(id).claim("role",role)
                .issuedAt(new Date()).expiration(new Date(System.currentTimeMillis()+86400000L))
                .signWith(key()).compact();
    }
    public Claims parse(String token){
        return Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload();
    }
    public String userId(String auth){
        if(auth==null||!auth.startsWith("Bearer ")) return null;
        try{ return parse(auth.substring(7)).getSubject(); }catch(Exception e){ return null; }
    }
    public String role(String auth){
        if(auth==null||!auth.startsWith("Bearer ")) return null;
        try{ return parse(auth.substring(7)).get("role",String.class); }catch(Exception e){ return null; }
    }
}