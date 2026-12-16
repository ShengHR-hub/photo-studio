package com.photostudio.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photostudio.common.BizCode;
import com.photostudio.common.BizException;
import com.photostudio.dto.ReviewCreateRequest;
import com.photostudio.entity.BookingOrder;
import com.photostudio.entity.Review;
import com.photostudio.mapper.BookingOrderMapper;
import com.photostudio.mapper.ReviewMapper;
import com.photostudio.util.SecurityUtil;
import com.photostudio.vo.ReviewVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 评价（F-RV-01 ~ F-RV-06） */
@Service
public class ReviewService {

    private final ReviewMapper reviewMapper;
    private final BookingOrderMapper orderMapper;
    private final OrderService orderService;
    private final ReviewConverter reviewConverter;

    public ReviewService(ReviewMapper reviewMapper,
                         BookingOrderMapper orderMapper,
                         OrderService orderService,
                         ReviewConverter reviewConverter) {
        this.reviewMapper = reviewMapper;
        this.orderMapper = orderMapper;
        this.orderService = orderService;
        this.reviewConverter = reviewConverter;
    }

    /** T10：只有「50 已交付」的订单可以评价，评价后订单变为「60 已评价」 */
    @Transactional(rollbackFor = Exception.class)
    public ReviewVO submit(Long userId, Long orderId, ReviewCreateRequest req) {
        BookingOrder order = orderService.requireOwn(orderId, userId);
        // PRD 表5-20：重复提交评价返回 40906；订单未交付返回 40902。
        // 先查重再查状态，否则已评价订单（状态 60）会被误报成 40902。
        Long exists = reviewMapper.selectCount(new LambdaQueryWrapper<Review>()
                .eq(Review::getOrderId, orderId));
        if (exists != null && exists > 0) {
            throw new BizException(BizCode.ORDER_REVIEWED, "该订单已评价");
        }
        if (order.getStatus() == null || order.getStatus() != 50) {
            throw new BizException(BizCode.ORDER_STATUS_CHANGED, "订单交付完成后才可以评价");
        }

        Review review = new Review();
        review.setOrderId(orderId);
        review.setUserId(userId);
        review.setPackageId(order.getPackageId());
        review.setPhotographerId(order.getPhotographerId());
        review.setShootScore(req.getShootScore());
        review.setServiceScore(req.getServiceScore());
        review.setContent(SecurityUtil.clean(req.getContent()));
        review.setIsVisible(1);
        reviewMapper.insert(review);

        orderService.changeStatus(orderId, OrderService.EVENT_REVIEW, userId, "CUSTOMER", "客户提交评价", null);
        return reviewConverter.toVO(review, order, false);
    }

    public ReviewVO findByOrder(Long orderId, boolean maskName) {
        Review review = reviewMapper.selectOne(new LambdaQueryWrapper<Review>()
                .eq(Review::getOrderId, orderId));
        if (review == null) {
            return null;
        }
        return reviewConverter.toVO(review, orderMapper.selectById(orderId), maskName);
    }

    /** 套餐详情页展示的可见评价（客户名脱敏） */
    public List<ReviewVO> visibleByPackage(Long packageId, int limit) {
        List<Review> list = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getPackageId, packageId)
                .eq(Review::getIsVisible, 1)
                .orderByDesc(Review::getCreateTime)
                .last("LIMIT " + Math.max(1, Math.min(limit, 50))));
        return toVOs(list, true);
    }

    public List<ReviewVO> listByPackage(Long packageId) {
        List<Review> list = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getPackageId, packageId)
                .orderByDesc(Review::getCreateTime));
        return toVOs(list, false);
    }

    public int visibleCountByPackage(Long packageId) {
        Long c = reviewMapper.selectCount(new LambdaQueryWrapper<Review>()
                .eq(Review::getPackageId, packageId)
                .eq(Review::getIsVisible, 1));
        return c == null ? 0 : c.intValue();
    }

    /** BR-RV-03：套餐平均分只按可见评价计算，保留一位小数 */
    public Map<Long, BigDecimal> avgScoreByPackage(List<Long> packageIds) {
        Map<Long, BigDecimal> map = new HashMap<>();
        if (packageIds.isEmpty()) {
            return map;
        }
        List<Map<String, Object>> rows = reviewMapper.selectMaps(new QueryWrapper<Review>()
                .select("package_id", "AVG((shoot_score + service_score) / 2.0) AS avg_score")
                .eq("is_visible", 1)
                .in("package_id", packageIds)
                .groupBy("package_id"));
        for (Map<String, Object> row : rows) {
            Object pkgId = row.get("package_id");
            Object avg = row.get("avg_score");
            if (pkgId == null || avg == null) {
                continue;
            }
            map.put(toLong(pkgId), BigDecimal.valueOf(((Number) avg).doubleValue())
                    .setScale(1, RoundingMode.HALF_UP));
        }
        return map;
    }

    public Page<ReviewVO> pageAdmin(Long packageId, Integer minScore, Integer visible, long page, long size) {
        LambdaQueryWrapper<Review> qw = new LambdaQueryWrapper<>();
        if (packageId != null) {
            qw.eq(Review::getPackageId, packageId);
        }
        if (visible != null) {
            qw.eq(Review::getIsVisible, visible);
        }
        if (minScore != null) {
            qw.and(w -> w.ge(Review::getShootScore, minScore).or().ge(Review::getServiceScore, minScore));
        }
        qw.orderByDesc(Review::getCreateTime);
        Page<Review> p = reviewMapper.selectPage(new Page<>(page, size), qw);
        Page<ReviewVO> result = new Page<>(p.getCurrent(), p.getSize(), p.getTotal());
        result.setRecords(toVOs(p.getRecords(), false));
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateVisible(Long id, Integer visible, String hideReason) {
        Review review = require(id);
        if (visible != null && visible == 0 && (hideReason == null || hideReason.isBlank())) {
            throw new BizException(BizCode.PARAM_ERROR, "隐藏评价必须填写原因");
        }
        review.setIsVisible(visible);
        review.setHideReason(visible != null && visible == 0 ? SecurityUtil.clean(hideReason) : null);
        reviewMapper.updateById(review);
    }

    @Transactional(rollbackFor = Exception.class)
    public void reply(Long id, String reply) {
        Review review = require(id);
        review.setReply(SecurityUtil.clean(reply));
        review.setReplyTime(LocalDateTime.now());
        reviewMapper.updateById(review);
    }

    private Review require(Long id) {
        Review review = reviewMapper.selectById(id);
        if (review == null) {
            throw new BizException(BizCode.NOT_FOUND, "评价不存在");
        }
        return review;
    }

    private List<ReviewVO> toVOs(List<Review> list, boolean maskName) {
        List<ReviewVO> vos = new ArrayList<>();
        if (list.isEmpty()) {
            return vos;
        }
        List<Long> orderIds = new ArrayList<>();
        for (Review r : list) {
            orderIds.add(r.getOrderId());
        }
        Map<Long, BookingOrder> orderMap = new HashMap<>();
        for (BookingOrder o : orderMapper.selectList(new LambdaQueryWrapper<BookingOrder>()
                .in(BookingOrder::getId, orderIds))) {
            orderMap.put(o.getId(), o);
        }
        for (Review r : list) {
            vos.add(reviewConverter.toVO(r, orderMap.get(r.getOrderId()), maskName));
        }
        return vos;
    }

    private Long toLong(Object v) {
        if (v instanceof Number n) {
            return n.longValue();
        }
        return Long.parseLong(String.valueOf(v));
    }
}
