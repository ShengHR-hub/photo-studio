package com.photostudio.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photostudio.entity.BookingOrder;
import com.photostudio.entity.Notification;
import com.photostudio.entity.SysUser;
import com.photostudio.mapper.BookingOrderMapper;
import com.photostudio.mapper.NotificationMapper;
import com.photostudio.mapper.SysUserMapper;
import com.photostudio.vo.NotificationVO;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 站内通知（F-ORD-09） */
@Service
public class NotificationService {

    private final NotificationMapper notificationMapper;
    private final SysUserMapper sysUserMapper;
    private final BookingOrderMapper orderMapper;

    public NotificationService(NotificationMapper notificationMapper,
                               SysUserMapper sysUserMapper,
                               BookingOrderMapper orderMapper) {
        this.notificationMapper = notificationMapper;
        this.sysUserMapper = sysUserMapper;
        this.orderMapper = orderMapper;
    }

    public void send(Long userId, String title, String content, Long orderId) {
        if (userId == null) {
            return;
        }
        Notification n = new Notification();
        n.setUserId(userId);
        n.setTitle(title);
        n.setContent(content);
        n.setOrderId(orderId);
        n.setIsRead(0);
        notificationMapper.insert(n);
    }

    /** T5 客户取消已确认订单时提醒门店 */
    public void notifyAdmins(String title, String content, Long orderId) {
        List<SysUser> admins = sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRole, "ADMIN")
                .eq(SysUser::getStatus, 1));
        for (SysUser admin : admins) {
            send(admin.getId(), title, content, orderId);
        }
    }

    public Page<NotificationVO> pageByUser(Long userId, long page, long size) {
        Page<Notification> p = notificationMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getUserId, userId)
                        .orderByDesc(Notification::getCreateTime));
        List<Notification> records = p.getRecords();
        List<Long> orderIds = new ArrayList<>();
        for (Notification n : records) {
            if (n.getOrderId() != null) {
                orderIds.add(n.getOrderId());
            }
        }
        Map<Long, String> orderNoMap = new HashMap<>();
        if (!orderIds.isEmpty()) {
            List<BookingOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<BookingOrder>()
                    .select(BookingOrder::getId, BookingOrder::getOrderNo)
                    .in(BookingOrder::getId, orderIds));
            for (BookingOrder o : orders) {
                orderNoMap.put(o.getId(), o.getOrderNo());
            }
        }
        List<NotificationVO> vos = new ArrayList<>();
        for (Notification n : records) {
            NotificationVO vo = new NotificationVO();
            vo.setId(n.getId());
            vo.setTitle(n.getTitle());
            vo.setContent(n.getContent());
            vo.setOrderId(n.getOrderId());
            vo.setOrderNo(n.getOrderId() == null ? null : orderNoMap.get(n.getOrderId()));
            vo.setIsRead(n.getIsRead());
            vo.setCreateTime(n.getCreateTime());
            vos.add(vo);
        }
        Page<NotificationVO> result = new Page<>(p.getCurrent(), p.getSize(), p.getTotal());
        result.setRecords(vos);
        return result;
    }

    public long unreadCount(Long userId) {
        return notificationMapper.selectCount(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0));
    }

    public void markRead(Long userId, Long id) {
        notificationMapper.update(null, new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getId, id)
                .eq(Notification::getUserId, userId)
                .set(Notification::getIsRead, 1));
    }

    public void markAllRead(Long userId) {
        notificationMapper.update(null, new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0)
                .set(Notification::getIsRead, 1));
    }
}
