package com.photostudio.service;

import com.photostudio.entity.BookingOrder;
import com.photostudio.entity.Review;
import com.photostudio.util.SecurityUtil;
import com.photostudio.vo.ReviewVO;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** 评价 VO 组装，订单详情与评价管理共用 */
@Component
public class ReviewConverter {

    public ReviewVO toVO(Review r, BookingOrder order, boolean maskName) {
        ReviewVO vo = new ReviewVO();
        vo.setId(r.getId());
        vo.setOrderId(r.getOrderId());
        vo.setUserId(r.getUserId());
        vo.setPackageId(r.getPackageId());
        vo.setPhotographerId(r.getPhotographerId());
        vo.setShootScore(r.getShootScore());
        vo.setServiceScore(r.getServiceScore());
        vo.setAvgScore(avg(r.getShootScore(), r.getServiceScore()));
        vo.setContent(r.getContent());
        vo.setIsVisible(r.getIsVisible());
        vo.setHideReason(r.getHideReason());
        vo.setReply(r.getReply());
        vo.setReplyTime(r.getReplyTime());
        vo.setCreateTime(r.getCreateTime());
        if (order != null) {
            vo.setOrderNo(order.getOrderNo());
            vo.setPkgName(order.getPkgName());
            vo.setPhotographerName(order.getPhotographerName());
            String name = order.getContactName();
            vo.setCustomerName(maskName ? SecurityUtil.maskName(name) : name);
        }
        return vo;
    }

    public static BigDecimal avg(Integer shoot, Integer service) {
        if (shoot == null || service == null) {
            return null;
        }
        return BigDecimal.valueOf(shoot + service)
                .divide(BigDecimal.valueOf(2), 1, RoundingMode.HALF_UP);
    }
}
