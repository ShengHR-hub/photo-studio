package com.photostudio.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.photostudio.common.BizCode;
import com.photostudio.common.BizException;
import com.photostudio.dto.PhotographerSaveRequest;
import com.photostudio.entity.BookingOrder;
import com.photostudio.entity.PackageCategory;
import com.photostudio.entity.PhotoPackage;
import com.photostudio.entity.Photographer;
import com.photostudio.entity.SamplePhoto;
import com.photostudio.entity.ScheduleSlot;
import com.photostudio.mapper.BookingOrderMapper;
import com.photostudio.mapper.PackageCategoryMapper;
import com.photostudio.mapper.PhotoPackageMapper;
import com.photostudio.mapper.PhotographerMapper;
import com.photostudio.mapper.SamplePhotoMapper;
import com.photostudio.mapper.ScheduleSlotMapper;
import com.photostudio.util.SecurityUtil;
import com.photostudio.vo.OrderVO;
import com.photostudio.vo.PhotographerVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 摄影师管理（F-ADM-10） */
@Service
public class PhotographerService {

    private final PhotographerMapper photographerMapper;
    private final PackageCategoryMapper categoryMapper;
    private final PhotoPackageMapper packageMapper;
    private final SamplePhotoMapper sampleMapper;
    private final ScheduleSlotMapper slotMapper;
    private final BookingOrderMapper orderMapper;
    private final OrderService orderService;

    public PhotographerService(PhotographerMapper photographerMapper,
                               PackageCategoryMapper categoryMapper,
                               PhotoPackageMapper packageMapper,
                               SamplePhotoMapper sampleMapper,
                               ScheduleSlotMapper slotMapper,
                               BookingOrderMapper orderMapper,
                               OrderService orderService) {
        this.photographerMapper = photographerMapper;
        this.categoryMapper = categoryMapper;
        this.packageMapper = packageMapper;
        this.sampleMapper = sampleMapper;
        this.slotMapper = slotMapper;
        this.orderMapper = orderMapper;
        this.orderService = orderService;
    }

    public List<PhotographerVO> list(boolean onlyEnabled) {
        LambdaQueryWrapper<Photographer> qw = new LambdaQueryWrapper<>();
        if (onlyEnabled) {
            qw.eq(Photographer::getStatus, 1);
        }
        qw.orderByAsc(Photographer::getSort).orderByAsc(Photographer::getId);
        List<Photographer> list = photographerMapper.selectList(qw);
        if (list.isEmpty()) {
            return new ArrayList<>();
        }

        Map<Long, String> catNames = new HashMap<>();
        for (PackageCategory c : categoryMapper.selectList(null)) {
            catNames.put(c.getId(), c.getName());
        }
        Map<Long, Long> pkgCategory = new HashMap<>();
        for (PhotoPackage p : packageMapper.selectList(new LambdaQueryWrapper<PhotoPackage>()
                .select(PhotoPackage::getId, PhotoPackage::getCategoryId)
                .eq(PhotoPackage::getStatus, 1))) {
            pkgCategory.put(p.getId(), p.getCategoryId());
        }
        Map<Long, List<String>> samplesByCategory = new HashMap<>();
        for (SamplePhoto s : sampleMapper.selectList(new LambdaQueryWrapper<SamplePhoto>()
                .eq(SamplePhoto::getIsFeatured, 1)
                .orderByAsc(SamplePhoto::getSort)
                .orderByAsc(SamplePhoto::getId))) {
            Long categoryId = pkgCategory.get(s.getPackageId());
            if (categoryId == null) {
                continue;
            }
            List<String> urls = samplesByCategory.computeIfAbsent(categoryId, k -> new ArrayList<>());
            if (urls.size() < 4) {
                urls.add(s.getUrl());
            }
        }

        List<PhotographerVO> vos = new ArrayList<>();
        for (Photographer p : list) {
            PhotographerVO vo = new PhotographerVO();
            vo.setId(p.getId());
            vo.setName(p.getName());
            vo.setAvatar(p.getAvatar());
            vo.setTitle(p.getTitle());
            vo.setSpecialty(p.getSpecialty());
            vo.setSpecialtyNames(specialtyNames(p.getSpecialty(), catNames));
            vo.setYears(p.getYears());
            vo.setIntro(p.getIntro());
            vo.setSort(p.getSort());
            vo.setStatus(p.getStatus());
            List<String> urls = new ArrayList<>();
            for (Long cid : parseSpecialty(p.getSpecialty())) {
                List<String> u = samplesByCategory.get(cid);
                if (u != null) {
                    for (String url : u) {
                        if (urls.size() < 4) {
                            urls.add(url);
                        }
                    }
                }
            }
            vo.setSampleUrls(urls);
            vos.add(vo);
        }
        return vos;
    }

    public Map<Long, Photographer> mapById() {
        Map<Long, Photographer> map = new HashMap<>();
        for (Photographer p : photographerMapper.selectList(null)) {
            map.put(p.getId(), p);
        }
        return map;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(PhotographerSaveRequest req) {
        Photographer p = new Photographer();
        apply(req, p);
        p.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        photographerMapper.insert(p);
        return p.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, PhotographerSaveRequest req) {
        Photographer p = require(id);
        apply(req, p);
        if (req.getStatus() != null) {
            p.setStatus(req.getStatus());
        }
        photographerMapper.updateById(p);
    }

    private void apply(PhotographerSaveRequest req, Photographer p) {
        p.setName(SecurityUtil.clean(req.getName()));
        p.setAvatar(req.getAvatar());
        p.setTitle(SecurityUtil.clean(req.getTitle()));
        p.setSpecialty(req.getSpecialty());
        p.setYears(req.getYears());
        p.setIntro(SecurityUtil.clean(req.getIntro()));
        p.setSort(req.getSort() == null ? 100 : req.getSort());
    }

    /** BR-ADM-03 停用影响：列出未来仍被待审核/已确认订单占用的档期 */
    public List<OrderVO> disableImpact(Long id) {
        require(id);
        List<ScheduleSlot> slots = slotMapper.selectList(new LambdaQueryWrapper<ScheduleSlot>()
                .eq(ScheduleSlot::getPhotographerId, id)
                .eq(ScheduleSlot::getStatus, 1)
                .ge(ScheduleSlot::getShootDate, LocalDate.now()));
        List<Long> orderIds = new ArrayList<>();
        for (ScheduleSlot s : slots) {
            if (s.getOrderId() != null) {
                orderIds.add(s.getOrderId());
            }
        }
        if (orderIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<BookingOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<BookingOrder>()
                .in(BookingOrder::getId, orderIds)
                .in(BookingOrder::getStatus, List.of(10, 20)));
        return orderService.toVOList(orders);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        Photographer p = require(id);
        p.setStatus(status);
        photographerMapper.updateById(p);
        if (status != null && status == 0) {
            // BR-ADM-03：停用后其未来的可预约档期自动关闭
            slotMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<ScheduleSlot>()
                    .eq("photographer_id", id)
                    .eq("status", 0)
                    .ge("shoot_date", LocalDate.now())
                    .set("status", 2)
                    .set("remark", "摄影师停用")
                    .setSql("version = version + 1"));
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        require(id);
        Long slots = slotMapper.selectCount(new LambdaQueryWrapper<ScheduleSlot>()
                .eq(ScheduleSlot::getPhotographerId, id));
        if (slots != null && slots > 0) {
            throw new BizException(BizCode.PHOTOGRAPHER_IN_USE, "该摄影师已有档期记录，只能停用不能删除");
        }
        photographerMapper.deleteById(id);
    }

    public Photographer require(Long id) {
        Photographer p = photographerMapper.selectById(id);
        if (p == null) {
            throw new BizException(BizCode.NOT_FOUND, "摄影师不存在");
        }
        return p;
    }

    private List<Long> parseSpecialty(String specialty) {
        List<Long> ids = new ArrayList<>();
        if (!StringUtils.hasText(specialty)) {
            return ids;
        }
        for (String part : specialty.split(",")) {
            String t = part.trim();
            if (t.isEmpty()) {
                continue;
            }
            try {
                ids.add(Long.parseLong(t));
            } catch (NumberFormatException ignored) {
                // 脏数据直接跳过，不影响展示
            }
        }
        return ids;
    }

    private String specialtyNames(String specialty, Map<Long, String> catNames) {
        List<String> names = new ArrayList<>();
        for (Long id : parseSpecialty(specialty)) {
            String n = catNames.get(id);
            if (n != null) {
                names.add(n);
            }
        }
        return String.join(" / ", names);
    }
}
