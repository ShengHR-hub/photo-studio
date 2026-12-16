package com.photostudio.security;

import com.photostudio.common.BizCode;
import com.photostudio.common.BizException;
import com.photostudio.common.UserContext;
import com.photostudio.entity.SysUser;
import com.photostudio.mapper.SysUserMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final SysUserMapper sysUserMapper;

    public JwtInterceptor(JwtUtil jwtUtil, SysUserMapper sysUserMapper) {
        this.jwtUtil = jwtUtil;
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String header = request.getHeader("Authorization");
        if (!StringUtils.hasText(header) || !header.startsWith("Bearer ")) {
            throw new BizException(BizCode.UNAUTHORIZED);
        }
        Claims claims;
        try {
            claims = jwtUtil.parse(header.substring(7));
        } catch (Exception e) {
            throw new BizException(BizCode.UNAUTHORIZED);
        }

        Long userId = Long.parseLong(claims.getSubject());
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(BizCode.UNAUTHORIZED);
        }
        // 改密或禁用会让 tokenVersion 变化，旧 Token 立即失效（PRD 9.3）
        int tokenVersion = claims.get("tv", Integer.class) == null ? -1 : claims.get("tv", Integer.class);
        if (user.getTokenVersion() == null || user.getTokenVersion() != tokenVersion) {
            throw new BizException(BizCode.UNAUTHORIZED);
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(BizCode.FORBIDDEN);
        }

        String path = request.getRequestURI();
        String role = user.getRole();
        if (path.startsWith("/api/admin/") && !"ADMIN".equals(role)) {
            throw new BizException(BizCode.FORBIDDEN);
        }
        if (path.startsWith("/api/client/") && !"CUSTOMER".equals(role)) {
            throw new BizException(BizCode.FORBIDDEN);
        }

        UserContext.set(new UserContext.LoginUser(user.getId(), user.getUsername(), role));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
