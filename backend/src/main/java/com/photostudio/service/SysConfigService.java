package com.photostudio.service;

import com.photostudio.common.BizCode;
import com.photostudio.common.BizException;
import com.photostudio.dto.ConfigItemRequest;
import com.photostudio.entity.SysConfig;
import com.photostudio.mapper.SysConfigMapper;
import com.photostudio.vo.ShopInfoVO;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统参数（F-ADM-12）。
 * 业务参数以数据库为准，配置文件里的 app.booking.* 只作为数据库缺项时的兜底默认值。
 */
@Service
public class SysConfigService {

    public static final String KEY_CANCEL_LIMIT_HOURS = "cancel_limit_hours";
    public static final String KEY_BOOKABLE_DAYS = "bookable_days";
    public static final String KEY_MAX_ACTIVE_ORDERS = "max_active_orders";
    public static final String KEY_SLOT_AM_START = "slot_am_start";
    public static final String KEY_SLOT_AM_END = "slot_am_end";
    public static final String KEY_SLOT_PM_START = "slot_pm_start";
    public static final String KEY_SLOT_PM_END = "slot_pm_end";
    public static final String KEY_SHOP_NAME = "shop_name";
    public static final String KEY_SHOP_PHONE = "shop_phone";
    public static final String KEY_SHOP_ADDRESS = "shop_address";
    public static final String KEY_GLASS_ENABLED = "glass_enabled";

    private final SysConfigMapper configMapper;
    private volatile Map<String, String> cache = Map.of();

    public SysConfigService(SysConfigMapper configMapper) {
        this.configMapper = configMapper;
    }

    @PostConstruct
    public void refresh() {
        List<SysConfig> all = configMapper.selectList(null);
        Map<String, String> map = new HashMap<>();
        for (SysConfig c : all) {
            map.put(c.getCfgKey(), c.getCfgValue());
        }
        this.cache = Map.copyOf(map);
    }

    public String getString(String key, String defaultValue) {
        String v = cache.get(key);
        return StringUtils.hasText(v) ? v : defaultValue;
    }

    public int getInt(String key, int defaultValue) {
        String v = cache.get(key);
        if (!StringUtils.hasText(v)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public LocalTime getTime(String key, LocalTime defaultValue) {
        String v = cache.get(key);
        if (!StringUtils.hasText(v)) {
            return defaultValue;
        }
        try {
            return LocalTime.parse(v.trim());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    public int cancelLimitHours() {
        return getInt(KEY_CANCEL_LIMIT_HOURS, 48);
    }

    public int bookableDays() {
        return getInt(KEY_BOOKABLE_DAYS, 30);
    }

    public int maxActiveOrders() {
        return getInt(KEY_MAX_ACTIVE_ORDERS, 3);
    }

    public LocalDate bookableFrom() {
        return LocalDate.now().plusDays(1);
    }

    public LocalDate bookableTo() {
        return LocalDate.now().plusDays(bookableDays());
    }

    public List<SysConfig> list() {
        return configMapper.selectList(null);
    }

    public ShopInfoVO shopInfo() {
        ShopInfoVO vo = new ShopInfoVO();
        vo.setName(getString(KEY_SHOP_NAME, "光屿影像 · 摄影工作室预约管理系统"));
        vo.setPhone(getString(KEY_SHOP_PHONE, ""));
        vo.setAddress(getString(KEY_SHOP_ADDRESS, ""));
        vo.setGlassEnabled(getInt(KEY_GLASS_ENABLED, 1));
        vo.setBookableDays(bookableDays());
        vo.setCancelLimitHours(cancelLimitHours());
        vo.setMaxActiveOrders(maxActiveOrders());
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(List<ConfigItemRequest> items) {
        for (ConfigItemRequest item : items) {
            if (!StringUtils.hasText(item.getCfgKey())) {
                continue;
            }
            SysConfig existing = configMapper.selectOne(
                    new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<SysConfig>()
                            .eq("cfg_key", item.getCfgKey()));
            if (existing == null) {
                throw new BizException(BizCode.NOT_FOUND, "未知的系统参数：" + item.getCfgKey());
            }
            existing.setCfgValue(item.getCfgValue());
            configMapper.updateById(existing);
        }
        refresh();
    }
}
