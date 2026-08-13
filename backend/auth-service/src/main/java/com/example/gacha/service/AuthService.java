package com.example.gacha.service;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import com.example.gacha.domain.dto.LoginRequest;
import com.example.gacha.domain.dto.LoginResponse;
import com.example.gacha.domain.dto.RegisterRequest;
import com.example.gacha.mapper.AppUserMapper;
import com.example.gacha.domain.entity.AppUser;
import com.example.gacha.security.JwtService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.redis.core.StringRedisTemplate;


@Service
public class AuthService {

    private final AppUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final StringRedisTemplate redisTemplate;
    
    @Value("${app.max-user:100}")
    private int maxUsers;
    
    @Value("${app.max-register-ip:1}")
    private int maxRegisterPerIp;

    // 自定义密码加密，后期可以修改
    private boolean myEncrypt(String password, String input){
        return passwordEncoder.matches(password, input);
    }

    // private boolean verifyPassword(String rawPassword, String encodedPassword){
    // System.out.println("Raw password: '" + rawPassword + "'");
    // System.out.println("Encoded hash: '" + encodedPassword + "'");
    // boolean result = passwordEncoder.matches(rawPassword, encodedPassword);
    // System.out.println("Match result: " + result);
    // return result;
// }

    @Autowired
    public AuthService(AppUserMapper userMapper, 
                      PasswordEncoder passwordEncoder,
                      JwtService jwtService,
                      StringRedisTemplate redisTemplate) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.redisTemplate = redisTemplate;
    }

    @Transactional
    public LoginResponse register(RegisterRequest request) {
        String clientIp = getClientIp();
        
        String ipCountKey = "register:ip:" + clientIp;
        String count = redisTemplate.opsForValue().get(ipCountKey);
        if (count != null && Integer.parseInt(count) >= maxRegisterPerIp) {
            return new LoginResponse("IPLimit");
        }
        
        String lastKey = "register:last:" + clientIp;
        String lastTime = redisTemplate.opsForValue().get(lastKey);
        if (lastTime != null) {
            long diff = System.currentTimeMillis() - Long.parseLong(lastTime);
            if (diff < 30000) {
                return new LoginResponse("TooFast");
            }
        }
        
        if (userMapper.countAll() >= maxUsers) {
            return new LoginResponse("Full");
        }
        
        if (userMapper.existsByUsername(request.getUsername())) {
            return new LoginResponse("Exist");
        }

        AppUser user = new AppUser();
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setEmail(request.getEmail());
        user.setCreatedTime(LocalDateTime.now());
        user.setUpdatedTime(LocalDateTime.now());
        user.setStatus(1);
        user.setGold(0L);
        user.setGems(0L);

        userMapper.save(user);
        
        redisTemplate.opsForValue().increment(ipCountKey);
        redisTemplate.expire(ipCountKey, 24, TimeUnit.HOURS);
        redisTemplate.opsForValue().set(lastKey, String.valueOf(System.currentTimeMillis()), 24, TimeUnit.HOURS);
        
        String token = jwtService.generateToken(user.getUsername(), user.getId().toString(), user.getGold(), user.getGems());
        return new LoginResponse(token, user.getId(), "Success");
    }
    
    private String getClientIp() {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }

    public LoginResponse login(LoginRequest request) {
        try{
            Optional<AppUser> user = userMapper.findByUsername(request.getUsername());
            if (!user.isPresent()) {
                return new LoginResponse("NoUser");
            }
            AppUser userObj = user.get();//Appuser不能为空，Optional可以为空，用get()方法获取值
            if (!myEncrypt(request.getPassword(), userObj.getPasswordHash())) {
                return new LoginResponse("PasswordError");
            }else{
                String token = jwtService.generateToken(userObj.getUsername(), userObj.getId().toString(), userObj.getGold(), userObj.getGems());
                return new LoginResponse(token, userObj.getId(), "Success");
            }
        }catch (Exception e){
            return new LoginResponse("NetworkError");
        }
    }
}