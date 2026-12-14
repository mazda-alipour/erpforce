// UsersController: user administration scoped to the caller's tenant.
package com.erp.auth.api;

import com.erp.auth.dto.UserCreate;
import com.erp.auth.dto.UserView;
import com.erp.auth.service.UserService;
import com.erp.shared.api.PageResponse;
import com.erp.shared.security.AuthContext;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UsersController {

    private final UserService users;

    public UsersController(UserService users) {
        this.users = users;
    }

    @PostMapping
    public UserView create(@RequestBody UserCreate request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return users.create(request, context.tenantId());
    }

    @GetMapping
    public PageResponse<UserView> list(@RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size) {
        AuthContext context = AuthContext.current().orElseThrow();
        List<UserView> all = users.list(context.tenantId());
        int from = Math.min(page * size, all.size());
        int to = Math.min(from + size, all.size());
        return new PageResponse<>(all.subList(from, to), page, size, all.size(),
                size == 0 ? 0 : (int) Math.ceil((double) all.size() / size));
    }

    @GetMapping("/{id}")
    public UserView get(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return users.get(id, context.tenantId());
    }
}
