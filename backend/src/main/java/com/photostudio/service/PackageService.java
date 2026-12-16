package com.photostudio.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photostudio.common.BizCode;
import com.photostudio.common.BizException;
import com.photostudio.dto.PackageSaveRequest;
import com.photostudio.dto.SampleSaveRequest;
import com.photostudio.entity.BookingOrder;
import com.photostudio.entity.PackageCategory;
import com.photostudio.entity.PhotoPackage;
import com.photostudio.entity.SamplePhoto;
import com.photostudio.mapper.BookingOrderMapper;
import com.photostudio.mapper.PackageCategoryMapper;
import com.photostudio.mapper.PhotoPackageMapper;
import com.photostudio.mapper.SamplePhotoMapper;
import com.photostudio.util.SecurityUtil;
import com.photostudio.vo.PackageDetailVO;
import com.photostudio.vo.PackageVO;
import com.photostudio.vo.SampleVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 套餐与样片管理（F-PKG-02 ~ F-PKG-11） */
@Service
public class PackageService {

    private static final int MAX_SAMPLES = 20;

    private final PhotoPackageMapper packageMapper;
    private final PackageCategoryMapper categoryMapper;
    private final SamplePhotoMapper sampleMapper;
    private final BookingOrderMapper orderMapper;
    private final ReviewService reviewService;

    public PackageService(PhotoPackageMapper packageMapper,
                          PackageCategoryMapper categoryMapper,
                          SamplePhotoMapper sampleMapper,
                          BookingOrderMapper orderMapper,
                          ReviewService reviewService) {
        this.packageMapper = packageMapper;
        this.categoryMapper = categoryMapper;
        this.sampleMapper = sampleMapper;
        this.orderMapper = orderMapper;
        this.reviewService = reviewService;
    }

    // ------------------------------------------------------------ 查询

    public Page<PackageVO> pageAdmin(String keyword, Long categoryId, Integer status, long page, long size) {
        LambdaQueryWrapper<PhotoPackage> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            qw.like(PhotoPackage::getName, keyword.trim());
        }
        if (categoryId != null) {
            qw.eq(PhotoPackage::getCategoryId, categoryId);
        }
        if (status != null) {
            qw.eq(PhotoPackage::getStatus, status);
        }
        qw.orderByAsc(PhotoPackage::getSort).orderByDesc(PhotoPackage::getId);
        Page<PhotoPackage> p = packageMapper.selectPage(new Page<>(page, size), qw);
        return toPage(p, true);
    }

    public Page<PackageVO> pagePublic(Long categoryId, String keyword, String sort, long page, long size) {
        LambdaQueryWrapper<PhotoPackage> qw = new LambdaQueryWrapper<PhotoPackage>()
                .eq(PhotoPackage::getStatus, 1);
        if (categoryId != null) {
            qw.eq(PhotoPackage::getCategoryId, categoryId);
        }
        if (StringUtils.hasText(keyword)) {
            qw.like(PhotoPackage::getName, keyword.trim());
        }
        // PRD 9.3：排序字段走白名单，不拼接用户输入
        switch (sort == null ? "default" : sort) {
            case "price_asc" -> qw.orderByAsc(PhotoPackage::getPrice).orderByAsc(PhotoPackage::getId);
            case "price_desc" -> qw.orderByDesc(PhotoPackage::getPrice).orderByAsc(PhotoPackage::getId);
            default -> qw.orderByAsc(PhotoPackage::getSort).orderByDesc(PhotoPackage::getId);
        }
        Page<PhotoPackage> p = packageMapper.selectPage(new Page<>(page, size), qw);
        return toPage(p, false);
    }

    public List<PackageVO> recommended(int limit) {
        List<PhotoPackage> list = packageMapper.selectList(new LambdaQueryWrapper<PhotoPackage>()
                .eq(PhotoPackage::getStatus, 1)
                .eq(PhotoPackage::getIsRecommend, 1)
                .orderByAsc(PhotoPackage::getSort)
                .orderByDesc(PhotoPackage::getId)
                .last("LIMIT " + Math.max(1, Math.min(limit, 20))));
        if (list.isEmpty()) {
            // 表5-3：后台未配置推荐套餐时改为展示最新上架的 6 个
            list = packageMapper.selectList(new LambdaQueryWrapper<PhotoPackage>()
                    .eq(PhotoPackage::getStatus, 1)
                    .orderByDesc(PhotoPackage::getId)
                    .last("LIMIT " + Math.max(1, Math.min(limit, 20))));
        }
        return toVOList(list, false);
    }

    public PackageDetailVO detail(Long id, boolean clientView) {
        PhotoPackage pkg = packageMapper.selectById(id);
        if (pkg == null) {
            throw new BizException(BizCode.NOT_FOUND, "套餐不存在或已删除");
        }
        if (clientView && (pkg.getStatus() == null || pkg.getStatus() != 1)) {
            throw new BizException(BizCode.NOT_FOUND, "套餐不存在或已下架");
        }
        PackageDetailVO vo = new PackageDetailVO();
        vo.setPkg(toVOList(List.of(pkg), true).get(0));
        vo.setContent(pkg.getContent());
        vo.setNotice(pkg.getNotice());
        vo.setSamples(listSamples(pkg.getId()));

        Map<Long, BigDecimal> avg = reviewService.avgScoreByPackage(List.of(id));
        vo.setAvgScore(avg.get(id));
        vo.setReviewCount(reviewService.visibleCountByPackage(id));
        if (clientView) {
            vo.setReviews(reviewService.visibleByPackage(id, 20));
        } else {
            vo.setReviews(reviewService.listByPackage(id));
        }
        return vo;
    }

    public List<SampleVO> listSamples(Long packageId) {
        List<SamplePhoto> list = sampleMapper.selectList(new LambdaQueryWrapper<SamplePhoto>()
                .eq(SamplePhoto::getPackageId, packageId)
                .orderByAsc(SamplePhoto::getSort)
                .orderByAsc(SamplePhoto::getId));
        Map<Long, PhotoPackage> pkgMap = new HashMap<>();
        PhotoPackage pkg = packageMapper.selectById(packageId);
        if (pkg != null) {
            pkgMap.put(pkg.getId(), pkg);
        }
        Map<Long, String> catNames = new HashMap<>();
        if (pkg != null) {
            PackageCategory c = categoryMapper.selectById(pkg.getCategoryId());
            if (c != null) {
                catNames.put(c.getId(), c.getName());
            }
        }
        List<SampleVO> vos = new ArrayList<>();
        for (SamplePhoto s : list) {
            SampleVO vo = new SampleVO();
            vo.setId(s.getId());
            vo.setPackageId(s.getPackageId());
            vo.setUrl(s.getUrl());
            vo.setTitle(s.getTitle());
            vo.setIsFeatured(s.getIsFeatured());
            vo.setSort(s.getSort());
            PhotoPackage p = pkgMap.get(s.getPackageId());
            if (p != null) {
                vo.setPackageName(p.getName());
                vo.setCategoryId(p.getCategoryId());
                vo.setCategoryName(catNames.get(p.getCategoryId()));
            }
            vos.add(vo);
        }
        return vos;
    }

    /** 作品集（F-HOME-09）：按类型筛选精选/全部样片，分页 */
    public Page<SampleVO> gallery(Long categoryId, Boolean onlyFeatured, long page, long size) {
        LambdaQueryWrapper<SamplePhoto> qw = new LambdaQueryWrapper<>();
        if (Boolean.TRUE.equals(onlyFeatured)) {
            qw.eq(SamplePhoto::getIsFeatured, 1);
        }
        if (categoryId != null) {
            List<PhotoPackage> pkgs = packageMapper.selectList(new LambdaQueryWrapper<PhotoPackage>()
                    .select(PhotoPackage::getId)
                    .eq(PhotoPackage::getCategoryId, categoryId)
                    .eq(PhotoPackage::getStatus, 1));
            if (pkgs.isEmpty()) {
                return new Page<>(page, size, 0);
            }
            List<Long> ids = new ArrayList<>();
            for (PhotoPackage p : pkgs) {
                ids.add(p.getId());
            }
            qw.in(SamplePhoto::getPackageId, ids);
        } else {
            List<PhotoPackage> pkgs = packageMapper.selectList(new LambdaQueryWrapper<PhotoPackage>()
                    .select(PhotoPackage::getId)
                    .eq(PhotoPackage::getStatus, 1));
            if (pkgs.isEmpty()) {
                return new Page<>(page, size, 0);
            }
            List<Long> ids = new ArrayList<>();
            for (PhotoPackage p : pkgs) {
                ids.add(p.getId());
            }
            qw.in(SamplePhoto::getPackageId, ids);
        }
        qw.orderByDesc(SamplePhoto::getIsFeatured)
                .orderByAsc(SamplePhoto::getSort)
                .orderByDesc(SamplePhoto::getId);

        Page<SamplePhoto> p = sampleMapper.selectPage(new Page<>(page, size), qw);
        List<SamplePhoto> records = p.getRecords();
        List<Long> pkgIds = new ArrayList<>();
        for (SamplePhoto s : records) {
            pkgIds.add(s.getPackageId());
        }
        Map<Long, PhotoPackage> pkgMap = new HashMap<>();
        if (!pkgIds.isEmpty()) {
            for (PhotoPackage pkg : packageMapper.selectList(new LambdaQueryWrapper<PhotoPackage>()
                    .in(PhotoPackage::getId, pkgIds))) {
                pkgMap.put(pkg.getId(), pkg);
            }
        }
        Map<Long, String> catNames = new HashMap<>();
        for (PackageCategory c : categoryMapper.selectList(null)) {
            catNames.put(c.getId(), c.getName());
        }
        List<SampleVO> vos = new ArrayList<>();
        for (SamplePhoto s : records) {
            SampleVO vo = new SampleVO();
            vo.setId(s.getId());
            vo.setPackageId(s.getPackageId());
            vo.setUrl(s.getUrl());
            vo.setTitle(s.getTitle());
            vo.setIsFeatured(s.getIsFeatured());
            vo.setSort(s.getSort());
            PhotoPackage pkg = pkgMap.get(s.getPackageId());
            if (pkg != null) {
                vo.setPackageName(pkg.getName());
                vo.setCategoryId(pkg.getCategoryId());
                vo.setCategoryName(catNames.get(pkg.getCategoryId()));
            }
            vos.add(vo);
        }
        Page<SampleVO> result = new Page<>(p.getCurrent(), p.getSize(), p.getTotal());
        result.setRecords(vos);
        return result;
    }

    /** 首页精选样片（F-HOME-06） */
    public List<SampleVO> featuredSamples(int limit) {
        Page<SampleVO> p = gallery(null, Boolean.TRUE, 1, Math.max(1, Math.min(limit, 24)));
        return p.getRecords();
    }

    // ------------------------------------------------------------ 写操作

    @Transactional(rollbackFor = Exception.class)
    public Long create(PackageSaveRequest req) {
        PhotoPackage pkg = new PhotoPackage();
        apply(req, pkg, null);
        pkg.setStatus(0);
        pkg.setDeleted(0);
        packageMapper.insert(pkg);
        return pkg.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, PackageSaveRequest req) {
        PhotoPackage pkg = require(id);
        apply(req, pkg, id);
        packageMapper.updateById(pkg);
    }

    private void apply(PackageSaveRequest req, PhotoPackage pkg, Long excludeId) {
        PackageCategory category = categoryMapper.selectById(req.getCategoryId());
        if (category == null) {
            throw new BizException(BizCode.NOT_FOUND, "套餐类型不存在");
        }
        if (category.getStatus() == null || category.getStatus() != 1) {
            throw new BizException(BizCode.PARAM_ERROR, "只能选择启用状态的套餐类型");
        }
        String name = SecurityUtil.clean(req.getName());
        Long dup = packageMapper.selectCount(new LambdaQueryWrapper<PhotoPackage>()
                .eq(PhotoPackage::getCategoryId, req.getCategoryId())
                .eq(PhotoPackage::getName, name)
                .ne(excludeId != null, PhotoPackage::getId, excludeId));
        if (dup != null && dup > 0) {
            throw new BizException(BizCode.PACKAGE_NAME_DUPLICATE, "同一类型下已存在同名套餐");
        }
        BigDecimal deposit = req.getDeposit() == null ? BigDecimal.ZERO : req.getDeposit();
        if (deposit.compareTo(req.getPrice()) > 0) {
            throw new BizException(BizCode.PARAM_ERROR, "定金不能大于套餐价格");
        }

        pkg.setCategoryId(req.getCategoryId());
        pkg.setName(name);
        pkg.setCover(req.getCover());
        pkg.setPrice(req.getPrice());
        pkg.setDeposit(deposit);
        pkg.setOutfitCount(req.getOutfitCount());
        pkg.setRetouchCount(req.getRetouchCount());
        pkg.setNegativeCount(req.getNegativeCount() == null ? 0 : req.getNegativeCount());
        pkg.setDurationDesc(SecurityUtil.clean(req.getDurationDesc()));
        pkg.setMaxPeople(req.getMaxPeople());
        pkg.setContent(SecurityUtil.clean(req.getContent()));
        pkg.setNotice(SecurityUtil.clean(req.getNotice()));
        pkg.setIsRecommend(req.getIsRecommend() == null ? 0 : req.getIsRecommend());
        pkg.setSort(req.getSort() == null ? 100 : req.getSort());
    }

    /** BR-PKG-01 上架校验 */
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        PhotoPackage pkg = require(id);
        if (status != null && status == 1) {
            List<String> missing = new ArrayList<>();
            if (!StringUtils.hasText(pkg.getCover())) {
                missing.add("封面图");
            }
            if (!StringUtils.hasText(pkg.getContent())) {
                missing.add("服务内容");
            }
            if (pkg.getPrice() == null || pkg.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
                missing.add("价格");
            }
            PackageCategory category = categoryMapper.selectById(pkg.getCategoryId());
            if (category == null || category.getStatus() == null || category.getStatus() != 1) {
                missing.add("所属类型（需为启用状态）");
            }
            Long samples = sampleMapper.selectCount(new LambdaQueryWrapper<SamplePhoto>()
                    .eq(SamplePhoto::getPackageId, id));
            if (samples == null || samples == 0) {
                missing.add("至少 1 张样片");
            }
            if (!missing.isEmpty()) {
                throw new BizException(BizCode.PARAM_ERROR, "上架前请先完善：" + String.join("、", missing));
            }
        }
        pkg.setStatus(status);
        packageMapper.updateById(pkg);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateRecommend(Long id, Integer isRecommend) {
        PhotoPackage pkg = require(id);
        pkg.setIsRecommend(isRecommend == null ? 0 : isRecommend);
        packageMapper.updateById(pkg);
    }

    /** BR-PKG-04：存在任何订单（含已取消）的套餐只能下架，不能删除 */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        PhotoPackage pkg = require(id);
        Long orders = orderMapper.selectCount(new LambdaQueryWrapper<BookingOrder>()
                .eq(BookingOrder::getPackageId, id));
        if (orders != null && orders > 0) {
            throw new BizException(BizCode.PARAM_ERROR,
                    "该套餐已有 " + orders + " 个历史订单，只能下架不能删除");
        }
        packageMapper.deleteById(pkg.getId());
    }

    // ------------------------------------------------------------ 样片

    @Transactional(rollbackFor = Exception.class)
    public List<Long> addSamples(Long packageId, List<SampleSaveRequest> items) {
        require(packageId);
        Long current = sampleMapper.selectCount(new LambdaQueryWrapper<SamplePhoto>()
                .eq(SamplePhoto::getPackageId, packageId));
        int total = (current == null ? 0 : current.intValue()) + items.size();
        if (total > MAX_SAMPLES) {
            throw new BizException(BizCode.PARAM_ERROR, "每个套餐最多上传 " + MAX_SAMPLES + " 张样片");
        }
        List<Long> ids = new ArrayList<>();
        int sort = (current == null ? 0 : current.intValue()) * 10 + 10;
        for (SampleSaveRequest item : items) {
            SamplePhoto s = new SamplePhoto();
            s.setPackageId(packageId);
            s.setUrl(item.getUrl());
            s.setTitle(SecurityUtil.clean(item.getTitle()));
            s.setIsFeatured(item.getIsFeatured() == null ? 0 : item.getIsFeatured());
            s.setSort(item.getSort() == null ? sort : item.getSort());
            sampleMapper.insert(s);
            ids.add(s.getId());
            sort += 10;
        }
        return ids;
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateSample(Long id, SampleSaveRequest req) {
        SamplePhoto s = sampleMapper.selectById(id);
        if (s == null) {
            throw new BizException(BizCode.NOT_FOUND, "样片不存在");
        }
        s.setTitle(SecurityUtil.clean(req.getTitle()));
        if (req.getIsFeatured() != null) {
            s.setIsFeatured(req.getIsFeatured());
        }
        if (req.getSort() != null) {
            s.setSort(req.getSort());
        }
        sampleMapper.updateById(s);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateSampleFeatured(Long id, Integer isFeatured) {
        SamplePhoto s = sampleMapper.selectById(id);
        if (s == null) {
            throw new BizException(BizCode.NOT_FOUND, "样片不存在");
        }
        s.setIsFeatured(isFeatured == null ? 0 : isFeatured);
        sampleMapper.updateById(s);
    }

    /** F-PKG-05「设封面」：把套餐封面指向该样片 */
    @Transactional(rollbackFor = Exception.class)
    public void setCoverFromSample(Long sampleId) {
        SamplePhoto s = sampleMapper.selectById(sampleId);
        if (s == null) {
            throw new BizException(BizCode.NOT_FOUND, "样片不存在");
        }
        PhotoPackage pkg = require(s.getPackageId());
        pkg.setCover(s.getUrl());
        packageMapper.updateById(pkg);
    }

    @Transactional(rollbackFor = Exception.class)
    public void sortSamples(Long packageId, List<Long> ids) {
        require(packageId);
        int sort = 10;
        for (Long id : ids) {
            SamplePhoto s = sampleMapper.selectById(id);
            if (s != null && packageId.equals(s.getPackageId())) {
                s.setSort(sort);
                sampleMapper.updateById(s);
                sort += 10;
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteSample(Long id) {
        SamplePhoto s = sampleMapper.selectById(id);
        if (s == null) {
            throw new BizException(BizCode.NOT_FOUND, "样片不存在");
        }
        sampleMapper.deleteById(id);
    }

    // ------------------------------------------------------------ 内部

    public PhotoPackage require(Long id) {
        PhotoPackage pkg = packageMapper.selectById(id);
        if (pkg == null) {
            throw new BizException(BizCode.NOT_FOUND, "套餐不存在或已删除");
        }
        return pkg;
    }

    private Page<PackageVO> toPage(Page<PhotoPackage> p, boolean withOrderCount) {
        Page<PackageVO> result = new Page<>(p.getCurrent(), p.getSize(), p.getTotal());
        result.setRecords(toVOList(p.getRecords(), withOrderCount));
        return result;
    }

    private List<PackageVO> toVOList(List<PhotoPackage> list, boolean withOrderCount) {
        if (list.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> ids = new ArrayList<>();
        for (PhotoPackage p : list) {
            ids.add(p.getId());
        }
        Map<Long, String> catNames = new HashMap<>();
        for (PackageCategory c : categoryMapper.selectList(null)) {
            catNames.put(c.getId(), c.getName());
        }
        Map<Long, Integer> sampleCounts = new HashMap<>();
        for (Map<String, Object> row : sampleMapper.selectMaps(new QueryWrapper<SamplePhoto>()
                .select("package_id", "COUNT(*) AS cnt")
                .in("package_id", ids)
                .groupBy("package_id"))) {
            sampleCounts.put(toLong(row.get("package_id")).longValue(),
                    ((Number) row.get("cnt")).intValue());
        }
        Map<Long, Integer> orderCounts = new HashMap<>();
        if (withOrderCount) {
            for (Map<String, Object> row : orderMapper.selectMaps(new QueryWrapper<BookingOrder>()
                    .select("package_id", "COUNT(*) AS cnt")
                    .in("package_id", ids)
                    .groupBy("package_id"))) {
                orderCounts.put(toLong(row.get("package_id")).longValue(),
                        ((Number) row.get("cnt")).intValue());
            }
        }

        List<PackageVO> vos = new ArrayList<>();
        for (PhotoPackage p : list) {
            PackageVO vo = new PackageVO();
            vo.setId(p.getId());
            vo.setCategoryId(p.getCategoryId());
            vo.setCategoryName(catNames.get(p.getCategoryId()));
            vo.setName(p.getName());
            vo.setCover(p.getCover());
            vo.setPrice(p.getPrice());
            vo.setDeposit(p.getDeposit());
            vo.setOutfitCount(p.getOutfitCount());
            vo.setRetouchCount(p.getRetouchCount());
            vo.setNegativeCount(p.getNegativeCount());
            vo.setDurationDesc(p.getDurationDesc());
            vo.setMaxPeople(p.getMaxPeople());
            vo.setIsRecommend(p.getIsRecommend());
            vo.setSort(p.getSort());
            vo.setStatus(p.getStatus());
            vo.setSampleCount(sampleCounts.getOrDefault(p.getId(), 0));
            vo.setOrderCount(orderCounts.getOrDefault(p.getId(), 0));
            vo.setCreateTime(p.getCreateTime());
            vos.add(vo);
        }
        return vos;
    }

    private Long toLong(Object v) {
        if (v instanceof Number n) {
            return n.longValue();
        }
        return Long.parseLong(String.valueOf(v));
    }

    /** 客户端列表排序白名单，供控制器与前端约定使用 */
    public static Map<String, String> sortWhitelist() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("default", "默认排序");
        map.put("price_asc", "价格从低到高");
        map.put("price_desc", "价格从高到低");
        return map;
    }

    static {
        assert RoundingMode.HALF_UP != null;
    }
}
