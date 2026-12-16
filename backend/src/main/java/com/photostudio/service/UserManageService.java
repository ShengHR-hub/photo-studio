package com.photostudio.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photostudio.common.BizCode;
import com.photostudio.common.BizException;
import com.photostudio.entity.SysUser;
import com.photostudio.mapper.SysUserMapper;
import com.photostudio.util.SecurityUtil;
import com.photostudio.vo.TempPasswordVO;
import com.photostudio.vo.UserVO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/** 客户账号管理（F-USR-07） */
@Service
public class UserManageService {

    private final SysUserMapper userMapper;
    private final AuthService authService;
    private final PasswordEncoder passwordEncoder;

    public UserManageService(SysUserMapper userMapper,
                             AuthService authService,
                             PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.authService = authService;
        this.passwordEncoder = passwordEncoder;
    }

    public Page<UserVO> page(String keyword, Integer status, long page, long size) {
        LambdaQueryWrapper<SysUser> qw = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRole, "CUSTOMER");
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            qw.and(w -> w.like(SysUser::getUsername, kw).or().like(SysUser::getNickname, kw));
        }
        if (status != null) {
            qw.eq(SysUser::getStatus, status);
        }
        qw.orderByDesc(SysUser::getCreateTime);

        Page<SysUser> p = userMapper.selectPage(new Page<>(page, size), qw);
        List<UserVO> vos = new ArrayList<>();
        for (SysUser u : p.getRecords()) {
            vos.add(authService.toVO(u));
        }
        Page<UserVO> result = new Page<>(p.getCurrent(), p.getSize(), p.getTotal());
        result.setRecords(vos);
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long currentUserId, Long id, Integer status) {
        SysUser user = requireCustomer(id);
        if (user.getId().equals(currentUserId)) {
            throw new BizException(BizCode.PARAM_ERROR, "不能操作当前登录账号");
        }
        user.setStatus(status);
        userMapper.updateById(user);
    }

    @Transactional(rollbackFor = Exception.class)
    public TempPasswordVO resetPassword(Long id) {
        SysUser user = requireCustomer(id);
        String temp = SecurityUtil.randomTempPassword();
        user.setPassword(passwordEncoder.encode(temp));
        user.setTokenVersion(user.getTokenVersion() + 1);
        userMapper.updateById(user);

        TempPasswordVO vo = new TempPasswordVO();
        vo.setTempPassword(temp);
        return vo;
    }

    private SysUser requireCustomer(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null || !"CUSTOMER".equals(user.getRole())) {
            throw new BizException(BizCode.NOT_FOUND, "客户账号不存在");
        }
        return user;
    }
}
