package com.blog.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class GuestbookCreateRequest {
    @NotBlank(message = "昵称不能为空")
    @Size(max = 20, message = "昵称不能超过 20 字")
    private String authorName;

    @Email(message = "邮箱格式不正确")
    @Size(max = 100)
    private String authorEmail;

    @NotBlank(message = "留言内容不能为空")
    @Size(max = 500, message = "留言不能超过 500 字")
    private String content;
}
