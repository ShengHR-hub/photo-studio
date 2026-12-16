package com.photostudio.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photostudio.common.BizCode;
import com.photostudio.common.BizException;
import com.photostudio.dto.ClientProfileUpdateRequest;
import com.photostudio.dto.CustomerProfileSaveRequest;
import com.photostudio.dto.NoteCreateRequest;
import com.photostudio.entity.BookingOrder;
import com.photostudio.entity.CommunicationNote;
import com.photostudio.entity.CustomerProfile;
import com.photostudio.entity.Review;
import com.photostudio.entity.SysUser;
import com.photostudio.mapper.BookingOrderMapper;
import com.photostudio.mapper.CommunicationNoteMapper;
import com.photostudio.mapper.CustomerProfileMapper;
import com.photostudio.mapper.ReviewMapper;
import com.photostudio.mapper.SysUserMapper;
import com.photostudio.util.SecurityUtil;
import com.photostudio.vo.CustomerDetailVO;
import com.photostudio.vo.CustomerProfileVO;
import com.photostudio.vo.OrderVO;
import com.photostudio.vo.ReviewVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 客户档案与沟通备注（F-CP-01 ~ F-CP-07） */
@Service
public class CustomerService {

    private final CustomerProfileMapper profileMapper;
    private final BookingOrderMapper orderMapper;
    private final CommunicationNoteMapper noteMapper;
    private final ReviewMapper reviewMapper;
    private final SysUserMapper sysUserMapper;
    private final OrderService orderService;
    private final ReviewConverter reviewConverter;

    public CustomerService(CustomerProfileMapper profileMapper,
                           BookingOrderMapper orderMapper,
                           CommunicationNoteMapper noteMapper,
                           ReviewMapper reviewMapper,
                           SysUserMapper sysUserMapper,
                           OrderService orderService,
                           ReviewConverter reviewConverter) {
        this.profileMapper = profileMapper;
        this.orderMapper = orderMapper;
        this.noteMapper = noteMapper;
        this.reviewMapper = reviewMapper;
        this.sysUserMapper = sysUserMapper;
        this.orderService = orderService;
        this.reviewConverter = reviewConverter;
    }

    public Page<CustomerProfileVO> page(String keyword, Integer source, String styleTag, long page, long size) {
        LambdaQueryWrapper<CustomerProfile> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            qw.and(w -> w.like(CustomerProfile::getName, kw).or().like(CustomerProfile::getPhone, kw));
        }
        if (source != null) {
            qw.eq(CustomerProfile::getSource, source);
        }
        if (StringUtils.hasText(styleTag)) {
            qw.like(CustomerProfile::getStyleTags, styleTag.trim());
        }
        qw.orderByDesc(CustomerProfile::getCreateTime);
        Page<CustomerProfile> p = profileMapper.selectPage(new Page<>(page, size), qw);

        List<CustomerProfileVO> vos = new ArrayList<>();
        for (CustomerProfile c : p.getRecords()) {
            vos.add(toVO(c));
        }
        Page<CustomerProfileVO> result = new Page<>(p.getCurrent(), p.getSize(), p.getTotal());
        result.setRecords(vos);
        return result;
    }

    public CustomerDetailVO detail(Long id) {
        CustomerProfile profile = require(id);
        CustomerDetailVO vo = new CustomerDetailVO();
        vo.setProfile(toVO(profile));

        List<BookingOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<BookingOrder>()
                .eq(BookingOrder::getProfileId, id)
                .orderByDesc(BookingOrder::getShootDate));
        List<OrderVO> orderVOs = orderService.toVOList(orders, false);
        vo.setOrders(orderVOs);

        List<CommunicationNote> notes = noteMapper.selectList(new LambdaQueryWrapper<CommunicationNote>()
                .eq(CommunicationNote::getProfileId, id)
                .orderByDesc(CommunicationNote::getCreateTime));
        vo.setNotes(orderService.toNoteVOs(notes));

        List<Review> reviews = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .in(Review::getOrderId, orders.isEmpty() ? List.of(-1L) : idsOf(orders))
                .orderByDesc(Review::getCreateTime));
        List<ReviewVO> reviewVOs = new ArrayList<>();
        Map<Long, BookingOrder> orderMap = new HashMap<>();
        for (BookingOrder o : orders) {
            orderMap.put(o.getId(), o);
        }
        for (Review r : reviews) {
            reviewVOs.add(reviewConverter.toVO(r, orderMap.get(r.getOrderId()), false));
        }
        vo.setReviews(reviewVOs);
        return vo;
    }

    private List<Long> idsOf(List<BookingOrder> orders) {
        List<Long> ids = new ArrayList<>();
        for (BookingOrder o : orders) {
            ids.add(o.getId());
        }
        return ids;
    }

    /** F-CP-06 线下录入档案 */
    @Transactional(rollbackFor = Exception.class)
    public Long create(CustomerProfileSaveRequest req) {
        String phone = req.getPhone().trim();
        Long dup = profileMapper.selectCount(new LambdaQueryWrapper<CustomerProfile>()
                .eq(CustomerProfile::getPhone, phone));
        if (dup != null && dup > 0) {
            throw new BizException(BizCode.PARAM_ERROR, "该手机号已有档案");
        }
        CustomerProfile profile = new CustomerProfile();
        profile.setName(SecurityUtil.clean(req.getName()));
        profile.setPhone(phone);
        profile.setGender(req.getGender() == null ? 0 : req.getGender());
        profile.setWechat(SecurityUtil.clean(req.getWechat()));
        profile.setStyleTags(SecurityUtil.clean(req.getStyleTags()));
        profile.setShootTypes(SecurityUtil.clean(req.getShootTypes()));
        profile.setSpecialNote(SecurityUtil.clean(req.getSpecialNote()));
        profile.setSource(2);
        profileMapper.insert(profile);
        return profile.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, CustomerProfileSaveRequest req) {
        CustomerProfile profile = require(id);
        String phone = req.getPhone().trim();
        Long dup = profileMapper.selectCount(new LambdaQueryWrapper<CustomerProfile>()
                .eq(CustomerProfile::getPhone, phone)
                .ne(CustomerProfile::getId, id));
        if (dup != null && dup > 0) {
            throw new BizException(BizCode.PARAM_ERROR, "该手机号已有档案");
        }
        profile.setName(SecurityUtil.clean(req.getName()));
        profile.setPhone(phone);
        if (req.getGender() != null) {
            profile.setGender(req.getGender());
        }
        profile.setWechat(SecurityUtil.clean(req.getWechat()));
        profile.setStyleTags(SecurityUtil.clean(req.getStyleTags()));
        profile.setShootTypes(SecurityUtil.clean(req.getShootTypes()));
        profile.setSpecialNote(SecurityUtil.clean(req.getSpecialNote()));
        profileMapper.updateById(profile);
    }

    /** 客户维护本人资料与拍摄偏好（F-CP-07 / F-USR-05） */
    @Transactional(rollbackFor = Exception.class)
    public void updateMine(Long userId, ClientProfileUpdateRequest req) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(BizCode.UNAUTHORIZED);
        }
        if (req.getNickname() != null) {
            user.setNickname(SecurityUtil.clean(req.getNickname()));
        }
        if (req.getAvatar() != null) {
            user.setAvatar(req.getAvatar());
        }
        sysUserMapper.updateById(user);

        CustomerProfile profile = profileMapper.selectOne(new LambdaQueryWrapper<CustomerProfile>()
                .eq(CustomerProfile::getUserId, userId));
        if (profile == null) {
            return;
        }
        if (StringUtils.hasText(req.getName())) {
            profile.setName(SecurityUtil.clean(req.getName()));
        }
        if (req.getGender() != null) {
            profile.setGender(req.getGender());
        }
        if (req.getWechat() != null) {
            profile.setWechat(SecurityUtil.clean(req.getWechat()));
        }
        if (req.getStyleTags() != null) {
            profile.setStyleTags(SecurityUtil.clean(req.getStyleTags()));
        }
        if (req.getShootTypes() != null) {
            profile.setShootTypes(SecurityUtil.clean(req.getShootTypes()));
        }
        if (req.getSpecialNote() != null) {
            profile.setSpecialNote(SecurityUtil.clean(req.getSpecialNote()));
        }
        profileMapper.updateById(profile);
    }

    public CustomerProfileVO mine(Long userId) {
        CustomerProfile profile = profileMapper.selectOne(new LambdaQueryWrapper<CustomerProfile>()
                .eq(CustomerProfile::getUserId, userId));
        if (profile == null) {
            throw new BizException(BizCode.NOT_FOUND, "客户档案不存在");
        }
        return toVO(profile);
    }

    // ------------------------------------------------------------ 沟通备注

    @Transactional(rollbackFor = Exception.class)
    public Long addNote(Long profileId, Long adminId, NoteCreateRequest req) {
        require(profileId);
        if (req.getOrderId() != null) {
            BookingOrder order = orderMapper.selectById(req.getOrderId());
            if (order == null || !profileId.equals(order.getProfileId())) {
                throw new BizException(BizCode.PARAM_ERROR, "关联订单不属于该客户");
            }
        }
        CommunicationNote note = new CommunicationNote();
        note.setProfileId(profileId);
        note.setOrderId(req.getOrderId());
        note.setChannel(req.getChannel());
        note.setContent(SecurityUtil.clean(req.getContent()));
        note.setAdminId(adminId);
        noteMapper.insert(note);
        return note.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteNote(Long noteId, Long adminId) {
        CommunicationNote note = noteMapper.selectById(noteId);
        if (note == null) {
            throw new BizException(BizCode.NOT_FOUND, "沟通备注不存在");
        }
        if (note.getAdminId() != null && !note.getAdminId().equals(adminId)) {
            throw new BizException(BizCode.FORBIDDEN, "只能删除本人添加的沟通备注");
        }
        noteMapper.deleteById(noteId);
    }

    // ------------------------------------------------------------ 内部

    public CustomerProfile require(Long id) {
        CustomerProfile profile = profileMapper.selectById(id);
        if (profile == null) {
            throw new BizException(BizCode.NOT_FOUND, "客户档案不存在");
        }
        return profile;
    }

    public CustomerProfileVO toVO(CustomerProfile c) {
        CustomerProfileVO vo = new CustomerProfileVO();
        vo.setId(c.getId());
        vo.setUserId(c.getUserId());
        vo.setName(c.getName());
        vo.setPhone(c.getPhone());
        vo.setGender(c.getGender());
        vo.setWechat(c.getWechat());
        vo.setStyleTags(c.getStyleTags());
        vo.setShootTypes(c.getShootTypes());
        vo.setSpecialNote(c.getSpecialNote());
        vo.setSource(c.getSource());
        vo.setSourceLabel(c.getSource() != null && c.getSource() == 2 ? "线下录入" : "线上注册");
        vo.setCreateTime(c.getCreateTime());

        List<BookingOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<BookingOrder>()
                .select(BookingOrder::getId, BookingOrder::getShootDate)
                .eq(BookingOrder::getProfileId, c.getId()));
        vo.setOrderCount(orders.size());
        LocalDate last = null;
        for (BookingOrder o : orders) {
            if (o.getShootDate() != null && (last == null || o.getShootDate().isAfter(last))) {
                last = o.getShootDate();
            }
        }
        vo.setLastShootDate(last);
        return vo;
    }
}
