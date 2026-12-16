package com.photostudio.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photostudio.common.PageParams;
import com.photostudio.common.Result;
import com.photostudio.common.UserContext;
import com.photostudio.dto.CustomerProfileSaveRequest;
import com.photostudio.dto.NoteCreateRequest;
import com.photostudio.service.CustomerService;
import com.photostudio.vo.CustomerDetailVO;
import com.photostudio.vo.CustomerProfileVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/customers")
public class AdminCustomerController {

    private final CustomerService customerService;

    public AdminCustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    public Result<Page<CustomerProfileVO>> page(@RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Integer source,
                                               @RequestParam(required = false) String styleTag,
                                               @RequestParam(defaultValue = "1") Long page,
                                               @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(customerService.page(keyword, source, styleTag,
                PageParams.page(page), PageParams.size(size)));
    }

    @GetMapping("/{id}")
    public Result<CustomerDetailVO> detail(@PathVariable Long id) {
        return Result.ok(customerService.detail(id));
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody CustomerProfileSaveRequest req) {
        return Result.ok(customerService.create(req));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody CustomerProfileSaveRequest req) {
        customerService.update(id, req);
        return Result.ok();
    }

    @PostMapping("/{id}/notes")
    public Result<Long> addNote(@PathVariable Long id, @Valid @RequestBody NoteCreateRequest req) {
        return Result.ok(customerService.addNote(id, UserContext.userId(), req));
    }

    @DeleteMapping("/notes/{noteId}")
    public Result<Void> deleteNote(@PathVariable Long noteId) {
        customerService.deleteNote(noteId, UserContext.userId());
        return Result.ok();
    }
}
