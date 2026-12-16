package com.photostudio.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.photostudio.common.BizCode;
import com.photostudio.common.BizException;
import com.photostudio.dto.CategorySaveRequest;
import com.photostudio.entity.PackageCategory;
import com.photostudio.entity.PhotoPackage;
import com.photostudio.mapper.PackageCategoryMapper;
import com.photostudio.mapper.PhotoPackageMapper;
import com.photostudio.util.SecurityUtil;
import com.photostudio.vo.CategoryVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 套餐类型管理（F-PKG-01） */
@Service
public class CategoryService {

    private final PackageCategoryMapper categoryMapper;
    private final PhotoPackageMapper packageMapper;

    public CategoryService(PackageCategoryMapper categoryMapper, PhotoPackageMapper packageMapper) {
        this.categoryMapper = categoryMapper;
        this.packageMapper = packageMapper;
    }

    public List<CategoryVO> list(boolean onlyEnabled) {
        LambdaQueryWrapper<PackageCategory> qw = new LambdaQueryWrapper<>();
        if (onlyEnabled) {
            qw.eq(PackageCategory::getStatus, 1);
        }
        qw.orderByAsc(PackageCategory::getSort).orderByAsc(PackageCategory::getId);
        List<PackageCategory> list = categoryMapper.selectList(qw);

        LambdaQueryWrapper<PhotoPackage> pq = new LambdaQueryWrapper<PhotoPackage>()
                .select(PhotoPackage::getCategoryId, PhotoPackage::getStatus);
        if (onlyEnabled) {
            pq.eq(PhotoPackage::getStatus, 1);
        }
        Map<Long, Integer> countMap = new HashMap<>();
        for (PhotoPackage p : packageMapper.selectList(pq)) {
            countMap.merge(p.getCategoryId(), 1, Integer::sum);
        }

        List<CategoryVO> vos = new ArrayList<>();
        for (PackageCategory c : list) {
            CategoryVO vo = new CategoryVO();
            vo.setId(c.getId());
            vo.setName(c.getName());
            vo.setIcon(c.getIcon());
            vo.setSort(c.getSort());
            vo.setStatus(c.getStatus());
            vo.setPackageCount(countMap.getOrDefault(c.getId(), 0));
            vos.add(vo);
        }
        return vos;
    }

    public Map<Long, String> nameMap() {
        Map<Long, String> map = new HashMap<>();
        for (PackageCategory c : categoryMapper.selectList(null)) {
            map.put(c.getId(), c.getName());
        }
        return map;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(CategorySaveRequest req) {
        String name = SecurityUtil.clean(req.getName());
        Long dup = categoryMapper.selectCount(new LambdaQueryWrapper<PackageCategory>()
                .eq(PackageCategory::getName, name));
        if (dup != null && dup > 0) {
            throw new BizException(BizCode.PARAM_ERROR, "类型名称已存在");
        }
        PackageCategory c = new PackageCategory();
        c.setName(name);
        c.setIcon(req.getIcon());
        c.setSort(req.getSort() == null ? 100 : req.getSort());
        c.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        categoryMapper.insert(c);
        return c.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, CategorySaveRequest req) {
        PackageCategory c = require(id);
        String name = SecurityUtil.clean(req.getName());
        Long dup = categoryMapper.selectCount(new LambdaQueryWrapper<PackageCategory>()
                .eq(PackageCategory::getName, name)
                .ne(PackageCategory::getId, id));
        if (dup != null && dup > 0) {
            throw new BizException(BizCode.PARAM_ERROR, "类型名称已存在");
        }
        c.setName(name);
        c.setIcon(req.getIcon());
        if (req.getSort() != null) {
            c.setSort(req.getSort());
        }
        if (req.getStatus() != null) {
            applyStatus(id, c, req.getStatus());
        }
        categoryMapper.updateById(c);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        PackageCategory c = require(id);
        applyStatus(id, c, status);
        categoryMapper.updateById(c);
    }

    /** BR-PKG-05：类型下存在已上架套餐时不能停用 */
    private void applyStatus(Long id, PackageCategory c, Integer status) {
        if (status != null && status == 0 && c.getStatus() != null && c.getStatus() == 1) {
            Long onShelf = packageMapper.selectCount(new LambdaQueryWrapper<PhotoPackage>()
                    .eq(PhotoPackage::getCategoryId, id)
                    .eq(PhotoPackage::getStatus, 1));
            if (onShelf != null && onShelf > 0) {
                throw new BizException(BizCode.CATEGORY_IN_USE,
                        "该类型下还有 " + onShelf + " 个已上架套餐，请先下架后再停用");
            }
        }
        c.setStatus(status);
    }

    /** BR-PKG-05：存在任何套餐时不能删除 */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        require(id);
        Long total = packageMapper.selectCount(new LambdaQueryWrapper<PhotoPackage>()
                .eq(PhotoPackage::getCategoryId, id));
        if (total != null && total > 0) {
            throw new BizException(BizCode.CATEGORY_IN_USE, "该类型下仍有套餐，不能删除");
        }
        categoryMapper.deleteById(id);
    }

    public PackageCategory require(Long id) {
        PackageCategory c = categoryMapper.selectById(id);
        if (c == null) {
            throw new BizException(BizCode.NOT_FOUND, "套餐类型不存在");
        }
        return c;
    }
}
