package userservice.userservice.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import userservice.userservice.dto.CreateUserRequest;
import userservice.userservice.dto.CreateUserResponse;

@FeignClient(name = "authClient", url = "${auth-service.base-url}")
public interface AuthClient {

    @PostMapping("/api/auth/register")
    CreateUserResponse createUser(@RequestBody CreateUserRequest req);

    @DeleteMapping("/api/auth/users/{id}") // make sure this matches auth-service route
    void deleteUser(@PathVariable("id") Long authUserId);
}