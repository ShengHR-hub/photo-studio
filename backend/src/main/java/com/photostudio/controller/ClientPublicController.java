package com.photostudio.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photostudio.common.PageParams;
import com.photostudio.common.Result;
import com.photostudio.entity.Banner;
import com.photostudio.service.BannerService;
import com.photostudio.service.CategoryService;
import com.photostudio.service.HomeService;
import com.photostudio.service.PackageService;
import com.photostudio.service.PhotographerService;
import com.photostudio.service.SlotService;
import com.photostudio.service.SysConfigService;
import com.photostudio.vo.CategoryVO;
import com.photostudio.vo.HomeVO;
import com.photostudio.vo.PackageDetailVO;
import com.photostudio.vo.PackageVO;
import com.photostudio.vo.PhotographerVO;
import com.photostudio.vo.SampleVO;
import com.photostudio.vo.ShopInfoVO;
import com.photostudio.vo.SlotCalendarDayVO;
import com.photostudio.vo.SlotVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 客户端公开接口（PRD A.1）。
 * 一期由已登录客户端调用，二期展示页直接复用，因此放在 /api/client/public/ 下并免除登录校验。
 */
@RestController
@RequestMapping("/api/client/public")
public class ClientPublicController {

    private final HomeService homeService;
    private final CategoryService categoryService;
    private final PackageService packageService;
    private final PhotographerService photographerService;
    private final SlotService slotService;
    private final SysConfigService configService;
    private final BannerService bannerService;

    public ClientPublicController(HomeService homeService,
                                  CategoryService categoryService,
                                  PackageService packageService,
                                  PhotographerService photographerService,
                                  SlotService slotService,
                                  SysConfigService configService,
                                  BannerService bannerService) {
        this.homeService = homeService;
        this.categoryService = categoryService;
        this.packageService = packageService;
        this.photographerService = photographerService;
        this.slotService = slotService;
        this.configService = configService;
        this.bannerService = bannerService;
    }

    @GetMapping("/home")
    public Result<HomeVO> home() {
        return Result.ok(homeService.home(null));
    }

    @GetMapping("/categories")
    public Result<List<CategoryVO>> categories() {
        return Result.ok(categoryService.list(true));
    }

    @GetMapping("/packages")
    public Result<Page<PackageVO>> packages(@RequestParam(required = false) Long categoryId,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String sort,
                                            @RequestParam(defaultValue = "1") Long page,
                                            @RequestParam(defaultValue = "12") Long size) {
        return Result.ok(packageService.pagePublic(categoryId, keyword, sort,
                PageParams.page(page), PageParams.size(size)));
    }

    @GetMapping("/packages/{id}")
    public Result<PackageDetailVO> packageDetail(@PathVariable Long id) {
        return Result.ok(packageService.detail(id, true));
    }

    @GetMapping("/slots")
    public Result<List<SlotVO>> slots(@RequestParam LocalDate date,
                                      @RequestParam(required = false) Long photographerId) {
        return Result.ok(slotService.listByDate(date, photographerId, true));
    }

    @GetMapping("/slots/calendar")
    public Result<List<SlotCalendarDayVO>> calendar(@RequestParam(required = false) LocalDate from,
                                                    @RequestParam(required = false) LocalDate to,
                                                    @RequestParam(required = false) Long photographerId) {
        return Result.ok(slotService.calendar(from, to, photographerId));
    }

    @GetMapping("/photographers")
    public Result<List<PhotographerVO>> photographers() {
        return Result.ok(photographerService.list(true));
    }

    @GetMapping("/gallery")
    public Result<Page<SampleVO>> gallery(@RequestParam(required = false) Long categoryId,
                                          @RequestParam(required = false) Boolean featured,
                                          @RequestParam(defaultValue = "1") Long page,
                                          @RequestParam(defaultValue = "12") Long size) {
        return Result.ok(packageService.gallery(categoryId, featured,
                PageParams.page(page), PageParams.size(size)));
    }

    @GetMapping("/banners")
    public Result<List<Banner>> banners() {
        return Result.ok(bannerService.list(true));
    }

    @GetMapping("/shop")
    public Result<ShopInfoVO> shop() {
        return Result.ok(configService.shopInfo());
    }
}
