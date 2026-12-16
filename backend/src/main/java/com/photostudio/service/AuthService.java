package com.photostudio.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.photostudio.common.BizCode;
import com.photostudio.common.BizException;
import com.photostudio.dto.ChangePasswordRequest;
import com.photostudio.dto.LoginRequest;
import com.photostudio.dto.RegisterRequest;
import com.photostudio.entity.CustomerProfile;
import com.photostudio.entity.SysUser;
import com.photostudio.mapper.CustomerProfileMapper;
import com.photostudio.mapper.SysUserMapper;
import com.photostudio.security.JwtUtil;
import com.photostudio.util.SecurityUtil;
import com.photostudio.vo.LoginVO;
import com.photostudio.vo.UserVO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private final SysUserMapper userMapper;
    private final CustomerProfileMapper profileMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(SysUserMapper userMapper,
                       CustomerProfileMapper profileMapper,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.profileMapper = profileMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public LoginVO login(LoginRequest req) {
        String account = req.getAccount().trim();
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, account));
        // BR-USR-06：账号不存在与密码错误统一提示
        if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new BizException(BizCode.PARAM_ERROR, "账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(BizCode.FORBIDDEN, "账号已被禁用，请联系门店");
        }

        user.setLastLoginTime(LocalDateTime.now());
        userMapper.updateById(user);

        LoginVO vo = new LoginVO();
        vo.setToken(jwtUtil.createToken(user.getId(), user.getRole(), user.getTokenVersion()));
        vo.setUser(toVO(user));
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public LoginVO register(RegisterRequest req) {
        if (!req.getPassword().equals(req.getConfirmPassword())) {
            throw new BizException(BizCode.PARAM_ERROR, "两次输入的密码不一致");
        }
        String phone = req.getPhone().trim();
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, phone));
        if (exists != null && exists > 0) {
            throw new BizException(BizCode.USERNAME_EXISTS, "该手机号已注册，请直接登录");
        }

        SysUser user = new SysUser();
        user.setUsername(phone);
        user.setPhone(phone);
        user.setNickname(SecurityUtil.clean(req.getName()));
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setRole("CUSTOMER");
        user.setStatus(1);
        user.setTokenVersion(0);
        user.setLastLoginTime(LocalDateTime.now());
        userMapper.insert(user);

        // F-CP-01 / F-CP-06：注册自动建档；手机号已有线下档案时直接绑定
        CustomerProfile profile = profileMapper.selectOne(new LambdaQueryWrapper<CustomerProfile>()
                .eq(CustomerProfile::getPhone, phone));
        if (profile == null) {
            profile = new CustomerProfile();
            profile.setUserId(user.getId());
            profile.setName(SecurityUtil.clean(req.getName()));
            profile.setPhone(phone);
            profile.setGender(0);
            profile.setSource(1);
            profileMapper.insert(profile);
        } else if (profile.getUserId() != null) {
            throw new BizException(BizCode.USERNAME_EXISTS, "该手机号已注册，请直接登录");
        } else {
            profile.setUserId(user.getId());
            profile.setSource(1);
            profileMapper.updateById(profile);
        }

        LoginVO vo = new LoginVO();
        vo.setToken(jwtUtil.createToken(user.getId(), user.getRole(), user.getTokenVersion()));
        vo.setUser(toVO(user));
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public void changePassword(Long userId, ChangePasswordRequest req) {
        if (!req.getNewPassword().equals(req.getConfirmPassword())) {
            throw new BizException(BizCode.PARAM_ERROR, "两次输入的新密码不一致");
        }
        if (req.getNewPassword().equals(req.getOldPassword())) {
            throw new BizException(BizCode.PARAM_ERROR, "新密码不能与原密码相同");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(BizCode.UNAUTHORIZED);
        }
        if (!passwordEncoder.matches(req.getOldPassword(), user.getPassword())) {
            throw new BizException(BizCode.OLD_PASSWORD_WRONG, "原密码不正确");
        }
        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        user.setTokenVersion(user.getTokenVersion() + 1);
        userMapper.updateById(user);
    }

    public UserVO currentUser(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(BizCode.UNAUTHORIZED);
        }
        return toVO(user);
    }

    public UserVO toVO(SysUser user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setPhone(user.getPhone());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setRole(user.getRole());
        vo.setStatus(user.getStatus());
        vo.setLastLoginTime(user.getLastLoginTime());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }
}
