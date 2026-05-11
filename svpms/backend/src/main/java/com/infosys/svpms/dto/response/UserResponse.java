package com.infosys.svpms.dto.response;
import com.infosys.svpms.entity.User;
import lombok.*;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class UserResponse {
    private Long id;
    private String name;
    private String email;
    private User.Role role;
    private boolean isActive;
    private boolean isLocked;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
}
