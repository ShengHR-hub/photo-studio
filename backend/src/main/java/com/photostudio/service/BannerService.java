package com.photostudio.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.photostudio.common.BizCode;
import com.photostudio.common.BizException;
import com.photostudio.dto.BannerSaveRequest;
import com.photostudio.entity.Banner;
import com.photostudio.mapper.BannerMapper;
import com.photostudio.util.SecurityUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 轮播图管理（F-ADM-11，供二期展示页使用） */
@Service
public class BannerService {

    private final BannerMapper bannerMapper;

    public BannerService(BannerMapper bannerMapper) {
        this.bannerMapper = bannerMapper;
    }

    public List<Banner> list(boolean onlyEnabled) {
        LambdaQueryWrapper<Banner> qw = new LambdaQueryWrapper<>();
        if (onlyEnabled) {
            qw.eq(Banner::getStatus, 1);
        }
        qw.orderByAsc(Banner::getSort).orderByAsc(Banner::getId);
        return bannerMapper.selectList(qw);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(BannerSaveRequest req) {
        Banner b = new Banner();
        apply(req, b);
        b.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        bannerMapper.insert(b);
        return b.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, BannerSaveRequest req) {
        Banner b = require(id);
        apply(req, b);
        if (req.getStatus() != null) {
            b.setStatus(req.getStatus());
        }
        bannerMapper.updateById(b);
    }

    private void apply(BannerSaveRequest req, Banner b) {
        b.setTitle(SecurityUtil.clean(req.getTitle()));
        b.setImage(req.getImage());
        b.setLinkType(req.getLinkType());
        b.setLinkValue(req.getLinkValue());
        b.setSort(req.getSort() == null ? 100 : req.getSort());
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        require(id);
        bannerMapper.deleteById(id);
    }

    private Banner require(Long id) {
        Banner b = bannerMapper.selectById(id);
        if (b == null) {
            throw new BizException(BizCode.NOT_FOUND, "轮播图不存在");
        }
        return b;
    }
}
